package com.jorgen233.mekars.client.jei;

import com.hollingsworth.arsnouveau.api.registry.PerkRegistry;
import com.hollingsworth.arsnouveau.common.armor.AnimatedMagicArmor;
import com.hollingsworth.arsnouveau.common.crafting.recipes.ApparatusRecipeInput;
import com.hollingsworth.arsnouveau.common.crafting.recipes.ArmorUpgradeRecipe;
import com.hollingsworth.arsnouveau.common.crafting.recipes.EnchantingApparatusRecipe;
import com.hollingsworth.arsnouveau.common.crafting.recipes.EnchantmentRecipe;
import com.hollingsworth.arsnouveau.common.items.data.ArmorPerkHolder;
import com.hollingsworth.arsnouveau.setup.registry.DataComponentRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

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
            .comparing((SourceEnchantingJeiRecipe recipe) -> itemKey(recipe.outputs()))
            .thenComparing(recipe -> recipe.id().toString());

    /** 魔法盔甲的最高阶：0 是刚做出来的一阶，2 是 Ars 与元素盔甲能达到的顶阶。 */
    private static final int MAX_ARMOR_TIER = 2;

    static List<SourceEnchantingJeiRecipe> collect() {
        Minecraft minecraft = Minecraft.getInstance();
        Level level = minecraft.level;
        if (level == null) {
            return List.of();
        }
        List<SourceEnchantingJeiRecipe> recipes = new ArrayList<>();
        collect(level, recipes);
        recipes.sort(ORDER);
        return recipes;
    }

    /**
     * 扫全表，按<b>基类</b>收装置配方。
     *
     * <p>不能只按 Ars 那三个 {@code RecipeType} 取：第三方附属会用自己注册的配方类型承载同一族的配方
     * （例如 {@code ars_elemental} 的法袍升级走 {@code sauce:armor_upgrade}，但配方类仍继承
     * {@link EnchantingApparatusRecipe}）。按类型过滤会把它们整类漏掉，表现为 JEI 里看不到。</p>
     */
    private static void collect(Level level, List<SourceEnchantingJeiRecipe> out) {
        for (RecipeHolder<?> holder : level.getRecipeManager().getRecipes()) {
            if (holder.value() instanceof EnchantingApparatusRecipe recipe) {
                snapshotAll(level, holder.id(), recipe, out);
            }
        }
    }

    private static void snapshotAll(Level level, ResourceLocation id, EnchantingApparatusRecipe recipe,
                                    List<SourceEnchantingJeiRecipe> out) {
        // 防御：本机每单元只有 8 个基座槽。基座更多的配方做不出来，截断成 8 个画出来只会误导玩家。
        if (recipe.pedestalItems().size() > SourceEnchantingJeiRecipe.MAX_PEDESTALS) {
            return;
        }
        // 0 基座是合法配方（例如原版法术感测器）；只有声明了基座却解析不出候选时才跳过。
        List<List<ItemStack>> pedestals = pedestals(recipe);
        if (pedestals.size() != recipe.pedestalItems().size()) {
            return;
        }
        if (recipe instanceof ArmorUpgradeRecipe armor) {
            out.add(armorUpgrade(id, pedestals, armor));
            return;
        }
        if (recipe instanceof EnchantmentRecipe enchantment) {
            out.add(enchantment(level, id, pedestals, enchantment));
            return;
        }
        // 普通装置配方（含附属注册的同类配方）：中心物品与产物都来自配方本身。
        // 附属会用自有配方类型承载盔甲升级（ars_elemental 内嵌 sauce 的 ElementalArmorRecipe，
        // 类型 sauce:armor_upgrade），类上只看得到 EnchantingApparatusRecipe，所以再按类型 id 认一次。
        SourceEnchantingOrigin origin = isArmorUpgradeType(recipe)
                ? SourceEnchantingOrigin.ARMOR_UPGRADE
                : SourceEnchantingOrigin.APPARATUS;
        List<ItemStack> reagent = reagentFor(level, recipe, pedestals);
        ItemStack output = recipe.getResultItem(level.registryAccess()).copy();
        if (reagent.isEmpty() || output.isEmpty()) {
            return;
        }
        out.add(new SourceEnchantingJeiRecipe(id, reagent, pedestals, List.of(output), recipe.sourceCost(), null,
                origin));
    }

    /**
     * 判断一条落在「普通装置」分支的配方其实是第三方模组的魔法盔甲升级。
     *
     * <p>第三方会用自己的配方类型承载同一族配方，配方类只继承 {@link EnchantingApparatusRecipe}
     * （实例：{@code sauce:armor_upgrade} 的 {@code ElementalArmorRecipe}，其 JEI 类别标题同样用
     * {@code ars_nouveau.armor_upgrade}）。这类配方在类上没有任何标记，只能看注册的配方类型 id：
     * 路径里带 {@code armor_upgrade} 就认作盔甲升级。</p>
     *
     * <p>不能改看 {@code ITextOutput}：Ars 的 {@code SpellWriteRecipe} 也实现它，会被误判成盔甲升级。</p>
     */
    private static boolean isArmorUpgradeType(EnchantingApparatusRecipe recipe) {
        ResourceLocation typeId = BuiltInRegistries.RECIPE_TYPE.getKey(recipe.getType());
        return typeId != null && typeId.getPath().contains("armor_upgrade");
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
        Component note = Component.literal(Enchantment.getFullname(holder, level0).getString());
        return new SourceEnchantingJeiRecipe(id, List.of(catalyst), pedestals, List.of(output),
                recipe.sourceCost(), note, SourceEnchantingOrigin.ENCHANTMENT);
    }

    /**
     * 盔甲升级：一条配方一页，左右是<b>同一件盔甲的两个阶</b>。
     *
     * <p>Ars 的升级不换物品：{@code ArmorUpgradeRecipe.assemble} 只是把吃进去那件的 {@code ARMOR_PERKS}
     * 组件阶数改成配方阶数再吐回来。所以页面必须是「同序同长」的两列——左边阶数 {@code tier - 1}、
     * 右边阶数 {@code tier}；按催化剂展开成多条只会得到一堆「它自己 + 材料 → 它自己」的页。</p>
     *
     * <p>候选照抄 Ars 自己 JEI 的规则：{@code getMinTier() < tier}。元素盔甲（{@code ars_elemental}）
     * 的 {@code getMinTier()} 是 2，本身就已是顶阶，因此不会出现在升级页里——它只能靠自己的
     * {@code sauce:armor_upgrade} 配方从三级魔法盔甲转化而来。</p>
     */
    private static SourceEnchantingJeiRecipe armorUpgrade(ResourceLocation id, List<List<ItemStack>> pedestals,
                                                          ArmorUpgradeRecipe recipe) {
        int tier = recipe.tier();
        List<ItemStack> reagent = new ArrayList<>();
        List<ItemStack> outputs = new ArrayList<>();
        for (Item item : PerkRegistry.getPerkProviderItems()) {
            if (!(item instanceof AnimatedMagicArmor armor) || armor.getMinTier() >= tier) {
                continue;
            }
            reagent.add(tiered(new ItemStack(item), tier - 1));
            outputs.add(tiered(new ItemStack(item), tier));
        }
        Component note = Component.translatable("mekars.jei.enchanting.armor_tier", tier, tier + 1);
        return new SourceEnchantingJeiRecipe(id, reagent, pedestals, outputs, recipe.sourceCost(), note,
                SourceEnchantingOrigin.ARMOR_UPGRADE);
    }

    /**
     * 给一栈物品套上指定的盔甲阶数（`ARMOR_PERKS` 组件，工具提示显示的等级是阶数 + 1）。
     *
     * <p>已经是目标阶数时直接返回、不写组件：干净的一阶盔甲本来就没有组件补丁，硬写一遍会让
     * {@code getComponentsPatch()} 多出一条与默认值相同的记录，JEI 按组件比对时容易和玩家手里那件对不上。</p>
     */
    private static ItemStack tiered(ItemStack stack, int tier) {
        ArmorPerkHolder current = stack.get(DataComponentRegistry.ARMOR_PERKS);
        if (current != null && current.getTier() == tier) {
            return stack;
        }
        stack.set(DataComponentRegistry.ARMOR_PERKS,
                (current == null ? new ArmorPerkHolder() : current).setTier(tier));
        return stack;
    }

    /**
     * 展示用的催化剂：优先取配方<b>真正认可的那一阶</b>。
     *
     * <p>第三方附属把条件写在 {@code matches} 里而不是 reagent 里：例如 {@code ars_elemental} 的法袍升级，
     * reagent 只写 {@code ars_nouveau:sorcerer_boots} 这个物品，真实条件是该栈必须带 {@code ARMOR_PERKS}
     * 且阶数等于配方阶数 - 1（法袍默认阶数 3，也就是要吃三级魔法盔甲）。裸 reagent 栈没有这个组件，
     * 直接画会把「三级秘术师长靴」显示成刚做出来的裸靴子，玩家照着摆做不出来。</p>
     *
     * <p>做法是拿配方自己的 {@code matches} 当探针：裸栈不行就依次套 0/1/2 阶再试，取第一个能过的阶数。
     * 全都不行就退回裸栈——宁可显示得笼统，也不能因为探针覆盖不到的条件把配方整条藏掉。</p>
     */
    private static List<ItemStack> reagentFor(Level level, EnchantingApparatusRecipe recipe,
                                             List<List<ItemStack>> pedestals) {
        List<ItemStack> raw = representatives(recipe.reagent());
        if (raw.isEmpty()) {
            return List.of();
        }
        List<ItemStack> pedestalStacks = firstStacks(pedestals);
        if (matches(level, recipe, raw.getFirst(), pedestalStacks)) {
            return raw;
        }
        for (int tier = 0; tier <= MAX_ARMOR_TIER; tier++) {
            if (!matches(level, recipe, tiered(raw.getFirst().copy(), tier), pedestalStacks)) {
                continue;
            }
            List<ItemStack> tieredReagents = new ArrayList<>(raw.size());
            for (ItemStack stack : raw) {
                tieredReagents.add(tiered(stack.copy(), tier));
            }
            return tieredReagents;
        }
        return raw;
    }

    /**
     * 配方自己判定这一栈催化剂 + 这些基座能不能成。
     *
     * <p>走两参 {@code matches(input, level)}——与机器、与 Ars 自己的 {@code IEnchantingRecipe.getRecipe}
     * 同一条入口：附属把额外条件（例如元素盔甲的「催化剂必须三阶」）写在两参的覆盖里，
     * 调三参会把它们绕过去。</p>
     */
    private static boolean matches(Level level, EnchantingApparatusRecipe recipe, ItemStack catalyst,
                                   List<ItemStack> pedestals) {
        return recipe.matches(new ApparatusRecipeInput(catalyst, pedestals, null), level);
    }

    /** 每个基座位取一个代表栈，顺序与 {@code pedestalItems} 一致。 */
    private static List<ItemStack> firstStacks(List<List<ItemStack>> pedestals) {
        List<ItemStack> stacks = new ArrayList<>(pedestals.size());
        for (List<ItemStack> candidates : pedestals) {
            stacks.add(candidates.getFirst().copy());
        }
        return stacks;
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

    private static String itemKey(List<ItemStack> stacks) {
        if (stacks.isEmpty() || stacks.getFirst().isEmpty()) {
            return "";
        }
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stacks.getFirst().getItem());
        return id == null ? "" : id.toString();
    }

    private SourceEnchantingJeiRecipes() {
    }
}
