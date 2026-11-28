package com.jorgen233.mekars.client;

import com.jorgen233.mekars.machine.drygmy.DrygmySimulatorFactoryTile;
import com.jorgen233.mekars.menu.DrygmySimulatorFactoryContainer;
import mekanism.client.gui.GuiMekanismTile;
import mekanism.client.gui.element.GuiDumpButton;
import mekanism.client.gui.element.bar.GuiVerticalPowerBar;
import mekanism.client.gui.element.progress.GuiProgress;
import mekanism.client.gui.element.progress.ProgressType;
import mekanism.client.gui.element.slot.GuiSlot;
import mekanism.client.gui.element.slot.SlotType;
import mekanism.client.gui.element.tab.GuiEnergyTab;
import mekanism.client.gui.element.tab.GuiWarningTab;
import mekanism.client.gui.element.tab.window.GuiTransporterConfigTab;
import mekanism.common.inventory.container.slot.InventoryContainerSlot;
import mekanism.common.inventory.container.slot.SlotOverlay;
import mekanism.common.inventory.warning.IWarningTracker;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * 德格米模拟工厂的屏幕，四档共用本类。
 *
 * <p>版面照 {@code ref/灌注工厂ui.png}：左上角电力槽、顶行输入罐（正对下方第 2i / 2i+1 两列的接缝）、
 * 每槽一支下行箭头、中间是整机共享的产物网格、右边缘竖直能量条（下沿与网格底部齐平）、
 * 底部黄框魔源槽 + 横向魔源条 + DUMP。坐标全部来自 {@link DrygmySimulatorFactoryTile}。</p>
 *
 * <p>页签：左侧侧配置（含魔源页）/ 物流 / 「战利品 NBT」；右侧升级 / 安全 / 红石由基类提供，
 * 能量与警告在本类添加，Mek 原生警告框在这里被吞掉（内容已并入本机警告页签）。</p>
 */
