package com.jorgen233.mekars.client.screen.enchanting;

import com.jorgen233.mekars.machine.enchanting.SourceEnchantingRoomTile;
import com.jorgen233.mekars.network.AdjustEnchantActiveSlotsPayload;
import mekanism.client.gui.IGuiWrapper;
import mekanism.client.gui.element.button.MekanismImageButton;
import mekanism.client.gui.tooltip.TooltipUtils;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * 共享激活数量的左右步进按钮：复用 Mek 配方翻页按钮的 12×12 底纹与箭头，只发送 ±1 请求。
 */
final class GuiEnchantSlotButton extends MekanismImageButton {

    private static final ResourceLocation LEFT =
            ResourceLocation.fromNamespaceAndPath("mekanism", "gui/button/left.png");
    private static final ResourceLocation RIGHT =
            ResourceLocation.fromNamespaceAndPath("mekanism", "gui/button/right.png");

    private final SourceEnchantingRoomTile tile;
    private final int delta;

    GuiEnchantSlotButton(IGuiWrapper gui, int x, int y, SourceEnchantingRoomTile tile, int delta) {
        super(gui, x, y, GuiEnchantSlotLayout.BUTTON, delta < 0 ? LEFT : RIGHT, (element, mouseX, mouseY) -> {
            if (tile.isLockEnabled() || !tile.canAdjustActiveSlots(delta)) {
                return false;
            }
            PacketDistributor.sendToServer(new AdjustEnchantActiveSlotsPayload(tile.getBlockPos(), delta));
            return true;
        });
        this.tile = tile;
        this.delta = delta;
        setTooltip(TooltipUtils.create(Component.translatable("mekars.enchant.active_slots")));
        active = canClick();
    }

    private boolean canClick() {
        return !tile.isLockEnabled() && tile.canAdjustActiveSlots(delta);
    }

    @Override
    public void drawBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTicks) {
        if (tile.isLockEnabled()) {
            return;
        }
        active = canClick();
        super.drawBackground(guiGraphics, mouseX, mouseY, partialTicks);
    }

    @Override
    public void renderToolTip(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        if (!tile.isLockEnabled()) {
            super.renderToolTip(guiGraphics, mouseX, mouseY);
        }
    }

    /** 禁用态仍保留「激活槽位」悬停提示；以按钮显隐为准，不看 active。 */
    @Override
    public boolean isMouseOver(double mouseX, double mouseY) {
        return !tile.isLockEnabled()
                && mouseX >= getX() && mouseX < getX() + width
                && mouseY >= getY() && mouseY < getY() + height
                && checkWindows(mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        active = canClick();
        return !tile.isLockEnabled() && super.mouseClicked(mouseX, mouseY, button);
    }
}
