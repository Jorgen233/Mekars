package com.jorgen233.mekars.client.gui;

import mekanism.client.gui.IGuiWrapper;
import mekanism.client.gui.element.GuiTexturedElement;
import mekanism.client.gui.tooltip.TooltipUtils;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.function.Supplier;

/**
 * 左侧栏开关页签的公共基类：26×26 整图页签，按压状态切换贴图 / 贴图帧、左键触发动作、
 * 悬停提示由 {@code tooltipSupplier} 提供。
 */
public abstract class AbstractToggleTexturedTab extends GuiTexturedElement {

    /** 左侧栏 x：与 Mek 侧栏页签同位（26 宽完全伸出面板外）。 */
    protected static final int TAB_X = -26;
    protected static final int TAB_SIZE = 26;

    private final Supplier<ResourceLocation> resourceSupplier;
    private final Supplier<Component> tooltipSupplier;
    private final Runnable clickAction;

    protected AbstractToggleTexturedTab(IGuiWrapper gui, int y, Supplier<ResourceLocation> resourceSupplier,
                                        Supplier<Component> tooltipSupplier, Runnable clickAction) {
        super(resourceSupplier.get(), gui, TAB_X, y, TAB_SIZE, TAB_SIZE);
        this.resourceSupplier = resourceSupplier;
        this.tooltipSupplier = tooltipSupplier;
        this.clickAction = clickAction;
        updateTooltip(0, 0);
    }

    @Override
    protected ResourceLocation getResource() {
        return resourceSupplier.get();
    }

    @Override
    public void drawBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTicks) {
        super.drawBackground(guiGraphics, mouseX, mouseY, partialTicks);
        drawIcon(guiGraphics);
    }

    /** 画页签图标；默认整图绘制，精灵表页签可覆写为按 UV 取帧。 */
    protected void drawIcon(GuiGraphics guiGraphics) {
        guiGraphics.blit(getResource(), relativeX, relativeY, 0.0F, 0.0F, width, height, width, height);
    }

    @Override
    public void onClick(double mouseX, double mouseY, int button) {
        if (button != 0) {
            return;
        }
        clickAction.run();
    }

    @Override
    public void updateTooltip(int mouseX, int mouseY) {
        setTooltip(TooltipUtils.create(tooltipSupplier.get()));
    }
}
