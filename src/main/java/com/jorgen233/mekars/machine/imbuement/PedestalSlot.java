package com.jorgen233.mekars.machine.imbuement;

import mekanism.api.AutomationType;
import mekanism.api.IContentsListener;
import mekanism.common.inventory.container.slot.InventoryContainerSlot;
import mekanism.common.inventory.slot.BasicInventorySlot;
import net.minecraft.world.item.ItemStack;

import java.util.function.Predicate;

/**
 * 基座槽：每格最多 1 个、只允许玩家手动放取、内容由传入的谓词校验。
 *
 * <p>基座物品在一次灌注里不消耗，只是「摆在那里」；换配方时由机器把它们退回玩家。
 * 自动化（管道、弹出器）一律拒绝，所以这里的 canInsert / canExtract 都只放行
 * {@link AutomationType#MANUAL}。</p>
 *
 * <p>单方块灌注机与灌注工厂共用本类，两者的差别只在坐标与谓词。</p>
 */
public class PedestalSlot extends BasicInventorySlot {

    private final int guiX;
    private final int guiY;

    public PedestalSlot(Predicate<ItemStack> isValid, IContentsListener listener, int x, int y) {
        super(1,
                (stack, automation) -> automation == AutomationType.MANUAL,
                (stack, automation) -> automation == AutomationType.MANUAL,
                isValid,
                listener, x, y);
        this.guiX = x;
        this.guiY = y;
    }

    /**
     * 返回带客户端幽灵展示能力的容器槽。
     *
     * <p>基座槽不挂 Mek 警告，因此警告回调传 null。</p>
     */
    @Override
    public InventoryContainerSlot createContainerSlot() {
        return new PedestalContainerSlot(this, guiX, guiY, getSlotType(), getSlotOverlay(), null, this::setStackUnchecked);
    }
}