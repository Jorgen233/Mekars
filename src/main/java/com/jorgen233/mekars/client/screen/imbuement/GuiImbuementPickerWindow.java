package com.jorgen233.mekars.client.screen.imbuement;

import com.jorgen233.mekars.client.data.ClientImbuementData;
import com.jorgen233.mekars.machine.imbuement.IImbuementRecipeHolder;
import com.jorgen233.mekars.network.SelectImbuementRecipePayload;
import com.jorgen233.mekars.network.SyncImbuementRecipesPayload;
import mekanism.client.gui.IGuiWrapper;
import mekanism.client.gui.element.button.MekanismImageButton;
import mekanism.client.gui.element.window.GuiWindow;
import mekanism.client.gui.tooltip.TooltipUtils;
import mekanism.common.inventory.container.SelectedWindowData;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/**
 * 灌注机的「选择配方」悬浮窗：Mek 原生窗口 + 自适应产物网格。
 *
 * <p>底板、阴影、关闭按钮、顶栏 18px 拖动、ESC 关窗全部由 {@link GuiWindow} 提供；
 * 本类只负责内容——把每一格做成窗口的子元素 {@link GuiRecipeCell}（子元素才不会被底板压住），
 * 再加一行翻页按钮与页码。</p>
 *
 * <p>窗口数据用 {@link SelectedWindowData#UNSPECIFIED}：Mek 的 {@code WindowType} 是枚举、无法扩展，
 * 而 UNSPECIFIED 不写客户端配置，所以位置记忆由本类的静态字段承担（相对面板左上角），代价是没有图钉。</p>
 *
 * <p>窗口尺寸只在打开时按「配方数 + 1」算一次：列数 4~8、行数 1~5；配方更多时用翻页，
 * 翻页可用格子的左右按钮，也可在窗口上滚轮。</p>
 *
 * <p>每页第一格固定是「清除配方」格：点它发空 id，服务端把基座退回、进度归零，
 * 机器回到无配方状态。因此 8 列 × 5 行的网格每页最多只放 39 条配方。</p>
 */
public class GuiImbuementPickerWindow extends GuiWindow {

    /** 单格边长与格距（= 18，格子紧挨）。 */
    private static final int CELL = AbstractRecipeCell.SIZE;
    /** 网格上限：8 列 × 5 行 = 每页 40 格（含第一格的「清除配方」）。 */
    private static final int MAX_COLUMNS = 8;
    private static final int MAX_ROWS = 5;
    /** 列数下限：少于 4 个配方时窗口会窄到装不下标题。 */
    private static final int MIN_COLUMNS = 4;
    /** 左右内边距：8 列时窗口正好 156 宽，与 Mek 侧配置窗口同宽。 */
    private static final int PADDING = 6;
    /** 标题行 y（与 Mek 其它窗口一致）。 */
    private static final int TITLE_Y = 6;
    /** 网格首行 y：让开标题与关闭按钮。 */
    private static final int GRID_Y = 20;
    /** 翻页行：与网格间隔 2px，行高 12（按钮 12×12）。 */
    private static final int PAGE_ROW_GAP = 2;
    private static final int PAGE_ROW_HEIGHT = 12;
    private static final int PAGE_BUTTON = 12;
    /** 首次打开时的相对位置（相对面板左上角）。 */
    private static final int DEFAULT_Y = 15;
    private static final int TEXT_COLOR = 0x404040;

    /** 上一次关闭时窗口相对面板的位置；{@code Integer.MIN_VALUE} = 未记录。 */
    private static int savedX = Integer.MIN_VALUE;
    private static int savedY = Integer.MIN_VALUE;

    private final IImbuementRecipeHolder tile;
    private final int columns;
    private final int rows;
    /** 每页格子数（含第一格的「清除配方」）。 */
    private final int capacity;
    /** 每页能放的配方数（= capacity - 1，8×5 时 39）。 */
    private final int recipeCapacity;

    private int page;
    @Nullable
    private MekanismImageButton previousPageButton;
    @Nullable
    private MekanismImageButton nextPageButton;

    /**
     * 打开窗口：尺寸按当前配方数量算，位置沿用上次（按面板矩形夹紧），没有记录时水平居中、贴靠面板顶部。
     */
    public static GuiImbuementPickerWindow open(IGuiWrapper gui, IImbuementRecipeHolder tile, SelectedWindowData windowData) {
        int count = ClientImbuementData.recipes().size();
        // 第一格固定给「清除配方」，所以按「配方数 + 1」算尺寸；格子不够再翻页
        int cells = Math.max(count + 1, MIN_COLUMNS);
        int columns = Mth.clamp(cells, MIN_COLUMNS, MAX_COLUMNS);
        int rows = Mth.clamp(ceilDiv(cells, columns), 1, MAX_ROWS);
        int capacity = columns * rows;
        boolean paged = ceilDiv(count, capacity - 1) > 1;
        int width = PADDING * 2 + columns * CELL;
        int height = GRID_Y + rows * CELL + (paged ? PAGE_ROW_GAP + PAGE_ROW_HEIGHT : 0) + PADDING;
        int x = savedX == Integer.MIN_VALUE
                ? (gui.getXSize() - width) / 2
                : Mth.clamp(savedX, 0, Math.max(0, gui.getXSize() - width));
        int y = savedY == Integer.MIN_VALUE
                ? DEFAULT_Y
                : Mth.clamp(savedY, 0, Math.max(0, gui.getYSize() - height));
        return new GuiImbuementPickerWindow(gui, x, y, width, height, columns, rows, tile, windowData);
    }

