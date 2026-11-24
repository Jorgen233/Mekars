package com.jorgen233.mekars.client;

import com.jorgen233.mekars.machine.imbuement.ImbuementMachineTile;
import com.jorgen233.mekars.menu.ImbuementMachineContainer;
import mekanism.client.gui.GuiConfigurableTile;
import mekanism.client.gui.element.bar.GuiVerticalPowerBar;
import mekanism.client.gui.element.progress.GuiProgress;
import mekanism.client.gui.element.progress.ProgressType;
import mekanism.client.gui.element.slot.GuiSlot;
import mekanism.client.gui.element.slot.SlotType;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * 魔源灌注机的屏幕。
 *
 * <p>面板、页签（侧配置 / 物流 / 升级 / 红石 / 安全）与升级窗口都来自 Mek 的 {@link GuiConfigurableTile}，
 * 本类只补机器专属的视觉：</p>
 * <ul>
 *   <li>竖向能量条与自绘的魔源条（魔源不是 Mek 的能量容器，只能自己画）；</li>
 *   <li>主输入 → 输出之间的进度箭头；</li>
 *   <li>主输入与基座槽的占位标记（提示当前配方要什么）；</li>
 *   <li>左侧栏的「选择配方」页签（产物画在页签内圈，配方网格是 Mek 悬浮窗，见
 *       {@link GuiImbuementTab} / {@link GuiImbuementPickerWindow}）。</li>
 * </ul>
 */
public class ImbuementScreen extends GuiConfigurableTile<ImbuementMachineTile, ImbuementMachineContainer> {

    // ------------------------------------------------------------------
    // 布局常量：与 ImbuementMachineTile 的槽位坐标、ImbuementMachineContainer 的背包偏移成对维护
    // ------------------------------------------------------------------

    /** 面板尺寸：比标准 176×166 高，为基座槽与三行状态文本留位置。 */
    private static final int PANEL_WIDTH = 176;
    private static final int PANEL_HEIGHT = 220;
    /** 玩家背包标题位置（背包首行在 y=132）。 */
    private static final int INVENTORY_LABEL_X = 8;
    private static final int INVENTORY_LABEL_Y = 120;

    /** 玩家背包坐标：必须与 ImbuementMachineContainer 的背包偏移保持一致。 */
    private static final int INVENTORY_X = 8;
    private static final int INVENTORY_Y = 132;
    private static final int HOTBAR_OFFSET = 58;

    /** 竖向能量条。 */
    private static final int POWER_BAR_X = 146;
    private static final int POWER_BAR_Y = 20;
    /** 自绘魔源条（能量条右侧）。 */
    private static final int SOURCE_BAR_X = 160;
    private static final int SOURCE_BAR_Y = 20;
    private static final int BAR_WIDTH = 12;
    private static final int BAR_HEIGHT = 52;

    /** 进度箭头。 */
    private static final int PROGRESS_X = 48;
    private static final int PROGRESS_Y = 22;

    /** 状态文本行（基座槽下方、背包标题上方）。 */
    private static final int TEXT_X = 8;
    private static final int ENERGY_TEXT_Y = 88;
    private static final int SOURCE_TEXT_Y = 98;
    private static final int STATUS_TEXT_Y = 108;
    private static final int TEXT_COLOR = 0x404040;

    /** 幽灵图标右下角的红色计数标记颜色。 */
    private static final int GHOST_MARK_COLOR = 0xFFFF3030;

    /** 基座槽的 GuiSlot（按配方基座数量切换可见性）。 */
    private final List<GuiSlot> pedestalSlots = new ArrayList<>(ImbuementMachineTile.PEDESTAL_MAX);
    /** 左侧栏「选择配方」页签；必须是字段，关窗时 Mek 会通过它把页签复活。 */
    private GuiImbuementTab pickerTab;

    public ImbuementScreen(ImbuementMachineContainer container, Inventory inventory, Component title) {
        super(container, inventory, title);
        this.imageWidth = PANEL_WIDTH;
        this.imageHeight = PANEL_HEIGHT;
        this.inventoryLabelX = INVENTORY_LABEL_X;
        this.inventoryLabelY = INVENTORY_LABEL_Y;
        // 槽底自己画：基座槽要按配方数量整格隐藏
        this.dynamicSlots = false;
    }

    @Override
    protected void addGuiElements() {
        super.addGuiElements();
        addRenderableWidget(new GuiVerticalPowerBar(this, tile.getEnergyContainer(), POWER_BAR_X, POWER_BAR_Y));
        addRenderableWidget(new GuiProgress(tile::getScaledProgress, ProgressType.SMALL_RIGHT, this, PROGRESS_X, PROGRESS_Y));
        addMachineSlots();
        this.pickerTab = addRenderableWidget(new GuiImbuementTab(this, this.tile, () -> this.pickerTab));
    }

