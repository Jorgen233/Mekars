package com.jorgen233.mekars.machine.imbuement;

import mekanism.common.inventory.slot.BasicInventorySlot;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * 灌注机器在配方选择流程里需要交给 {@link ImbuementRecipeState} 的机器差异。
 */
public interface ImbuementSelectionHost {

    /** 基座槽（整机共享一组）。 */
    List<BasicInventorySlot> pedestalSlots();

    /** 主输入槽（单机一格，工厂按并行槽展开）。 */
    List<? extends BasicInventorySlot> inputSlots();

    /** 当前所在世界；方块实体尚未入世界时为 {@code null}。 */
    @Nullable
    Level level();

    /** 机器方块坐标（玩家不在时掉落退还物品用）。 */
    BlockPos getBlockPos();

    /** 清空加工进度（单机单个进度，工厂清空整组进度）。 */
    void clearProgress();

    /** 换配方后的收尾：清状态位、标脏并同步配方 id 给客户端。 */
    void onSelectionChanged();
}