    private GuiImbuementPickerWindow(IGuiWrapper gui, int x, int y, int width, int height, int columns, int rows,
                                     IImbuementRecipeHolder tile, SelectedWindowData windowData) {
        super(gui, x, y, width, height, windowData);
        // 窗外点击放行：开着窗口还要能点面板、背包与其它页签
        this.interactionStrategy = InteractionStrategy.ALL;
        this.tile = tile;
        this.columns = columns;
        this.rows = rows;
        this.capacity = columns * rows;
        this.recipeCapacity = this.capacity - 1;
        for (int i = 0; i < this.capacity; i++) {
            int cellX = this.relativeX + PADDING + (i % columns) * CELL;
            int cellY = this.relativeY + GRID_Y + (i / columns) * CELL;
            if (i == 0) {
                // 每页首格：清除配方
                addChild(new GuiClearRecipeCell(gui, cellX, cellY,
                        (element, mouseX, mouseY) -> clear()));
            } else {
                final int slot = i - 1;
                addChild(new GuiRecipeCell(gui, cellX, cellY, () -> entryFor(slot), () -> isSelected(slot),
                        (element, mouseX, mouseY) -> select(slot)));
            }
        }
        int pageRowY = this.relativeY + pageRowY();
        MekanismImageButton previous = addChild(new MekanismImageButton(gui, this.relativeX + PADDING, pageRowY,
                PAGE_BUTTON, getButtonLocation("left"), (element, mouseX, mouseY) -> flipPage(-1)));
        previous.setTooltip(TooltipUtils.create(Component.translatable("mekars.gui.prev_page")));
        previous.visible = false;
        previous.active = false;
        this.previousPageButton = previous;
        MekanismImageButton next = addChild(new MekanismImageButton(gui, this.relativeX + this.width - PADDING - PAGE_BUTTON,
                pageRowY, PAGE_BUTTON, getButtonLocation("right"), (element, mouseX, mouseY) -> flipPage(1)));
        next.setTooltip(TooltipUtils.create(Component.translatable("mekars.gui.next_page")));
        next.visible = false;
        next.active = false;
        this.nextPageButton = next;
    }

    // ------------------------------------------------------------------
    // 内容
    // ------------------------------------------------------------------

    /** 当前页第 {@code slot} 个配方格（0 基，不含首格）对应的配方；代际对不上或超出列表返回 null。 */
    @Nullable
    private SyncImbuementRecipesPayload.RecipeEntry entryFor(int slot) {
        return ClientImbuementData.entry(tile.getCatalogGeneration(), page * recipeCapacity + slot);
    }

    /** 该格是否为当前选中的配方（代际对不上时一律不高亮）。 */
    private boolean isSelected(int slot) {
        return ClientImbuementData.generation() == tile.getCatalogGeneration()
                && page * recipeCapacity + slot == tile.getSelectedIndex();
    }

    /**
     * 发选择包；窗口**不关闭**，玩家可以接着点别的配方连续切换（关窗靠 ESC 或右上角叉）。
     * 服务端会校验并把旧配方的基座物品退回玩家。
     */
    private boolean select(int slot) {
        SyncImbuementRecipesPayload.RecipeEntry entry = entryFor(slot);
        if (entry == null) {
            return false;
        }
        PacketDistributor.sendToServer(new SelectImbuementRecipePayload(tile.getBlockPos(), Optional.of(entry.id())));
        return true;
    }

    /**
     * 清空选择：发空 id，服务端退基座、清进度，机器回到无配方状态。
     *
     * <p>与选配方一样**不关窗**，玩家可以立刻改选别的配方；输入槽里的原料留在原地
     * （无配方时输入本来就不设限）。</p>
     */
    private boolean clear() {
        PacketDistributor.sendToServer(new SelectImbuementRecipePayload(tile.getBlockPos(), Optional.empty()));
        return true;
    }

    private int pages() {
        return Math.max(1, ceilDiv(ClientImbuementData.recipes().size(), recipeCapacity));
    }

    private boolean flipPage(int delta) {
        int target = Mth.clamp(page + delta, 0, pages() - 1);
        if (target == page) {
            return false;
        }
        page = target;
        return true;
    }

    /** 翻页行相对窗口的 y。 */
    private int pageRowY() {
        return GRID_Y + rows * CELL + PAGE_ROW_GAP;
    }

    // ------------------------------------------------------------------
    // 渲染
    // ------------------------------------------------------------------

    @Override
    public void renderForeground(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        super.renderForeground(guiGraphics, mouseX, mouseY);
        drawTitleText(guiGraphics, Component.translatable("mekars.gui.select_recipe"), TITLE_Y);
        boolean paged = pages() > 1;
        if (previousPageButton != null) {
            previousPageButton.visible = paged;
            previousPageButton.active = paged;
        }
        if (nextPageButton != null) {
            nextPageButton.visible = paged;
            nextPageButton.active = paged;
        }
        if (!paged) {
            return;
        }
        Component label = Component.translatable("mekars.gui.page", page + 1, pages());
        int left = PADDING + PAGE_BUTTON + 2;
        int right = this.width - PADDING - PAGE_BUTTON - 2;
        int textX = this.relativeX + left + Math.max(0, (right - left - font().width(label)) / 2);
        guiGraphics.drawString(font(), label, textX, this.relativeY + pageRowY() + 2, TEXT_COLOR, false);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (scrollY != 0.0D && pages() > 1 && isMouseOver(mouseX, mouseY)) {
            flipPage(scrollY > 0.0D ? -1 : 1);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public void close() {
        // UNSPECIFIED 窗口不会被 Mek 记住位置，这里自己记（相对面板左上角）
        savedX = this.relativeX;
        savedY = this.relativeY;
        super.close();
    }

    private static int ceilDiv(int value, int divisor) {
        return divisor <= 0 ? 0 : (value + divisor - 1) / divisor;
    }
}