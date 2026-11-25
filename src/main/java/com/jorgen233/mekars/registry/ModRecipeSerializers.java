package com.jorgen233.mekars.registry;

import com.jorgen233.mekars.MekArsMod;
import com.jorgen233.mekars.recipe.ConverterUpgradeRecipe;
import com.jorgen233.mekars.recipe.ImbuementUpgradeRecipe;
import com.jorgen233.mekars.recipe.RelayUpgradeRecipe;
import com.jorgen233.mekars.recipe.SourceJarUpgradeRecipe;
import com.mojang.serialization.MapCodec;
import mekanism.common.recipe.WrappedShapedRecipe;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * 配方序列化器注册表。
 *
 * <p>两个「工作台升级」配方：{@code mekars:imbuement_upgrade}（灌注工厂）与
 * {@code mekars:converter_upgrade}（魔源转化工厂）。JSON 结构与普通 shaped 一致
 * （沿用 {@link RecipeSerializer#SHAPED_RECIPE} 的编解码器），只是合成时额外搬运机器状态，
 * 见 {@link ImbuementUpgradeRecipe} / {@link ConverterUpgradeRecipe} 与它们共同的基类
 * {@code AbstractMachineUpgradeRecipe}。此外还有两条只搬运内容物、不搬机器状态的升级链：
 * {@code mekars:source_jar_upgrade}（魔源罐）与 {@code mekars:relay_upgrade}（魔源中转器）。</p>
 */
public final class ModRecipeSerializers {

    /** 配方序列化器注册器。 */
    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, MekArsMod.MODID);

    /** 灌注工厂升级配方：{@code mekars:imbuement_upgrade}。 */
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<ImbuementUpgradeRecipe>> IMBUEMENT_UPGRADE =
            RECIPE_SERIALIZERS.register("imbuement_upgrade", () -> new RecipeSerializer<>() {
                private final MapCodec<ImbuementUpgradeRecipe> codec = RecipeSerializer.SHAPED_RECIPE.codec()
                        .xmap(ImbuementUpgradeRecipe::new, WrappedShapedRecipe::getInternal);
                private final StreamCodec<RegistryFriendlyByteBuf, ImbuementUpgradeRecipe> streamCodec = RecipeSerializer.SHAPED_RECIPE.streamCodec()
                        .map(ImbuementUpgradeRecipe::new, WrappedShapedRecipe::getInternal);

                @Override
                public MapCodec<ImbuementUpgradeRecipe> codec() {
                    return codec;
                }

                @Override
                public StreamCodec<RegistryFriendlyByteBuf, ImbuementUpgradeRecipe> streamCodec() {
                    return streamCodec;
                }
            });

    /** 魔源转化工厂升级配方：{@code mekars:converter_upgrade}。 */
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<ConverterUpgradeRecipe>> CONVERTER_UPGRADE =
            RECIPE_SERIALIZERS.register("converter_upgrade", () -> new RecipeSerializer<>() {
                private final MapCodec<ConverterUpgradeRecipe> codec = RecipeSerializer.SHAPED_RECIPE.codec()
                        .xmap(ConverterUpgradeRecipe::new, WrappedShapedRecipe::getInternal);
                private final StreamCodec<RegistryFriendlyByteBuf, ConverterUpgradeRecipe> streamCodec = RecipeSerializer.SHAPED_RECIPE.streamCodec()
                        .map(ConverterUpgradeRecipe::new, WrappedShapedRecipe::getInternal);

                @Override
                public MapCodec<ConverterUpgradeRecipe> codec() {
                    return codec;
                }

                @Override
                public StreamCodec<RegistryFriendlyByteBuf, ConverterUpgradeRecipe> streamCodec() {
                    return streamCodec;
                }
            });

    /** 魔源罐逐档升级配方：{@code mekars:source_jar_upgrade}，合成时保留中心罐的魔源储量。 */
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<SourceJarUpgradeRecipe>> SOURCE_JAR_UPGRADE =
            RECIPE_SERIALIZERS.register("source_jar_upgrade", () -> new RecipeSerializer<>() {
                private final MapCodec<SourceJarUpgradeRecipe> codec = RecipeSerializer.SHAPED_RECIPE.codec()
                        .xmap(SourceJarUpgradeRecipe::new, WrappedShapedRecipe::getInternal);
                private final StreamCodec<RegistryFriendlyByteBuf, SourceJarUpgradeRecipe> streamCodec = RecipeSerializer.SHAPED_RECIPE.streamCodec()
                        .map(SourceJarUpgradeRecipe::new, WrappedShapedRecipe::getInternal);

                @Override
                public MapCodec<SourceJarUpgradeRecipe> codec() {
                    return codec;
                }

                @Override
                public StreamCodec<RegistryFriendlyByteBuf, SourceJarUpgradeRecipe> streamCodec() {
                    return streamCodec;
                }
            });

    /** 魔源中转器逐档升级配方：{@code mekars:relay_upgrade}，合成时保留中心中转器里的魔源。 */
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<RelayUpgradeRecipe>> RELAY_UPGRADE =
            RECIPE_SERIALIZERS.register("relay_upgrade", () -> new RecipeSerializer<>() {
                private final MapCodec<RelayUpgradeRecipe> codec = RecipeSerializer.SHAPED_RECIPE.codec()
                        .xmap(RelayUpgradeRecipe::new, WrappedShapedRecipe::getInternal);
                private final StreamCodec<RegistryFriendlyByteBuf, RelayUpgradeRecipe> streamCodec = RecipeSerializer.SHAPED_RECIPE.streamCodec()
                        .map(RelayUpgradeRecipe::new, WrappedShapedRecipe::getInternal);

                @Override
                public MapCodec<RelayUpgradeRecipe> codec() {
                    return codec;
                }

                @Override
                public StreamCodec<RegistryFriendlyByteBuf, RelayUpgradeRecipe> streamCodec() {
                    return streamCodec;
                }
            });

    private ModRecipeSerializers() {
    }
}
