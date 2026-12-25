package com.jorgen233.mekars.client.screen.enchanting;

import com.jorgen233.mekars.client.screen.AbstractMekarsConfigurableScreen;
import com.jorgen233.mekars.client.screen.RecipeProgress;
import com.jorgen233.mekars.client.source.GuiSourceBar;
import com.jorgen233.mekars.client.warning.MachineWarnings;
import com.jorgen233.mekars.machine.enchanting.SourceEnchantingRoomTile;
import com.jorgen233.mekars.menu.SourceEnchantingRoomContainer;
import mekanism.client.gui.element.GuiDumpButton;
import mekanism.client.gui.element.bar.GuiVerticalPowerBar;
import mekanism.client.gui.element.progress.ProgressType;
import mekanism.client.gui.element.slot.SlotType;
import mekanism.client.gui.element.tab.GuiEnergyTab;
import mekanism.client.gui.element.tab.GuiWarningTab;
import mekanism.common.inventory.container.slot.SlotOverlay;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.Nullable;

/**
 * 魔源附魔室的屏幕。
 *
 * <p>版面取自定稿设计图（{@code art/source-enchanting-room/}，坐标表见同目录 {@code 界面坐标.md}）：
 * 左栏一条竖向魔源条、额外槽（黄框）魔源输入槽与 DUMP；中部 2 行 × 4 列红格 → 输入2（暗橙）reagent → 右向进度箭头 →
 * 蓝框输出；右栏绿框能量槽与右边缘能量条；底部玩家背包。</p>
 *
 * <p>槽底全部手工摆放（{@code dynamicSlots} 保持关闭）：锁定框等覆盖层需要与槽位坐标精确对应，
 * 所以统一走 {@link GuiSlot}。</p>
 */
