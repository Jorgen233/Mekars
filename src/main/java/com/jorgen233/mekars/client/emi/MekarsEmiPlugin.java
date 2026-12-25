package com.jorgen233.mekars.client.emi;

import com.hollingsworth.arsnouveau.setup.registry.ItemsRegistry;
import com.jorgen233.mekars.MekArsMod;
import com.jorgen233.mekars.client.emi.recipe.ImbuementEmiRecipe;
import com.jorgen233.mekars.client.emi.recipe.SourceConversionEmiRecipe;
import com.jorgen233.mekars.client.emi.recipe.SourceEnchantingEmiRecipe;
import com.jorgen233.mekars.client.recipeviewer.ImbuementRecipeCollector;
import com.jorgen233.mekars.client.recipeviewer.ImbuementRecipeSnapshot;
import com.jorgen233.mekars.client.recipeviewer.SourceConversionRecipeCollector;
import com.jorgen233.mekars.client.recipeviewer.SourceConversionRecipeSnapshot;
import com.jorgen233.mekars.client.recipeviewer.SourceEnchantingRecipeCollector;
import com.jorgen233.mekars.client.recipeviewer.SourceEnchantingRecipeSnapshot;
import com.jorgen233.mekars.registry.ModBlocks;
import com.jorgen233.mekars.registry.ModItems;
import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiStack;
import mekanism.common.registration.impl.BlockRegistryObject;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * 本模组的 EMI 接入：「魔源灌注」「魔源提炼」「魔源附魔室」与「物品转化为魔源」。
 *
 * <p>类别 id、标题、配方数据与工作站清单都与 JEI 接入共用同一套共享层，保证两个查看器里看到的内容一致。
 * 能量化与交互细节按 EMI 的组件模型在各自配方类里绘制。</p>
 *
 * <p>EMI 未安装时本类不会被加载（{@code @EmiEntrypoint} 由 EMI 侧扫描），所以模组元数据里把它声明成可选依赖即可。</p>
 */
@EmiEntrypoint
public class MekarsEmiPlugin implements EmiPlugin {

    private static final ResourceLocation IMBUEMENT_ID = id("imbuement");
    private static final ResourceLocation SOURCE_CONVERSION_ID = id("source_conversion");
    private static final ResourceLocation DIRECT_CONVERSION_ID = id("chemical_conversion");
    private static final ResourceLocation ENCHANTING_ROOM_ID = id("enchanting_room");

    /** 与 Mek 原版模块一致：四件 MekaSuit 装备的物品名都是每个升级单元的搜索别名。 */
    private static final List<String> MEKASUIT_ALIASES = List.of(
            "item.mekanism.mekasuit_helmet",
            "item.mekanism.mekasuit_bodyarmor",
            "item.mekanism.mekasuit_pants",
            "item.mekanism.mekasuit_boots");

    private MekarsEmiRecipeCategory imbuement;
    private MekarsEmiRecipeCategory sourceConversion;
    private MekarsEmiRecipeCategory directConversion;
    private MekarsEmiRecipeCategory enchantingRoom;

    @Override
    public void register(EmiRegistry registry) {
        registerCategories(registry);
        registerWorkstations(registry);
        registerAliases(registry);
        registerRecipes(registry);
    }

    private void registerCategories(EmiRegistry registry) {
        imbuement = new MekarsEmiRecipeCategory(IMBUEMENT_ID,
                EmiStack.of(ModBlocks.IMBUEMENT_MACHINE.get()), "mekars.jei.imbuement");
        sourceConversion = new MekarsEmiRecipeCategory(SOURCE_CONVERSION_ID,
                EmiStack.of(ModBlocks.SOURCE_CONVERTER.get()), "mekars.jei.source_conversion");
        directConversion = new MekarsEmiRecipeCategory(DIRECT_CONVERSION_ID,
                EmiStack.of(ItemsRegistry.SOURCE_GEM.get()), "mekars.jei.item_to_source");
        enchantingRoom = new MekarsEmiRecipeCategory(ENCHANTING_ROOM_ID,
                EmiStack.of(ModBlocks.SOURCE_ENCHANTING_ROOM.get()), "mekars.jei.enchanting_room");
        registry.addCategory(imbuement);
        registry.addCategory(sourceConversion);
        registry.addCategory(directConversion);
        registry.addCategory(enchantingRoom);
    }

