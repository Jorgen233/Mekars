package com.jorgen233.mekars.client;

import com.jorgen233.mekars.machine.imbuement.ImbuementMachineTile;
import com.jorgen233.mekars.menu.ImbuementMachineContainer;
import mekanism.client.gui.GuiConfigurableTile;
import mekanism.client.gui.element.GuiDumpButton;
import mekanism.client.gui.element.bar.GuiVerticalPowerBar;
import mekanism.client.gui.element.progress.GuiProgress;
import mekanism.client.gui.element.progress.ProgressType;
import mekanism.client.gui.element.slot.GuiSlot;
import mekanism.client.gui.element.slot.SlotType;
import mekanism.client.gui.element.tab.GuiWarningTab;
import mekanism.common.inventory.container.slot.SlotOverlay;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * 魔源灌注机的屏幕。
 *
 * <p>面板与槽位排列照 Mek 的冶金灌注机：左侧魔源条 + DUMP 按钮、黄色魔源槽、红色主输入、
 * 蓝色输出、绿色电力槽、中间进度箭头、右侧竖直能量条；底部一排是随配方数量出现的基座格。</p>
 *
 * <p>Mek 的页签（侧配置 / 物流 / 升级 / 安全 / 红石）与升级窗口由 {@link GuiConfigurableTile} 提供；
 * 机器自己的停机原因不再用底部文本行，改成右侧的警告页签。</p>
 */
public class ImbuementScreen extends GuiConfigurableTile<ImbuementMachineTile, ImbuementMachineContainer> {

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
    private static final int HOTBAR_OFFSET = 58;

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

    /** 基座占位图标上叠的蒙层：槽底灰 + 60% 不透明度，把图标压成「淡淡的占位」。 */
    private static final int GHOST_VEIL = 0x998B8B8B;
    /** 蒙层的 z：物品图标由 {@code GuiGraphics#renderItem} 画在 z=150，蒙层必须压在它上面。 */
    private static final int GHOST_VEIL_Z = 200;

    /** 基座格（按配方基座数量切换可见性）。 */
    private final List<GuiSlot> pedestalSlots = new ArrayList<>(ImbuementMachineTile.PEDESTAL_MAX);
    /** 左侧栏「选择配方」页签；必须是字段，关窗时 Mek 会通过它把页签复活。 */
    private GuiImbuementTab pickerTab;

    public ImbuementScreen(ImbuementMachineContainer container, Inventory inventory, Component title) {
        super(container, inventory, title);
        this.imageWidth = PANEL_WIDTH;
        this.imageHeight = PANEL_HEIGHT;
        this.inventoryLabelX = INVENTORY_LABEL_X;
        this.inventoryLabelY = INVENTORY_LABEL_Y;
        // 槽底自己画：基座格要按配方数量整格隐藏
        this.dynamicSlots = false;
    }

    @Override
    protected void addGuiElements() {
        super.addGuiElements();
        addRenderableWidget(new GuiVerticalPowerBar(this, tile.getEnergyContainer(), POWER_BAR_X, POWER_BAR_Y));
        addRenderableWidget(new GuiSourceBar(this, SOURCE_BAR_X, SOURCE_BAR_Y, SOURCE_BAR_WIDTH, SOURCE_BAR_HEIGHT,
                tile::getSource, tile::getSourceCapacity));
        addRenderableWidget(new GuiDumpButton<>(this, tile, DUMP_X, DUMP_Y));
        addRenderableWidget(new GuiProgress(tile::getScaledProgress, ProgressType.RIGHT, this, PROGRESS_X, PROGRESS_Y));
        // 停机原因：右侧警告页签
        addRenderableWidget(new GuiWarningTab(this, new GuiImbuementWarnings(tile::getFlags), false));
        addMachineSlots();
        this.pickerTab = addRenderableWidget(new GuiImbuementTab(this, this.tile, () -> this.pickerTab));
    }

    /** 按 BE 的槽位坐标补槽底，颜色由 {@link SlotType} 决定。 */
    private void addMachineSlots() {
        addSlotWidget(SlotType.EXTRA, null, ImbuementMachineTile.SLOT_SOURCE_X, ImbuementMachineTile.SLOT_SOURCE_Y);
        addSlotWidget(SlotType.INPUT, null, ImbuementMachineTile.SLOT_INPUT_X, ImbuementMachineTile.SLOT_INPUT_Y);
        addSlotWidget(SlotType.OUTPUT, null, ImbuementMachineTile.SLOT_OUTPUT_X, ImbuementMachineTile.SLOT_OUTPUT_Y);
        addSlotWidget(SlotType.POWER, SlotOverlay.POWER,
                ImbuementMachineTile.SLOT_ENERGY_X, ImbuementMachineTile.SLOT_ENERGY_Y);
        for (int i = 0; i < ImbuementMachineTile.PEDESTAL_MAX; i++) {
            pedestalSlots.add(addSlotWidget(SlotType.NORMAL, null,
                    ImbuementMachineTile.pedestalX(i), ImbuementMachineTile.pedestalY(i)));
        }
        // 玩家背包与快捷栏：dynamicSlots=false 时由屏幕自己画，坐标必须与容器偏移一致
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlotWidget(SlotType.NORMAL, null, INVENTORY_X + col * 18, INVENTORY_Y + row * 18);
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlotWidget(SlotType.NORMAL, null, INVENTORY_X + col * 18, INVENTORY_Y + HOTBAR_OFFSET);
        }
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

