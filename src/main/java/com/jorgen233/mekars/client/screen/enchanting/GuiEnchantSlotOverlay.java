package com.jorgen233.mekars.client.screen.enchanting;

import mekanism.client.gui.element.GuiElement;
import net.minecraft.client.gui.GuiGraphics;

/** 停用红格上的半透明 Mek 黄黑斜条；只是前景绘制，不参与鼠标命中。 */
final class GuiEnchantSlotOverlay {

    private static final float WARNING_ALPHA = 0.6F;

    static void render(GuiGraphics guiGraphics, int x, int y) {
        guiGraphics.setColor(1.0F, 1.0F, 1.0F, WARNING_ALPHA);
        guiGraphics.blit(GuiElement.WARNING_TEXTURE, x, y, 0.0F, 0.0F, 16, 16, 256, 256);
        guiGraphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private GuiEnchantSlotOverlay() {
    }
}
