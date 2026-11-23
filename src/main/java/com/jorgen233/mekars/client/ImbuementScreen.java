package com.jorgen233.mekars.client;

import com.jorgen233.mekars.menu.ImbuementMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/**
 * 魔源灌注机主界面（PLAN-M2 §4）。
 *
 * <p><b>本轮（B）只做空壳</b>：一个纯色面板 + 右上角关闭按钮，保证右键能打开、能关闭、能看见 46 个槽位。
 * 完整布局（程序化槽坑、竖向能量/魔源条、进度箭头、幽灵图标、状态文本、"选择配方"按钮）
 * 由 C 按 PLAN-M2 §4.2 / §4.5 实现。</p>
 *
 * <p>三个必须保留的陷阱（写进注释防止 C 踩坑）：</p>
 * <ol>
 *   <li><b>不要覆写 {@code renderBackground}</b>：1.20.5+ 的默认实现包含"半透明压暗 + 调用 renderBg"，
 *       覆写且不调 super 会让面板整体消失。只实现 {@link #renderBg}。</li>
 *   <li><b>必须覆写 {@code renderSlot}</b>：槽坑由 {@code fill()} 画，默认实现会再叠一层原版槽底贴图。</li>
 *   <li><b>{@code fill(x1,y1,x2,y2,c)} 右下为开区间</b>：1px 描边用 {@code fill(x-1,y-1,x+17,y+17)}。</li>
 * </ol>
 */
public class ImbuementScreen extends AbstractContainerScreen<ImbuementMenu> {
    /** 面板尺寸（比原版 176×166 高，要放 8 个基座槽，PLAN-M2 §4.1）。 */
    private static final int PANEL_WIDTH = 184;
    private static final int PANEL_HEIGHT = 200;

    /** 关闭按钮尺寸与边距（仅骨架，C 会用真正的"选择配方"按钮替换布局）。 */
    private static final int CLOSE_SIZE = 12;
    private static final int CLOSE_MARGIN = 4;

    public ImbuementScreen(ImbuementMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = PANEL_WIDTH;
        this.imageHeight = PANEL_HEIGHT;
        // 与原版一致的标签位置：标题在顶部，背包标签在分隔线下方
        this.titleLabelX = 8;
        this.titleLabelY = 7;
        this.inventoryLabelX = 11;
        this.inventoryLabelY = 106;
    }

    /**
     * 程序化面板（无 GUI 背景 PNG）。
     *
     * <p>TODO(C, PLAN-M2 §4.2 / §4.5)：在这里按层序画槽坑、能量/魔源条、进度箭头、
     * 幽灵图标与"选择配方"按钮图标。</p>
     */
    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x0 = this.leftPos;
        int y0 = this.topPos;
        // 1px 黑边 + 深灰内衬（Mek 风），fill 右下为开区间
        graphics.fill(x0, y0, x0 + imageWidth, y0 + imageHeight, 0xFF101010);
        graphics.fill(x0 + 1, y0 + 1, x0 + imageWidth - 1, y0 + imageHeight - 1, 0xFF303030);
        // 内部更浅一层，避免整块死黑（C 会替换为完整分层绘制）
        graphics.fill(x0 + 4, y0 + 4, x0 + imageWidth - 4, y0 + imageHeight - 4, 0xFF252525);
        // 分隔线（背包区上方，PLAN-M2 §4.2：y=100）
        graphics.fill(x0 + 6, y0 + 100, x0 + imageWidth - 6, y0 + 101, 0xFF565656);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        // 关闭按钮（骨架用；正式布局由 C 换成"选择配方"按钮 + ESC）
        int x = closeButtonX();
        int y = closeButtonY();
        graphics.fill(x, y, x + CLOSE_SIZE, y + CLOSE_SIZE, 0xFF6E1B1B);
        graphics.fill(x + 1, y + 1, x + CLOSE_SIZE - 1, y + CLOSE_SIZE - 1, 0xFFB03A3A);
        graphics.drawString(this.font, "x", x + 4, y + 2, 0xFFFFFFFF, false);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int x = closeButtonX();
        int y = closeButtonY();
        if (mouseX >= x && mouseX < x + CLOSE_SIZE && mouseY >= y && mouseY < y + CLOSE_SIZE) {
            this.onClose();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private int closeButtonX() {
        return this.leftPos + imageWidth - CLOSE_SIZE - CLOSE_MARGIN;
    }

    private int closeButtonY() {
        return this.topPos + CLOSE_MARGIN;
    }
}