public class SourceEnchantingRoomScreen
        extends AbstractMekarsConfigurableScreen<SourceEnchantingRoomTile, SourceEnchantingRoomContainer> {

    // ------------------------------------------------------------------
    // 布局常量：与 SourceEnchantingRoomTile 的槽位坐标、容器的背包偏移成对维护
    // ------------------------------------------------------------------

    /** 面板尺寸。 */
    private static final int PANEL_WIDTH = 176;
    private static final int PANEL_HEIGHT = 197;

    /** 玩家背包：标签位置与容器里的偏移保持一致（首行 y=114，快捷栏 y=172）。 */
    private static final int INVENTORY_LABEL_X = 7;
    private static final int INVENTORY_LABEL_Y = 99;
    private static final int INVENTORY_X = 8;
    private static final int INVENTORY_Y = 114;

    /** 竖向魔源条。 */
    private static final int SOURCE_BAR_X = 7;
    private static final int SOURCE_BAR_Y = 20;
    private static final int SOURCE_BAR_WIDTH = 4;
    private static final int SOURCE_BAR_HEIGHT = 52;

    /** DUMP 按钮（清空魔源缓存）。 */
    private static final int DUMP_X = 15;
    private static final int DUMP_Y = 63;

    /** 右向进度箭头。 */
    private static final int PROGRESS_X = 72;
    private static final int PROGRESS_Y = 74;

    /** 右边缘竖直能量条。 */
    private static final int POWER_BAR_X = 164;
    private static final int POWER_BAR_Y = 20;

    /** 左侧栏单元锁定开关页签。 */
    @Nullable
    private GuiEnchantLockTab lockTab;
    /** 左侧栏强制堆叠档位页签。 */
    @Nullable
    private GuiEnchantStackTab stackTab;

    public SourceEnchantingRoomScreen(SourceEnchantingRoomContainer container, Inventory inventory, Component title) {
        super(container, inventory, title);
        this.imageWidth = PANEL_WIDTH;
        this.imageHeight = PANEL_HEIGHT;
        this.inventoryLabelX = INVENTORY_LABEL_X;
        this.inventoryLabelY = INVENTORY_LABEL_Y;
        this.titleLabelY = 5;
    }

    @Override
    protected void addGuiElements() {
        // 升级 / 安全 / 红石页签由基类添加
        super.addGuiElements();
        addRenderableWidget(new GuiVerticalPowerBar(this, tile.getEnergyContainer(), POWER_BAR_X, POWER_BAR_Y)
                .warning(MachineWarnings.STRIPE, MachineWarnings.flag(tile::getFlags, SourceEnchantingRoomTile.FLAG_NO_ENERGY)));
        addRenderableWidget(new GuiSourceBar(this, SOURCE_BAR_X, SOURCE_BAR_Y, SOURCE_BAR_WIDTH, SOURCE_BAR_HEIGHT,
                tile::getSource, tile::getSourceCapacity)
                .warning(MachineWarnings.STRIPE, MachineWarnings.flag(tile::getFlags, SourceEnchantingRoomTile.FLAG_MISSING_SOURCE)));
        addRenderableWidget(new GuiDumpButton<>(this, tile, DUMP_X, DUMP_Y));
        addRenderableWidget(new GuiEnergyTab(this, tile.getEnergyContainer(), tile::getLastUsage));
        this.lockTab = addRenderableWidget(new GuiEnchantLockTab(this, tile));
        this.stackTab = addRenderableWidget(new GuiEnchantStackTab(this, tile));
        addActiveSlotControls();
        addRenderableWidget(new RecipeProgress(() -> tile.getScaledProgress(0), ProgressType.RIGHT, this,
                PROGRESS_X, PROGRESS_Y, RecipeProgress.Page.ENCHANTING_ROOM));
        // 停机原因：右侧警告页签（含红石控制条件）
        addRenderableWidget(new GuiWarningTab(this,
                new GuiEnchantWarnings(tile::getFlags, MachineWarnings.redstoneBlocked(tile)), false));
        addMachineSlots();
        addPlayerInventorySlots(INVENTORY_X, INVENTORY_Y);
        addSourceConfigTabs();
    }

    /** 8 个红格 + reagent 槽（锁定开启暗橙框、关闭红框）+ 产物 + 额外槽魔源输入槽 + 能量槽，坐标全部取 BE 里的常量。 */
    private void addMachineSlots() {
        for (int y : SourceEnchantingRoomTile.RED_SLOT_YS) {
            for (int x : SourceEnchantingRoomTile.RED_SLOT_XS) {
                addSlotWidget(SlotType.INPUT, null, x, y);
            }
        }
        addReagentSlot(SourceEnchantingRoomTile.SLOT_REAGENT_X, SourceEnchantingRoomTile.SLOT_REAGENT_Y);
        addSlotWidget(SlotType.OUTPUT, null,
                SourceEnchantingRoomTile.SLOT_OUTPUT_X, SourceEnchantingRoomTile.SLOT_OUTPUT_Y);
        addSlotWidget(SlotType.EXTRA, null,
                SourceEnchantingRoomTile.SLOT_JAR_X, SourceEnchantingRoomTile.SLOT_JAR_Y);
        addSlotWidget(SlotType.POWER, SlotOverlay.POWER,
                SourceEnchantingRoomTile.SLOT_ENERGY_X, SourceEnchantingRoomTile.SLOT_ENERGY_Y);
    }

    /** 在原锁定标注位置放一套共享数量控件；锁定页签开启时控件自行隐藏。 */
    private void addActiveSlotControls() {
        int centerX = tile.unitFrameX(0) + tile.unitFrameWidth(0) / 2;
        int y = tile.unitFrameY(0) + tile.unitFrameHeight(0) + 2;
        int left = GuiEnchantSlotLayout.left(centerX);
        addRenderableWidget(new GuiEnchantSlotButton(this, left, y, tile, -1));
        addRenderableWidget(new GuiEnchantSlotCount(this, GuiEnchantSlotLayout.number(centerX), y, tile));
        addRenderableWidget(new GuiEnchantSlotButton(this, GuiEnchantSlotLayout.right(centerX), y, tile, 1));
    }

    /** reagent 槽底：锁定开启时输入2（暗橙）槽，关闭时红框输入槽。 */
    private void addReagentSlot(int slotX, int slotY) {
        addRenderableWidget(new GuiEnchantReagentSlot(this, slotX - 1, slotY - 1,
                () -> tile.isLockEnabled() ? SlotType.INPUT_2 : SlotType.INPUT));
    }

    @Override
    protected void drawPanelOverlays(GuiGraphics graphics) {
        if (!tile.isLockEnabled()) {
            for (int slot = 0; slot < SourceEnchantingRoomTile.RED_SLOT_COUNT; slot++) {
                if (!tile.isRedSlotActive(0, slot)) {
                    GuiEnchantSlotOverlay.render(graphics, tile.getRedSlotX(0, slot), tile.getRedSlotY(0, slot));
                }
            }
        }
        // 锁定框直接画在前景里：做成控件会吃掉覆盖区域的鼠标点击，槽位就点不动了
        for (int unit = 0; unit < tile.getUnitCount(); unit++) {
            if (tile.isUnitLocked(unit)) {
                GuiEnchantLockFrame.render(graphics, font,
                        tile.unitFrameX(unit), tile.unitFrameY(unit),
                        tile.unitFrameWidth(unit), tile.unitFrameHeight(unit));
            }
        }
    }
}
