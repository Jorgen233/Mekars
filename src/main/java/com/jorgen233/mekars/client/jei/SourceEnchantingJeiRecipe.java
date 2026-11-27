package com.jorgen233.mekars.client.jei;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * JEI 侧的一条附魔装置配方快照。
 *
 * <p>不把 {@code RecipeHolder} 交给 JEI：JEI 会缓存注册进来的列表，而 {@code /reload} 后配方对象整体换新。
 * 快照既避开过期引用，也让类别绘制时不必再解析 ingredient。</p>
 *
 * <p>三种配方的催化剂（黄格）语义不同，这里统一成「一组候选物品」：</p>
 * <ul>
 *   <li>普通装置配方：就是配方里的 reagent；</li>
 *   <li>附魔书配方：Ars 要求催化剂带**低一级**的同一附魔（{@code enchantLevel - 当前等级 == 1}），
 *       所以 1 级配方是普通书、2 级以上是上一级的附魔书；</li>
 *   <li>盔甲升级：催化剂是「低一阶」的 Ars 盔甲，产物是用该盔甲现算出来的升级版（配方本身没有固定产物）。</li>
 * </ul>
 *
 * @param id         配方 id
 * @param reagent    黄格的候选物品（空列表表示不画这一格）
 * @param pedestals  每个基座位的代表栈，下标即基座顺序
 * @param output     产物
 * @param sourceCost 单次消耗的魔源量
 * @param note       左上角说明（附魔书的「附魔：亡灵杀手 IV」）；纯文本，绘制时固定暗红色
 */
public record SourceEnchantingJeiRecipe(ResourceLocation id, List<ItemStack> reagent,
                                        List<List<ItemStack>> pedestals, ItemStack output, int sourceCost,
                                        @Nullable String note) {

    /** 一个单元最多 8 个基座。 */
    public static final int MAX_PEDESTALS = 8;

    public SourceEnchantingJeiRecipe {
        reagent = reagent == null ? List.of() : List.copyOf(reagent);
        pedestals = pedestals == null ? List.of() : List.copyOf(pedestals);
        output = output == null ? ItemStack.EMPTY : output;
    }
}