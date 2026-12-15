package com.jorgen233.mekars.machine.source;

import com.hollingsworth.arsnouveau.common.items.data.BlockFillContents;
import com.hollingsworth.arsnouveau.setup.registry.DataComponentRegistry;
import com.jorgen233.mekars.Config;
import com.jorgen233.mekars.MekArsMod;
import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.api.IContentsListener;
import mekanism.common.inventory.container.slot.ContainerSlotType;
import mekanism.common.inventory.slot.BasicInventorySlot;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * 机器的魔源输入槽。
 *
 * <p>接受三类物品：魔源宝石、魔源宝石块、以及任何带 {@code ars_nouveau:block_fill_contents}
 * 数据组件的容器（Ars 的源罐就是这一类，其他模组只要复用同一个组件、装上更大的容量也一样认得）。</p>
 *
 * <p>物品不会被自动消耗或弹出：宝石由机器按整枚折算，源罐留在槽里被逐 tick 抽干，
 * 每 tick 最多把 {@value SourceJarTransferBudget#PER_TICK} 点魔源搬进机器缓存；
 * 空罐同样留在原位等玩家取回。因此只有玩家手动（{@link AutomationType#MANUAL}）能取走物品，
 * 漏斗/管道既插不进来也抽不出去。</p>
 *
 * <p>槽框类型由调用方指定：发电机沿用普通槽底纹，灌注机用 Mek 的黄色 {@code EXTRA} 底纹。</p>
 */
public class SourceInputSlot extends BasicInventorySlot {

    /** 魔源宝石的注册键（按注册键比较，不硬引用 Ars 的物品类）。 */
    private static final ResourceLocation SOURCE_GEM = ResourceLocation.fromNamespaceAndPath("ars_nouveau", "source_gem");

    /** 魔源宝石块的注册键。 */
    private static final ResourceLocation SOURCE_GEM_BLOCK =
            ResourceLocation.fromNamespaceAndPath("ars_nouveau", "source_gem_block");

    /** 富集魔源宝石的注册键（本模组物品，由 Mek 富集配方产出）。 */
    private static final ResourceLocation ENRICHED_SOURCE_GEM =
            ResourceLocation.fromNamespaceAndPath(MekArsMod.MODID, "enriched_source_gem");

    /** 创造魔源罐的注册键：无限魔源，整机缓存瞬间灌满且永不消耗。 */
    private static final ResourceLocation CREATIVE_SOURCE_JAR =
            ResourceLocation.fromNamespaceAndPath("ars_nouveau", "creative_source_jar");

    /** 没有可搬的魔源时 {@link #feed(int, int, long)} 的返回值。 */
    public static final int NOTHING_FED = -1;

    /** 魔源罐与本机器之间的每 tick 搬运额度。 */
    private final SourceJarTransferBudget jarTransferBudget = new SourceJarTransferBudget();

    public static SourceInputSlot at(IContentsListener listener, int x, int y) {
        return at(listener, x, y, ContainerSlotType.NORMAL);
    }

    public static SourceInputSlot at(IContentsListener listener, int x, int y, ContainerSlotType slotType) {
        SourceInputSlot slot = new SourceInputSlot(listener, x, y);
        slot.setSlotType(slotType);
        return slot;
    }

    private SourceInputSlot(IContentsListener listener, int x, int y) {
        super((stack, automationType) -> automationType == AutomationType.MANUAL,
                (stack, automationType) -> isSourceItem(stack),
                SourceInputSlot::isSourceItem,
                listener, x, y);
    }

    /** 槽里的物品能否提供魔源。 */
    public static boolean isSourceItem(ItemStack stack) {
        return !stack.isEmpty() && (isCreativeSourceJar(stack) || getConversionValue(stack) > 0 || getJarAmount(stack) > 0);
    }

    /**
     * 是不是创造魔源罐。
     *
     * <p>它是 Ars 的一个方块物品，身上<b>没有</b> {@code block_fill_contents} 组件（无限源在方块实体里），
     * 所以既不会被 {@link #getJarAmount} 认出来、也不是魔源宝石。这里单独认它，并在 {@link #feed(int, int)}
     * 里按「瞬时灌满、不消耗」处理。</p>
     */
    public static boolean isCreativeSourceJar(ItemStack stack) {
        return !stack.isEmpty() && CREATIVE_SOURCE_JAR.equals(BuiltInRegistries.ITEM.getKey(stack.getItem()));
    }

    /**
     * 整件物品的魔源折算值：魔源宝石一枚 {@code sourcePerGem}，宝石块四倍，富集魔源宝石八倍。
     *
     * @return 0 表示不是这几种物品
     */
    public static int getConversionValue(ItemStack stack) {
        if (stack.isEmpty()) {
            return 0;
        }
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        int perGem = Math.max(0, Config.sourcePerGem);
        if (SOURCE_GEM.equals(id)) {
            return perGem;
        }
        if (SOURCE_GEM_BLOCK.equals(id)) {
            return perGem * 4;
        }
        if (ENRICHED_SOURCE_GEM.equals(id)) {
            return perGem * 8;
        }
        return 0;
    }

    /** 物品作为魔源容器还能提供多少魔源（没有该数据组件就是 0）。 */
    public static int getJarAmount(ItemStack stack) {
        if (stack.isEmpty() || !stack.has(DataComponentRegistry.BLOCK_FILL_CONTENTS)) {
            return 0;
        }
        return Math.max(0, BlockFillContents.get(stack));
    }

    /** 把容器内的存量改写成 {@code amount}（就地改数据组件，物品本身保留）。 */
    public void setJarAmount(int amount) {
        if (current.isEmpty()) {
            return;
        }
        current.set(DataComponentRegistry.BLOCK_FILL_CONTENTS, new BlockFillContents(Math.max(0, amount)));
        onContentsChanged();
    }

    /**
     * 把槽里的魔源搬进机器缓存。
     *
     * <p>容器逐 tick 抽干，每 tick 最多搬运 {@value SourceJarTransferBudget#PER_TICK} 点，
     * 同时受缓存上限限制；宝石与宝石块按整件折算，装得下才消耗，避免溢出浪费。</p>
     *
     * @param current  当前缓存
     * @param capacity 缓存上限
     * @param gameTime 当前游戏时间，用于重置每 tick 额度
     * @return 搬运后的缓存值；没有可搬的东西时返回 {@link #NOTHING_FED}
     */
    public int feed(int current, int capacity, long gameTime) {
        if (isEmpty() || current >= capacity) {
            return NOTHING_FED;
        }
        ItemStack stack = getStack();
        if (isCreativeSourceJar(stack)) {
            // 创造魔源罐：直接灌满缓存，罐子留在槽里
            return capacity;
        }
        int jarAmount = getJarAmount(stack);
        if (jarAmount > 0) {
            int moved = Math.min(jarAmount, capacity - current);
            moved = jarTransferBudget.take(moved, gameTime);
            if (moved <= 0) {
                return NOTHING_FED;
            }
            // 抽空后空罐仍留在槽里，由玩家自己取回
            setJarAmount(jarAmount - moved);
            return current + moved;
        }
        int value = getConversionValue(stack);
        if (value > 0 && current + value <= capacity) {
            shrinkStack(1, Action.EXECUTE);
            return current + value;
        }
        return NOTHING_FED;
    }
}