    /** 按 BE 的槽位坐标补槽底；基座槽单独留存引用，供隐藏与幽灵图标使用。 */
    private void addMachineSlots() {
        addSlotWidget(ImbuementMachineTile.SLOT_INPUT_X, ImbuementMachineTile.SLOT_INPUT_Y);
        addSlotWidget(ImbuementMachineTile.SLOT_OUTPUT_X, ImbuementMachineTile.SLOT_OUTPUT_Y);
        for (int i = 0; i < ImbuementMachineTile.PEDESTAL_MAX; i++) {
            pedestalSlots.add(addSlotWidget(ImbuementMachineTile.pedestalX(i), ImbuementMachineTile.pedestalY(i)));
        }
        // 玩家背包与快捷栏：dynamicSlots=false 时由屏幕自己画，坐标必须与容器偏移一致
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlotWidget(INVENTORY_X + col * 18, INVENTORY_Y + row * 18);
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlotWidget(INVENTORY_X + col * 18, INVENTORY_Y + HOTBAR_OFFSET);
        }
    }

    /** 建一个槽底（槽底比物品坐标左上各多 1px）。 */
    private GuiSlot addSlotWidget(int slotX, int slotY) {
        GuiSlot widget = new GuiSlot(SlotType.NORMAL, this, slotX - 1, slotY - 1);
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
        renderSourceBar(graphics, mouseX, mouseY);
        renderGhosts(graphics);
        renderTexts(graphics);
    }

    /**
     * 基座槽只在「当前配方用得到的下标」上出现。
     *
     * <p>第 N+1 个坑完全不存在：无边框、无空槽，同时点击也由槽位自己的谓词挡住。</p>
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

    private void renderSourceBar(GuiGraphics graphics, int mouseX, int mouseY) {
        int x = leftPos + SOURCE_BAR_X;
        int y = topPos + SOURCE_BAR_Y;
        graphics.fill(x, y, x + BAR_WIDTH, y + BAR_HEIGHT, 0xFF373737);
        int capacity = Math.max(1, tile.getSourceCapacity());
        int filled = (int) Math.round(BAR_HEIGHT * Math.min(1.0D, tile.getSource() / (double) capacity));
        if (filled > 1) {
            graphics.fill(x + 1, y + BAR_HEIGHT - filled, x + BAR_WIDTH - 1, y + BAR_HEIGHT - 1, 0xFF8A4FD0);
        }
        // 有悬浮窗压在上面时不弹提示，避免隔着窗口看到下层 tooltip
        if (getWindowHovering(mouseX, mouseY) == null && inside(mouseX, mouseY, x, y, BAR_WIDTH, BAR_HEIGHT)) {
            graphics.renderTooltip(this.font,
                    Component.translatable("mekars.status.source_value", tile.getSource(), capacity),
                    mouseX, mouseY);
        }
    }

    private void renderGhosts(GuiGraphics graphics) {
        int generation = tile.getCatalogGeneration();
        int index = tile.getSelectedIndex();
        if (index < 0 || generation < 0) {
            return;
        }
        // 主输入占位标记
        if (slotStack(ImbuementMachineTile.SLOT_INPUT_X, ImbuementMachineTile.SLOT_INPUT_Y).isEmpty()) {
            renderGhost(graphics, ClientImbuementData.inputGhost(generation, index),
                    leftPos + ImbuementMachineTile.SLOT_INPUT_X, topPos + ImbuementMachineTile.SLOT_INPUT_Y);
        }
        // 基座占位标记：只画当前配方启用的、且槽内还是空的格子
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
     * 画一个占位标记：物品图标 + 右下角红色 0。
     *
     * <p>物品图标的半透明受渲染批次限制不可靠（改全局颜色对物品批次不一定生效），
     * 所以用计数标记表达「这里还需要放入」的语义，而不是给图标整体上透明度。</p>
     */
    private void renderGhost(GuiGraphics graphics, ItemStack stack, int x, int y) {
        if (stack.isEmpty()) {
            return;
        }
        graphics.renderItem(stack, x, y);
        graphics.drawString(this.font, "0", x + 11, y + 9, GHOST_MARK_COLOR, true);
    }

    private void renderTexts(GuiGraphics graphics) {
        graphics.drawString(this.font,
                Component.translatable("mekars.status.energy",
                        tile.getEnergyContainer().getEnergy(), tile.getEnergyContainer().getMaxEnergy()),
                leftPos + TEXT_X, topPos + ENERGY_TEXT_Y, TEXT_COLOR, false);
        graphics.drawString(this.font,
                Component.translatable("mekars.status.source_value", tile.getSource(), tile.getSourceCapacity()),
                leftPos + TEXT_X, topPos + SOURCE_TEXT_Y, TEXT_COLOR, false);
        graphics.drawString(this.font, statusText(), leftPos + TEXT_X, topPos + STATUS_TEXT_Y, TEXT_COLOR, false);
    }

    /** 把状态位翻成一行提示文本。 */
    private Component statusText() {
        int flags = tile.getFlags();
        if ((flags & ImbuementMachineTile.FLAG_RUNNING) != 0) {
            return Component.translatable("mekars.status.imbuement.running",
                    (int) Math.round(tile.getScaledProgress() * 100.0D));
        }
        if ((flags & ImbuementMachineTile.FLAG_NO_RECIPE) != 0) {
            return Component.translatable("mekars.status.imbuement.no_recipe");
        }
        if ((flags & ImbuementMachineTile.FLAG_MISSING_INPUT) != 0) {
            return Component.translatable("mekars.status.imbuement.missing_input");
        }
        if ((flags & ImbuementMachineTile.FLAG_MISSING_PEDESTALS) != 0) {
            return Component.translatable("mekars.status.imbuement.missing_pedestals");
        }
        if ((flags & ImbuementMachineTile.FLAG_MISSING_SOURCE) != 0) {
            return Component.translatable("mekars.status.imbuement.missing_source");
        }
        if ((flags & ImbuementMachineTile.FLAG_OUTPUT_BLOCKED) != 0) {
            return Component.translatable("mekars.status.imbuement.output_blocked");
        }
        if ((flags & ImbuementMachineTile.FLAG_NO_ENERGY) != 0) {
            return Component.translatable("mekars.status.imbuement.no_energy");
        }
        return Component.translatable("mekars.status.idle");
    }

    // ------------------------------------------------------------------
    // 小工具
    // ------------------------------------------------------------------

    private static boolean inside(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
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