public class DrygmySimulatorFactoryScreen
        extends GuiMekanismTile<DrygmySimulatorFactoryTile, DrygmySimulatorFactoryContainer> {

    /** 快捷栏相对背包首行的 y 偏移（与 {@code MekanismTileContainer} 一致）。 */
    private static final int HOTBAR_OFFSET = 58;

    @Nullable
    private GuiSourceSideConfigTab<DrygmySimulatorFactoryTile> sideConfigTab;
    @Nullable
    private GuiTransporterConfigTab<DrygmySimulatorFactoryTile> transporterTab;
    @Nullable
    private GuiDrygmyNbtTab nbtTab;

    public DrygmySimulatorFactoryScreen(DrygmySimulatorFactoryContainer container, Inventory inventory, Component title) {
        super(container, inventory, title);
        this.dynamicSlots = false;
        this.imageWidth = DrygmySimulatorFactoryTile.panelWidth(tile.getTier());
        this.imageHeight = DrygmySimulatorFactoryTile.PANEL_HEIGHT;
        this.inventoryLabelX = DrygmySimulatorFactoryTile.inventoryX(tile.getTier());
        this.inventoryLabelY = DrygmySimulatorFactoryTile.INVENTORY_LABEL_Y;
    }

    @Override
    protected void addGuiElements() {
        super.addGuiElements();

        this.sideConfigTab = addRenderableWidget(new GuiSourceSideConfigTab<>(this, tile, () -> this.sideConfigTab));
        this.transporterTab = addRenderableWidget(new GuiTransporterConfigTab<>(this, tile, () -> this.transporterTab));
        this.nbtTab = addRenderableWidget(new GuiDrygmyNbtTab(this, tile));

        addRenderableWidget(new GuiEnergyTab(this, tile.getEnergyContainer(), () -> 0L));
        addRenderableWidget(new GuiWarningTab(this,
                new GuiDrygmyWarnings(tile::getFlags, ImbuementWarnings.redstoneBlocked(tile)), false));

        // 槽位：能量（绿）/ 每槽输入罐（红）/ 共享产物（蓝）/ 魔源（黄）
        addSlotWidget(SlotType.POWER, SlotOverlay.POWER,
                DrygmySimulatorFactoryTile.SLOT_ENERGY_X, DrygmySimulatorFactoryTile.SLOT_ENERGY_Y);
        int processes = tile.getProcesses();
        for (int i = 0; i < processes; i++) {
            addSlotWidget(SlotType.INPUT, null, DrygmySimulatorFactoryTile.inputX(i),
                    DrygmySimulatorFactoryTile.INPUT_Y);
        }
        int columns = DrygmySimulatorFactoryTile.outputColumns(tile.getTier());
        for (int row = 0; row < DrygmySimulatorFactoryTile.OUTPUT_ROWS; row++) {
            for (int col = 0; col < columns; col++) {
                addSlotWidget(SlotType.OUTPUT, null, DrygmySimulatorFactoryTile.outputX(col),
                        DrygmySimulatorFactoryTile.outputY(row));
            }
        }
        addSlotWidget(SlotType.EXTRA, null,
                DrygmySimulatorFactoryTile.SLOT_SOURCE_X, DrygmySimulatorFactoryTile.SLOT_SOURCE_Y);

        // 每槽一支下行箭头
        for (int i = 0; i < processes; i++) {
            final int index = i;
            addRenderableWidget(new GuiProgress(() -> tile.getScaledProgress(index), ProgressType.DOWN, this,
                    DrygmySimulatorFactoryTile.inputX(i) + DrygmySimulatorFactoryTile.ARROW_X_OFFSET,
                    DrygmySimulatorFactoryTile.ARROW_Y));
        }

        // 底部横向魔源条 + DUMP；右边缘竖直能量条
        addRenderableWidget(new GuiSourceBar(this,
                DrygmySimulatorFactoryTile.SOURCE_BAR_X, DrygmySimulatorFactoryTile.SOURCE_BAR_Y,
                DrygmySimulatorFactoryTile.sourceBarWidth(tile.getTier()),
                DrygmySimulatorFactoryTile.SOURCE_BAR_HEIGHT,
                tile::getSource, tile::getSourceCapacity, true)
                .warning(MachineWarnings.STRIPE, MachineWarnings.flag(tile::getFlags, DrygmySimulatorFactoryTile.FLAG_MISSING_SOURCE)));
        addRenderableWidget(new GuiDumpButton<>(this, tile,
                DrygmySimulatorFactoryTile.dumpX(tile.getTier()), DrygmySimulatorFactoryTile.DUMP_Y));
        addRenderableWidget(new GuiVerticalPowerBar(this, tile.getEnergyContainer(),
                DrygmySimulatorFactoryTile.powerBarX(tile.getTier()),
                DrygmySimulatorFactoryTile.POWER_BAR_Y, DrygmySimulatorFactoryTile.POWER_BAR_HEIGHT)
                .warning(MachineWarnings.STRIPE, MachineWarnings.flag(tile::getFlags, DrygmySimulatorFactoryTile.FLAG_NO_ENERGY)));

        addPlayerInventorySlots(DrygmySimulatorFactoryTile.inventoryX(tile.getTier()),
                DrygmySimulatorFactoryTile.INVENTORY_Y);
    }

    /**
     * 不挂 Mek 自动生成的警告页签：内容（含红石条件）已并入本机自己的警告页签，避免同一屏两个警告框。
     */
    @Override
    protected void addWarningTab(IWarningTracker warningTracker) {
        // 见方法注释
    }

    /** 建一个槽底（槽底比物品坐标左上各多 1px）。 */
    private GuiSlot addSlotWidget(SlotType type, @Nullable SlotOverlay overlay, int slotX, int slotY) {
        GuiSlot widget = new GuiSlot(type, this, slotX - 1, slotY - 1);
        if (overlay != null) {
            widget.with(overlay);
        }
        addRenderableWidget(widget);
        return widget;
    }

    private void addPlayerInventorySlots(int inventoryX, int inventoryY) {
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlotWidget(SlotType.NORMAL, null, inventoryX + col * 18, inventoryY + row * 18);
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlotWidget(SlotType.NORMAL, null, inventoryX + col * 18, inventoryY + HOTBAR_OFFSET);
        }
    }

    /**
     * 输入罐槽的悬停提示：罐里没有生物时补一句（罐子小，小模型生物肉眼难分辨）。
     *
     * <p>黑名单不打字：Ars 自己会在生物罐的物品提示上画一行深红「德格米黑名单」。</p>
     */
    @Override
    protected List<Component> getTooltipFromContainerItem(ItemStack stack) {
        List<Component> tooltip = super.getTooltipFromContainerItem(stack);
        if (!(hoveredSlot instanceof InventoryContainerSlot containerSlot)) {
            return tooltip;
        }
        int processes = tile.getProcesses();
        for (int i = 0; i < processes; i++) {
            if (tile.isEmptyJar(i) && containerSlot.getInventorySlot() == tile.getJarSlot(i)) {
                tooltip.add(Component.translatable("mekars.status.drygmy.empty_jar").withStyle(ChatFormatting.RED));
                return tooltip;
            }
        }
        return tooltip;
    }

    @Override
    protected void drawForegroundText(GuiGraphics graphics, int mouseX, int mouseY) {
        renderTitleText(graphics);
        renderInventoryText(graphics);
        super.drawForegroundText(graphics, mouseX, mouseY);
    }
}