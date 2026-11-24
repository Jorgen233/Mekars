package com.jorgen233.mekars.client;

import com.jorgen233.mekars.machine.debug.DebugMachineTile;
import com.jorgen233.mekars.menu.DebugMachineContainer;
import mekanism.client.gui.GuiConfigurableTile;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/**
 * 调试机器的屏幕：魔源灌注机界面的空副本。
 *
 * <p>面板尺寸、玩家背包偏移与标题坐标和灌注机完全一致（176×220，背包 8/132，标题 8/120），
 * 只是没有任何机器专属内容——没有能量条、没有魔源条、没有配方按钮。
 * 面板、Mek 自带页签（侧配置 / 物流 / 升级 / 安全 / 红石）与升级窗口都由 {@link GuiConfigurableTile} 提供。</p>
 *
 * <p>与灌注机的唯一差别：本机没有机器物品槽，因此打开 {@code dynamicSlots}，让 Mek 按容器里的
 * 槽位（玩家背包 + 2 个升级虚拟槽）自动画槽底，省掉手写坐标。</p>
 *
 * <p>本类只做 GUI 绘制验证：侧栏在左侧栏的空位 y=62 挂一个 {@link GuiDebugTab}，
 * 点开后是 Mek 原生的 {@link GuiDebugWindow}。</p>
 */
public class DebugMachineScreen extends GuiConfigurableTile<DebugMachineTile, DebugMachineContainer> {

    /** 面板尺寸：与 {@link DebugMachineContainer} 的背包偏移成对维护。 */
    private static final int PANEL_WIDTH = 176;
    private static final int PANEL_HEIGHT = 220;
    /** 玩家背包标题位置（背包首行在 y=132）。 */
    private static final int INVENTORY_LABEL_X = 8;
    private static final int INVENTORY_LABEL_Y = 120;

    /** 测试页签：窗口关闭时靠这个引用把页签复活，所以必须存字段而不是每次新建。 */
    private GuiDebugTab debugTab;

    public DebugMachineScreen(DebugMachineContainer container, Inventory inventory, Component title) {
        super(container, inventory, title);
        this.imageWidth = PANEL_WIDTH;
        this.imageHeight = PANEL_HEIGHT;
        this.inventoryLabelX = INVENTORY_LABEL_X;
        this.inventoryLabelY = INVENTORY_LABEL_Y;
        this.dynamicSlots = true;
    }

    @Override
    protected void addGuiElements() {
        // 面板、侧配置 / 物流页签、升级 / 安全 / 红石页签由基类加好
        super.addGuiElements();
        this.debugTab = addRenderableWidget(new GuiDebugTab(this, this.tile, () -> this.debugTab));
    }

    @Override
    protected void drawForegroundText(GuiGraphics graphics, int mouseX, int mouseY) {
        renderTitleText(graphics);
        renderInventoryText(graphics);
        super.drawForegroundText(graphics, mouseX, mouseY);
    }
}