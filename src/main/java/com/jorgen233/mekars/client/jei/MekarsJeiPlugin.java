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
 * 本模组的 JEI 接入：两个配方页——「魔源灌注」与「魔源转化」，各自把对应机器挂成催化剂。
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
                new ImbuementRecipeCategory(registration.getJeiHelpers().getGuiHelper()),
                new SourceConversionRecipeCategory(registration.getJeiHelpers().getGuiHelper()),
                new SourceEnchantingRecipeCategory(registration.getJeiHelpers().getGuiHelper()));
    }

    @Override
    public void registerRecipes(@NotNull IRecipeRegistration registration) {
        registration.addRecipes(ImbuementRecipeCategory.TYPE, ImbuementJeiRecipes.collect());
        registration.addRecipes(SourceConversionRecipeCategory.TYPE, SourceConversionJeiRecipes.collect());
        registration.addRecipes(SourceEnchantingRecipeCategory.TYPE, SourceEnchantingJeiRecipes.collect());
    }

    @Override
    public void registerRecipeCatalysts(@NotNull IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.IMBUEMENT_MACHINE.get()), ImbuementRecipeCategory.TYPE);
        for (BlockRegistryObject<?, ?> factory : ModBlocks.getImbuementFactories()) {
            registration.addRecipeCatalyst(new ItemStack(factory.get()), ImbuementRecipeCategory.TYPE);
        }
        // 魔源转化：单方块转化机与四档转化工厂都是它的催化剂
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.SOURCE_CONVERTER.get()), SourceConversionRecipeCategory.TYPE);
        for (BlockRegistryObject<?, ?> factory : ModBlocks.getSourceConverterFactories()) {
            registration.addRecipeCatalyst(new ItemStack(factory.get()), SourceConversionRecipeCategory.TYPE);
        }
        // 魔源附魔：单方块附魔室与四档附魔工厂都是它的催化剂
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.SOURCE_ENCHANTING_ROOM.get()),
                SourceEnchantingRecipeCategory.TYPE);
        for (BlockRegistryObject<?, ?> factory : ModBlocks.getSourceEnchantingFactories()) {
            registration.addRecipeCatalyst(new ItemStack(factory.get()), SourceEnchantingRecipeCategory.TYPE);
        }
    }
}