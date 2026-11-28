package com.jorgen233.mekars.client;

import com.jorgen233.mekars.machine.converter.SourceConverterFactoryTile;
import com.jorgen233.mekars.menu.SourceConverterFactoryContainer;
import mekanism.client.gui.GuiMekanismTile;
import mekanism.client.gui.element.GuiDumpButton;
import mekanism.client.gui.element.bar.GuiVerticalPowerBar;
import mekanism.client.gui.element.gauge.GaugeType;
import mekanism.client.gui.element.progress.GuiProgress;
import mekanism.client.gui.element.progress.ProgressType;
import mekanism.client.gui.element.tab.GuiEnergyTab;
import mekanism.client.gui.element.tab.GuiSortingTab;
import mekanism.client.gui.element.tab.GuiWarningTab;
import mekanism.client.gui.element.tab.window.GuiTransporterConfigTab;
import mekanism.common.inventory.container.slot.ContainerSlotType;
import mekanism.common.inventory.container.slot.InventoryContainerSlot;
import mekanism.common.inventory.warning.IWarningTracker;
import mekanism.common.tile.component.config.DataType;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * 魔源提炼工厂的屏幕：基础 / 高级 / 精英 / 终极四档共用本类。
 *
 * <p>版面照 Mek 工厂（并参考 mekm 的氧化工厂）：顶部一排红色输入槽、每列一支下行箭头、第三排是
 * 与输入槽同列的蓝框魔源表；左侧电力槽、左下魔源罐槽与其正上方的 DUMP、右侧竖直能量条；
 * 底部是玩家背包。终极档面板加宽 34（210），其余三档 176 宽，四档同高 210。</p>
 *
 * <p>槽底由 Mek 按 BE 里的槽位坐标自动绘制（{@code dynamicSlots = true}），所以电力槽的框会画在
 * 基类写死的 (7,13) 上，而不是输入行的 18。侧栏页签自己挂：侧配置用带「魔源」页的窗口，
 * 物流配置照 Mek 原样，两者都必须存字段，关窗后靠 {@code elementSupplier} 复活。</p>
 */
public class SourceConverterFactoryScreen
        extends GuiMekanismTile<SourceConverterFactoryTile, SourceConverterFactoryContainer> {

    /** 左侧栏侧配置页签（带魔源页的窗口）；必须存字段，关窗时 Mek 通过它复活页签。 */
    @Nullable
    private GuiSourceSideConfigTab<SourceConverterFactoryTile> sideConfigTab;
    /** 左侧栏物流配置页签；同样必须存字段。 */
    @Nullable
    private GuiTransporterConfigTab<SourceConverterFactoryTile> transporterTab;

    public SourceConverterFactoryScreen(SourceConverterFactoryContainer container, Inventory inventory, Component title) {
        super(container, inventory, title);
        this.imageWidth = SourceConverterFactoryTile.panelWidth(tile.tier);
        this.imageHeight = SourceConverterFactoryTile.PANEL_HEIGHT;
        this.inventoryLabelX = SourceConverterFactoryTile.inventoryX(tile.tier);
        this.inventoryLabelY = SourceConverterFactoryTile.INVENTORY_LABEL_Y;
        // 标题与 Mek 工厂一致，贴顶
        this.titleLabelY = 4;
        // 槽底由 Mek 按 BE 里的槽位坐标画
        this.dynamicSlots = true;
    }

    @Override
    protected void addGuiElements() {
        // 升级 / 安全 / 红石页签由基类添加
        super.addGuiElements();
        int lanes = tile.tier.processes;
        // 右侧竖直能量条
        addRenderableWidget(new GuiVerticalPowerBar(this, tile.getEnergyContainer(),
                SourceConverterFactoryTile.powerBarX(tile.tier),
                SourceConverterFactoryTile.POWER_BAR_Y,
                SourceConverterFactoryTile.POWER_BAR_HEIGHT)
                .warning(MachineWarnings.STRIPE, MachineWarnings.flag(tile::getFlags, SourceConverterFactoryTile.FLAG_NO_ENERGY)));
        // 每列一组：下行箭头 + 魔源表（表按「输出槽」着色，蓝框）
        for (int i = 0; i < lanes; i++) {
            final int lane = i;
            int x = SourceConverterFactoryTile.columnX(tile.tier, i);
            addRenderableWidget(new GuiProgress(() -> tile.getScaledProgress(lane), ProgressType.DOWN, this,
                    x + SourceConverterFactoryTile.ARROW_OFFSET_X, SourceConverterFactoryTile.ARROW_Y));
            addRenderableWidget(new GuiSourceGauge(this, GaugeType.SMALL.with(DataType.OUTPUT), x,
                    SourceConverterFactoryTile.GAUGE_Y,
                    () -> tile.getLaneSource(lane), tile::getLaneCapacity, () -> tile.isLaneFull(lane)));
        }
        addRenderableWidget(new GuiDumpButton<>(this, tile,
                SourceConverterFactoryTile.DUMP_X, SourceConverterFactoryTile.DUMP_Y));
        addRenderableWidget(new GuiEnergyTab(this, tile.getEnergyContainer(), tile::getLastUsage));
        // 自动均分（分拣）与停机原因：右侧警告页签（含红石控制条件）
        addRenderableWidget(new GuiSortingTab(this, tile));
        addRenderableWidget(new GuiWarningTab(this,
                new GuiConverterWarnings(tile::getFlags, ImbuementWarnings.redstoneBlocked(tile)), false));
        // 侧栏：侧配置（带魔源页）与物流配置
        this.sideConfigTab = addRenderableWidget(new GuiSourceSideConfigTab<>(this, tile, () -> this.sideConfigTab));
        this.transporterTab = addRenderableWidget(new GuiTransporterConfigTab<>(this, tile, () -> this.transporterTab));
    }

    /**
     * 罐槽按「输出槽」着色（蓝框）。
     *
     * <p>Mek 的 {@code addSlots} 按侧配置里的 DataType 决定框色；本机物品页只留「输入 / 无」，
     * 罐槽不在任何 DataType 里，于是会退回到 {@code ContainerSlotType.OUTPUT} 对应的普通灰框。
     * 这里把「输出类型但查不到 DataType」的槽补成 {@link DataType#OUTPUT}，与单方块提炼机的蓝框一致。</p>
     */
    @Nullable
    @Override
    protected DataType findDataType(InventoryContainerSlot slot) {
        DataType dataType = super.findDataType(slot);
        if (dataType == null && slot.getSlotType() == ContainerSlotType.OUTPUT) {
            return DataType.OUTPUT;
        }
        return dataType;
    }

    @Override
    protected void drawForegroundText(@NotNull GuiGraphics graphics, int mouseX, int mouseY) {
        renderTitleText(graphics);
        renderInventoryText(graphics);
        super.drawForegroundText(graphics, mouseX, mouseY);
    }

    /**
     * 不挂 Mek 自动生成的警告页签：本机已有自己的警告页签（内容相同），
     * 两个都挂就会在同一屏出现两次红石警告。
     */
    @Override
    protected void addWarningTab(IWarningTracker warningTracker) {
        // 见方法注释：内容已并入本机自己的警告页签
    }
}