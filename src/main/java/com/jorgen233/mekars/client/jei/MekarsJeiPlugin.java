package com.jorgen233.mekars.client.jei;

import com.hollingsworth.arsnouveau.setup.registry.ItemsRegistry;
import com.jorgen233.mekars.MekArsMod;
import com.jorgen233.mekars.client.recipeviewer.ImbuementRecipeCollector;
import com.jorgen233.mekars.client.recipeviewer.SourceConversionRecipeCollector;
import com.jorgen233.mekars.client.recipeviewer.SourceEnchantingRecipeCollector;
import com.jorgen233.mekars.client.screen.AbstractMekarsTileScreen;
import com.jorgen233.mekars.registry.ModBlocks;
import com.jorgen233.mekars.registry.ModItems;
import mekanism.common.registration.impl.BlockRegistryObject;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IIngredientAliasRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * 本模组的 JEI 接入：「魔源灌注」「魔源提炼」「魔源附魔室」与「物品转化为魔源」。
 *
 * <p>「物品转化为魔源」复用 {@link com.jorgen233.mekars.machine.source.SourceSlot} 的整件折算判定，
 * 列出可直接折算的物品；魔源发电机、灌注机、提炼机、德格米模拟仓、魔源附魔室以及
 * 灌注/提炼/模拟/附魔四族的四档工厂都是它的催化剂。</p>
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

    /** 与 Mek 原版模块一致：四件 MekaSuit 装备的物品名都是每个升级单元的搜索别名。 */
    private static final List<String> MEKASUIT_ALIASES = List.of(
            "item.mekanism.mekasuit_helmet",
            "item.mekanism.mekasuit_bodyarmor",
            "item.mekanism.mekasuit_pants",
            "item.mekanism.mekasuit_boots");

    @NotNull
    @Override
    public ResourceLocation getPluginUid() {
        return UID;
    }

    @Override
    public void registerCategories(@NotNull IRecipeCategoryRegistration registration) {
        IGuiHelper guiHelper = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(
                new ImbuementRecipeCategory(guiHelper),
                new SourceConversionRecipeCategory(guiHelper, SourceConversionRecipeCategory.TYPE,
                        Component.translatable("mekars.jei.source_conversion"),
                        new ItemStack(ModBlocks.SOURCE_CONVERTER.get()), false),
                new SourceConversionRecipeCategory(guiHelper, SourceConversionRecipeCategory.DIRECT_TYPE,
                        Component.translatable("mekars.jei.item_to_source"),
                        new ItemStack(ItemsRegistry.SOURCE_GEM.get()), true),
                new SourceEnchantingRecipeCategory(guiHelper));
    }

    @Override
    public void registerGuiHandlers(@NotNull IGuiHandlerRegistration registration) {
        registration.addGenericGuiContainerHandler(AbstractMekarsTileScreen.class, new MekarsJeiGuiHandler());
    }

    @Override
    public void registerIngredientAliases(@NotNull IIngredientAliasRegistration registration) {
        registration.addAliases(ModItems.MANA_BOOST_UNIT.get(), MEKASUIT_ALIASES);
        registration.addAliases(ModItems.MANA_REGEN_UNIT.get(), MEKASUIT_ALIASES);
        registration.addAliases(ModItems.SPELL_FIBER_UNIT.get(), MEKASUIT_ALIASES);
        registration.addAliases(ModItems.FIBER_UPGRADE_UNIT.get(), MEKASUIT_ALIASES);
    }

    @Override
    public void registerRecipes(@NotNull IRecipeRegistration registration) {
        Level level = Minecraft.getInstance().level;
        RecipeManager recipeManager = level == null ? null : level.getRecipeManager();
        registration.addRecipes(ImbuementRecipeCategory.TYPE, ImbuementRecipeCollector.collect(recipeManager));
        registration.addRecipes(SourceConversionRecipeCategory.TYPE, SourceConversionRecipeCollector.collect());
        registration.addRecipes(SourceConversionRecipeCategory.DIRECT_TYPE,
                SourceConversionRecipeCollector.collectDirect());
        registration.addRecipes(SourceEnchantingRecipeCategory.TYPE, SourceEnchantingRecipeCollector.collect(level));
    }

    @Override
    public void registerRecipeCatalysts(@NotNull IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.IMBUEMENT_MACHINE.get()), ImbuementRecipeCategory.TYPE);
        for (BlockRegistryObject<?, ?> factory : ModBlocks.getImbuementFactories()) {
            registration.addRecipeCatalyst(new ItemStack(factory.get()), ImbuementRecipeCategory.TYPE);
        }
        // 魔源提炼：单方块提炼机与四档提炼工厂都是它的催化剂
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
        // 物品转化为魔源：五台单机都可直接放入这三件物品；灌注、提炼、模拟、附魔四族四档工厂一并挂上
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.SOURCE_GENERATOR.get()),
                SourceConversionRecipeCategory.DIRECT_TYPE);
        addConversionCatalysts(registration, ModBlocks.IMBUEMENT_MACHINE, ModBlocks.getImbuementFactories());
        addConversionCatalysts(registration, ModBlocks.SOURCE_CONVERTER, ModBlocks.getSourceConverterFactories());
        addConversionCatalysts(registration, ModBlocks.DRYGMY_SIMULATOR, ModBlocks.getDrygmyFactories());
        addConversionCatalysts(registration, ModBlocks.SOURCE_ENCHANTING_ROOM,
                ModBlocks.getSourceEnchantingFactories());
    }

    /** 给「物品转化为魔源」页挂一台单机和它对应的四档工厂。 */
    private static void addConversionCatalysts(IRecipeCatalystRegistration registration,
                                               BlockRegistryObject<?, ?> machine,
                                               Iterable<BlockRegistryObject<?, ?>> factories) {
        registration.addRecipeCatalyst(new ItemStack(machine.get()), SourceConversionRecipeCategory.DIRECT_TYPE);
        for (BlockRegistryObject<?, ?> factory : factories) {
            registration.addRecipeCatalyst(new ItemStack(factory.get()), SourceConversionRecipeCategory.DIRECT_TYPE);
        }
    }
}
