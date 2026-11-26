package com.jorgen233.mekars.machine.drygmy;

import com.hollingsworth.arsnouveau.api.ANFakePlayer;
import com.hollingsworth.arsnouveau.common.block.tile.MobJarTile;
import com.hollingsworth.arsnouveau.common.items.data.MobJarData;
import com.hollingsworth.arsnouveau.common.lib.EntityTags;
import com.hollingsworth.arsnouveau.setup.registry.DataComponentRegistry;
import com.hollingsworth.arsnouveau.setup.registry.ItemsRegistry;
import com.jorgen233.mekars.Config;
import com.jorgen233.mekars.MekArsMod;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 德格米机器的战利品结算引擎。
 *
 * <p>语义严格对齐 Ars 的 {@code DrygmyTile#generateItems()}，只做「单实体」简化：
 * 一次结算 = 滚一次表 → 按物资预算有放回抽样 → NBT 过滤 → 经验宝石。</p>
 *
 * <p>三条硬约束：</p>
 * <ol>
 *   <li><b>不缓存滚表结果</b>——稀有掉落不能被锁成定值，破坏概率分布；</li>
 *   <li>{@code LootTable} 与 {@code LootParams} <b>每次结算现取、现建</b>（缓存与代际属于后续性能阶段）；</li>
 *   <li>NBT 开关关闭时，带非默认组件的产物直接丢弃、不占预算；经验宝石与开关无关，始终产出。</li>
 * </ol>
 *
 * <p>本类不得引用任何 {@code net.minecraft.client.*} 类型（专用服务器会 {@code NoClassDefFoundError}）。</p>
 */
public final class DrygmyLootEngine {

    /** 生物罐的分类结果，决定是否推进。 */
    public enum JarStatus {
        /** 槽里没有东西（或放的不是生物罐）。 */
        NONE,
        /** 罐里没有能复原的生物（空罐 / 非生物）。 */
        EMPTY,
        /** 生物命中 Ars 的德格米黑名单。 */
        BLACKLISTED,
        /** 可以生产。 */
        READY
    }

    /**
     * 一个生物罐的档案：分类、代理实体与掉表键。
     *
     * <p>代理实体<b>不加入世界</b>，空包围盒 + 位置钉在机器中心，只为给 {@code LootParams}
     * 提供稳定的 {@code THIS_ENTITY} 与 {@code ORIGIN}。档案由调用方按槽内容缓存，
     * 内容不变就不重建。</p>
     */
    public record Profile(JarStatus status, @Nullable LivingEntity entity, @Nullable ResourceKey<LootTable> lootTable) {

        /** 槽里什么都没有。 */
        public static final Profile NONE = new Profile(JarStatus.NONE, null, null);
        /** 罐里没有能复原的生物。 */
        public static final Profile EMPTY = new Profile(JarStatus.EMPTY, null, null);

        /** 能否结算（有实体且有掉表）。 */
        public boolean isRunnable() {
            return status == JarStatus.READY && entity != null && lootTable != null;
        }
    }

    /** 没有战利品表的实体类型：只警告一次，避免每 tick 刷屏。 */
    private static final Set<ResourceLocation> WARNED_NO_LOOT_TABLE = ConcurrentHashMap.newKeySet();

    /** 空包围盒：代理实体不进世界，也不参与任何碰撞。 */
    private static final AABB EMPTY_BOX = new AABB(0.0D, 0.0D, 0.0D, 0.0D, 0.0D, 0.0D);

    /**
     * 读取生物罐，给出分类、代理实体与掉表键。
     *
     * @param center 代理实体的位置（机器中心）；只用于 {@code ORIGIN}，不影响世界
     */
    public static Profile profileOf(Level level, Vec3 center, ItemStack jar) {
        if (jar.isEmpty() || !DrygmyJarSlot.isMobJar(jar)) {
            return Profile.NONE;
        }
        MobJarData data = jar.get(DataComponentRegistry.MOB_JAR);
        if (data == null) {
            return Profile.EMPTY;
        }
        CompoundTag tag = data.entityTag().orElse(null);
        if (tag == null || tag.isEmpty()) {
            return Profile.EMPTY;
        }
        Entity restored = MobJarTile.loadEntityFromTag(level, tag);
        if (!(restored instanceof LivingEntity)) {
            return Profile.EMPTY;
        }
        LivingEntity entity = (LivingEntity) restored;
        entity.setBoundingBox(EMPTY_BOX);
        entity.setPos(center.x, center.y, center.z);
        if (entity.getType().is(EntityTags.DRYGMY_BLACKLIST)) {
            return new Profile(JarStatus.BLACKLISTED, entity, null);
        }
        ResourceKey<LootTable> key = entity.getLootTable();
        if (key == null) {
            warnMissingLootTable(entity.getType());
            return Profile.EMPTY;
        }
        return new Profile(JarStatus.READY, entity, key);
    }

    /**
     * 结算一次，返回本次产出的全部物品（战利品 + 经验宝石）。
     *
     * @param budget 物资预算（按<b>物品个数</b>计，不是按抽样次数计）
     * @return 空表表示本周期没有可产物品；调用方照常扣源、不告警
     */
    public static List<ItemStack> collectDrops(ServerLevel level, Profile profile, boolean nbtLoot, int budget,
                                               RandomSource random) {
        List<ItemStack> drops = new ArrayList<>();
        if (!profile.isRunnable() || budget <= 0) {
            return drops;
        }
        LivingEntity entity = profile.entity();
        ResourceKey<LootTable> key = profile.lootTable();
        if (entity == null || key == null) {
            return drops;
        }
        ANFakePlayer fakePlayer = ANFakePlayer.getPlayer(level);
        // 每次现取：数据重载后表会变，缓存会在后续性能阶段按代际处理
        LootTable table = level.getServer().reloadableRegistries().getLootTable(key);
        List<ItemStack> rolled = table.getRandomItems(buildParams(level, entity, fakePlayer), random);

        sample(rolled, drops, budget, nbtLoot, random);
        drops.addAll(experienceGems(entity.getExperienceReward(level, fakePlayer)));
        return drops;
    }

    /**
     * 物资预算抽样：有放回随机、先取后判（与德格米一致，可超发）。
     *
     * <p>NBT 开关关闭时，带非默认组件的候选直接丢弃，<b>不占预算</b>；为了避免池内全是
     * NBT 物品时空转，尝试次数上限为预算的 {@value #NBT_FILTER_ATTEMPT_FACTOR} 倍。</p>
     */
    private static void sample(List<ItemStack> rolled, List<ItemStack> drops, int budget, boolean nbtLoot,
                               RandomSource random) {
        if (rolled.isEmpty()) {
            return;
        }
        int picked = 0;
        int attempts = 0;
        int maxAttempts = budget * NBT_FILTER_ATTEMPT_FACTOR;
        while (picked < budget && attempts < maxAttempts) {
            attempts++;
            ItemStack candidate = rolled.get(random.nextInt(rolled.size())).copy();
            if (!nbtLoot && !candidate.isComponentsPatchEmpty()) {
                continue;
            }
            picked += candidate.getCount();
            drops.add(candidate);
        }
    }

    /**
     * 经验宝石：{@code exp × drygmyExpRatio} 后拆成 12 经验 / 3 经验两档，余数向上取整。
     *
     * <p>拆分阈值与 Ars 一致（{@code exp > 3} 才产出），所以折算后不足 4 点经验时没有宝石。</p>
     */
    private static List<ItemStack> experienceGems(int experience) {
        int exp = (int) (experience * Config.drygmyExpRatio);
        if (exp <= 3) {
            return List.of();
        }
        List<ItemStack> gems = new ArrayList<>(2);
        int greater = exp / 12;
        exp -= greater * 12;
        int lesser = exp / 3;
        if (exp - lesser * 3 > 0) {
            lesser++;
        }
        if (greater > 0) {
            gems.add(new ItemStack(ItemsRegistry.GREATER_EXPERIENCE_GEM.get(), greater));
        }
        if (lesser > 0) {
            gems.add(new ItemStack(ItemsRegistry.EXPERIENCE_GEM.get(), lesser));
        }
        return gems;
    }

    /** 滚表用的参数集：假人当攻击者、{@code withLuck(0)}（抢夺 / 幸运不生效，与德格米一致）。 */
    private static LootParams buildParams(ServerLevel level, LivingEntity entity, ANFakePlayer fakePlayer) {
        DamageSource damageSource = level.damageSources().playerAttack(fakePlayer);
        return new LootParams.Builder(level)
                .withParameter(LootContextParams.THIS_ENTITY, entity)
                .withParameter(LootContextParams.ORIGIN, entity.position())
                .withParameter(LootContextParams.DAMAGE_SOURCE, damageSource)
                .withOptionalParameter(LootContextParams.ATTACKING_ENTITY, fakePlayer)
                .withOptionalParameter(LootContextParams.DIRECT_ATTACKING_ENTITY, damageSource.getDirectEntity())
                .withParameter(LootContextParams.LAST_DAMAGE_PLAYER, fakePlayer)
                .withLuck(0.0F)
                .create(LootContextParamSets.ENTITY);
    }

    private static void warnMissingLootTable(EntityType<?> type) {
        ResourceLocation id = EntityType.getKey(type);
        if (WARNED_NO_LOOT_TABLE.add(id)) {
            MekArsMod.LOGGER.warn("生物罐里的 {} 没有战利品表，德格米模拟仓按空罐处理；请向该模组作者报告", id);
        }
    }

    /** NBT 过滤关闭时，单次结算的抽样尝试上限 = 预算 × 本值。 */
    private static final int NBT_FILTER_ATTEMPT_FACTOR = 8;

    private DrygmyLootEngine() {
    }
}