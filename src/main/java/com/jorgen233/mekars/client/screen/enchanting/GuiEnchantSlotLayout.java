package com.jorgen233.mekars.client.screen.enchanting;

/** 共享数量控件的尺寸与相对位置；先按 36px 内宽居中排布，两侧箭头再各向外移 5px。 */
final class GuiEnchantSlotLayout {

    static final int BUTTON = 12;
    static final int NUMBER_WIDTH = 8;
    static final int GAP = 2;
    static final int WIDTH = BUTTON + GAP + NUMBER_WIDTH + GAP + BUTTON;
    static final int HEIGHT = 12;
    static final int ARROW_SPREAD = 5;

    static int left(int centerX) {
        return centerX - WIDTH / 2 - ARROW_SPREAD;
    }

    static int number(int centerX) {
        return centerX - NUMBER_WIDTH / 2;
    }

    static int right(int centerX) {
        return centerX + WIDTH / 2 - BUTTON + ARROW_SPREAD;
    }

    private GuiEnchantSlotLayout() {
    }
}
