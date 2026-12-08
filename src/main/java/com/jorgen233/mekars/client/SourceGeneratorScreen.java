package com.jorgen233.mekars.client;

import com.jorgen233.mekars.Config;
import com.jorgen233.mekars.machine.source.SourceGeneratorTile;
import com.jorgen233.mekars.menu.SourceGeneratorContainer;
import mekanism.client.SpecialColors;
import mekanism.client.gui.GuiMekanismTile;
import mekanism.client.gui.element.GuiSideHolder;
import mekanism.client.gui.element.bar.GuiVerticalPowerBar;
import mekanism.client.gui.element.tab.GuiEnergyTab;
import mekanism.common.MekanismLang;
import mekanism.common.util.text.EnergyDisplay;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * 魔源发电机的屏幕。
 *
 * <p>布局照 Mek 的热力发电机（176×166，背包 8 / 84）：</p>
 * <ul>
 *   <li>左侧栏顶部 {@code (-26, 6)} 高 98 的护甲占位列（Mek 原生实现，纯装饰）；</li>
 *   <li>中央 {@code (55, 18)} 的 WIDE 魔源表（紫色魔源流动贴图）；</li>
 *   <li>右侧 {@code (164, 15)} 的竖直能量条；</li>
 *   <li>左下角只剩能量页签，右侧是升级 / 安全 / 红石页签；</li>
 *   <li>物品槽由容器按 BE 里写的坐标自动画：魔源输入 {@code (17, 35)}、充电槽 {@code (143, 35)}。</li>
 * </ul>
 */
public class SourceGeneratorScreen extends GuiMekanismTile<SourceGeneratorTile, SourceGeneratorContainer> {

    // 面板尺寸与容器里的玩家背包偏移成对维护（背包首行 y=84，快捷栏 y=142）
    private static final int PANEL_WIDTH = 176;
    private static final int PANEL_HEIGHT = 166;
    private static final int INVENTORY_LABEL_X = 8;
    private static final int INVENTORY_LABEL_Y = 72;

    private static final int SOURCE_GAUGE_X = 55;
    private static final int SOURCE_GAUGE_Y = 18;
    private static final int POWER_BAR_X = 164;
    private static final int POWER_BAR_Y = 15;

    public SourceGeneratorScreen(SourceGeneratorContainer container, Inventory inventory, Component title) {
        super(container, inventory, title);
        this.imageWidth = PANEL_WIDTH;
        this.imageHeight = PANEL_HEIGHT;
        this.inventoryLabelX = INVENTORY_LABEL_X;
        this.inventoryLabelY = INVENTORY_LABEL_Y;
        // 由 Mek 按 menu.slots 自动画槽底（含充电槽的 POWER 底纹）
        this.dynamicSlots = true;
    }

    @Override
    protected void addGuiElements() {
        // 左侧栏顶部的护甲占位列：与热力发电机同款，方便把身上充好电的装备直接拖进右侧充电槽
        addRenderableWidget(GuiSideHolder.create(this, -26, 6, 98, true, true, SpecialColors.TAB_ARMOR_SLOTS));
        // 升级 / 安全 / 红石页签由基类添加
        super.addGuiElements();
        addRenderableWidget(new GuiEnergyTab(this, () -> List.of(
                Component.translatable("mekars.gui.producing",
                        EnergyDisplay.of(tile.getActive() ? Math.max(1, Config.energyPerTick) : 0L).getTextComponent()),
                MekanismLang.MAX_OUTPUT.translate(EnergyDisplay.of(tile.getMaxOutput())))));
        addRenderableWidget(new GuiSourceGauge(this, SOURCE_GAUGE_X, SOURCE_GAUGE_Y,
                tile::getSource, tile::getSourceCapacity, false));
        addRenderableWidget(new GuiVerticalPowerBar(this, tile.getEnergyContainer(), POWER_BAR_X, POWER_BAR_Y));
    }

    @Override
    protected void drawForegroundText(@NotNull GuiGraphics graphics, int mouseX, int mouseY) {
        renderTitleText(graphics);
        renderInventoryText(graphics);
        super.drawForegroundText(graphics, mouseX, mouseY);
    }
}