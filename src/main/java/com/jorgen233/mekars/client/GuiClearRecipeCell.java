package com.jorgen233.mekars.client;

import mekanism.client.gui.IGuiWrapper;
import mekanism.client.gui.element.GuiElement;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

/**
 * 配方网格每页的第一格：「清除配方」。
 *
 * <p>图标直接取原版创造模式「删除物品」槽（粉底黑叉），贴在 Mek 的槽底上，
 * 与配方格同一套 18×18 几何，所以网格看起来还是一整块。</p>
 *
 * <p>点击只发空 id 的选择包：服务端退基座、清进度，机器回到无配方状态；
 * 窗口不关闭，可以立刻改选别的配方。</p>
 */
final class GuiClearRecipeCell extends GuiElement {

    /** Mek 自己的槽底贴图（18×18），与配方格、容器里的真实槽位同一张。 */
    private static final ResourceLocation SLOT_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("mekanism", "gui/slot/normal.png");

    /**
     * 原版创造模式「删除物品」槽所在的图集。
     *
     * <p>1.21.1 里它仍是 256×256 的老式整图（不是 sprite），所以按 UV 取一块。
     * 升级 Minecraft 版本时要重新核对下面的坐标。</p>
     */
    private static final ResourceLocation CREATIVE_SHEET =
            ResourceLocation.withDefaultNamespace("textures/gui/container/creative_inventory/tab_inventory.png");

    /** 粉底黑叉的内芯：图集 (173,112) 起 16×16（外圈斜角会带出一个背景灰角，所以只取内芯）。 */
    private static final int SPRITE_U = 173;
    private static final int SPRITE_V = 112;
    private static final int SPRITE_SIZE = 16;
    /** 图集边长。 */
    private static final int SHEET_SIZE = 256;

    /** 悬停提亮：比配方格的 0x80FFFFFF 淡，避免粉底被洗白、叉形看不清。 */
    private static final int HOVER_TINT = 0x40FFFFFF;

    private final IClickable onPress;

    GuiClearRecipeCell(IGuiWrapper gui, int x, int y, IClickable onPress) {
        super(gui, x, y, GuiRecipeCell.SIZE, GuiRecipeCell.SIZE);
        this.onPress = onPress;
        this.clickSound = BUTTON_CLICK_SOUND;
    }

    @Override
    public void renderWidget(@NotNull GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTicks) {
        guiGraphics.blit(SLOT_TEXTURE, relativeX, relativeY, 0.0F, 0.0F,
                GuiRecipeCell.SIZE, GuiRecipeCell.SIZE, GuiRecipeCell.SIZE, GuiRecipeCell.SIZE);
        guiGraphics.blit(CREATIVE_SHEET, relativeX + 1, relativeY + 1, (float) SPRITE_U, (float) SPRITE_V,
                SPRITE_SIZE, SPRITE_SIZE, SHEET_SIZE, SHEET_SIZE);
        if (isMouseOverCheckWindows(mouseX, mouseY)) {
            guiGraphics.fill(relativeX + 1, relativeY + 1,
                    relativeX + 1 + SPRITE_SIZE, relativeY + 1 + SPRITE_SIZE, HOVER_TINT);
        }
    }

    /** 整格都可以点：这里没有「空格子」的概念。 */
    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0 || !isMouseOver(mouseX, mouseY)) {
            return false;
        }
        playDownSound(minecraft.getSoundManager());
        return onPress.onClick(this, mouseX, mouseY);
    }

    /** 悬停提示只有一行；Mek 在最上层批次里调用本方法，坐标已是屏幕绝对坐标。 */
    @Override
    public void renderToolTip(@NotNull GuiGraphics guiGraphics, int mouseX, int mouseY) {
        guiGraphics.renderTooltip(font(), Component.translatable("mekars.gui.clear_recipe"), mouseX, mouseY);
    }
}