    // ------------------------------------------------------------------
    // 前景
    // ------------------------------------------------------------------

    @Override
    protected void drawForegroundText(GuiGraphics graphics, int mouseX, int mouseY) {
        renderTitleText(graphics);
        renderInventoryText(graphics);
        super.drawForegroundText(graphics, mouseX, mouseY);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        updatePedestalSlots();
        super.render(graphics, mouseX, mouseY, partialTick);
        renderGhosts(graphics);
    }

    /**
     * 基座槽只在「当前配方用得到的下标」上出现。
     *
     * <p>第 N+1 个坑完全不存在：无边框、无空槽；点击与悬停高亮另由
     * {@link #findSlot(double, double)} / {@link #isMouseOverSlot(Slot, double, double)} 挡住。</p>
     */
    private void updatePedestalSlots() {
        int pedestalCount = tile.getPedestalCount();
        for (int i = 0; i < pedestalSlots.size(); i++) {
            GuiSlot widget = pedestalSlots.get(i);
            boolean present = i < pedestalCount;
            widget.visible = present;
            if (present) {
                if (!renderables.contains(widget)) {
                    renderables.add(widget);
                }
            } else {
                renderables.remove(widget);
            }
        }
    }

    /**
     * 未启用的基座槽在容器里依然存在，必须在命中判定上排除，
     * 否则鼠标扫过那些位置仍会高亮、也还能点进去。
     */
    private boolean isHiddenPedestal(@Nullable Slot slot) {
        if (slot == null) {
            return false;
        }
        int pedestalCount = tile.getPedestalCount();
        for (int i = pedestalCount; i < ImbuementMachineTile.PEDESTAL_MAX; i++) {
            if (slot.x == ImbuementMachineTile.pedestalX(i) && slot.y == ImbuementMachineTile.pedestalY(i)) {
                return true;
            }
        }
        return false;
    }

    @Nullable
    @Override
    protected Slot findSlot(double mouseX, double mouseY) {
        Slot slot = super.findSlot(mouseX, mouseY);
        return isHiddenPedestal(slot) ? null : slot;
    }

    @Override
    protected boolean isMouseOverSlot(@NotNull Slot slot, double mouseX, double mouseY) {
        return !isHiddenPedestal(slot) && super.isMouseOverSlot(slot, mouseX, mouseY);
    }

    // ------------------------------------------------------------------
    // 占位图标
    // ------------------------------------------------------------------

    private void renderGhosts(GuiGraphics graphics) {
        int generation = tile.getCatalogGeneration();
        int index = tile.getSelectedIndex();
        if (index < 0 || generation < 0) {
            return;
        }
        List<ItemStack> ghosts = ClientImbuementData.pedestalGhosts(generation, index);
        int count = Math.min(tile.getPedestalCount(), ghosts.size());
        for (int i = 0; i < count; i++) {
            int x = ImbuementMachineTile.pedestalX(i);
            int y = ImbuementMachineTile.pedestalY(i);
            if (!slotStack(x, y).isEmpty()) {
                continue;
            }
            renderGhost(graphics, ghosts.get(i), leftPos + x, topPos + y);
        }
    }

    /**
     * 半透明地画一个占位物品。
     *
     * <p>不能直接给物品渲染上 alpha：方块类物品（雪块、火把这类有 3D 模型的）走的是不透明渲染类型，
     * shader 颜色里的 alpha 对它们无效。所以改成「正常画图标 + 叠一层半透明槽底灰色蒙层」：
     * 图标由 {@code renderItem} 画在 z=150 并自行 flush，蒙层必须用更高的 z 才能落在它上面。</p>
     */
    private void renderGhost(GuiGraphics graphics, ItemStack stack, int x, int y) {
        if (stack.isEmpty()) {
            return;
        }
        graphics.renderItem(stack, x, y);
        graphics.fill(x, y, x + 16, y + 16, GHOST_VEIL_Z, GHOST_VEIL);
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
}