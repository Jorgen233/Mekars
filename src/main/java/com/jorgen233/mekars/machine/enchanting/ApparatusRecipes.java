package com.jorgen233.mekars.machine.enchanting;

import com.hollingsworth.arsnouveau.common.crafting.recipes.ApparatusRecipeInput;
import com.hollingsworth.arsnouveau.common.crafting.recipes.EnchantingApparatusRecipe;
import com.hollingsworth.arsnouveau.setup.registry.RecipeRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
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
 * 匹配一律交给配方自己的 {@code matches(input, level, player)}：子类会改写 reagent 的判定
 * （例如盔甲升级要判断这件装备能不能升），自己拼无序多重集判断会与 Ars 行为不一致。</p>
 *
 * <p>索引按 reagent 物品分桶；reagent 是标签的、以及根本没有 reagent（附魔书 / 盔甲升级）的配方
 * 统一放进兜底组，逐条问配方自己。缓存按 {@link RecipeManager} 实例失效，
 * {@code /reload} 会换掉整个 RecipeManager，因此不需要额外的重载事件。</p>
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
        collect(manager, RecipeRegistry.APPARATUS_TYPE.get(), byItem, byTag);
        collect(manager, RecipeRegistry.ENCHANTMENT_TYPE.get(), byItem, byTag);
        collect(manager, RecipeRegistry.ARMOR_UPGRADE_TYPE.get(), byItem, byTag);
        Map<Item, List<EnchantingApparatusRecipe>> frozen = new HashMap<>(byItem.size());
        byItem.forEach((item, list) -> frozen.put(item, List.copyOf(list)));
        byReagentItem = Map.copyOf(frozen);
        genericCandidates = List.copyOf(byTag);
        cachedManager = manager;
        GENERATION.incrementAndGet();
    }

    /**
     * 把某个配方类型下的装置配方分桶。
     *
     * <p>三种类型的值都是 {@link EnchantingApparatusRecipe} 的实例，这里只做一次无实际风险的收窄转换。</p>
     */
    @SuppressWarnings("unchecked")
    private static void collect(RecipeManager manager, RecipeType<?> type,
                                Map<Item, List<EnchantingApparatusRecipe>> byItem,
                                List<EnchantingApparatusRecipe> byTag) {
        for (RecipeHolder<EnchantingApparatusRecipe> holder
                : manager.getAllRecipesFor((RecipeType<EnchantingApparatusRecipe>) type)) {
            EnchantingApparatusRecipe recipe = holder.value();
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
            // 配方自己判定 reagent 与基座：无序多重集、每座 1 件，子类还会加自己的条件
            if (recipe.matches(input, level, null)) {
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