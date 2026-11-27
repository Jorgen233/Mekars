package com.jorgen233.mekars.client.jei;

import com.hollingsworth.arsnouveau.api.util.PerkUtil;
import com.hollingsworth.arsnouveau.common.crafting.recipes.ApparatusRecipeInput;
import com.hollingsworth.arsnouveau.common.crafting.recipes.ArmorUpgradeRecipe;
import com.hollingsworth.arsnouveau.common.crafting.recipes.EnchantingApparatusRecipe;
import com.hollingsworth.arsnouveau.common.crafting.recipes.EnchantmentRecipe;
import com.hollingsworth.arsnouveau.common.items.data.ArmorPerkHolder;
import com.hollingsworth.arsnouveau.setup.registry.RecipeRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 把客户端的三类附魔装置配方整理成 JEI 用的快照列表。
 *
 * <p>数据源是客户端自己的 {@code RecipeManager}——与机器里能跑的完全一致，不需要额外网络包。
 * 三类都要收：{@code enchanting_apparatus}、{@code enchantment}（附魔书）、{@code armor_upgrade}（盔甲升级）。</p>
 *
 * <p>排序：产物物品 id → 配方 id，顺序稳定。</p>
 */
final class SourceEnchantingJeiRecipes {

    private static final Comparator<SourceEnchantingJeiRecipe> ORDER = Comparator
            .comparing((SourceEnchantingJeiRecipe recipe) -> itemKey(recipe.output()))
            .thenComparing(recipe -> recipe.id().toString());

    /** 盔甲升级的催化剂候选按「目标阶」缓存：一件一件比对登记表，全量扫描只做一次。 */
    private static final Map<Integer, List<ItemStack>> ARMOR_CATALYSTS = new HashMap<>();

    static List<SourceEnchantingJeiRecipe> collect() {
        Minecraft minecraft = Minecraft.getInstance();
        Level level = minecraft.level;
        if (level == null) {
            return List.of();
        }
        List<SourceEnchantingJeiRecipe> recipes = new ArrayList<>();
        collect(level, RecipeRegistry.APPARATUS_TYPE.get(), recipes);
        collect(level, RecipeRegistry.ENCHANTMENT_TYPE.get(), recipes);
        collect(level, RecipeRegistry.ARMOR_UPGRADE_TYPE.get(), recipes);
        recipes.sort(ORDER);
        return recipes;
    }

    @SuppressWarnings("unchecked")
    private static void collect(Level level, RecipeType<?> type, List<SourceEnchantingJeiRecipe> out) {
        for (RecipeHolder<EnchantingApparatusRecipe> holder
                : level.getRecipeManager().getAllRecipesFor((RecipeType<EnchantingApparatusRecipe>) type)) {
            SourceEnchantingJeiRecipe snapshot = snapshot(level, holder);
            if (snapshot != null) {
                out.add(snapshot);
            }
        }
    }

    @Nullable
    private static SourceEnchantingJeiRecipe snapshot(Level level, RecipeHolder<EnchantingApparatusRecipe> holder) {
        EnchantingApparatusRecipe recipe = holder.value();
        List<List<ItemStack>> pedestals = pedestals(recipe);
        if (pedestals.isEmpty()) {
            return null;
        }
        if (recipe instanceof EnchantmentRecipe enchantment) {
            return enchantment(level, holder.id(), pedestals, enchantment);
        }
        if (recipe instanceof ArmorUpgradeRecipe armor) {
            return armorUpgrade(level, holder.id(), pedestals, armor);
        }
        // 普通装置配方：中心物品与产物都来自配方本身
        List<ItemStack> reagent = representatives(recipe.reagent());
        ItemStack output = recipe.getResultItem(level.registryAccess()).copy();
        if (reagent.isEmpty() || output.isEmpty()) {
            return null;
        }
        return new SourceEnchantingJeiRecipe(holder.id(), reagent, pedestals, output, recipe.sourceCost(), null);
    }

