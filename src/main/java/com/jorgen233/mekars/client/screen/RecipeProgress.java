package com.jorgen233.mekars.client.screen;

import mekanism.client.gui.IGuiWrapper;
import mekanism.client.gui.element.progress.GuiProgress;
import mekanism.client.gui.element.progress.IProgressInfoHandler;
import mekanism.client.gui.element.progress.IProgressInfoHandler.IBooleanProgressInfoHandler;
import mekanism.client.gui.element.progress.ProgressType;

/**
 * 带配方页标识的进度箭头。
 *
 * <p>不直接引用 JEI 类：安装 JEI 时由 {@code MekarsJeiGuiHandler} 根据 {@link Page} 把箭头
 * 转成可点击区域，点击后打开对应配方页；未安装 JEI 或使用 EMI 时表现与普通
 * {@link GuiProgress} 一致。</p>
 */
public final class RecipeProgress extends GuiProgress {

    /** 进度箭头对应的配方页。 */
    public enum Page {
        IMBUEMENT,
        SOURCE_CONVERSION,
        ENCHANTING_ROOM
    }

    private final Page page;

    public RecipeProgress(IBooleanProgressInfoHandler handler, ProgressType type, IGuiWrapper gui,
                          int x, int y, Page page) {
        super(handler, type, gui, x, y);
        this.page = page;
    }

    public RecipeProgress(IProgressInfoHandler handler, ProgressType type, IGuiWrapper gui,
                          int x, int y, Page page) {
        super(handler, type, gui, x, y);
        this.page = page;
    }

    public Page page() {
        return page;
    }
}
