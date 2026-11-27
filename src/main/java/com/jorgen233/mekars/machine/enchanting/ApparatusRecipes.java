package com.jorgen233.mekars.machine.enchanting;

import com.hollingsworth.arsnouveau.common.crafting.recipes.EnchantingApparatusRecipe;
import com.hollingsworth.arsnouveau.setup.registry.RecipeRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 附魔装置配方索引。
 *
 * <p>只查 {@code ars_nouveau:enchanting_apparatus} 这一个配方类型：本模组的
 * {@code mekars:source_jar_upgrade} / {@code mekars:relay_upgrade} 是序列化器不同、配方类型仍挂在
 * Ars 名下，所以 4k–256k 那几条也一并进来。</p>
 *
 * <p>索引按 reagent 物品分桶，reagent 是标签的配方单独放一组；匹配时只试这两组候选，
 * 再交给 Ars 自己的 {@link EnchantingApparatusRecipe#doItemsMatch}（无序多重集、每座 1 件）。</p>
 *
 * <p>缓存按 {@link RecipeManager} 实例失效：{@code /reload} 会换掉整个 RecipeManager，
 * 因此不需要额外的重载事件。</p>
 */
public final class ApparatusRecipes {

    /** 索引代际：每次重建 +1，机器把它并进内容指纹，配方变了就重新匹配。 */
    private static final AtomicInteger GENERATION = new AtomicInteger();

    @Nullable
    private static RecipeManager cachedManager;
    private static Map<Item, List<EnchantingApparatusRecipe>> byReagentItem = Map.of();
    private static List<EnchantingApparatusRecipe> tagReagents = List.of();

    private ApparatusRecipes() {
    }

    /** Ars 的附魔装置配方类型。 */
    @SuppressWarnings("unchecked")
    public static RecipeType<EnchantingApparatusRecipe> recipeType() {
        return (RecipeType<EnchantingApparatusRecipe>) (RecipeType<?>) RecipeRegistry.APPARATUS_TYPE.get();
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
        for (RecipeHolder<EnchantingApparatusRecipe> holder : manager.getAllRecipesFor(recipeType())) {
            EnchantingApparatusRecipe recipe = holder.value();
            if (recipe.reagent().isEmpty() || recipe.getResultItem(null).isEmpty()) {
                continue;
            }
            // 只有一个具体物品的 reagent 才能分桶；标签 / 多物品的走兜底组
            ItemStack[] matches = recipe.reagent().getItems();
            if (matches.length == 1) {
                byItem.computeIfAbsent(matches[0].getItem(), item -> new ArrayList<>()).add(recipe);
            } else {
                byTag.add(recipe);
            }
        }
        Map<Item, List<EnchantingApparatusRecipe>> frozen = new HashMap<>(byItem.size());
        byItem.forEach((item, list) -> frozen.put(item, List.copyOf(list)));
        byReagentItem = Map.copyOf(frozen);
        tagReagents = List.copyOf(byTag);
        cachedManager = manager;
        GENERATION.incrementAndGet();
    }

    /**
     * 找一条匹配的配方。
     *
     * @param reagent   黄格里那件物品
     * @param pedestals 红格里所有非空物品
     * @return 匹配到的配方；没有则 null
     */
    @Nullable
    public static EnchantingApparatusRecipe find(@Nullable RecipeManager manager, ItemStack reagent,
                                                 List<ItemStack> pedestals) {
        ensure(manager);
        if (manager == null || reagent.isEmpty()) {
            return null;
        }
        List<EnchantingApparatusRecipe> direct = byReagentItem.getOrDefault(reagent.getItem(), List.of());
        EnchantingApparatusRecipe hit = matchIn(direct, reagent, pedestals);
        return hit != null ? hit : matchIn(tagReagents, reagent, pedestals);
    }

    @Nullable
    private static EnchantingApparatusRecipe matchIn(List<EnchantingApparatusRecipe> candidates, ItemStack reagent,
                                                     List<ItemStack> pedestals) {
        for (EnchantingApparatusRecipe recipe : candidates) {
            if (recipe.pedestalItems().size() != pedestals.size()) {
                continue;
            }
            if (!recipe.reagent().test(reagent)) {
                continue;
            }
            if (EnchantingApparatusRecipe.doItemsMatch(pedestals, recipe.pedestalItems())) {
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