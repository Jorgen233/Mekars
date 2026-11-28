package com.jorgen233.mekars.client;

import com.jorgen233.mekars.machine.drygmy.DrygmySimulatorTile;
import com.jorgen233.mekars.menu.DrygmySimulatorContainer;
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
 * 德格米模拟仓的屏幕。
 *
 * <p>版面照魔源灌注机（{@code ref/魔源灌注机ui界面.png}）：左侧竖直魔源条 + DUMP + 黄框魔源槽、
 * 红框主输入、Mek 固定 32px 的右向箭头、蓝框输出 <b>3 行 × 2 列</b>、绿框能量槽、右边缘竖直能量条。
 * 所有坐标来自 {@link DrygmySimulatorTile} 的常量，与 {@code art/drygmy-simulator/界面坐标.md} 一致。</p>
 *
 * <p>页签：左侧侧配置（含魔源页）/ 物流 / 「战利品 NBT」；右侧升级 / 安全 / 红石由基类提供，
 * 能量与警告在本类添加。</p>
 *
 * <p>槽级状态不占版面：空罐只在生物罐槽的悬停提示里补一句（罐子小、小模型生物难以分辨），
 * 黑名单则完全交给 Ars 自己画在生物罐上的那行提示。</p>
 */
public class DrygmySimulatorScreen extends GuiMekanismTile<DrygmySimulatorTile, DrygmySimulatorContainer> {

    /** 快捷栏相对背包首行的 y 偏移（与 {@code MekanismTileContainer} 一致）。 */
    private static final int HOTBAR_OFFSET = 58;

    /** 左侧栏页签：右侧 tab 无需字段，但 Mek 的页签关窗复活机制要求存字段的仅侧配置/物流。 */
    @Nullable
    private GuiSourceSideConfigTab<DrygmySimulatorTile> sideConfigTab;
    @Nullable
    private GuiTransporterConfigTab<DrygmySimulatorTile> transporterTab;
    @Nullable
    private GuiDrygmyNbtTab nbtTab;

    public DrygmySimulatorScreen(DrygmySimulatorContainer container, Inventory inventory, Component title) {
        super(container, inventory, title);
        // 槽底自己画（坐标与 BE 成对维护），不用 Mek 的动态槽
        this.dynamicSlots = false;
        this.imageWidth = DrygmySimulatorTile.PANEL_WIDTH;
        this.imageHeight = DrygmySimulatorTile.PANEL_HEIGHT;
        this.inventoryLabelX = DrygmySimulatorTile.INVENTORY_X;
        this.inventoryLabelY = DrygmySimulatorTile.INVENTORY_LABEL_Y;
    }

