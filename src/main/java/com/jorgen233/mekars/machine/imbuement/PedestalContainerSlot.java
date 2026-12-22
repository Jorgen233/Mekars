package com.jorgen233.mekars.machine.imbuement;

import mekanism.common.inventory.container.slot.ContainerSlotType;
import mekanism.common.inventory.container.slot.InventoryContainerSlot;
import mekanism.common.inventory.container.slot.SlotOverlay;
import mekanism.common.inventory.slot.BasicInventorySlot;
import mekanism.common.inventory.warning.ISupportsWarning;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.function.Consumer;

/**
 * 基座槽的容器槽：客户端空槽时可展示当前配方要求的幽灵物品。
 *
 * <p>幽灵只存在于客户端：{@link #clientGhost} 由界面每帧写入，服务端始终为空。
 * 这样原版槽位渲染、物品提示以及 JEI 的槽位物品识别都会把幽灵当作普通槽位物品处理，
 * 不需要为配方查看器单独写逻辑。</p>
 */
public class PedestalContainerSlot extends InventoryContainerSlot {

    /** 客户端幽灵物品；真实槽位有物品时不参与显示，服务端恒为空。 */
    private ItemStack clientGhost = ItemStack.EMPTY;

    public PedestalContainerSlot(BasicInventorySlot slot, int x, int y, ContainerSlotType slotType,
                                 @Nullable SlotOverlay slotOverlay,
                                 @Nullable Consumer<ISupportsWarning<?>> warningAdder,
                                 Consumer<ItemStack> uncheckedSetter) {
        super(slot, x, y, slotType, slotOverlay, warningAdder, uncheckedSetter);
    }

    @NotNull
    @Override
    public ItemStack getItem() {
        ItemStack real = super.getItem();
        return real.isEmpty() ? clientGhost : real;
    }

    @Override
    public boolean hasItem() {
        return !getItem().isEmpty();
    }

    /** 当前是否正在显示幽灵物品（真实槽位为空且设置了客户端幽灵）。 */
    public boolean isShowingGhost() {
        return super.getItem().isEmpty() && !clientGhost.isEmpty();
    }

    /** 设置客户端幽灵物品；传空栈清除。只在客户端界面调用。 */
    public void setClientGhost(@Nullable ItemStack ghost) {
        if (ghost == null || ghost.isEmpty()) {
            this.clientGhost = ItemStack.EMPTY;
            return;
        }
        ItemStack normalized = ghost.copyWithCount(1);
        if (!ItemStack.matches(this.clientGhost, normalized)) {
            this.clientGhost = normalized;
        }
    }
}
