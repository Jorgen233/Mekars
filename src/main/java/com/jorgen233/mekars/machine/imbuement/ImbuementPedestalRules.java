package com.jorgen233.mekars.machine.imbuement;

import mekanism.common.inventory.slot.BasicInventorySlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Consumer;

/**
 * 基座槽的规则：数量截断、单格合法性、整组匹配、退还。
 *
 * <p>单方块灌注机与灌注工厂的基座是同一套规则（数量由配方决定、物品不消耗、换配方退回玩家），
 * 只有槽位坐标与并行方式不同，所以规则放在这里，两边都调。</p>
 */
public final class ImbuementPedestalRules {

    private ImbuementPedestalRules() {
    }

    /** 配方需要的基座数量，截到 {@link IImbuementPedestals#PEDESTAL_MAX}；没有配方为 0。 */
    public static int clampCount(@Nullable SelectedImbuement snapshot) {
        return snapshot == null ? 0 : Math.min(snapshot.pedestalCount(), IImbuementPedestals.PEDESTAL_MAX);
    }

    /**
     * 第 {@code index} 个基座格能否放下这堆物品。
     *
     * <p>客户端没有配方快照（只同步了基座数量）：本地一律放行，否则玩家根本放不进去；
     * 真正的原料校验在服务端 tick 里按快照做。</p>
     */
    public static boolean isValid(int index, @Nullable SelectedImbuement snapshot, ItemStack stack, boolean clientSide) {
        if (index < 0 || index >= clampCount(snapshot) || stack.isEmpty()) {
            return false;
        }
        if (snapshot == null || clientSide) {
            return true;
        }
        List<Ingredient> ingredients = snapshot.pedestals();
        return index < ingredients.size() && ingredients.get(index).test(stack);
    }

    /** 基座槽里的物品是否与配方的基座原料一一对应（不消耗，但必须齐备）。 */
    public static boolean match(@Nullable SelectedImbuement snapshot, List<BasicInventorySlot> slots) {
        if (snapshot == null) {
            return false;
        }
        List<Ingredient> ingredients = snapshot.pedestals();
        if (ingredients.size() > slots.size()) {
            return false;
        }
        for (int i = 0; i < ingredients.size(); i++) {
            ItemStack stack = slots.get(i).getStack();
            if (stack.isEmpty() || !ingredients.get(i).test(stack)) {
                return false;
            }
        }
        return true;
    }

    /**
     * 把基座槽里的物品交给 {@code giveBack} 并清空槽位。
     *
     * <p>清空必须真正生效：否则退还与槽内留存会同时成立，变成复制。</p>
     */
    public static void refund(List<BasicInventorySlot> slots, Consumer<ItemStack> giveBack) {
        for (BasicInventorySlot slot : slots) {
            ItemStack stack = slot.getStack();
            if (stack.isEmpty()) {
                continue;
            }
            ItemStack refund = stack.copy();
            slot.setStackUnchecked(ItemStack.EMPTY);
            giveBack.accept(refund);
        }
    }
}