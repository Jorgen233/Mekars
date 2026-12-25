package com.jorgen233.mekars.client.recipeviewer;

import com.jorgen233.mekars.machine.imbuement.IImbuementPedestals;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * 配方查看器侧的一条灌注配方快照。
 *
 * <p>不把 {@code RecipeHolder} 直接交给查看器：查看器会缓存注册进来的列表，而 {@code /reload} 后配方对象整体换新。
 * 存不可变快照既避开过期引用，也让界面绘制时不必再解析 ingredient。</p>
 *
 * <p>主输入与基座都按「代表栈」解析（多选一的 ingredient 取第一项），与选择面板幽灵图标的口径一致。</p>
 *
 * @param id        配方 id
 * @param inputs    主输入代表栈
 * @param pedestals 每个基座位的代表栈，下标即基座顺序
 * @param source    单次消耗的魔源量
 * @param output    产物
 */
public record ImbuementRecipeSnapshot(ResourceLocation id, List<ItemStack> inputs,
                                      List<List<ItemStack>> pedestals, int source, ItemStack output) {

    /** 一个单元最多 8 个基座（与机器基座槽数同一来源）。 */
    public static final int MAX_PEDESTALS = IImbuementPedestals.PEDESTAL_MAX;

    public ImbuementRecipeSnapshot {
        inputs = inputs == null ? List.of() : List.copyOf(inputs);
        pedestals = pedestals == null ? List.of() : List.copyOf(pedestals);
        output = output == null ? ItemStack.EMPTY : output;
    }
}
