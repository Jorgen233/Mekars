package com.jorgen233.mekars.machine.slot;

import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.api.IContentsListener;
import mekanism.common.inventory.container.slot.ContainerSlotType;
import net.minecraft.world.item.ItemStack;

/**
 * 固定容量为 64 的输出槽。
 *
 * <p>容量无条件是一组 64，不随物品原版最大堆叠数截断；只允许机器内部写入（自动化与玩家只能抽出）。
 * 语义与 Mek 的 {@code OutputInventorySlot} 一致，只替换容量与抽出上限。</p>
 */
public class FixedOutputSlot extends LimitedStackSlot {

    /** 固定容量：一组 64。 */
    public static final int CAPACITY = 64;

    public static FixedOutputSlot at(IContentsListener listener, int x, int y) {
        return new FixedOutputSlot(listener, x, y);
    }

    private FixedOutputSlot(IContentsListener listener, int x, int y) {
        super(
                // 抽出：任何来源都可以
                (stack, automation) -> true,
                // 插入：只允许机器内部写入
                (stack, automation) -> automation == AutomationType.INTERNAL,
                stack -> !stack.isEmpty(),
                () -> CAPACITY, listener, x, y);
        setSlotType(ContainerSlotType.OUTPUT);
    }

    /** 输出槽能否收下产物（空格，或同物品且未超槽位上限）。 */
    public boolean canAccept(ItemStack result) {
        if (result.isEmpty()) {
            return false;
        }
        ItemStack current = getStack();
        if (current.isEmpty()) {
            return result.getCount() <= getLimit(result);
        }
        if (!ItemStack.isSameItemSameComponents(current, result)) {
            return false;
        }
        return current.getCount() + result.getCount() <= getLimit(result);
    }

    /** 把产物写进输出槽；输出槽谓词拒绝插入时用 unchecked 兜底，避免「已扣料扣源但产物丢失」。 */
    public void accept(ItemStack result) {
        ItemStack remainder = insertItem(result, Action.EXECUTE, AutomationType.INTERNAL);
        if (remainder.isEmpty()) {
            return;
        }
        ItemStack current = getStack();
        ItemStack merged = current.isEmpty() ? remainder.copy() : current.copy();
        if (!current.isEmpty()) {
            merged.setCount(Math.min(getLimit(result), current.getCount() + remainder.getCount()));
        }
        setStackUnchecked(merged);
    }
}
