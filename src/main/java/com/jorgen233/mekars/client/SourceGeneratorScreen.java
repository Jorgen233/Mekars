package com.jorgen233.mekars.client;

import com.jorgen233.mekars.machine.source.SourceGeneratorTile;
import com.jorgen233.mekars.menu.SourceGeneratorContainer;
import mekanism.client.gui.GuiConfigurableTile;
import mekanism.client.gui.element.bar.GuiVerticalPowerBar;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/**
 * 魔源发电机的屏幕。
 *
 * <p>面板贴图、升级 / 红石 / 安全 / 侧配置页签与升级窗口全部来自 Mek 的 {@link GuiConfigurableTile}，
 * 本模组不新增 PNG。这里只补机器自己的读数：</p>
 * <ul>
 *   <li>左侧竖向能量条 + 自绘的魔源条（魔源不是 Mek 的能量容器，只能自己画）；</li>
 *   <li>能量 / 魔源 / 运行状态三行文本；</li>
 *   <li>标题与背包标题用基类的 {@code renderTitleText} / {@code renderInventoryText}。</li>
 * </ul>
 */
public class SourceGeneratorScreen extends GuiConfigurableTile<SourceGeneratorTile, SourceGeneratorContainer> {

    // 面板尺寸与容器里的玩家背包偏移成对维护（背包首行 y=84，快捷栏 y=142）
    private static final int PANEL_WIDTH = 176;
    private static final int PANEL_HEIGHT = 166;
    private static final int INVENTORY_LABEL_X = 8;
    private static final int INVENTORY_LABEL_Y = 72;

    private static final int POWER_BAR_X = 8;
    private static final int POWER_BAR_Y = 20;
    private static final int SOURCE_BAR_X = 22;
    private static final int SOURCE_BAR_Y = 20;
    private static final int BAR_WIDTH = 12;
    private static final int BAR_HEIGHT = 52;

    private static final int TEXT_X = 40;
    private static final int ENERGY_TEXT_Y = 24;
    private static final int SOURCE_TEXT_Y = 36;
    private static final int STATUS_TEXT_Y = 48;
    private static final int TEXT_COLOR = 0x404040;

    public SourceGeneratorScreen(SourceGeneratorContainer container, Inventory inventory, Component title) {
        super(container, inventory, title);
        this.imageWidth = PANEL_WIDTH;
        this.imageHeight = PANEL_HEIGHT;
        this.inventoryLabelX = INVENTORY_LABEL_X;
        this.inventoryLabelY = INVENTORY_LABEL_Y;
        // 由 Mek 按 menu.slots 自动画玩家背包的槽底（默认关闭，必须显式打开）
        this.dynamicSlots = true;
    }

    @Override
    protected void addGuiElements() {
        // 页签（升级/红石/安全/侧配置）与面板由 Mek 基类加好
        super.addGuiElements();
        addRenderableWidget(new GuiVerticalPowerBar(this, tile.getEnergyContainer(), POWER_BAR_X, POWER_BAR_Y));
    }

    @Override
    protected void drawForegroundText(GuiGraphics graphics, int mouseX, int mouseY) {
        renderTitleText(graphics);
        renderInventoryText(graphics);
        super.drawForegroundText(graphics, mouseX, mouseY);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderSourceBar(graphics, mouseX, mouseY);
        renderTexts(graphics);
    }

    private void renderSourceBar(GuiGraphics graphics, int mouseX, int mouseY) {
        int x = leftPos + SOURCE_BAR_X;
        int y = topPos + SOURCE_BAR_Y;
        graphics.fill(x, y, x + BAR_WIDTH, y + BAR_HEIGHT, 0xFF373737);
        int capacity = Math.max(1, tile.getSourceCapacity());
        int filled = (int) Math.round(BAR_HEIGHT * Math.min(1.0D, tile.getSource() / (double) capacity));
        if (filled > 1) {
            graphics.fill(x + 1, y + BAR_HEIGHT - filled, x + BAR_WIDTH - 1, y + BAR_HEIGHT - 1, 0xFF8A4FD0);
        }
        if (inside(mouseX, mouseY, x, y, BAR_WIDTH, BAR_HEIGHT)) {
            graphics.renderTooltip(this.font,
                    Component.translatable("mekars.status.source_value", tile.getSource(), capacity),
                    mouseX, mouseY);
        }
    }

    private void renderTexts(GuiGraphics graphics) {
        graphics.drawString(this.font,
                Component.translatable("mekars.status.energy",
                        tile.getEnergyContainer().getEnergy(), tile.getEnergyContainer().getMaxEnergy()),
                leftPos + TEXT_X, topPos + ENERGY_TEXT_Y, TEXT_COLOR, false);
        graphics.drawString(this.font,
                Component.translatable("mekars.status.source_value", tile.getSource(), tile.getSourceCapacity()),
                leftPos + TEXT_X, topPos + SOURCE_TEXT_Y, TEXT_COLOR, false);
        graphics.drawString(this.font,
                Component.translatable(tile.getActive() ? "mekars.status.running" : "mekars.status.idle"),
                leftPos + TEXT_X, topPos + STATUS_TEXT_Y, TEXT_COLOR, false);
    }

    private static boolean inside(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }
}