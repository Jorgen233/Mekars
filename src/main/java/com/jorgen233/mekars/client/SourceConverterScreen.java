package com.jorgen233.mekars.client;

import com.jorgen233.mekars.machine.converter.SourceConverterTile;
import com.jorgen233.mekars.menu.SourceConverterContainer;
import mekanism.client.gui.GuiMekanismTile;
import mekanism.client.gui.element.GuiDumpButton;
import mekanism.client.gui.element.bar.GuiHorizontalPowerBar;
import mekanism.client.gui.element.gauge.GaugeType;
import mekanism.client.gui.element.progress.GuiProgress;
import mekanism.client.gui.element.progress.ProgressType;
import mekanism.client.gui.element.tab.GuiEnergyTab;
import mekanism.client.gui.element.tab.GuiWarningTab;
import mekanism.client.gui.element.tab.window.GuiTransporterConfigTab;
import mekanism.common.inventory.warning.IWarningTracker;
import mekanism.common.tile.component.config.DataType;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * 魔源提炼机的屏幕。
 *
 * <p>版面照 Mek 的化学氧化机（176×166，背包 8 / 84）：左侧红色输入槽、中间进度箭头、右侧竖向魔源表、
 * 底部横向能量条、右上电力槽。魔源缓存另有 DUMP 按钮，放在氧化机原本的化学品输出槽位置。</p>
 *
 * <p>槽底由 Mek 按 BE 里的槽位坐标自动绘制（{@code dynamicSlots = true}）；侧栏自己挂页签：
 * 侧配置用带「魔源」页的窗口，物流配置照 Mek 原样。两个页签都必须存字段，关窗后 Mek 靠
 * {@code elementSupplier} 让它们复活。</p>
 */
public class SourceConverterScreen extends GuiMekanismTile<SourceConverterTile, SourceConverterContainer> {

    // 面板尺寸与容器里的玩家背包偏移成对维护（背包首行 y=84，快捷栏 y=142）
    private static final int PANEL_WIDTH = 176;
    private static final int PANEL_HEIGHT = 166;
    private static final int INVENTORY_LABEL_X = 8;
    private static final int INVENTORY_LABEL_Y = 72;

    /** 竖向魔源表（照化学氧化机的化学品表位置）。 */
    private static final int SOURCE_GAUGE_X = 131;
    private static final int SOURCE_GAUGE_Y = 13;
    /** 进度箭头（照化学氧化机）。 */
    private static final int PROGRESS_X = 64;
    private static final int PROGRESS_Y = 40;
    /** 横向能量条（照化学氧化机）。 */
    private static final int POWER_BAR_X = 115;
    private static final int POWER_BAR_Y = 75;
    /**
     * DUMP 按钮：魔源条左侧。按钮本体是 21×10（Mek 的 dump.png 就是这么大），
     * 所以右边缘停在 129（表框从 130 开始），底边与魔源条内腔底边（13 + 58 = 71）齐平。
     */
    private static final int DUMP_X = 108;
    private static final int DUMP_Y = 61;

    /** 左侧栏侧配置页签（带魔源页的窗口）；必须存字段，关窗时 Mek 通过它复活页签。 */
    @Nullable
    private GuiSourceSideConfigTab<SourceConverterTile> sideConfigTab;
    /** 左侧栏物流配置页签；同样必须存字段。 */
    @Nullable
    private GuiTransporterConfigTab<SourceConverterTile> transporterTab;

    public SourceConverterScreen(SourceConverterContainer container, Inventory inventory, Component title) {
        super(container, inventory, title);
        this.imageWidth = PANEL_WIDTH;
        this.imageHeight = PANEL_HEIGHT;
        this.inventoryLabelX = INVENTORY_LABEL_X;
        this.inventoryLabelY = INVENTORY_LABEL_Y;
        // 标题上移，与氧化机一致
        this.titleLabelY = 5;
        // 槽底由 Mek 按 BE 里的槽位坐标画
        this.dynamicSlots = true;
    }

    @Override
    protected void addGuiElements() {
        // 升级 / 安全 / 红石页签由基类添加
        super.addGuiElements();
        addRenderableWidget(new GuiHorizontalPowerBar(this, tile.getEnergyContainer(), POWER_BAR_X, POWER_BAR_Y)
                .warning(MachineWarnings.STRIPE, MachineWarnings.flag(tile::getFlags, SourceConverterTile.FLAG_NO_ENERGY)));
        // 魔源表按「输出槽」着色（蓝框），与化学氧化机的化学品输出表一致；满仓时叠 Mek 的黄黑警示
        addRenderableWidget(new GuiSourceGauge(this, GaugeType.STANDARD.with(DataType.OUTPUT),
                SOURCE_GAUGE_X, SOURCE_GAUGE_Y, tile::getSource, tile::getSourceCapacity,
                MachineWarnings.flag(tile::getFlags, SourceConverterTile.FLAG_SOURCE_FULL)));
        addRenderableWidget(new GuiProgress(tile::getScaledProgress, ProgressType.RIGHT, this, PROGRESS_X, PROGRESS_Y));
        addRenderableWidget(new GuiDumpButton<>(this, tile, DUMP_X, DUMP_Y));
        addRenderableWidget(new GuiEnergyTab(this, tile.getEnergyContainer(), tile::getActive));
        // 停机原因：右侧警告页签（含红石控制条件）
        addRenderableWidget(new GuiWarningTab(this,
                new GuiConverterWarnings(tile::getFlags, ImbuementWarnings.redstoneBlocked(tile)), false));
        // 侧栏：侧配置（带魔源页）与物流配置
        this.sideConfigTab = addRenderableWidget(new GuiSourceSideConfigTab<>(this, tile, () -> this.sideConfigTab));
        this.transporterTab = addRenderableWidget(new GuiTransporterConfigTab<>(this, tile, () -> this.transporterTab));
    }

    @Override
    protected void drawForegroundText(@NotNull GuiGraphics graphics, int mouseX, int mouseY) {
        renderTitleText(graphics);
        renderInventoryText(graphics);
        super.drawForegroundText(graphics, mouseX, mouseY);
    }

    /**
     * 不挂 Mek 自动生成的警告页签。
     *
     * <p>Mek 的机器界面会自己在侧栏加一个警告页签，里面包含「红石条件未满足」这类条目；
     * 本机已经有自己的警告页签（{@link GuiConverterWarnings}，同样含红石条件），
     * 两个都挂就会在同一屏出现两个红石警告。灌注机屏幕用的也是同一处理。</p>
     */
    @Override
    protected void addWarningTab(IWarningTracker warningTracker) {
        // 见方法注释：内容已并入本机自己的警告页签
    }
}