package com.jorgen233.mekars.client.jei;

import com.jorgen233.mekars.client.screen.AbstractMekarsTileScreen;
import com.jorgen233.mekars.client.screen.RecipeProgress;
import mezz.jei.api.gui.handlers.IGuiClickableArea;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import mezz.jei.api.recipe.RecipeType;
import net.minecraft.client.gui.components.events.GuiEventListener;

import java.util.Collection;
import java.util.List;

/**
 * 配方机器进度箭头的 JEI 点击区。
 *
 * <p>鼠标悬停在 {@link RecipeProgress} 上时由 JEI 显示「查看配方」，点击打开箭头所属的配方页。
 * 只注册在 JEI 侧，EMI 不参与跳转。</p>
 */
public class MekarsJeiGuiHandler implements IGuiContainerHandler<AbstractMekarsTileScreen<?, ?>> {

    @Override
    public Collection<IGuiClickableArea> getGuiClickableAreas(AbstractMekarsTileScreen<?, ?> screen,
                                                              double mouseX, double mouseY) {
        // JEI 传入的鼠标坐标相对 GUI 左上角，控件命中与 Mek 窗口判断都使用屏幕绝对坐标
        double absoluteX = mouseX + screen.getGuiLeft();
        double absoluteY = mouseY + screen.getGuiTop();
        if (screen.getWindowHovering(absoluteX, absoluteY) != null) {
            return List.of();
        }
        for (GuiEventListener child : screen.children()) {
            if (child instanceof RecipeProgress progress && progress.visible
                    && progress.isRecipeViewerAreaActive() && progress.isMouseOver(absoluteX, absoluteY)) {
                return List.of(IGuiClickableArea.createBasic(
                        progress.getRelativeX(), progress.getRelativeY(),
                        progress.getWidth(), progress.getHeight(),
                        recipeType(progress.page())));
            }
        }
        return List.of();
    }

    private static RecipeType<?> recipeType(RecipeProgress.Page page) {
        return switch (page) {
            case IMBUEMENT -> ImbuementRecipeCategory.TYPE;
            case SOURCE_CONVERSION -> SourceConversionRecipeCategory.TYPE;
            case ENCHANTING_ROOM -> SourceEnchantingRecipeCategory.TYPE;
        };
    }
}