    private void registerWorkstations(EmiRegistry registry) {
        addWorkstation(registry, imbuement, ModBlocks.IMBUEMENT_MACHINE);
        for (BlockRegistryObject<?, ?> factory : ModBlocks.getImbuementFactories()) {
            addWorkstation(registry, imbuement, factory);
        }
        // 魔源提炼：单方块提炼机与四档提炼工厂都是它的工作站
        addWorkstation(registry, sourceConversion, ModBlocks.SOURCE_CONVERTER);
        for (BlockRegistryObject<?, ?> factory : ModBlocks.getSourceConverterFactories()) {
            addWorkstation(registry, sourceConversion, factory);
        }
        // 魔源附魔：单方块附魔室与四档附魔工厂都是它的工作站
        addWorkstation(registry, enchantingRoom, ModBlocks.SOURCE_ENCHANTING_ROOM);
        for (BlockRegistryObject<?, ?> factory : ModBlocks.getSourceEnchantingFactories()) {
            addWorkstation(registry, enchantingRoom, factory);
        }
        // 物品转化为魔源：五台单机都可直接放入这三件物品；灌注、提炼、模拟、附魔四族四档工厂一并挂上
        addWorkstation(registry, directConversion, ModBlocks.SOURCE_GENERATOR);
        addConversionWorkstations(registry, directConversion, ModBlocks.IMBUEMENT_MACHINE,
                ModBlocks.getImbuementFactories());
        addConversionWorkstations(registry, directConversion, ModBlocks.SOURCE_CONVERTER,
                ModBlocks.getSourceConverterFactories());
        addConversionWorkstations(registry, directConversion, ModBlocks.DRYGMY_SIMULATOR,
                ModBlocks.getDrygmyFactories());
        addConversionWorkstations(registry, directConversion, ModBlocks.SOURCE_ENCHANTING_ROOM,
                ModBlocks.getSourceEnchantingFactories());
    }

    private static void addConversionWorkstations(EmiRegistry registry, EmiRecipeCategory category,
                                                  BlockRegistryObject<?, ?> machine,
                                                  Iterable<BlockRegistryObject<?, ?>> factories) {
        addWorkstation(registry, category, machine);
        for (BlockRegistryObject<?, ?> factory : factories) {
            addWorkstation(registry, category, factory);
        }
    }

    private static void addWorkstation(EmiRegistry registry, EmiRecipeCategory category,
                                       BlockRegistryObject<?, ?> block) {
        registry.addWorkstation(category, EmiStack.of(block.get()));
    }

    private static void registerAliases(EmiRegistry registry) {
        addAliases(registry, ModItems.MANA_BOOST_UNIT.get());
        addAliases(registry, ModItems.MANA_REGEN_UNIT.get());
        addAliases(registry, ModItems.SPELL_FIBER_UNIT.get());
        addAliases(registry, ModItems.FIBER_UPGRADE_UNIT.get());
    }

    private static void addAliases(EmiRegistry registry, Item item) {
        EmiStack stack = EmiStack.of(item);
        for (String aliasKey : MEKASUIT_ALIASES) {
            registry.addAlias(stack, Component.translatable(aliasKey));
        }
    }

    private void registerRecipes(EmiRegistry registry) {
        RecipeManager recipeManager = registry.getRecipeManager();
        for (ImbuementRecipeSnapshot recipe : ImbuementRecipeCollector.collect(recipeManager)) {
            registry.addRecipe(new ImbuementEmiRecipe(imbuement,
                    EmiRecipeHelper.syntheticId("imbuement", recipe.id()), recipe));
        }
        for (SourceConversionRecipeSnapshot recipe : SourceConversionRecipeCollector.collect()) {
            if (validConversionInput(recipe)) {
                registry.addRecipe(new SourceConversionEmiRecipe(sourceConversion,
                        SourceConversionEmiRecipe.recipeId(recipe, false), recipe, false));
            }
        }
        for (SourceConversionRecipeSnapshot recipe : SourceConversionRecipeCollector.collectDirect()) {
            if (validConversionInput(recipe)) {
                registry.addRecipe(new SourceConversionEmiRecipe(directConversion,
                        SourceConversionEmiRecipe.recipeId(recipe, true), recipe, true));
            }
        }
        Level level = Minecraft.getInstance().level;
        for (SourceEnchantingRecipeSnapshot recipe : SourceEnchantingRecipeCollector.collect(level)) {
            registry.addRecipe(new SourceEnchantingEmiRecipe(enchantingRoom,
                    EmiRecipeHelper.syntheticId("enchanting_room", recipe.id()), recipe));
        }
    }

    private static boolean validConversionInput(SourceConversionRecipeSnapshot recipe) {
        return !recipe.inputs().isEmpty() && !recipe.inputs().getFirst().isEmpty();
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MekArsMod.MODID, path);
    }
}
