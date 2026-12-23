package com.jorgen233.mekars.client.screen;

import mekanism.client.gui.GuiMekanismTile;
import mekanism.client.gui.element.slot.GuiSlot;
import mekanism.client.gui.element.slot.SlotType;
import mekanism.common.inventory.container.slot.SlotOverlay;
import mekanism.common.inventory.container.tile.MekanismTileContainer;
import mekanism.common.inventory.warning.IWarningTracker;
import mekanism.common.tile.base.TileEntityMekanism;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.Nullable;

/**
 * 本模组机器屏幕的公共基类。
 *
 * <p>统一手工槽底、玩家背包槽底与前景标题 / 背包文字的绘制顺序；子类只需要在
 * {@link #drawPanelOverlays(GuiGraphics)} 里追加自己的前景覆盖层。默认吞掉 Mek 自动生成的
 * 警告页签（各屏已有自己的警告页签），需要保留原生警告页签的屏幕覆写
 * {@link #suppressNativeWarningTab()}。</p>
 */
public abstract class AbstractMekarsTileScreen<TILE extends TileEntityMekanism,
        CONTAINER extends MekanismTileContainer<TILE>> extends GuiMekanismTile<TILE, CONTAINER> {

    /** 快捷栏相对背包首行的 y 偏移（与 {@code MekanismTileContainer} 一致）。 */
    private static final int HOTBAR_OFFSET = 58;
    /** 物品槽栅格间距。 */
    private static final int SLOT = 18;

    protected AbstractMekarsTileScreen(CONTAINER container, Inventory inventory, Component title) {
        super(container, inventory, title);
    }

    /** 是否吞掉 Mek 自动生成的警告页签；默认吞掉，避免与自定义警告页签重复。 */
    protected boolean suppressNativeWarningTab() {
        return true;
    }

    @Override
    protected void addWarningTab(IWarningTracker warningTracker) {
        if (!suppressNativeWarningTab()) {
            super.addWarningTab(warningTracker);
        }
    }

    /** 建一个槽底（槽底比物品坐标左上各多 1px）。 */
    protected GuiSlot addSlotWidget(SlotType type, @Nullable SlotOverlay overlay, int slotX, int slotY) {
        GuiSlot widget = new GuiSlot(type, this, slotX - 1, slotY - 1);
        if (overlay != null) {
            widget.with(overlay);
        }
        addRenderableWidget(widget);
        return widget;
    }

    /** 画玩家背包 3 行 + 快捷栏的槽底；坐标必须与容器的背包偏移一致。 */
    protected void addPlayerInventorySlots(int inventoryX, int inventoryY) {
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlotWidget(SlotType.NORMAL, null, inventoryX + col * SLOT, inventoryY + row * SLOT);
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlotWidget(SlotType.NORMAL, null, inventoryX + col * SLOT, inventoryY + HOTBAR_OFFSET);
        }
    }

    @Override
    protected void drawForegroundText(GuiGraphics graphics, int mouseX, int mouseY) {
        renderTitleText(graphics);
        renderInventoryText(graphics);
        drawPanelOverlays(graphics);
        super.drawForegroundText(graphics, mouseX, mouseY);
    }

    /** 在标题与背包文字之后、基类前景绘制之前绘制屏幕自己的覆盖层。 */
    protected void drawPanelOverlays(GuiGraphics graphics) {
        // 默认无覆盖层
    }
}
