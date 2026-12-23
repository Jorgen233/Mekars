package com.jorgen233.mekars.client.screen.imbuement;

import mekanism.client.gui.IGuiWrapper;
import mekanism.client.gui.element.GuiElement;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

/**
 * 配方网格格子的公共骨架：18×18 槽底、点击音与左键点击分发。
 *
 * <p>点击条件仍由子类决定：配方格只有存在配方条目时才可点击，清除格始终可点击；
 * 悬停提亮色也保留在各自子类。</p>
 */
abstract class AbstractRecipeCell extends GuiElement {

    /** 格子边长（物品 16×16 居中，四周各留 1px）。 */
    static final int SIZE = 18;
    /** Mek 自己的槽底贴图（18×18），与容器里的真实槽位同一张。 */
    private static final ResourceLocation SLOT_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("mekanism", "gui/slot/normal.png");

    private final IClickable onPress;

    protected AbstractRecipeCell(IGuiWrapper gui, int x, int y, IClickable onPress) {
        super(gui, x, y, SIZE, SIZE);
        this.onPress = onPress;
        this.clickSound = BUTTON_CLICK_SOUND;
    }

    /** 画 Mek 槽底（18×18）。 */
    protected void renderSlotBackground(@NotNull GuiGraphics guiGraphics) {
        guiGraphics.blit(SLOT_TEXTURE, relativeX, relativeY, 0.0F, 0.0F, SIZE, SIZE, SIZE, SIZE);
    }

    /** 当前是否接受点击；默认是，配方格按是否存在条目覆写。 */
    protected boolean isClickable() {
        return true;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0 || !isClickable() || !isMouseOver(mouseX, mouseY)) {
            return false;
        }
        playDownSound(minecraft.getSoundManager());
        return onPress.onClick(this, mouseX, mouseY);
    }
}
