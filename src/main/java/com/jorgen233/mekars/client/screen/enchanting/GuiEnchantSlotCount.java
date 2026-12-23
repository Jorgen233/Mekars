package com.jorgen233.mekars.client.screen.enchanting;

import com.jorgen233.mekars.machine.enchanting.SourceEnchantingRoomTile;
import mekanism.client.gui.IGuiWrapper;
import mekanism.client.gui.element.GuiElement;
import mekanism.client.gui.tooltip.TooltipUtils;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/** 共享激活数量的只读数字；悬停提示只有「激活槽位」，不接管点击。 */
final class GuiEnchantSlotCount extends GuiElement {

    private static final int TEXT_COLOR = 0xFF404040;

    private final SourceEnchantingRoomTile tile;

    GuiEnchantSlotCount(IGuiWrapper gui, int x, int y, SourceEnchantingRoomTile tile) {
        super(gui, x, y, GuiEnchantSlotLayout.NUMBER_WIDTH, GuiEnchantSlotLayout.HEIGHT);
        this.tile = tile;
        setTooltip(TooltipUtils.create(Component.translatable("mekars.enchant.active_slots")));
    }

    @Override
    public void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTicks) {
        if (tile.isLockEnabled()) {
            return;
        }
        String value = Integer.toString(tile.getActiveSlotCount());
        int textX = relativeX + (width - font().width(value)) / 2;
        guiGraphics.drawString(font(), value, textX, relativeY + 2, TEXT_COLOR, false);
    }

    @Override
    public void renderToolTip(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        if (!tile.isLockEnabled()) {
            super.renderToolTip(guiGraphics, mouseX, mouseY);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        return false;
    }
}
