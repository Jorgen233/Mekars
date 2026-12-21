package com.jorgen233.mekars.machine.enchanting;

import com.jorgen233.mekars.machine.slot.FixedOutputSlot;
import com.jorgen233.mekars.machine.slot.LimitedStackSlot;
import mekanism.api.AutomationType;
import mekanism.api.IContentsListener;
import mekanism.common.inventory.slot.BasicInventorySlot;

import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;

/**
 * 魔源附魔室的物品槽位（魔源罐槽统一由 {@link com.jorgen233.mekars.machine.source.SourceSlot} 提供）。
 *
 * <p>{@link BasicInventorySlot} 的构造器是 protected，所以每类槽位都在这里落一个子类，
 * 由静态工厂方法暴露给机器；谓词统一带 {@link AutomationType}，这样「玩家随时能放取、自动化受限」
 * 可以写在同一个槽位上。</p>
 *
 * <p><b>注意参数顺序</b>：{@code BasicInventorySlot(int limit, canExtract, canInsert, validator, …)}，
 * 先「能否抽出」再「能否插入」，写反会变成「管道只许抽、不许插」。</p>
 *
 * <p>红格与黄格按机器的堆叠档位强制放宽上限，见 {@link LimitedStackSlot}；蓝格产物槽由
 * {@link FixedOutputSlot} 固定为一组 64，不受档位影响。</p>
 */
public final class EnchantSlots {

    /**
     * 红格：上限随堆叠档位；中心格放好 reagent 之后整列锁定，锁定期间只允许玩家手动插入；
     * 取出始终只允许玩家（管道抽不走原料）。停用格对玩家和自动化都完全拒绝。
     *
     * @param locked 该列是否已锁定（按单元读，每帧现算）
     * @param active 该格是否处于该单元当前的激活前缀内
     * @param limit  当前堆叠档位的槽位上限
     */
    public static BasicInventorySlot input(IContentsListener listener, int x, int y,
                                           BooleanSupplier locked, BooleanSupplier active, IntSupplier limit) {
        return new InputSlot(listener, x, y, locked, active, limit);
    }

    /**
     * reagent 槽：上限随堆叠档位，取出只允许玩家。玩家随时可放；自动化在该单元未锁定时才可插入
     * （与红格一样，锁定期间只对手动放开）。锁定开启时挂在「输入2」通道，关闭时挂在「输入」通道。
     *
     * @param locked 该单元是否已锁定（按单元读，每帧现算）
     */
    public static BasicInventorySlot reagent(IContentsListener listener, int x, int y,
                                             BooleanSupplier locked, IntSupplier limit) {
        return new ReagentSlot(listener, x, y, locked, limit);
    }

    /**
     * 输出槽：容量始终是 64（一组），不随堆叠档位变化；只允许机器内部写入（自动化与玩家只能抽出）。
     */
    public static FixedOutputSlot output(IContentsListener listener, int x, int y) {
        return FixedOutputSlot.at(listener, x, y);
    }

    private EnchantSlots() {
    }

    private static class InputSlot extends LimitedStackSlot {

        private InputSlot(IContentsListener listener, int x, int y, BooleanSupplier locked, BooleanSupplier active,
                          IntSupplier limit) {
            super(
                    // 抽出：只允许玩家（管道抽不走基座物品）
                    (stack, automation) -> active.getAsBoolean() && automation == AutomationType.MANUAL,
                    // 插入：玩家随时可以；自动化在该列锁定时一律拒绝
                    (stack, automation) -> active.getAsBoolean()
                            && (automation == AutomationType.MANUAL || !locked.getAsBoolean()),
                    stack -> !stack.isEmpty(),
                    limit, listener, x, y);
        }
    }

    private static class ReagentSlot extends LimitedStackSlot {

        private ReagentSlot(IContentsListener listener, int x, int y, BooleanSupplier locked, IntSupplier limit) {
            super(
                    // 抽出：只允许玩家
                    (stack, automation) -> automation == AutomationType.MANUAL,
                    // 插入：玩家随时可以；自动化在该列锁定时一律拒绝
                    (stack, automation) -> automation == AutomationType.MANUAL || !locked.getAsBoolean(),
                    stack -> !stack.isEmpty(),
                    limit, listener, x, y);
        }
    }
}
