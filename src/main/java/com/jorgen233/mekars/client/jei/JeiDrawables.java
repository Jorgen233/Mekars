package com.jorgen233.mekars.client.jei;

import com.jorgen233.mekars.client.recipeviewer.RecipeViewerDrawables;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.helpers.IGuiHelper;
import net.minecraft.resources.ResourceLocation;

/**
 * JEI 侧槽底贴图适配。
 */
final class JeiDrawables {

    /**
     * 取一张 18×18 的 Mek 槽贴图。
     *
     * <p>必须显式声明贴图尺寸：JEI 的 {@code createDrawable} 默认按 256×256 的图集算 UV，
     * 用在小图上只会采到左上角几个像素，拉伸后整格都变成描边色。</p>
     */
    static IDrawable slot(IGuiHelper helper, ResourceLocation texture) {
        return helper.drawableBuilder(texture, 0, 0, RecipeViewerDrawables.SLOT_SIZE, RecipeViewerDrawables.SLOT_SIZE)
                .setTextureSize(RecipeViewerDrawables.SLOT_SIZE, RecipeViewerDrawables.SLOT_SIZE)
                .build();
    }

    private JeiDrawables() {
    }
}
