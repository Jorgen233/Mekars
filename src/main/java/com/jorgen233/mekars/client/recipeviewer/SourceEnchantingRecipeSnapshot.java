package com.jorgen233.mekars.client.recipeviewer;

import com.jorgen233.mekars.machine.enchanting.EnchantItemSlots;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * 配方查看器侧的一条附魔装置配方快照。
 *
 * <p>不把 {@code RecipeHolder} 直接交给查看器：查看器会缓存注册进来的列表，而 {@code /reload} 后配方对象整体换新。
 * 快照既避开过期引用，也让界面绘制时不必再解析 ingredient。</p>
 *
 * <p>三种配方的催化剂（黄格）语义不同，这里统一成「一组候选物品」：</p>
 * <ul>
 *   <li>普通装置配方：配方里的 reagent；条件依赖盔甲阶数时（第三方的法袍升级）换成带对应阶数组件的那一栈；</li>
 *   <li>附魔书配方：Ars 要求催化剂带**低一级**的同一附魔（{@code enchantLevel - 当前等级 == 1}），
 *       所以 1 级配方是普通书、2 级以上是上一级的附魔书；</li>
 *   <li>盔甲升级：一条配方一页，{@link #reagent()} 与 {@link #outputs()} 是<b>同序同长</b>的两列，
 *       同一件盔甲的两个阶——升级不换物品，只把 `ARMOR_PERKS` 组件的阶数 +1。</li>
 * </ul>
 *
 * @param id         配方 id
 * @param reagent    黄格的候选物品（空列表表示不画这一格）
 * @param pedestals  每个基座位的代表栈，下标即基座顺序
 * @param outputs    产物候选；有多条时与 {@link #reagent()} 同序配对
 * @param sourceCost 单次消耗的魔源量
 * @param note       左上角说明（附魔书的「附魔：亡灵杀手 IV」、盔甲升级的阶数）；绘制时固定暗红色
 * @param origin     右下角「来源」：这条配方原本所属的新生魔艺查看器类别
 */
public record SourceEnchantingRecipeSnapshot(ResourceLocation id, List<ItemStack> reagent,
                                             List<List<ItemStack>> pedestals, List<ItemStack> outputs,
                                             int sourceCost, @Nullable Component note,
                                             SourceEnchantingOrigin origin) {

    /** 一个单元最多 8 个基座（与机器红格数同一来源）。 */
    public static final int MAX_PEDESTALS = EnchantItemSlots.REDS_PER_UNIT;

    public SourceEnchantingRecipeSnapshot {
        reagent = reagent == null ? List.of() : List.copyOf(reagent);
        pedestals = pedestals == null ? List.of() : List.copyOf(pedestals);
        outputs = outputs == null ? List.of() : List.copyOf(outputs);
    }
}