    @Override
    protected void addGuiElements() {
        super.addGuiElements();

        // 左侧栏页签：侧配置（带魔源页）→ 物流
        this.sideConfigTab = addRenderableWidget(new GuiSourceSideConfigTab<>(this, tile, () -> this.sideConfigTab));
        this.transporterTab = addRenderableWidget(new GuiTransporterConfigTab<>(this, tile, () -> this.transporterTab));
        // 右侧栏：战利品 NBT 开关（Mek 的切换页签，图标随状态切换）
        this.nbtTab = addRenderableWidget(new GuiDrygmyNbtTab(this, tile));

        // 右侧页签：能量与警告（升级 / 安全 / 红石由基类添加）
        addRenderableWidget(new GuiEnergyTab(this, tile.getEnergyContainer(), () -> 0L));
        addRenderableWidget(new GuiWarningTab(this,
                new GuiDrygmyWarnings(tile::getFlags, ImbuementWarnings.redstoneBlocked(tile)), false));

        // 槽位：魔源（黄）/ 生物罐（红）/ 输出（蓝 3×2）/ 能量（绿）
        addSlotWidget(SlotType.EXTRA, null, DrygmySimulatorTile.SLOT_SOURCE_X, DrygmySimulatorTile.SLOT_SOURCE_Y);
        addSlotWidget(SlotType.INPUT, null, DrygmySimulatorTile.SLOT_INPUT_X, DrygmySimulatorTile.SLOT_INPUT_Y);
        for (int row = 0; row < DrygmySimulatorTile.OUTPUT_YS.length; row++) {
            for (int col = 0; col < DrygmySimulatorTile.OUTPUT_XS.length; col++) {
                addSlotWidget(SlotType.OUTPUT, null,
                        DrygmySimulatorTile.OUTPUT_XS[col], DrygmySimulatorTile.OUTPUT_YS[row]);
            }
        }
        addSlotWidget(SlotType.POWER, SlotOverlay.POWER,
                DrygmySimulatorTile.SLOT_ENERGY_X, DrygmySimulatorTile.SLOT_ENERGY_Y);

        // 进度箭头 / 魔源条 / DUMP / 能量条
        addRenderableWidget(new GuiProgress(tile::getScaledProgress, ProgressType.RIGHT, this,
                DrygmySimulatorTile.PROGRESS_X, DrygmySimulatorTile.PROGRESS_Y));
        addRenderableWidget(new GuiSourceBar(this,
                DrygmySimulatorTile.SOURCE_BAR_X, DrygmySimulatorTile.SOURCE_BAR_Y,
                DrygmySimulatorTile.SOURCE_BAR_WIDTH, DrygmySimulatorTile.SOURCE_BAR_HEIGHT,
                tile::getSource, tile::getSourceCapacity)
                .warning(MachineWarnings.STRIPE, MachineWarnings.flag(tile::getFlags, DrygmySimulatorTile.FLAG_MISSING_SOURCE)));
        addRenderableWidget(new GuiDumpButton<>(this, tile,
                DrygmySimulatorTile.DUMP_X, DrygmySimulatorTile.DUMP_Y));
        addRenderableWidget(new GuiVerticalPowerBar(this, tile.getEnergyContainer(),
                DrygmySimulatorTile.POWER_BAR_X, DrygmySimulatorTile.POWER_BAR_Y,
                DrygmySimulatorTile.POWER_BAR_HEIGHT)
                .warning(MachineWarnings.STRIPE, MachineWarnings.flag(tile::getFlags, DrygmySimulatorTile.FLAG_NO_ENERGY)));

        // 玩家背包
        addPlayerInventorySlots(DrygmySimulatorTile.INVENTORY_X, DrygmySimulatorTile.INVENTORY_Y);
    }

    /**
     * 不挂 Mek 自动生成的警告页签。
     *
     * <p>Mek 会把容器追踪到的警告（「红石控制条件未满足」这类）做成原生警告框画在面板右上角，
     * 与本机自己的警告页签内容重复。本机的东西全部由 {@link GuiDrygmyWarnings} 提供
     * （含红石条件），这里把 Mek 那份吞掉，与魔源灌注机一致。</p>
     */
    @Override
    protected void addWarningTab(IWarningTracker warningTracker) {
        // 见方法注释：内容已并入本机自己的警告页签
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

    /** 画玩家背包 3 行 + 快捷栏的槽底。 */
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

    @Override
    protected void drawForegroundText(GuiGraphics graphics, int mouseX, int mouseY) {
        renderTitleText(graphics);
        renderInventoryText(graphics);
        super.drawForegroundText(graphics, mouseX, mouseY);
    }

    /**
     * 生物罐槽的悬停提示：罐里没有生物时补一句。
     *
     * <p>罐子很小，装了体型极小的生物时玩家肉眼分辨不出来，机器又安静地不工作，会以为机器坏了。
     * 黑名单不打字：那是 Ars 自己画在生物罐物品提示上的内容（深红「德格米黑名单」），本模组不重复。</p>
     */
    @Override
    protected List<Component> getTooltipFromContainerItem(ItemStack stack) {
        List<Component> tooltip = super.getTooltipFromContainerItem(stack);
        if (tile.isEmptyJar()
                && hoveredSlot instanceof InventoryContainerSlot containerSlot
                && containerSlot.getInventorySlot() == tile.getJarSlot()) {
            tooltip.add(Component.translatable("mekars.status.drygmy.empty_jar").withStyle(ChatFormatting.RED));
        }
        return tooltip;
    }
}