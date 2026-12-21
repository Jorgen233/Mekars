package com.jorgen233.mekars.client;

import com.jorgen233.mekars.machine.enchanting.SourceEnchantingFactoryTile;
import com.jorgen233.mekars.machine.enchanting.SourceEnchantingRoomTile;
import com.jorgen233.mekars.menu.SourceEnchantingFactoryContainer;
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
import mekanism.common.inventory.container.slot.SlotOverlay;
import mekanism.common.inventory.warning.IWarningTracker;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * 魔源附魔工厂的屏幕：四档共用本类，坐标全部由 {@link SourceEnchantingFactoryTile} 按等级给出。
 *
 * <p>版面（{@code art/source-enchanting-factory/}，坐标表见同目录 {@code 界面坐标-工厂.md}）：
 * 每个单元一整列——4 行 × 2 列红格 → 输入2（暗橙）中心格 → 竖向箭头 → 蓝格，列距 48；左上绿框能量槽、
 * 右边缘竖直能量条、左下额外槽魔源输入槽、底部横向魔源条 + DUMP；底部玩家背包。</p>
 *
 * <p>槽底一律自己画（{@code dynamicSlots = false}），与单方块机器一致：只有这样锁定框与幽灵罐
 * 才能作为前景绘制、不吃掉槽位的鼠标点击。</p>
 */
