package com.jorgen233.mekars.client;

import com.jorgen233.mekars.machine.imbuement.ImbuementFactoryTile;
import com.jorgen233.mekars.menu.ImbuementFactoryContainer;
import mekanism.client.gui.element.GuiDumpButton;
import mekanism.client.gui.element.bar.GuiVerticalPowerBar;
import mekanism.client.gui.element.progress.GuiProgress;
import mekanism.client.gui.element.progress.ProgressType;
import mekanism.client.gui.element.slot.SlotType;
import mekanism.client.gui.element.tab.GuiEnergyTab;
import mekanism.client.gui.element.tab.GuiSortingTab;
import mekanism.client.gui.element.tab.GuiWarningTab;
import mekanism.common.inventory.container.slot.SlotOverlay;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/**
 * 魔源灌注工厂的屏幕：基础 / 高级 / 精英 / 终极四档共用本类。
 *
 * <p>版面照 Mek 工厂：左侧电力槽、每并行槽一组红色主输入 + 下行箭头 + 蓝色主输出、右侧竖直能量条；
 * 底部是横向魔源条与 DUMP，魔源条下方是一排随配方数量出现的基座格。面板宽度与列坐标由
 * {@link ImbuementFactoryTile} 按档位给出，终极档加宽 34。</p>
 *
 * <p>页签：左侧侧配置 / 物流由 {@code GuiConfigurableTile} 提供，自动均分（分拣）与能量在本类加，
 * 选择配方由 {@link AbstractImbuementScreen} 加在其正下方；右侧升级 / 安全 / 红石由基类提供，警告在本类加。</p>
 */
public class ImbuementFactoryScreen extends AbstractImbuementScreen<ImbuementFactoryTile, ImbuementFactoryContainer> {

    /** 左侧栏「选择配方」页签 y：自动均分页签（62，高 35）的正下方。 */
    private static final int PICKER_TAB_Y = 97;

    /** 下行进度箭头在所属列内的 x 偏移（与 Mek 工厂一致）。 */
    private static final int ARROW_OFFSET_X = 4;

    public ImbuementFactoryScreen(ImbuementFactoryContainer container, Inventory inventory, Component title) {
        super(container, inventory, title);
        this.imageWidth = ImbuementFactoryTile.panelWidth(tile.tier);
        this.imageHeight = ImbuementFactoryTile.PANEL_HEIGHT;
        this.inventoryLabelX = ImbuementFactoryTile.inventoryX(tile.tier);
        this.inventoryLabelY = ImbuementFactoryTile.INVENTORY_LABEL_Y;
    }

    @Override
    protected int pickerTabY() {
        return PICKER_TAB_Y;
    }

    @Override
    protected void addGuiElements() {
        super.addGuiElements();
        int processes = tile.tier.processes;
        // 竖直能量条（右侧）
        addRenderableWidget(new GuiVerticalPowerBar(this, tile.getEnergyContainer(),
                ImbuementFactoryTile.powerBarX(tile.tier), ImbuementFactoryTile.POWER_BAR_Y, ImbuementFactoryTile.POWER_BAR_HEIGHT)
                .warning(MachineWarnings.STRIPE, MachineWarnings.flag(tile::getFlags, ImbuementFactoryTile.FLAG_NO_ENERGY)));
        // 横向魔源条 + DUMP（底部）
        int barWidth = ImbuementFactoryTile.sourceBarWidth(tile.tier);
        addRenderableWidget(new GuiSourceBar(this, ImbuementFactoryTile.SOURCE_BAR_X, ImbuementFactoryTile.SOURCE_BAR_Y,
                barWidth, ImbuementFactoryTile.SOURCE_BAR_HEIGHT, tile::getSource, tile::getSourceCapacity, true)
                .warning(MachineWarnings.STRIPE, MachineWarnings.flag(tile::getFlags, ImbuementFactoryTile.FLAG_MISSING_SOURCE)));
        addRenderableWidget(new GuiDumpButton<>(this, tile, ImbuementFactoryTile.dumpX(tile.tier), ImbuementFactoryTile.DUMP_Y));
        // 每个并行槽一支下行箭头
        for (int i = 0; i < processes; i++) {
            final int process = i;
            addRenderableWidget(new GuiProgress(() -> tile.getScaledProgress(process), ProgressType.DOWN, this,
                    ImbuementFactoryTile.columnX(tile.tier, i) + ARROW_OFFSET_X, ImbuementFactoryTile.ARROW_Y));
        }
        // 页签：自动均分 / 能量（左侧）、停机原因（右侧，含红石条件）
        addRenderableWidget(new GuiSortingTab(this, tile));
        addRenderableWidget(new GuiEnergyTab(this, tile.getEnergyContainer(), tile::getLastUsage));
        addRenderableWidget(new GuiWarningTab(this, new GuiImbuementWarnings(tile::getFlags, ImbuementWarnings.redstoneBlocked(tile)), false));
        addMachineSlots(processes);
        addPlayerInventorySlots(ImbuementFactoryTile.inventoryX(tile.tier), ImbuementFactoryTile.INVENTORY_Y);
        addPedestalSlots();
        addPickerTab();
    }

    /** 电力槽、魔源槽与各并行槽的输入/输出槽底。 */
    private void addMachineSlots(int processes) {
        addSlotWidget(SlotType.POWER, SlotOverlay.POWER, ImbuementFactoryTile.SLOT_ENERGY_X, ImbuementFactoryTile.SLOT_ENERGY_Y);
        addSlotWidget(SlotType.EXTRA, null, ImbuementFactoryTile.SLOT_SOURCE_X, ImbuementFactoryTile.SLOT_SOURCE_Y);
        for (int i = 0; i < processes; i++) {
            int x = ImbuementFactoryTile.columnX(tile.tier, i);
            addSlotWidget(SlotType.INPUT, null, x, ImbuementFactoryTile.SLOT_INPUT_Y);
            addSlotWidget(SlotType.OUTPUT, null, x, ImbuementFactoryTile.SLOT_OUTPUT_Y);
        }
    }

    @Override
    protected void drawForegroundText(GuiGraphics graphics, int mouseX, int mouseY) {
        renderTitleText(graphics);
        renderInventoryText(graphics);
        super.drawForegroundText(graphics, mouseX, mouseY);
    }
}