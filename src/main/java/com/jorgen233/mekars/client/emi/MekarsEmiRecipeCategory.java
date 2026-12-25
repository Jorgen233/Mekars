package com.jorgen233.mekars.client.emi;

import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.render.EmiRenderable;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/**
 * 本模组的 EMI 配方分类：标题复用与 JEI 相同的翻译键，而不是 EMI 默认的 {@code emi.category.*}。
 */
public class MekarsEmiRecipeCategory extends EmiRecipeCategory {

    private final String titleKey;

    public MekarsEmiRecipeCategory(ResourceLocation id, EmiRenderable icon, String titleKey) {
        super(id, icon);
        this.titleKey = titleKey;
    }

    @Override
    public Component getName() {
        return Component.translatable(titleKey);
    }
}