public class SourceEnchantingFactoryScreen
        extends GuiMekanismTile<SourceEnchantingFactoryTile, SourceEnchantingFactoryContainer> {

    /** 每个单元红格的行数 / 列数（4 行 × 2 列 = 8 格）。 */
    private static final int GRID_ROWS = 4;
    private static final int GRID_COLS = 2;
    /** 竖向箭头在列内的 x 偏移（列宽 36、箭头宽 8，居中为 14，按版面定稿左移 1px）。 */
    private static final int ARROW_OFFSET_X = 13;
    /** 中心格 / 蓝格在列内的 x 偏移（槽宽 18 → 水平居中）。 */
    private static final int SLOT_OFFSET_X = 9;
    private static final int SLOT = 18;
    /** 快捷栏相对背包首行的偏移。 */
    private static final int HOTBAR_OFFSET = 58;
    /** 幽灵罐蒙层：z 必须比物品渲染的 150 高（方块类物品不吃 alpha）。 */
    private static final int GHOST_VEIL_Z = 200;
    private static final int GHOST_VEIL = 0x99606060;
    /** 12px 高按钮行，相对原锁定标注整体上移 2px；底边与 y=170 的魔源条之间留 1px。 */
    private static final int ACTIVE_SLOT_CONTROL_Y = SourceEnchantingFactoryTile.LOCK_LABEL_Y - 4;

    /** 左侧栏侧配置页签（带「魔源」页）；必须存字段，关窗时 Mek 通过它复活页签。 */
    @Nullable
    private GuiSourceSideConfigTab<SourceEnchantingFactoryTile> sideConfigTab;
    /** 左侧栏物流配置页签。 */
    @Nullable
    private GuiTransporterConfigTab<SourceEnchantingFactoryTile> transporterTab;
    /** 左侧栏单元锁定开关页签；一个开关控制本机全部单元。 */
    @Nullable
    private GuiEnchantLockTab lockTab;
    /** 左侧栏强制堆叠档位页签；一个档位控制本机全部单元。 */
    @Nullable
    private GuiEnchantStackTab stackTab;
    /** 幽灵罐用的 Ars 源罐物品（客户端侧缓存）。 */
    @Nullable
    private ItemStack jarGhost;

    public SourceEnchantingFactoryScreen(SourceEnchantingFactoryContainer container, Inventory inventory,
                                         Component title) {
        super(container, inventory, title);
        this.imageWidth = tile.panelWidth();
        this.imageHeight = SourceEnchantingFactoryTile.PANEL_HEIGHT;
        this.inventoryLabelX = tile.inventoryX() - 1;
        this.inventoryLabelY = SourceEnchantingFactoryTile.INVENTORY_LABEL_Y;
        this.titleLabelY = 4;
        this.dynamicSlots = false;
    }

    @Override
    protected void addGuiElements() {
        super.addGuiElements();
        // 左上能量槽已在槽位区画，这里挂它的竖直条（右边缘）
        addRenderableWidget(new GuiVerticalPowerBar(this, tile.getEnergyContainer(),
                tile.powerBarX(), SourceEnchantingFactoryTile.POWER_BAR_Y,
                SourceEnchantingFactoryTile.POWER_BAR_HEIGHT)
                .warning(MachineWarnings.STRIPE, MachineWarnings.flag(tile::getFlags, SourceEnchantingFactoryTile.FLAG_NO_ENERGY)));
        // 底部横向魔源条 + DUMP
        addRenderableWidget(new GuiSourceBar(this, SourceEnchantingFactoryTile.SOURCE_BAR_X,
                SourceEnchantingFactoryTile.SOURCE_BAR_Y, tile.sourceBarWidth(),
                SourceEnchantingFactoryTile.SOURCE_BAR_HEIGHT, tile::getSource, tile::getSourceCapacity, true)
                .warning(MachineWarnings.STRIPE, MachineWarnings.flag(tile::getFlags, SourceEnchantingFactoryTile.FLAG_MISSING_SOURCE)));
        addRenderableWidget(new GuiDumpButton<>(this, tile, tile.dumpX(), SourceEnchantingFactoryTile.DUMP_Y));
        addRenderableWidget(new GuiEnergyTab(this, tile.getEnergyContainer(), tile::getLastUsage));
        this.lockTab = addRenderableWidget(new GuiEnchantLockTab(this, tile));
        this.stackTab = addRenderableWidget(new GuiEnchantStackTab(this, tile));
        addActiveSlotControls();
        // 每个单元一支下行箭头
        for (int unit = 0; unit < tile.getUnitCount(); unit++) {
            final int index = unit;
            addRenderableWidget(new GuiProgress(() -> tile.getScaledProgress(index), ProgressType.DOWN, this,
                    SourceEnchantingFactoryTile.columnX(unit) + ARROW_OFFSET_X, SourceEnchantingFactoryTile.ARROW_Y));
        }
        // 停机原因：右侧警告页签（含红石控制条件）
        addRenderableWidget(new GuiWarningTab(this,
                new GuiEnchantWarnings(tile::getFlags, GuiEnchantWarnings.redstoneBlocked(tile)), false));
        addMachineSlots();
        addPlayerInventorySlots();
        this.sideConfigTab = addRenderableWidget(new GuiSourceSideConfigTab<>(this, tile, () -> this.sideConfigTab));
        this.transporterTab = addRenderableWidget(new GuiTransporterConfigTab<>(this, tile, () -> this.transporterTab));
    }

    /** 每列的 8 红格 + reagent 槽（锁定开启暗橙框、关闭红框）+ 蓝格，外加罐槽与能量槽。 */
    private void addMachineSlots() {
        for (int unit = 0; unit < tile.getUnitCount(); unit++) {
            int columnX = SourceEnchantingFactoryTile.columnX(unit);
            for (int row = 0; row < GRID_ROWS; row++) {
                for (int col = 0; col < GRID_COLS; col++) {
                    addSlotWidget(SlotType.INPUT, null, columnX + col * SLOT,
                            SourceEnchantingFactoryTile.GRID_Y + row * SLOT);
                }
            }
            addRenderableWidget(new GuiEnchantReagentSlot(this, columnX + SLOT_OFFSET_X - 1,
                    SourceEnchantingFactoryTile.REAGENT_Y - 1,
                    () -> tile.isLockEnabled() ? SlotType.INPUT_2 : SlotType.INPUT));
            addSlotWidget(SlotType.OUTPUT, null, columnX + SLOT_OFFSET_X, SourceEnchantingFactoryTile.OUTPUT_Y);
        }
        addSlotWidget(SlotType.EXTRA, null,
                SourceEnchantingFactoryTile.SLOT_JAR_X_FACTORY, SourceEnchantingFactoryTile.SLOT_JAR_Y_FACTORY);
        addSlotWidget(SlotType.POWER, SlotOverlay.POWER,
                SourceEnchantingFactoryTile.SLOT_ENERGY_X_FACTORY, SourceEnchantingFactoryTile.SLOT_ENERGY_Y_FACTORY);
    }

    /** 整机只保留中间单元的一套控件，读写整机唯一的共享数量。 */
    private void addActiveSlotControls() {
        int centerUnit = tile.getUnitCount() / 2;
        int centerX = SourceEnchantingFactoryTile.columnX(centerUnit)
                + SourceEnchantingFactoryTile.COL_WIDTH / 2;
        int left = GuiEnchantSlotLayout.left(centerX);
        addRenderableWidget(new GuiEnchantSlotButton(this, left, ACTIVE_SLOT_CONTROL_Y, tile, -1));
        addRenderableWidget(new GuiEnchantSlotCount(this, GuiEnchantSlotLayout.number(centerX),
                ACTIVE_SLOT_CONTROL_Y, tile));
        addRenderableWidget(new GuiEnchantSlotButton(this, GuiEnchantSlotLayout.right(centerX),
                ACTIVE_SLOT_CONTROL_Y, tile, 1));
    }

    /** 建一个槽底（槽底比物品坐标左上各多 1px）。 */
    private void addSlotWidget(SlotType type, @Nullable SlotOverlay overlay, int slotX, int slotY) {
        GuiSlot widget = new GuiSlot(type, this, slotX - 1, slotY - 1);
        if (overlay != null) {
            widget.with(overlay);
        }
        addRenderableWidget(widget);
    }

    /** 画玩家背包 3 行 + 快捷栏的槽底；坐标必须与容器的背包偏移一致（面板内居中）。 */
    private void addPlayerInventorySlots() {
        int inventoryX = tile.inventoryX();
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlotWidget(SlotType.NORMAL, null,
                        inventoryX + col * SLOT,
                        SourceEnchantingFactoryTile.INVENTORY_Y + row * SLOT);
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlotWidget(SlotType.NORMAL, null,
                    inventoryX + col * SLOT,
                    SourceEnchantingFactoryTile.INVENTORY_Y + HOTBAR_OFFSET);
        }
    }

    @Override
    protected void drawForegroundText(@NotNull GuiGraphics graphics, int mouseX, int mouseY) {
        renderTitleText(graphics);
        renderInventoryText(graphics);
        if (!tile.isLockEnabled()) {
            for (int unit = 0; unit < tile.getUnitCount(); unit++) {
                for (int slot = 0; slot < SourceEnchantingRoomTile.RED_SLOT_COUNT; slot++) {
                    if (!tile.isRedSlotActive(unit, slot)) {
                        GuiEnchantSlotOverlay.render(graphics,
                                tile.getRedSlotX(unit, slot), tile.getRedSlotY(unit, slot));
                    }
                }
            }
        }
        // 锁定框与幽灵罐直接画在前景里：做成控件会吃掉覆盖区域的鼠标点击，槽位就点不动了
        for (int unit = 0; unit < tile.getUnitCount(); unit++) {
            if (tile.isUnitLocked(unit)) {
                GuiEnchantLockFrame.render(graphics, font,
                        tile.unitFrameX(unit), tile.unitFrameY(unit),
                        tile.unitFrameWidth(unit), tile.unitFrameHeight(unit),
                        SourceEnchantingFactoryTile.LOCK_LABEL_Y);
            }
        }
        renderJarGhost(graphics);
        super.drawForegroundText(graphics, mouseX, mouseY);
    }

    /** 罐槽空着时画一只半透明的 Ars 源罐，提示这里可以放罐子。 */
    private void renderJarGhost(GuiGraphics graphics) {
        int x = SourceEnchantingFactoryTile.SLOT_JAR_X_FACTORY;
        int y = SourceEnchantingFactoryTile.SLOT_JAR_Y_FACTORY;
        if (!slotStack(x, y).isEmpty()) {
            return;
        }
        ItemStack ghost = jarGhost();
        if (ghost.isEmpty()) {
            return;
        }
        graphics.renderItem(ghost, x, y);
        // 蒙层对齐槽底（槽底画在物品坐标左上各 1px 处），否则会整体偏 (1,1)
        graphics.fill(x - 1, y - 1, x + SLOT - 1, y + SLOT - 1, GHOST_VEIL_Z, GHOST_VEIL);
    }

    private ItemStack jarGhost() {
        if (jarGhost == null) {
            jarGhost = new ItemStack(BuiltInRegistries.ITEM.get(
                    ResourceLocation.fromNamespaceAndPath("ars_nouveau", "source_jar")));
        }
        return jarGhost;
    }

    /** 按槽位坐标取菜单里的实际物品（找不到返回空栈）。 */
    private ItemStack slotStack(int x, int y) {
        for (Slot slot : menu.slots) {
            if (slot.x == x && slot.y == y) {
                return slot.getItem();
            }
        }
        return ItemStack.EMPTY;
    }

    /** 罐槽空着且鼠标停在上面时给出提示。 */
    @Override
    protected void renderTooltip(@NotNull GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderTooltip(graphics, mouseX, mouseY);
        int x = SourceEnchantingFactoryTile.SLOT_JAR_X_FACTORY;
        int y = SourceEnchantingFactoryTile.SLOT_JAR_Y_FACTORY;
        if (slotStack(x, y).isEmpty() && isHovering(x, y, SLOT, SLOT, mouseX, mouseY)) {
            graphics.renderTooltip(font, Component.translatable("mekars.enchant.jar_hint"), mouseX, mouseY);
        }
    }

    /** 警告页签由本类自己挂，不重复添加 Mek 自动生成的（否则同一屏两条红石警告）。 */
    @Override
    protected void addWarningTab(IWarningTracker warningTracker) {
        // 见方法注释
    }
}
