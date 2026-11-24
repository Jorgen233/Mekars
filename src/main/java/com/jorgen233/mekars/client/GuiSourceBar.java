package com.jorgen233.mekars.client;

import mekanism.client.gui.IGuiWrapper;
import mekanism.client.gui.element.bar.GuiBar;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

import java.util.function.IntSupplier;

/**
 * 魔源条。竖向用于单方块灌注机（4×52，与冶金灌注机的化学品条同位置同尺寸），
 * 横向用于灌注工厂（底部 138×4，与 Mek 工厂的横向化学品条同位同尺寸）。
 *
 * <p>魔源不是流体也不是化学品，所以不接 {@code GuiTankBar}：外框用 Mek 的 bar 底纹，
 * 填充自己画成紫色。底纹、警告闪烁、tooltip 排版都由 {@link GuiBar} 负责，
 * 只需要提供 {@code getLevel()} 并实现 {@code renderBarOverlay}。</p>
 */
public class GuiSourceBar extends GuiBar<GuiBar.IBarInfoHandler> {

    /** 魔源紫色（与页签、发电机魔源表同一色）。 */
    private static final int COLOR_SOURCE = 0xFF8A4FD0;

    public GuiSourceBar(IGuiWrapper gui, int x, int y, int width, int height,
                        IntSupplier sourceSupplier, IntSupplier capacitySupplier) {
        this(gui, x, y, width, height, sourceSupplier, capacitySupplier, false);
    }

    /**
     * @param horizontal {@code true} = 横向条（从左往右填充，元素尺寸 width+2 × height+2）：
     *                   工厂里当底部魔源条用；{@code false} = 竖向条（从下往上填充）。
     */
    public GuiSourceBar(IGuiWrapper gui, int x, int y, int width, int height,
                        IntSupplier sourceSupplier, IntSupplier capacitySupplier, boolean horizontal) {
        super(GuiBar.BAR, gui, new IBarInfoHandler() {
            @Nullable
            @Override
            public Component getTooltip() {
                return Component.translatable("mekars.status.source_value",
                        sourceSupplier.getAsInt(), capacitySupplier.getAsInt());
            }

            @Override
            public double getLevel() {
                int capacity = Math.max(1, capacitySupplier.getAsInt());
                return Mth.clamp(sourceSupplier.getAsInt() / (double) capacity, 0.0D, 1.0D);
            }
        }, x, y, width, height, horizontal);
    }

    @Override
    protected void renderBarOverlay(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTicks, double handlerLevel) {
        int innerWidth = width - 2;
        int innerHeight = height - 2;
        if (horizontal) {
            int filled = calculateScaled(handlerLevel, innerWidth);
            if (filled <= 0) {
                return;
            }
            guiGraphics.fill(relativeX + 1, relativeY + 1, relativeX + 1 + filled, relativeY + 1 + innerHeight, COLOR_SOURCE);
            return;
        }
        int filled = calculateScaled(handlerLevel, innerHeight);
        if (filled <= 0) {
            return;
        }
        int bottom = relativeY + 1 + innerHeight;
        guiGraphics.fill(relativeX + 1, bottom - filled, relativeX + 1 + innerWidth, bottom, COLOR_SOURCE);
    }
}