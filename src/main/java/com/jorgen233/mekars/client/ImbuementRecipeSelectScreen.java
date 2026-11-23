package com.jorgen233.mekars.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * 灌注配方选择子界面（PLAN-M2 §4.4）。
 *
 * <p><b>本轮（B）只做空壳</b>：196×148 面板 + 标题 + 空列表提示 + 关闭按钮，保证能被打开、
 * 能关闭、不会崩。网格（9×5）、翻页、滚轮、tooltip、选中回传由 C 实现。</p>
 *
 * <p>尺寸与格子坐标见 PLAN-M2 §4.4：{@code 单元(c,r) = (8+20c, 26+20r)}，每页 45 个。</p>
 */
public class ImbuementRecipeSelectScreen extends Screen {
    /** 子界面尺寸（PLAN-M2 §4.4）。 */
    private static final int PANEL_WIDTH = 196;
    private static final int PANEL_HEIGHT = 148;

    private static final int CLOSE_SIZE = 12;

    public ImbuementRecipeSelectScreen() {
        super(Component.translatable("mekars.gui.recipe.title"));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        // 父类负责"半透明压暗"（不要自己覆写 renderBackground，见 PLAN-M2 §4.5 陷阱 1）
        super.render(graphics, mouseX, mouseY, partialTick);

        int x0 = (this.width - PANEL_WIDTH) / 2;
        int y0 = (this.height - PANEL_HEIGHT) / 2;

        // 面板：外框 + 内衬（纯色，无贴图）
        graphics.fill(x0, y0, x0 + PANEL_WIDTH, y0 + PANEL_HEIGHT, 0xFF101010);
        graphics.fill(x0 + 1, y0 + 1, x0 + PANEL_WIDTH - 1, y0 + PANEL_HEIGHT - 1, 0xFF303030);

        // 标题与空列表提示
        graphics.drawString(this.font, this.title, x0 + 8, y0 + 8, 0xFFE0E0E0, false);
        graphics.drawString(this.font, Component.translatable("mekars.gui.recipe.empty"),
                x0 + 8, y0 + 28, 0xFFA0A0A0, false);

        // 关闭按钮（骨架用；C 会替换为翻页/网格布局）
        int bx = x0 + PANEL_WIDTH - CLOSE_SIZE - 4;
        int by = y0 + 4;
        graphics.fill(bx, by, bx + CLOSE_SIZE, by + CLOSE_SIZE, 0xFF6E1B1B);
        graphics.fill(bx + 1, by + 1, bx + CLOSE_SIZE - 1, by + CLOSE_SIZE - 1, 0xFFB03A3A);
        graphics.drawString(this.font, "x", bx + 4, by + 2, 0xFFFFFFFF, false);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int x0 = (this.width - PANEL_WIDTH) / 2;
        int y0 = (this.height - PANEL_HEIGHT) / 2;
        int bx = x0 + PANEL_WIDTH - CLOSE_SIZE - 4;
        int by = y0 + 4;
        if (mouseX >= bx && mouseX < bx + CLOSE_SIZE && mouseY >= by && mouseY < by + CLOSE_SIZE) {
            this.onClose();
            return true;
        }
        // 右键返回（PLAN-M2 §4.4 交互）
        if (button == 1) {
            this.onClose();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean isPauseScreen() {
        // 与机器界面一致：不暂停单人游戏
        return false;
    }
}