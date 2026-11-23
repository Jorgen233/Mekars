package com.jorgen233.mekars.client;

import com.jorgen233.mekars.machine.imbuement.ImbuementMachineTile;
import com.jorgen233.mekars.menu.ImbuementMachineContainer;
import com.jorgen233.mekars.network.SelectImbuementRecipePayload;
import com.jorgen233.mekars.network.SyncImbuementRecipesPayload;
import com.mojang.blaze3d.systems.RenderSystem;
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
 *   <li>「选择配方」按钮 + 同屏配方网格覆盖层（可翻页）。</li>
 * </ul>
 *
 * <p>覆盖层不新开 Screen：新开 Screen 会关闭容器导致光标上的物品丢失。</p>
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

    /** 配方网格覆盖层：8 列 × 5 行，格距 18。 */
    private static final int PICKER_X = 8;
    private static final int PICKER_Y = 16;
    private static final int PICKER_COLUMNS = 8;
    private static final int PICKER_ROWS = 5;
    private static final int PICKER_CELL = 18;
    private static final int PICKER_PER_PAGE = PICKER_COLUMNS * PICKER_ROWS;
    private static final int PICKER_PAGE_ROW_Y = 108;
    private static final int PICKER_ARROW_SIZE = 12;

    /** 状态文本行（基座槽下方、背包标题上方）。 */
    private static final int TEXT_X = 8;
    private static final int ENERGY_TEXT_Y = 88;
    private static final int SOURCE_TEXT_Y = 98;
    private static final int STATUS_TEXT_Y = 108;
    private static final int TEXT_COLOR = 0x404040;

    /** 基座槽的 GuiSlot（按配方基座数量切换可见性）。 */
    private final List<GuiSlot> pedestalSlots = new ArrayList<>(ImbuementMachineTile.PEDESTAL_MAX);

    private boolean pickerOpen;
    private int pickerPage;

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
        addRenderableWidget(new GuiSlot(SlotType.NORMAL, this,
                ImbuementMachineTile.SLOT_INPUT_X - 1, ImbuementMachineTile.SLOT_INPUT_Y - 1));
        addRenderableWidget(new GuiSlot(SlotType.NORMAL, this,
                ImbuementMachineTile.SLOT_OUTPUT_X - 1, ImbuementMachineTile.SLOT_OUTPUT_Y - 1));
        for (int i = 0; i < ImbuementMachineTile.PEDESTAL_MAX; i++) {
            GuiSlot guiSlot = new GuiSlot(SlotType.NORMAL, this,
                    ImbuementMachineTile.pedestalX(i) - 1, ImbuementMachineTile.pedestalY(i) - 1);
            pedestalSlots.add(guiSlot);
            addRenderableWidget(guiSlot);
        }
        // 玩家背包与快捷栏：dynamicSlots=false 时由屏幕自己画，坐标必须与容器偏移一致
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addRenderableWidget(new GuiSlot(SlotType.NORMAL, this,
                        INVENTORY_X + col * 18 - 1, INVENTORY_Y + row * 18 - 1));
            }
        }
        for (int col = 0; col < 9; col++) {
            addRenderableWidget(new GuiSlot(SlotType.NORMAL, this,
                    INVENTORY_X + col * 18 - 1, INVENTORY_Y + HOTBAR_OFFSET - 1));
        }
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
        updatePedestalVisibility();
        super.render(graphics, mouseX, mouseY, partialTick);
        renderSourceBar(graphics, mouseX, mouseY);
        renderGhosts(graphics);
        renderTexts(graphics);
        renderPickerButton(graphics);
        if (pickerOpen) {
            renderPicker(graphics, mouseX, mouseY);
        }
    }

    /** 基座槽数量 = 当前配方的基座数：超出的格子整格不绘制（无边框、无空槽）。 */
    private void updatePedestalVisibility() {
        int count = tile.getPedestalCount();
        for (int i = 0; i < pedestalSlots.size(); i++) {
            GuiSlot slot = pedestalSlots.get(i);
            boolean show = i < count;
            slot.visible = show;
            // visible 交给 GuiElement 自己判断；这里再从渲染列表里摘掉，确保"第 N+1 个坑完全不存在"
            if (show) {
                if (!renderables.contains(slot)) {
                    renderables.add(slot);
                }
            } else {
                renderables.remove(slot);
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

    private static void renderGhost(GuiGraphics graphics, ItemStack stack, int x, int y) {
        if (stack.isEmpty()) {
            return;
        }
        // 幽灵图标统一 alpha 0.5，与真实物品区分
        RenderSystem.enableBlend();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 0.5F);
        graphics.renderItem(stack, x, y);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.disableBlend();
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
        graphics.fill(x, y, x + PICKER_BUTTON_SIZE, y + PICKER_BUTTON_SIZE, 0xFF373737);
        graphics.fill(x + 1, y + 1, x + PICKER_BUTTON_SIZE - 1, y + PICKER_BUTTON_SIZE - 1, 0xFF8B8B8B);
        SyncImbuementRecipesPayload.RecipeEntry entry =
                ClientImbuementData.entry(tile.getCatalogGeneration(), tile.getSelectedIndex());
        if (entry != null) {
            graphics.renderItem(entry.output(), x + 1, y + 1);
        }
    }

    // ------------------------------------------------------------------
    // 配方网格覆盖层
    // ------------------------------------------------------------------

    private void renderPicker(GuiGraphics graphics, int mouseX, int mouseY) {
        int x0 = leftPos + PICKER_X;
        int y0 = topPos + PICKER_Y;
        int width = PICKER_COLUMNS * PICKER_CELL;
        int height = PICKER_ROWS * PICKER_CELL;
        graphics.fill(x0 - 2, y0 - 2, x0 + width + 2, y0 + height + 2 + 14, 0xFF1B1B1B);
        graphics.fill(x0 - 1, y0 - 1, x0 + width + 1, y0 + height + 1 + 14, 0xFFC6C6C6);

        List<SyncImbuementRecipesPayload.RecipeEntry> entries = ClientImbuementData.recipes();
        int pages = Math.max(1, (entries.size() + PICKER_PER_PAGE - 1) / PICKER_PER_PAGE);
        pickerPage = Math.max(0, Math.min(pickerPage, pages - 1));
        int start = pickerPage * PICKER_PER_PAGE;
        int selected = tile.getSelectedIndex();
        int generation = tile.getCatalogGeneration();

        for (int i = 0; i < PICKER_PER_PAGE; i++) {
            int entryIndex = start + i;
            if (entryIndex >= entries.size()) {
                break;
            }
            int col = i % PICKER_COLUMNS;
            int row = i / PICKER_COLUMNS;
            int cellX = x0 + col * PICKER_CELL;
            int cellY = y0 + row * PICKER_CELL;
            boolean hovered = inside(mouseX, mouseY, cellX, cellY, PICKER_CELL, PICKER_CELL);
            if (hovered) {
                graphics.fill(cellX, cellY, cellX + PICKER_CELL, cellY + PICKER_CELL, 0xFFD8D8D8);
            }
            boolean isSelected = generation == ClientImbuementData.generation() && entryIndex == selected;
            if (isSelected) {
                graphics.fill(cellX, cellY, cellX + PICKER_CELL, cellY + 1, 0xFF3B7A3B);
                graphics.fill(cellX, cellY + PICKER_CELL - 1, cellX + PICKER_CELL, cellY + PICKER_CELL, 0xFF3B7A3B);
                graphics.fill(cellX, cellY, cellX + 1, cellY + PICKER_CELL, 0xFF3B7A3B);
                graphics.fill(cellX + PICKER_CELL - 1, cellY, cellX + PICKER_CELL, cellY + PICKER_CELL, 0xFF3B7A3B);
            }
            graphics.renderItem(entries.get(entryIndex).output(), cellX + 1, cellY + 1);
        }

        // 翻页行
        int pageY = y0 + PICKER_PAGE_ROW_Y - PICKER_Y;
        drawArrow(graphics, x0, pageY, false, pages > 1 && pickerPage > 0);
        drawArrow(graphics, x0 + width - PICKER_ARROW_SIZE, pageY, true, pages > 1 && pickerPage < pages - 1);
        Component pageText = Component.translatable("mekars.gui.page", pickerPage + 1, pages);
        graphics.drawString(this.font, pageText, x0 + width / 2 - this.font.width(pageText) / 2, pageY + 2,
                0x404040, false);

        // 悬停物品的 tooltip
        int hovered = hoveredEntry(mouseX, mouseY);
        if (hovered >= 0) {
            graphics.renderTooltip(this.font, entries.get(hovered).output(), mouseX, mouseY);
        }
    }

    private void drawArrow(GuiGraphics graphics, int x, int y, boolean right, boolean enabled) {
        int color = enabled ? 0xFF404040 : 0xFF9A9A9A;
        graphics.fill(x, y, x + PICKER_ARROW_SIZE, y + PICKER_ARROW_SIZE, 0xFFB0B0B0);
        if (right) {
            graphics.fill(x + 3, y + 3, x + 5, y + PICKER_ARROW_SIZE - 3, color);
            graphics.fill(x + 5, y + 1 + PICKER_ARROW_SIZE / 2 - 1, x + 7, y + 1 + PICKER_ARROW_SIZE / 2 + 1, color);
        } else {
            graphics.fill(x + PICKER_ARROW_SIZE - 5, y + 3, x + PICKER_ARROW_SIZE - 3, y + PICKER_ARROW_SIZE - 3, color);
            graphics.fill(x + PICKER_ARROW_SIZE - 7, y + 1 + PICKER_ARROW_SIZE / 2 - 1,
                    x + PICKER_ARROW_SIZE - 5, y + 1 + PICKER_ARROW_SIZE / 2 + 1, color);
        }
    }

    /** 鼠标所在格子的配方下标（-1 = 不在格子上）。 */
    private int hoveredEntry(double mouseX, double mouseY) {
        int x0 = leftPos + PICKER_X;
        int y0 = topPos + PICKER_Y;
        int width = PICKER_COLUMNS * PICKER_CELL;
        int height = PICKER_ROWS * PICKER_CELL;
        if (!inside(mouseX, mouseY, x0, y0, width, height)) {
            return -1;
        }
        int col = (int) ((mouseX - x0) / PICKER_CELL);
        int row = (int) ((mouseY - y0) / PICKER_CELL);
        int index = pickerPage * PICKER_PER_PAGE + row * PICKER_COLUMNS + col;
        return index < ClientImbuementData.recipes().size() ? index : -1;
    }

    private int pageCount() {
        int size = ClientImbuementData.recipes().size();
        return Math.max(1, (size + PICKER_PER_PAGE - 1) / PICKER_PER_PAGE);
    }

    // ------------------------------------------------------------------
    // 交互
    // ------------------------------------------------------------------

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (pickerOpen) {
            if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
                pickerOpen = false;
                return true;
            }
            int hovered = hoveredEntry(mouseX, mouseY);
            if (hovered >= 0) {
                selectRecipe(ClientImbuementData.recipes().get(hovered).id());
                pickerOpen = false;
                return true;
            }
            int pageY = topPos + PICKER_PAGE_ROW_Y;
            int width = PICKER_COLUMNS * PICKER_CELL;
            if (inside(mouseX, mouseY, leftPos + PICKER_X, pageY, PICKER_ARROW_SIZE, PICKER_ARROW_SIZE)
                    && pickerPage > 0) {
                pickerPage--;
                return true;
            }
            if (inside(mouseX, mouseY, leftPos + PICKER_X + width - PICKER_ARROW_SIZE, pageY,
                    PICKER_ARROW_SIZE, PICKER_ARROW_SIZE) && pickerPage + 1 < pageCount()) {
                pickerPage++;
                return true;
            }
            // 覆盖层打开时吞掉所有点击，避免误触下层槽位
            return true;
        }
        if (inside(mouseX, mouseY, leftPos + PICKER_BUTTON_X, topPos + PICKER_BUTTON_Y,
                PICKER_BUTTON_SIZE, PICKER_BUTTON_SIZE)) {
            pickerOpen = true;
            pickerPage = 0;
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (pickerOpen) {
            if (scrollY > 0 && pickerPage > 0) {
                pickerPage--;
                return true;
            }
            if (scrollY < 0 && pickerPage + 1 < pageCount()) {
                pickerPage++;
                return true;
            }
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (pickerOpen && keyCode == GLFW.GLFW_KEY_ESCAPE) {
            pickerOpen = false;
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    /** 把选中的配方 id 发给服务端（服务端做校验并退回旧配方的基座物品）。 */
    private void selectRecipe(net.minecraft.resources.ResourceLocation id) {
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