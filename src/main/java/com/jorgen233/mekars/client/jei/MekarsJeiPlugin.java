package com.jorgen233.mekars.client.jei;

import com.jorgen233.mekars.MekArsMod;
import com.jorgen233.mekars.registry.ModBlocks;
import mekanism.common.registration.impl.BlockRegistryObject;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

/**
 * 本模组的 JEI 接入：只做一件事——给魔源灌注配一个自己的配方页，并让五台机器成为它的催化剂。
 *
 * <p>不把机器挂到 Ars Nouveau 的灌注类别下：那会和 Ars 灌注室混在一起，玩家分不清谁吃 Mek 电；
 * 同一批配方在 JEI 里出现两次是模组间的正常现象。</p>
 *
 * <p>JEI 未安装时本类不会被加载（{@code @JeiPlugin} 由 JEI 侧扫描），所以模组元数据里把它声明成可选依赖即可。</p>
 */
@JeiPlugin
public class MekarsJeiPlugin implements IModPlugin {

    private static final ResourceLocation UID =
            ResourceLocation.fromNamespaceAndPath(MekArsMod.MODID, "jei_plugin");

    @NotNull
    @Override
    public ResourceLocation getPluginUid() {
        return UID;
    }

    @Override
    public void registerCategories(@NotNull IRecipeCategoryRegistration registration) {
        registration.addRecipeCategories(
                new ImbuementRecipeCategory(registration.getJeiHelpers().getGuiHelper()));
    }

    @Override
    public void registerRecipes(@NotNull IRecipeRegistration registration) {
        registration.addRecipes(ImbuementRecipeCategory.TYPE, ImbuementJeiRecipes.collect());
    }

    @Override
    public void registerRecipeCatalysts(@NotNull IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.IMBUEMENT_MACHINE.get()), ImbuementRecipeCategory.TYPE);
        for (BlockRegistryObject<?, ?> factory : ModBlocks.getImbuementFactories()) {
            registration.addRecipeCatalyst(new ItemStack(factory.get()), ImbuementRecipeCategory.TYPE);
        }
    }
}