    /**
     * 附魔书配方。
     *
     * <p>Ars 的判定是「催化剂上的这一附魔等级 = 配方等级 - 1」，也就是**逐级往上敲**：
     * 1 级配方吃普通书，2 级以上吃上一级的附魔书。JEI 必须按这个显示，否则玩家会照着页面塞一本白书，
     * 结果做不出来。</p>
     *
     * <p>左下/左上的「附魔：亡灵杀手 IV」只取纯文本：附魔名会被其他模组改写样式与颜色，
     * 这里固定成暗红色，避免和「来源」文本重叠时看不清。</p>
     */
    private static SourceEnchantingJeiRecipe enchantment(Level level, ResourceLocation id,
                                                         List<List<ItemStack>> pedestals, EnchantmentRecipe recipe) {
        var holder = recipe.holderFor(level);
        int level0 = recipe.enchantLevel();
        ItemStack catalyst = new ItemStack(level0 > 1 ? Items.ENCHANTED_BOOK : Items.BOOK);
        if (level0 > 1) {
            ItemEnchantments.Mutable enchantments = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
            enchantments.set(holder, level0 - 1);
            EnchantmentHelper.setEnchantments(catalyst, enchantments.toImmutable());
        }
        ItemStack output = new ItemStack(Items.ENCHANTED_BOOK);
        ItemEnchantments.Mutable resultEnchantments = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
        resultEnchantments.set(holder, level0);
        EnchantmentHelper.setEnchantments(output, resultEnchantments.toImmutable());
        String note = Enchantment.getFullname(holder, level0).getString();
        return new SourceEnchantingJeiRecipe(id, List.of(catalyst), pedestals, output, recipe.sourceCost(), note);
    }

    /**
     * 盔甲升级：催化剂是「低一阶」的 Ars 盔甲，产物用第一件候选现算（配方本身没有固定产物）。
     *
     * <p>页面因此和普通配方一样：低阶盔甲 → 材料 → 高阶盔甲，不需要额外说明文字。</p>
     */
    private static SourceEnchantingJeiRecipe armorUpgrade(Level level, ResourceLocation id,
                                                          List<List<ItemStack>> pedestals, ArmorUpgradeRecipe recipe) {
        List<ItemStack> catalysts = armorCatalysts(recipe.tier());
        if (catalysts.isEmpty()) {
            return null;
        }
        List<ItemStack> pedestalStacks = new ArrayList<>(pedestals.size());
        for (List<ItemStack> candidates : pedestals) {
            pedestalStacks.add(candidates.getFirst().copy());
        }
        ItemStack output = recipe.assemble(
                new ApparatusRecipeInput(catalysts.getFirst().copy(), pedestalStacks, null), level.registryAccess());
        if (output.isEmpty()) {
            return null;
        }
        return new SourceEnchantingJeiRecipe(id, catalysts, pedestals, output, recipe.sourceCost(), null);
    }

    /** 某一阶升级配方能吃的盔甲：带 {@code ArmorPerkHolder} 且阶数为 {@code tier - 1}。 */
    private static List<ItemStack> armorCatalysts(int tier) {
        int wanted = tier - 1;
        return ARMOR_CATALYSTS.computeIfAbsent(wanted, key -> {
            List<ItemStack> stacks = new ArrayList<>();
            for (Item item : BuiltInRegistries.ITEM) {
                if (key < 0) {
                    continue;
                }
                ItemStack probe = new ItemStack(item);
                if (PerkUtil.getPerkHolder(probe) instanceof ArmorPerkHolder armor && armor.getTier() == key) {
                    stacks.add(probe);
                }
            }
            return List.copyOf(stacks);
        });
    }

    private static List<List<ItemStack>> pedestals(EnchantingApparatusRecipe recipe) {
        List<List<ItemStack>> pedestals = new ArrayList<>();
        for (Ingredient ingredient : recipe.pedestalItems()) {
            if (pedestals.size() >= SourceEnchantingJeiRecipe.MAX_PEDESTALS) {
                break;
            }
            List<ItemStack> stacks = representatives(ingredient);
            if (!stacks.isEmpty()) {
                pedestals.add(stacks);
            }
        }
        return pedestals;
    }

    /** ingredient 的全部候选物品，过滤空栈。 */
    private static List<ItemStack> representatives(Ingredient ingredient) {
        if (ingredient == null || ingredient.isEmpty()) {
            return List.of();
        }
        List<ItemStack> stacks = new ArrayList<>();
        for (ItemStack stack : ingredient.getItems()) {
            if (!stack.isEmpty()) {
                stacks.add(stack.copy());
            }
        }
        return stacks;
    }

    private static String itemKey(ItemStack stack) {
        if (stack.isEmpty()) {
            return "";
        }
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return id == null ? "" : id.toString();
    }

    private SourceEnchantingJeiRecipes() {
    }
}