package com.jorgen233.mekars.client;

import mekanism.client.gui.IGuiWrapper;
import mekanism.client.gui.element.window.GuiWindow;
import mekanism.client.gui.tooltip.TooltipUtils;
import mekanism.common.inventory.container.SelectedWindowData;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/**
 * 调试机器的「测试」悬浮窗。
 *
 * <p>完全是 Mek 原生窗口：底板 {@code base.png}、阴影 {@code shadow.png} 九宫格、关闭按钮、顶栏 18px 内拖动、
 * ESC 关闭，全部由 {@link GuiWindow} 提供。本类只负责三件事：标题、一排单选图标按钮、记住上次位置。</p>
 *
 * <p>窗口数据用 {@link SelectedWindowData#UNSPECIFIED}：Mek 的 {@code WindowType} 是枚举、无法扩展，
 * 而 UNSPECIFIED 不写客户端配置，所以位置记忆由本类的静态字段承担（与配方选择面板同一套做法），
 * 代价是没有图钉。</p>
 *
 * <p>按钮没有任何功能：只有窗口内的一个下标，不发包、不改机器状态、不落盘。</p>
 */
public class GuiDebugWindow extends GuiWindow {

    /** 窗口尺寸：与 Mek 的侧配置窗口同宽，高度刚好装下标题 + 一行按钮。 */
    public static final int WIDTH = 156;
    public static final int HEIGHT = 56;

    /** 首次打开时的相对位置（相对面板左上角）。 */
    private static final int DEFAULT_Y = 15;
    /** 标题行 y。 */
    private static final int TITLE_Y = 6;
    /** 按钮行：4 个 14×14 图标、间距 4。 */
    private static final int BUTTON_SIZE = 14;
    private static final int BUTTON_GAP = 4;
    private static final int BUTTON_Y = 26;
    /** 图标素材名（{@code mekanism:gui/button/<name>.png}，均为 14×14），取物品配置窗口里的那几类开关按钮。 */
    private static final String[] BUTTON_ICONS = {"auto_eject", "auto_pull", "clear_sides", "reset"};

    /** 上一次关闭时窗口相对面板的位置；{@code Integer.MIN_VALUE} = 未记录。 */
    private static int savedX = Integer.MIN_VALUE;
    private static int savedY = Integer.MIN_VALUE;

    /** 当前高亮按钮下标；-1 = 无。 */
    private int selected = -1;

    /**
     * 打开窗口：沿用上次位置（按面板矩形夹紧），没有记录时水平居中、贴靠面板顶部。
     */
    public static GuiDebugWindow open(IGuiWrapper gui, SelectedWindowData windowData) {
        int maxX = Math.max(0, gui.getXSize() - WIDTH);
        int maxY = Math.max(0, gui.getYSize() - HEIGHT);
        int x = savedX == Integer.MIN_VALUE ? (gui.getXSize() - WIDTH) / 2 : Mth.clamp(savedX, 0, maxX);
        int y = savedY == Integer.MIN_VALUE ? DEFAULT_Y : Mth.clamp(savedY, 0, maxY);
        return new GuiDebugWindow(gui, x, y, windowData);
    }

    private GuiDebugWindow(IGuiWrapper gui, int x, int y, SelectedWindowData windowData) {
        super(gui, x, y, WIDTH, HEIGHT, windowData);
        // 窗外点击放行：调试时还要继续点面板、背包与其它页签
        this.interactionStrategy = InteractionStrategy.ALL;
        int rowWidth = BUTTON_ICONS.length * BUTTON_SIZE + (BUTTON_ICONS.length - 1) * BUTTON_GAP;
        int startX = (WIDTH - rowWidth) / 2;
        for (int i = 0; i < BUTTON_ICONS.length; i++) {
            final int index = i;
            SelectedIconButton button = addChild(new SelectedIconButton(
                    gui,
                    this.relativeX + startX + i * (BUTTON_SIZE + BUTTON_GAP),
                    this.relativeY + BUTTON_Y,
                    BUTTON_SIZE,
                    getButtonLocation(BUTTON_ICONS[i]),
                    () -> this.selected == index,
                    (element, mouseX, mouseY) -> onButtonPressed(index)));
            button.setTooltip(TooltipUtils.create(Component.translatable("mekars.gui.test_button", index + 1)));
        }
    }

    /** 单选：点未选中的按钮 → 只高亮它；再点当前高亮的那个 → 取消。任意时刻高亮数量 ≤ 1。 */
    private boolean onButtonPressed(int index) {
        this.selected = this.selected == index ? -1 : index;
        return true;
    }

    @Override
    public void renderForeground(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        super.renderForeground(guiGraphics, mouseX, mouseY);
        drawTitleText(guiGraphics, Component.translatable("mekars.gui.test_window"), TITLE_Y);
    }

    @Override
    public void close() {
        // UNSPECIFIED 窗口不会被 Mek 记住位置，这里自己记（相对面板左上角）
        savedX = this.relativeX;
        savedY = this.relativeY;
        super.close();
    }
}