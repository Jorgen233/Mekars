package com.jorgen233.mekars.client;

import com.jorgen233.mekars.machine.imbuement.ImbuementMachineTile;
import com.jorgen233.mekars.menu.ImbuementMachineContainer;
import mekanism.client.gui.element.GuiDumpButton;
import mekanism.client.gui.element.tab.GuiEnergyTab;
import mekanism.client.gui.element.bar.GuiVerticalPowerBar;
import mekanism.client.gui.element.progress.GuiProgress;
import mekanism.client.gui.element.progress.ProgressType;
import mekanism.client.gui.element.slot.SlotType;
import mekanism.client.gui.element.tab.GuiWarningTab;
import mekanism.common.inventory.container.slot.SlotOverlay;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/**
 * 魔源灌注机的屏幕。
 *
 * <p>面板与槽位排列照 Mek 的冶金灌注机：左侧魔源条 + DUMP 按钮、黄色魔源槽、红色主输入、
 * 蓝色输出、绿色电力槽、中间进度箭头、右侧竖直能量条；底部一排是随配方数量出现的基座格。</p>
 *
 * <p>Mek 的页签（侧配置 / 物流 / 升级 / 安全 / 红石）与升级窗口由 {@link GuiConfigurableTile} 提供；
 * 机器自己的停机原因不再用底部文本行，改成右侧的警告页签。</p>
 *
 * <p>基座格的显示/隐藏、幽灵物品与命中排除由 {@link AbstractImbuementScreen} 统一处理，
 * 灌注工厂复用同一套。</p>
 */
public class ImbuementScreen extends AbstractImbuementScreen<ImbuementMachineTile, ImbuementMachineContainer> {

    // ------------------------------------------------------------------
    // 布局常量：与 ImbuementMachineTile 的槽位坐标、ImbuementMachineContainer 的背包偏移成对维护
    // ------------------------------------------------------------------

    /** 面板尺寸：比标准 176×166 高，为底部一排基座格留位置。 */
    private static final int PANEL_WIDTH = 176;
    private static final int PANEL_HEIGHT = 190;
    /** 玩家背包标题位置（背包首行在 y=108）。 */
    private static final int INVENTORY_LABEL_X = 8;
    private static final int INVENTORY_LABEL_Y = 96;

    /** 玩家背包坐标：必须与 ImbuementMachineContainer 的背包偏移保持一致。 */
    private static final int INVENTORY_X = 8;
    private static final int INVENTORY_Y = 108;

    /** 左侧魔源条（与冶金灌注机的化学品条同位同尺寸）。 */
    private static final int SOURCE_BAR_X = 7;
    private static final int SOURCE_BAR_Y = 15;
    private static final int SOURCE_BAR_WIDTH = 4;
    private static final int SOURCE_BAR_HEIGHT = 52;

    /** DUMP 按钮（清空魔源）。 */
    private static final int DUMP_X = 16;
    private static final int DUMP_Y = 59;

    /** 进度箭头。 */
    private static final int PROGRESS_X = 72;
    private static final int PROGRESS_Y = 47;

    /** 竖直能量条。 */
    private static final int POWER_BAR_X = 164;
    private static final int POWER_BAR_Y = 15;

    /** 左侧栏「选择配方」页签：侧配置 6 / 物流 34 之后的第一个空位。 */
    private static final int PICKER_TAB_Y = 62;

    public ImbuementScreen(ImbuementMachineContainer container, Inventory inventory, Component title) {
        super(container, inventory, title);
        this.imageWidth = PANEL_WIDTH;
        this.imageHeight = PANEL_HEIGHT;
        this.inventoryLabelX = INVENTORY_LABEL_X;
        this.inventoryLabelY = INVENTORY_LABEL_Y;
    }

    @Override
    protected int pickerTabY() {
        return PICKER_TAB_Y;
    }

    @Override
    protected void addGuiElements() {
        super.addGuiElements();
        addRenderableWidget(new GuiVerticalPowerBar(this, tile.getEnergyContainer(), POWER_BAR_X, POWER_BAR_Y)
                .warning(MachineWarnings.STRIPE, MachineWarnings.flag(tile::getFlags, ImbuementMachineTile.FLAG_NO_ENERGY)));
        addRenderableWidget(new GuiSourceBar(this, SOURCE_BAR_X, SOURCE_BAR_Y, SOURCE_BAR_WIDTH, SOURCE_BAR_HEIGHT,
                tile::getSource, tile::getSourceCapacity)
                .warning(MachineWarnings.STRIPE, MachineWarnings.flag(tile::getFlags, ImbuementMachineTile.FLAG_MISSING_SOURCE)));
        addRenderableWidget(new GuiDumpButton<>(this, tile, DUMP_X, DUMP_Y));
        // 左下角能量页签（与灌注工厂一致）：显示缓存与耗电
        addRenderableWidget(new GuiEnergyTab(this, tile.getEnergyContainer(), tile::getLastUsage));
        addRenderableWidget(new GuiProgress(tile::getScaledProgress, ProgressType.RIGHT, this, PROGRESS_X, PROGRESS_Y));
        // 停机原因：右侧（含红石控制条件）
        addRenderableWidget(new GuiWarningTab(this, new GuiImbuementWarnings(tile::getFlags, ImbuementWarnings.redstoneBlocked(tile)), false));
        addMachineSlots();
        addPlayerInventorySlots(INVENTORY_X, INVENTORY_Y);
        addPedestalSlots();
        addPickerTab();
    }

    /** 按 BE 的槽位坐标补槽底，颜色由 {@link SlotType} 决定。 */
    private void addMachineSlots() {
        addSlotWidget(SlotType.EXTRA, null, ImbuementMachineTile.SLOT_SOURCE_X, ImbuementMachineTile.SLOT_SOURCE_Y);
        addSlotWidget(SlotType.INPUT, null, ImbuementMachineTile.SLOT_INPUT_X, ImbuementMachineTile.SLOT_INPUT_Y);
        addSlotWidget(SlotType.OUTPUT, null, ImbuementMachineTile.SLOT_OUTPUT_X, ImbuementMachineTile.SLOT_OUTPUT_Y);
        addSlotWidget(SlotType.POWER, SlotOverlay.POWER,
                ImbuementMachineTile.SLOT_ENERGY_X, ImbuementMachineTile.SLOT_ENERGY_Y);
    }

    // ------------------------------------------------------------------
    // 前景
    // ------------------------------------------------------------------

    @Override
    protected void drawForegroundText(GuiGraphics graphics, int mouseX, int mouseY) {
        renderTitleText(graphics);
        renderInventoryText(graphics);
        super.drawForegroundText(graphics, mouseX, mouseY);
    }
}