package com.jorgen233.mekars.client;

import mekanism.client.gui.IGuiWrapper;
import mekanism.client.gui.element.GuiElement;
import mekanism.client.gui.element.button.MekanismImageButton;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

import java.util.function.BooleanSupplier;

/**
 * 带「选中」状态的 Mek 图标按钮。
 *
 * <p>选中态和高亮态复用 Mek 自己的按钮底纹：{@code button.png} 是三帧 20px 高的九宫格，
 * 第 0 帧灰（禁用）、第 1 帧常态、第 2 帧悬停。这里重写 {@code getButtonTextureY}，
 * 让选中的按钮一直画第 2 帧，再补一圈 1px 白边，和「鼠标正悬停」区分开。</p>
 *
 * <p>只做视觉状态，没有功能：点击回调由调用方决定，本类不碰服务端、不改机器数据。</p>
 */
public class SelectedIconButton extends MekanismImageButton {

    /** 选中态描边色（不透明白，深浅底纹上都看得见）。 */
    private static final int HIGHLIGHT_COLOR = 0xFFFFFFFF;
    /** 选中时使用的按钮底纹帧（第 2 帧 = Mek 的悬停帧）。 */
    private static final int SELECTED_FRAME = 2;

    private final BooleanSupplier selected;

    public SelectedIconButton(IGuiWrapper gui, int x, int y, int size, ResourceLocation icon,
                              BooleanSupplier selected, @NotNull GuiElement.IClickable onPress) {
        super(gui, x, y, size, icon, onPress);
        this.selected = selected;
    }

    @Override
    protected int getButtonTextureY(boolean hoveredOrFocused) {
        return selected.getAsBoolean() ? SELECTED_FRAME : super.getButtonTextureY(hoveredOrFocused);
    }

    @Override
    public void drawBackground(@NotNull GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTicks) {
        super.drawBackground(guiGraphics, mouseX, mouseY, partialTicks);
        if (!selected.getAsBoolean()) {
            return;
        }
        int x = getButtonX();
        int y = getButtonY();
        int right = x + getButtonWidth();
        int bottom = y + getButtonHeight();
        guiGraphics.fill(x - 1, y - 1, right + 1, y, HIGHLIGHT_COLOR);
        guiGraphics.fill(x - 1, bottom, right + 1, bottom + 1, HIGHLIGHT_COLOR);
        guiGraphics.fill(x - 1, y, x, bottom, HIGHLIGHT_COLOR);
        guiGraphics.fill(right, y, right + 1, bottom, HIGHLIGHT_COLOR);
    }
}