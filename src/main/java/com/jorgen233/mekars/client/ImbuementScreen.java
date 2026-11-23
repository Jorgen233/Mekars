package com.jorgen233.mekars.client;

import com.jorgen233.mekars.MekArsMod;
import com.jorgen233.mekars.machine.imbuement.ImbuementMachineTile;
import com.jorgen233.mekars.menu.ImbuementMachineContainer;
import com.jorgen233.mekars.network.SelectImbuementRecipePayload;
import com.jorgen233.mekars.network.SyncImbuementRecipesPayload;
import mekanism.client.gui.GuiConfigurableTile;
import mekanism.client.gui.element.bar.GuiVerticalPowerBar;
import mekanism.client.gui.element.progress.GuiProgress;
import mekanism.client.gui.element.progress.ProgressType;
import mekanism.client.gui.element.slot.GuiSlot;
import mekanism.client.gui.element.slot.SlotType;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * 魔源灌注机的屏幕。
 *
 * <p>面板、页签（升级 / 红石 / 安全 / 侧配置）与升级窗口都来自 Mek 的 {@link GuiConfigurableTile}，
 * 本类只补机器专属的视觉：</p>
 * <ul>
 *   <li>左侧竖向能量条与自绘的魔源条（魔源不是 Mek 的能量容器，只能自己画）；</li>
 *   <li>主输入 → 输出之间的进度箭头；</li>
 *   <li>主输入与基座槽的半透明幽灵图标（提示当前配方要什么）；</li>
 *   <li>「选择配方」按钮 + 同屏配方选择层（可翻页）。</li>
 * </ul>
 *
 * <p>选择层不新开 Screen：新开 Screen 会关闭容器导致光标上的物品丢失。</p>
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

    /** 「选择配方」按钮。 */
    private static final int PICKER_BUTTON_X = 124;
    private static final int PICKER_BUTTON_Y = 20;
    private static final int PICKER_BUTTON_SIZE = 18;

    // ------------------------------------------------------------------
    // 选择窗口：自适应尺寸的产物网格，内容用窗口局部坐标绘制
    // ------------------------------------------------------------------

    /** 网格列数与最大行数：实际行列按当前页配方数量自适应。 */
    private static final int PICKER_MAX_COLUMNS = 8;
    private static final int PICKER_MAX_ROWS = 5;
    /** 格子边长（18 = 16 图标 + 四周 1px）与步距。 */
    private static final int PICKER_CELL = PickerIcon.SIZE;
    private static final int PICKER_STRIDE = PICKER_CELL;
    /** 窗口内边距与标题行高度。 */
    private static final int PICKER_PADDING = 6;
    private static final int PICKER_TITLE_HEIGHT = 12;
    /** 翻页行高度与箭头尺寸。 */
    private static final int PICKER_PAGE_ROW_HEIGHT = 12;
    private static final int PICKER_ARROW_SIZE = 10;
    /** 「选择配方」按钮的描边色。 */
    private static final int PICKER_BUTTON_BORDER_COLOR = 0xFF373737;
    /** 选择面板底板：深灰描边 + 浅灰底。 */
    private static final int PICKER_PLATE_BORDER_COLOR = 0xFF373737;
    private static final int PICKER_PLATE_FILL_COLOR = 0xFFC6C6C6;
    /** 上一次关闭时窗口的屏幕位置，重新打开时沿用（未开过则居中）。 */
    private static int pickerSavedX = Integer.MIN_VALUE;
    private static int pickerSavedY = Integer.MIN_VALUE;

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
    /** 全部槽底（机器 + 背包）：选择层打开时整体摘掉，避免下层槽位继续吃悬停。 */
    private final List<GuiSlot> slotWidgets = new ArrayList<>(2 + ImbuementMachineTile.PEDESTAL_MAX + 45);
    /** 选择层里的产物格子（只画图标 + 物品名提示）。 */
    private final PickerIcon pickerIcon = new PickerIcon();

    private boolean pickerOpen;
    private int pickerPage;
    /** 选择面板相对主面板左上角的位置（拖动后更新）。 */
    private int pickerRelX;
    private int pickerRelY;
    /** 拖动状态与按下时的抓取点偏移。 */
    private boolean pickerDragging;
    private double pickerDragOffsetX;
    private double pickerDragOffsetY;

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

    /** 建一个槽底并登记（槽底比物品坐标左上各多 1px）。 */
    private GuiSlot addSlotWidget(int slotX, int slotY) {
        GuiSlot widget = new GuiSlot(SlotType.NORMAL, this, slotX - 1, slotY - 1);
        slotWidgets.add(widget);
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
        updateSlotWidgets();
        super.render(graphics, mouseX, mouseY, partialTick);
        renderSourceBar(graphics, mouseX, mouseY);
        renderGhosts(graphics);
        renderTexts(graphics);
        renderPickerButton(graphics);
        if (pickerOpen) {
            // 内容画在窗口底板之上，坐标全部用屏幕坐标，悬停提示与鼠标对齐
            renderPickerOverlay(graphics, mouseX, mouseY);
        }
    }

    /** 打开选择面板：位置相对主面板，尺寸按配方数量自适应。 */
    private void openPicker() {
        if (pickerOpen) {
            return;
        }
        pickerOpen = true;
        pickerPage = 0;
        int width = pickerWindowWidth();
        int height = pickerWindowHeight();
        int x = pickerSavedX == Integer.MIN_VALUE ? (PANEL_WIDTH - width) / 2 : pickerSavedX;
        int y = pickerSavedY == Integer.MIN_VALUE ? (PANEL_HEIGHT - height) / 2 : pickerSavedY;
        pickerRelX = Mth.clamp(x, 0, Math.max(0, PANEL_WIDTH - width));
        pickerRelY = Mth.clamp(y, 0, Math.max(0, PANEL_HEIGHT - height));
        MekArsMod.LOGGER.info("灌注配方选择面板打开：客户端缓存 {} 条配方", ClientImbuementData.recipes().size());
    }

    /** 关闭选择面板，并记住这次的位置供下次打开使用。 */
    private void closePicker() {
        if (!pickerOpen) {
            return;
        }
        pickerOpen = false;
        pickerDragging = false;
        pickerSavedX = pickerRelX;
        pickerSavedY = pickerRelY;
    }

    /**
     * 决定哪些槽底出现在渲染列表里。
     *
     * <p>选择层打开时全部摘掉：Mek 的槽底会把自己注册成配方查看器区域，
     * 留在下面就会被悬停接管（表现为"隔着遮罩还能跳到手册"）。</p>
     */
    private void updateSlotWidgets() {
        for (GuiSlot widget : slotWidgets) {
            setWidgetPresent(widget, true);
        }
        int pedestalCount = tile.getPedestalCount();
        for (int i = 0; i < pedestalSlots.size(); i++) {
            if (i >= pedestalCount) {
                // 第 N+1 个坑完全不存在：无边框、无空槽
                setWidgetPresent(pedestalSlots.get(i), false);
            }
        }
    }

    private void setWidgetPresent(GuiSlot widget, boolean present) {
        widget.visible = present;
        if (present) {
            if (!renderables.contains(widget)) {
                renderables.add(widget);
            }
        } else {
            renderables.remove(widget);
        }
    }

    /**
     * 选择层打开时不让下层容器槽位被悬停。
     *
     * <p>槽位一旦成为 hoveredSlot，下层物品的 tooltip 会盖在遮罩之上，
     * 配方查看器也会把悬停抢走。</p>
     */
    @Override
    protected Slot findSlot(double mouseX, double mouseY) {
        if (pickerOpen) {
            return null;
        }
        return super.findSlot(mouseX, mouseY);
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
        if (inside(mouseX, mouseY, x, y, BAR_WIDTH, BAR_HEIGHT)) {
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
        // 主输入幽灵
        if (slotStack(ImbuementMachineTile.SLOT_INPUT_X, ImbuementMachineTile.SLOT_INPUT_Y).isEmpty()) {
            renderGhost(graphics, ClientImbuementData.inputGhost(generation, index),
                    leftPos + ImbuementMachineTile.SLOT_INPUT_X, topPos + ImbuementMachineTile.SLOT_INPUT_Y);
        }
        // 基座幽灵：只画当前配方启用的、且槽内还是空的格子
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
     * 画一个半透明幽灵图标。
     *
     * <p>只画图标本身：计数与耐久条由 {@code renderItemDecorations} 单独绘制，这里不调用，
     * 因此不会跟着半透明。</p>
     *
     * <p>半透明靠顶点色调制实现，而 GUI 的绘制是攒批的：批次真正落盘时若颜色已复位，
     * 图标就会画成不透明。因此画之前先把已排队的绘制刷出去，画完再刷一次，最后复位颜色，
     * 后面的文字与图标不会被染成半透明。</p>
     */
    private void renderGhost(GuiGraphics graphics, ItemStack stack, int x, int y) {
        if (stack.isEmpty()) {
            return;
        }
        // 占位提示：正常绘制物品图标，并在右下角叠一个红色的 0 表示"这里需要 0 个/尚未放入"。
        // 物品图标的透明度受渲染批次限制不可靠，所以用计数标记表达占位语义。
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

    /** 「选择配方」按钮：显示当前产物，没有选中时显示按钮底纹。 */
    private void renderPickerButton(GuiGraphics graphics) {
        int x = leftPos + PICKER_BUTTON_X;
        int y = topPos + PICKER_BUTTON_Y;
        graphics.fill(x, y, x + PICKER_BUTTON_SIZE, y + PICKER_BUTTON_SIZE, PICKER_BUTTON_BORDER_COLOR);
        graphics.fill(x + 1, y + 1, x + PICKER_BUTTON_SIZE - 1, y + PICKER_BUTTON_SIZE - 1, 0xFF8B8B8B);
        SyncImbuementRecipesPayload.RecipeEntry entry =
                ClientImbuementData.entry(tile.getCatalogGeneration(), tile.getSelectedIndex());
        if (entry != null) {
            graphics.renderItem(entry.output(), x + 1, y + 1);
        }
    }

    // ------------------------------------------------------------------
    // 配方选择层
    // ------------------------------------------------------------------

    // 布局：容量按当前配方总数自适应，窗口尺寸刚好装下当前页的格子

    private int pickerColumns() {
        int count = ClientImbuementData.recipes().size();
        return Math.max(1, Math.min(PICKER_MAX_COLUMNS, count));
    }

    private int pickerRows() {
        int count = ClientImbuementData.recipes().size();
        int columns = pickerColumns();
        return Math.min(PICKER_MAX_ROWS, Math.max(1, (count + columns - 1) / columns));
    }

    private int pickerCapacity() {
        return pickerColumns() * pickerRows();
    }

    private int pickerPages() {
        int count = ClientImbuementData.recipes().size();
        return Math.max(1, (count + pickerCapacity() - 1) / pickerCapacity());
    }

    /** 窗口宽度：左右内边距 + 网格。 */
    int pickerWindowWidth() {
        return PICKER_PADDING * 2 + pickerColumns() * PICKER_STRIDE;
    }

    /** 窗口高度：内边距 + 标题行 + 网格（需要翻页时再加一行）。 */
    int pickerWindowHeight() {
        int height = PICKER_PADDING * 2 + PICKER_TITLE_HEIGHT + pickerRows() * PICKER_STRIDE;
        return pickerPages() > 1 ? height + PICKER_PAGE_ROW_HEIGHT : height;
    }

    /** 选择面板左上角（屏幕坐标）。 */
    private int pickerOriginX() {
        return leftPos + pickerRelX;
    }

    private int pickerOriginY() {
        return topPos + pickerRelY;
    }

    private int pickerGridX() {
        return pickerOriginX() + PICKER_PADDING;
    }

    private int pickerGridY() {
        return pickerOriginY() + PICKER_PADDING + PICKER_TITLE_HEIGHT;
    }

    private int pickerPageRowY() {
        return pickerGridY() + pickerRows() * PICKER_STRIDE;
    }

    /** 在屏幕坐标里画窗口内容（叠在窗口底板之上），悬停提示与鼠标严格对齐。 */
    private void renderPickerOverlay(GuiGraphics graphics, int mouseX, int mouseY) {
        // 底板与描边由屏幕自己绘制：与内容处于同一绘制批次，不会被任何浮层盖住
        int originX = pickerOriginX();
        int originY = pickerOriginY();
        int width = pickerWindowWidth();
        int height = pickerWindowHeight();
        graphics.fill(originX - 1, originY - 1, originX + width + 1, originY + height + 1,
                PICKER_PLATE_BORDER_COLOR);
        graphics.fill(originX, originY, originX + width, originY + height, PICKER_PLATE_FILL_COLOR);

        List<SyncImbuementRecipesPayload.RecipeEntry> entries = ClientImbuementData.recipes();
        int pages = pickerPages();
        pickerPage = Math.max(0, Math.min(pickerPage, pages - 1));
        int capacity = pickerCapacity();
        int start = pickerPage * capacity;
        int selected = tile.getSelectedIndex();
        boolean selectionValid = tile.getCatalogGeneration() == ClientImbuementData.generation();
        int hoveredIndex = hoveredEntry(mouseX, mouseY);

        int gridX = pickerGridX();
        int gridY = pickerGridY();
        graphics.drawString(this.font, Component.translatable("mekars.gui.select_recipe"),
                pickerOriginX() + PICKER_PADDING, pickerOriginY() + PICKER_PADDING, TEXT_COLOR, false);
        for (int i = 0; i < capacity; i++) {
            int entryIndex = start + i;
            if (entryIndex >= entries.size()) {
                break;
            }
            int col = i % pickerColumns();
            int row = i / pickerColumns();
            pickerIcon.bind(entries.get(entryIndex).output(), gridX + col * PICKER_STRIDE,
                    gridY + row * PICKER_STRIDE, selectionValid && entryIndex == selected,
                    entryIndex == hoveredIndex);
            pickerIcon.render(graphics);
        }

        if (pages > 1) {
            int pageRowY = pickerPageRowY();
            int gridWidth = pickerColumns() * PICKER_STRIDE;
            drawArrow(graphics, gridX, pageRowY + 1, false, pickerPage > 0);
            drawArrow(graphics, gridX + gridWidth - PICKER_ARROW_SIZE, pageRowY + 1, true,
                    pickerPage + 1 < pages);
            Component pageText = Component.translatable("mekars.gui.page", pickerPage + 1, pages);
            graphics.drawString(this.font, pageText,
                    gridX + (gridWidth - this.font.width(pageText)) / 2, pageRowY + 2, TEXT_COLOR, false);
        }

        if (hoveredIndex >= 0) {
            PickerIcon.renderNameTooltip(graphics, this.font, entries.get(hoveredIndex).output(), mouseX, mouseY);
        }
    }

    private void drawArrow(GuiGraphics graphics, int x, int y, boolean right, boolean enabled) {
        int color = enabled ? 0xFF404040 : 0xFF9A9A9A;
        graphics.fill(x, y, x + PICKER_ARROW_SIZE, y + PICKER_ARROW_SIZE, 0xFFB0B0B0);
        int midY = y + PICKER_ARROW_SIZE / 2 - 1;
        if (right) {
            graphics.fill(x + 3, y + 2, x + 5, y + PICKER_ARROW_SIZE - 2, color);
            graphics.fill(x + 5, midY, x + 7, midY + 2, color);
        } else {
            graphics.fill(x + PICKER_ARROW_SIZE - 5, y + 2, x + PICKER_ARROW_SIZE - 3,
                    y + PICKER_ARROW_SIZE - 2, color);
            graphics.fill(x + PICKER_ARROW_SIZE - 7, midY, x + PICKER_ARROW_SIZE - 5, midY + 2, color);
        }
    }

    /** 鼠标所在格子的配方下标（-1 = 不在格子上）。 */
    private int hoveredEntry(double mouseX, double mouseY) {
        double localX = mouseX - pickerGridX();
        double localY = mouseY - pickerGridY();
        if (localX < 0.0D || localY < 0.0D) {
            return -1;
        }
        int col = (int) (localX / PICKER_STRIDE);
        int row = (int) (localY / PICKER_STRIDE);
        if (col >= pickerColumns() || row >= pickerRows()) {
            return -1;
        }
        int index = pickerPage * pickerCapacity() + row * pickerColumns() + col;
        return index < ClientImbuementData.recipes().size() ? index : -1;
    }

    private boolean isOverArrow(double mouseX, double mouseY, boolean right) {
        int gridWidth = pickerColumns() * PICKER_STRIDE;
        int x = right ? pickerGridX() + gridWidth - PICKER_ARROW_SIZE : pickerGridX();
        return inside(mouseX, mouseY, x, pickerPageRowY() + 1, PICKER_ARROW_SIZE, PICKER_ARROW_SIZE);
    }

    private boolean isInsidePickerWindow(double mouseX, double mouseY) {
        return inside(mouseX, mouseY, pickerOriginX(), pickerOriginY(),
                pickerWindowWidth(), pickerWindowHeight());
    }

    /** 标题栏区域：只在这里按下才进入拖动，避免和格子点击冲突。 */
    private boolean isOverPickerTitle(double mouseX, double mouseY) {
        return inside(mouseX, mouseY, pickerOriginX(), pickerOriginY(), pickerWindowWidth(),
                PICKER_PADDING + PICKER_TITLE_HEIGHT);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (pickerOpen && pickerDragging) {
            int width = pickerWindowWidth();
            int height = pickerWindowHeight();
            int relX = (int) Math.round(mouseX - pickerDragOffsetX - leftPos);
            int relY = (int) Math.round(mouseY - pickerDragOffsetY - topPos);
            pickerRelX = Mth.clamp(relX, 0, Math.max(0, PANEL_WIDTH - width));
            pickerRelY = Mth.clamp(relY, 0, Math.max(0, PANEL_HEIGHT - height));
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (pickerDragging) {
            pickerDragging = false;
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    // ------------------------------------------------------------------
    // 交互
    // ------------------------------------------------------------------

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (pickerOpen) {
            boolean insideWindow = isInsidePickerWindow(mouseX, mouseY);
            if (insideWindow) {
                // 产物格子与翻页按钮是面板内的内容，优先处理
                int hovered = hoveredEntry(mouseX, mouseY);
                if (hovered >= 0) {
                    selectRecipe(ClientImbuementData.recipes().get(hovered).id());
                    closePicker();
                    return true;
                }
                if (isOverArrow(mouseX, mouseY, false) && pickerPage > 0) {
                    pickerPage--;
                    return true;
                }
                if (isOverArrow(mouseX, mouseY, true) && pickerPage + 1 < pickerPages()) {
                    pickerPage++;
                    return true;
                }
                // 标题栏拖动
                if (isOverPickerTitle(mouseX, mouseY)) {
                    pickerDragging = true;
                    pickerDragOffsetX = mouseX - pickerOriginX();
                    pickerDragOffsetY = mouseY - pickerOriginY();
                    return true;
                }
                return true;
            }
            // 面板外的点击交给主界面：背包等照常可操作，面板保持打开
            return super.mouseClicked(mouseX, mouseY, button);
        }
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT && isOverPickerButton(mouseX, mouseY)) {
            openPicker();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private boolean isOverPickerButton(double mouseX, double mouseY) {
        return inside(mouseX, mouseY, leftPos + PICKER_BUTTON_X, topPos + PICKER_BUTTON_Y,
                PICKER_BUTTON_SIZE, PICKER_BUTTON_SIZE);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (pickerOpen) {
            if (!isInsidePickerWindow(mouseX, mouseY)) {
                return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
            }
            if (scrollY > 0 && pickerPage > 0) {
                pickerPage--;
            } else if (scrollY < 0 && pickerPage + 1 < pickerPages()) {
                pickerPage++;
            }
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (pickerOpen && keyCode == GLFW.GLFW_KEY_ESCAPE) {
            closePicker();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    /** 把选中的配方 id 发给服务端（服务端做校验并退回旧配方的基座物品）。 */
    private void selectRecipe(ResourceLocation id) {
        PacketDistributor.sendToServer(new SelectImbuementRecipePayload(tile.getBlockPos(), Optional.of(id)));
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