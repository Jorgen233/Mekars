package com.jorgen233.mekars.machine.drygmy;

import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.api.inventory.IInventorySlot;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * 德格米机器共享输出格的公共操作。
 */
public final class DrygmyOutputs {

    private DrygmyOutputs() {
    }

    /**
     * 输出格是否已满（每一格都非空）。
     *
     * <p>判据是「每一格都非空」，不是「都堆满」：产物可能是机器里还没有的新类型，
     * 那种情况下哪怕有空余堆叠空间也塞不进去，所以只要所有格都占满就算满。</p>
     */
    public static boolean isFull(List<? extends IInventorySlot> slots) {
        for (IInventorySlot slot : slots) {
            if (slot.getStack().isEmpty()) {
                return false;
            }
        }
        return true;
    }

    /**
     * 把一份产物塞进输出格：先找同类堆叠，再找空位，返回放不下的部分。
     *
     * <p>两遍扫描是有意的：单遍按顺序插会把新物品塞进更靠前的空格，留下后面半满的同类格子，
     * 与 Mek 机器的观感不一致。</p>
     */
    public static ItemStack insertInto(List<? extends IInventorySlot> slots, ItemStack stack) {
        if (stack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack remaining = stack;
        for (IInventorySlot slot : slots) {
            ItemStack current = slot.getStack();
            if (current.isEmpty() || !ItemStack.isSameItemSameComponents(current, remaining)) {
                continue;
            }
            remaining = slot.insertItem(remaining, Action.EXECUTE, AutomationType.INTERNAL);
            if (remaining.isEmpty()) {
                return ItemStack.EMPTY;
            }
        }
        for (IInventorySlot slot : slots) {
            if (!slot.getStack().isEmpty()) {
                continue;
            }
            remaining = slot.insertItem(remaining, Action.EXECUTE, AutomationType.INTERNAL);
            if (remaining.isEmpty()) {
                return ItemStack.EMPTY;
            }
        }
        return remaining;
    }
}
