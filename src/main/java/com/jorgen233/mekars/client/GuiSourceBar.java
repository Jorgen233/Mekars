package com.jorgen233.mekars.client;

import mekanism.client.gui.IGuiWrapper;
import mekanism.client.gui.element.bar.GuiBar;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

import java.util.function.IntSupplier;

/**
 * 灌注机左侧的魔源条（4×52 的窄竖条，与冶金灌注机的化学品条同位置同尺寸）。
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
        }, x, y, width, height, false);
    }

    @Override
    protected void renderBarOverlay(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTicks, double handlerLevel) {
        int innerWidth = width - 2;
        int innerHeight = height - 2;
        int filled = calculateScaled(handlerLevel, innerHeight);
        if (filled <= 0) {
            return;
        }
        int bottom = relativeY + 1 + innerHeight;
        guiGraphics.fill(relativeX + 1, bottom - filled, relativeX + 1 + innerWidth, bottom, COLOR_SOURCE);
    }
}