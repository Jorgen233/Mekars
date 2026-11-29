package com.jorgen233.mekars.machine.enchanting;

import com.hollingsworth.arsnouveau.common.crafting.recipes.ApparatusRecipeInput;
import com.hollingsworth.arsnouveau.common.crafting.recipes.EnchantingApparatusRecipe;
import com.jorgen233.mekars.MekArsMod;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 附魔装置配方索引。
 *
 * <p>Ars 的附魔装置一共吃<b>三种</b>配方类型，三者都是 {@link EnchantingApparatusRecipe} 的子类，
 * 只是 {@code getType()} 不同（JEI 里也就是三个页签）：</p>
 * <ul>
 *   <li>{@code ars_nouveau:enchanting_apparatus} —— 普通装置配方，也是本模组
 *       {@code mekars:source_jar_upgrade} / {@code mekars:relay_upgrade} 挂的类型；</li>
 *   <li>{@code ars_nouveau:enchantment} —— 「附魔」页，产物是附魔书（{@code EnchantmentRecipe}）；</li>
 *   <li>{@code ars_nouveau:armor_upgrade} —— 「魔法盔甲升级」页（{@code ArmorUpgradeRecipe}）。</li>
 * </ul>
 *
 * <p>只按 {@code APPARATUS_TYPE} 查会漏掉后两类（附魔书就是这么漏的），所以这里三个类型一起收。
 * 匹配一律交给配方自己的两参 {@code matches(input, level)}：子类会改写 reagent 的判定
 * （盔甲升级要判断这件装备能不能升、附魔书要判断书带什么附魔、元素盔甲要求三阶），
 * 自己拼无序多重集判断会与 Ars 行为不一致。</p>
 *
 * <p><b>两个匹配入口不能混用</b>：{@code IEnchantingRecipe} 的两参 {@code matches(input, level)}
 * 默认转调三参（{@code player = null}），附属既可以覆盖两参（加自己的条件，例如
 * {@code ars_elemental} 的 {@code ElementalArmorRecipe} 判盔甲阶数），也可以覆盖三参或
 * {@code doesReagentMatch}（Ars 自己的附魔书 / 盔甲升级就是这么写的）。直接调三参会**绕掉**
 * 只覆盖了两参的那些条件——表现是「低级装备也能做出高阶产物」。Ars 自己查配方用的
 * {@code IEnchantingRecipe.getRecipe} 也是两参，这里保持一致。</p>
 *
 * <p>索引按 reagent 物品分桶；reagent 是标签的、以及根本没有 reagent（附魔书 / 盔甲升级）的配方
 * 统一放进兜底组，逐条问配方自己。缓存按 {@link RecipeManager} 实例失效，
 * {@code /reload} 会换掉整个 RecipeManager，因此不需要额外的重载事件。</p>
 *
 * <p>每单元只有 {@link EnchantItemSlots#REDS_PER_UNIT} 个基座槽。Ars 允许数据包注册基座更多的配方，
 * 那些配方永远凑不齐材料，索引阶段直接跳过——留着只会在 JEI / 选择面板里显示成截断过的假配方。</p>
 */
public final class ApparatusRecipes {

    /** 索引代际：每次重建 +1，机器把它并进内容脏位判定，配方变了就重新匹配。 */
    private static final AtomicInteger GENERATION = new AtomicInteger();

    @Nullable
    private static RecipeManager cachedManager;
    private static Map<Item, List<EnchantingApparatusRecipe>> byReagentItem = Map.of();
    private static List<EnchantingApparatusRecipe> genericCandidates = List.of();

    private ApparatusRecipes() {
    }

    /** 当前索引代际。 */
    public static int generation() {
        return GENERATION.get();
    }

    /** RecipeManager 换了就重建索引。 */
    public static void ensure(@Nullable RecipeManager manager) {
        if (manager == null || manager == cachedManager) {
            return;
        }
        Map<Item, List<EnchantingApparatusRecipe>> byItem = new HashMap<>();
        List<EnchantingApparatusRecipe> byTag = new ArrayList<>();
        collect(manager, byItem, byTag);
        Map<Item, List<EnchantingApparatusRecipe>> frozen = new HashMap<>(byItem.size());
        byItem.forEach((item, list) -> frozen.put(item, List.copyOf(list)));
        byReagentItem = Map.copyOf(frozen);
        genericCandidates = List.copyOf(byTag);
        cachedManager = manager;
        GENERATION.incrementAndGet();
    }

    /**
     * 扫全表，按<b>基类</b>收装置配方。
     *
     * <p>不能只按 Ars 那三个 {@code RecipeType} 取：第三方附属会用自己注册的配方类型承载同一族的配方
     * （例如 {@code ars_elemental} 的 {@code sauce:armor_upgrade}，其类仍继承 {@link EnchantingApparatusRecipe}）。
     * 按类型过滤会把它们整类漏掉，表现为「JEI 里看得到、机器做不了」。</p>
     *
     * <p>三种 Ars 类型与附属类型的值都是 {@link EnchantingApparatusRecipe} 的实例，这里直接按基类判定。</p>
     */
    private static void collect(RecipeManager manager,
                                Map<Item, List<EnchantingApparatusRecipe>> byItem,
                                List<EnchantingApparatusRecipe> byTag) {
        int skipped = 0;
        for (RecipeHolder<?> holder : manager.getRecipes()) {
            if (!(holder.value() instanceof EnchantingApparatusRecipe recipe)) {
                continue;
            }
            // 防御：本机每单元只有 8 个基座槽（EnchantItemSlots.REDS_PER_UNIT）。Ars 允许数据包注册
            // 超过 8 个基座的配方，那些配方永远凑不齐材料，直接不收，免得在 JEI / 选择面板里
            // 显示成一条截断过的假配方。
            if (recipe.pedestalItems().size() > EnchantItemSlots.REDS_PER_UNIT) {
                skipped++;
                continue;
            }
            // 附魔书（EnchantmentRecipe）与盔甲升级（ArmorUpgradeRecipe）的 reagent 就是 Ingredient.EMPTY：
            // Ars 不在配方里写黄格物品，而是由 doesReagentMatch 现场判断（书能不能附魔、这件装备能不能升）。
            // 这类配方必须进兜底组，否则永远匹配不到。
            ItemStack[] matches = recipe.reagent().getItems();
            if (matches.length == 1) {
                byItem.computeIfAbsent(matches[0].getItem(), item -> new ArrayList<>()).add(recipe);
            } else {
                byTag.add(recipe);
            }
        }
        if (skipped > 0) {
            MekArsMod.LOGGER.debug("附魔装置配方索引跳过 {} 条基座多于 {} 的配方（本机槽位放不下）",
                    skipped, EnchantItemSlots.REDS_PER_UNIT);
        }
    }

    /**
     * 找一条匹配的配方。
     *
     * @param level     取配方管理器、并交给配方自己的 {@code matches} 用
     * @param reagent   黄格里那件物品
     * @param pedestals 红格里所有非空物品
     * @return 匹配到的配方；没有则 null
     */
    @Nullable
    public static EnchantingApparatusRecipe find(@Nullable Level level, ItemStack reagent, List<ItemStack> pedestals) {
        if (level == null || reagent.isEmpty()) {
            return null;
        }
        RecipeManager manager = level.getRecipeManager();
        ensure(manager);
        ApparatusRecipeInput input = new ApparatusRecipeInput(reagent, pedestals, null);
        EnchantingApparatusRecipe hit = matchIn(level, byReagentItem.getOrDefault(reagent.getItem(), List.of()), input);
        return hit != null ? hit : matchIn(level, genericCandidates, input);
    }

    @Nullable
    private static EnchantingApparatusRecipe matchIn(Level level, List<EnchantingApparatusRecipe> candidates,
                                                     ApparatusRecipeInput input) {
        for (EnchantingApparatusRecipe recipe : candidates) {
            // 走两参：三参只覆盖 reagent 判定（doesReagentMatch），附属写在两参覆盖里的额外条件会被绕过。
            // 两参默认转调三参，因此附魔书 / 盔甲升级那两类仍然生效。
            if (recipe.matches(input, level)) {
                return recipe;
            }
        }
        return null;
    }

    /** 物品在注册表里的数字 id（只用于内容指纹，不做持久化）。 */
    public static int itemId(ItemStack stack) {
        return stack.isEmpty() ? -1 : BuiltInRegistries.ITEM.getId(stack.getItem());
    }
}