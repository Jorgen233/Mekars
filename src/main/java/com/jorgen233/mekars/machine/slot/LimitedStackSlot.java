package com.jorgen233.mekars.machine.slot;

import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.api.IContentsListener;
import mekanism.common.inventory.slot.BasicInventorySlot;
import net.minecraft.world.item.ItemStack;

import java.util.function.BiPredicate;
import java.util.function.IntSupplier;
import java.util.function.Predicate;

/**
 * 按自定义上限而非物品原版上限工作的槽位基类。
 *
 * <p>{@link BasicInventorySlot#getLimit(ItemStack)} 会取 {@code min(槽位上限, 物品原版最大堆叠数)}，
 * 这里改为直接返回设定上限。同时 {@link BasicInventorySlot#extractItem} 会把一次抽出量压到物品的
 * 原版最大堆叠数，自动化因此无法一次拿走 64 个末影珍珠或 64 件盔甲；而玩家手动拿取又必须保持原版手感，
 * 不能一次拿走超过默认堆叠数量的物品。所以这里用同一份可抽出谓词重新实现抽出：
 * 自动化按槽内实际数量和请求量截断，手动拿取再按物品原版最大堆叠数封顶。</p>
 */
public abstract class LimitedStackSlot extends BasicInventorySlot {

    private final IntSupplier limit;
    private final BiPredicate<ItemStack, AutomationType> extractPredicate;

    protected LimitedStackSlot(BiPredicate<ItemStack, AutomationType> canExtract,
                               BiPredicate<ItemStack, AutomationType> canInsert,
                               Predicate<ItemStack> validator,
                               IntSupplier limit, IContentsListener listener, int x, int y) {
        super(1, canExtract, canInsert, validator, listener, x, y);
        this.limit = limit;
        this.extractPredicate = canExtract;
    }

    @Override
    public int getLimit(ItemStack stack) {
        return Math.max(1, limit.getAsInt());
    }

    @Override
    public ItemStack extractItem(int amount, Action action, AutomationType automationType) {
        ItemStack current = getStack();
        if (current.isEmpty() || amount < 1 || !extractPredicate.test(current, automationType)) {
            return ItemStack.EMPTY;
        }
        int toExtract = Math.min(amount, current.getCount());
        if (automationType == AutomationType.MANUAL) {
            // 玩家手动拿取保持原版上限：不可堆叠物品一次只拿 1 件，末影珍珠一次最多 16 件
            toExtract = Math.min(toExtract, Math.max(1, current.getMaxStackSize()));
        }
        ItemStack extracted = current.copyWithCount(toExtract);
        if (action.execute()) {
            ItemStack remaining = current.copy();
            remaining.shrink(toExtract);
            setStackUnchecked(remaining);
        }
        return extracted;
    }
}
