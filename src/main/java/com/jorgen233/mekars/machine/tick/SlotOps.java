package com.jorgen233.mekars.machine.tick;

import mekanism.common.inventory.slot.BasicInventorySlot;
import mekanism.common.tile.interfaces.IUpgradeTile;
import mekanism.common.util.MekanismUtils;
import net.minecraft.world.item.ItemStack;

/**
 * 亚刻（sub-tick）额度——**每槽**口径，直接取 Mek 的 {@link MekanismUtils#getOperationsPerTick}。
 *
 * <p>Mek 的 {@code getOperationsPerTick} 是「一个配方槽每 tick 能做几次」：耗时被速度卡压到 1 tick
 * 以下时大于 1，否则恒为 1。Mek 自己的工厂就是把它交给
 * {@code CachedRecipe.setBaselineMaxOperations}，每 tick 现算、以电量为界，<b>没有跨 tick 记忆</b>。</p>
 *
 * <p><b>不要改用 {@link MekanismUtils#getTicksD} 自己换算</b>：本方法返回的是「次数」的权威值，
 * 而 {@code getTicksD} 的返回值是各整合包的实现细节——例如 Mekanism Empowered Unleashed 的 mixin
 * 在耗时不足 1 tick 时把它改写成<b>负数</b>（{@code -次数}），照着 {@code 1/ticksD} 换算会得到 1 次/刻，
 * 亚刻直接失效。</p>
 *
 * <p>本模组不复用 Mek 的配方循环，额度得自己发。发额度的规矩只有两条：</p>
 *
 * <ul>
 *   <li><b>每槽一份</b>：并行槽各领各的，不要出现「整机额度 ÷ 槽数」这种分摊，也不要把某槽没用的份额
 *       转给别的槽；</li>
 *   <li><b>不攒整数</b>：没用完的次数直接丢掉，下一 tick 重新按速度卡算。攒下来的额度会在停机 /
 *       缺料恢复的一瞬间放成一截进度，机器看起来就比设定速率快得多。</li>
 * </ul>
 *
 * <p>额度不设上限：与 Mek 一致，真正的边界是电——调用方每推进一格都抽一次单 tick 耗电，
 * 抽不满就中断，额度再大也只会用光缓存为止。</p>
 */
public final class SlotOps {

    private SlotOps() {
    }

    /**
     * 本 tick 每槽可推进的格数（≥ 1）。
     *
     * @param tile      机器（读速度卡数量）
     * @param baseTicks 单次结算的基础耗时
     */
    public static int perSlot(IUpgradeTile tile, int baseTicks) {
        return Math.max(1, MekanismUtils.getOperationsPerTick(tile, Math.max(1, baseTicks), 1));
    }

    /**
     * 从槽里消耗 1 件物品（输入扣料用）。
     *
     * <p>用 unchecked 写入：扣料必须真正生效，否则会变成「料没少、产物一直出」。</p>
     */
    public static void consumeOne(BasicInventorySlot slot) {
        ItemStack stack = slot.getStack();
        if (stack.isEmpty()) {
            return;
        }
        ItemStack remaining = stack.copy();
        remaining.shrink(1);
        slot.setStackUnchecked(remaining);
    }
}
