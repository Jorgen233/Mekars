package com.jorgen233.mekars.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;

/**
 * 配方选择层里的一个产物格子。
 *
 * <p>只负责绘制：格子底色、选中描边、物品图标；悬停提示只给物品名。</p>
 *
 * <p>刻意不继承 Mek 的界面元素、不实现任何配方查看器区域、也不对应容器槽位：
 * 悬停与点击都不会被配方查看器接管，因此不会出现"悬停 / 点击图标就跳到手册"的副作用。
 * 命中判定与点击由屏幕按同一套格子坐标处理。</p>
 */
final class PickerIcon {

    /** 格子边长（物品 16×16 居中，四周各留 1px）。 */
    static final int SIZE = 18;

    /** 选中为蓝色、未选中为灰色的底色；悬停时整体提亮。 */
    private static final int SELECTED_COLOR = 0xFF2F6FB5;
    private static final int UNSELECTED_COLOR = 0xFF8B8B8B;
    private static final int HOVER_OVERLAY = 0x40FFFFFF;

    private ItemStack stack = ItemStack.EMPTY;
    private int x;
    private int y;
    private boolean selected;
    private boolean hovered;

    /** 绑定本帧要画的物品、格子左上角与状态。 */
    void bind(ItemStack stack, int x, int y, boolean selected, boolean hovered) {
        this.stack = stack == null ? ItemStack.EMPTY : stack;
        this.x = x;
        this.y = y;
        this.selected = selected;
        this.hovered = hovered;
    }

    /** 格子坐标是否命中本图标。 */
    boolean isHovered(int mouseX, int mouseY) {
        return mouseX >= x && mouseX < x + SIZE && mouseY >= y && mouseY < y + SIZE;
    }

    /** 画格子与图标；tooltip 由屏幕在所有格子画完后统一调用 {@link #renderNameTooltip}。 */
    void render(GuiGraphics graphics) {
        graphics.fill(x, y, x + SIZE, y + SIZE, selected ? SELECTED_COLOR : UNSELECTED_COLOR);
        if (hovered) {
            graphics.fill(x, y, x + SIZE, y + SIZE, HOVER_OVERLAY);
        }
        if (!stack.isEmpty()) {
            graphics.renderItem(stack, x + 1, y + 1);
        }
    }

    /** 悬停提示：只显示物品名，不带数量、不带任何配方查看器信息。 */
    static void renderNameTooltip(GuiGraphics graphics, Font font, ItemStack stack, int mouseX, int mouseY) {
        if (stack.isEmpty()) {
            return;
        }
        graphics.renderTooltip(font, stack.getHoverName(), mouseX, mouseY);
    }
}