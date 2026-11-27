package com.jorgen233.mekars.registry;

import com.hollingsworth.arsnouveau.common.crafting.recipes.EnchantingApparatusRecipe;
import com.jorgen233.mekars.MekArsMod;
import com.jorgen233.mekars.recipe.ConverterUpgradeRecipe;
import com.jorgen233.mekars.recipe.DrygmyUpgradeRecipe;
import com.jorgen233.mekars.recipe.EnchantUpgradeRecipe;
import com.jorgen233.mekars.recipe.ImbuementUpgradeRecipe;
import com.jorgen233.mekars.recipe.RelayUpgradeRecipe;
import com.jorgen233.mekars.recipe.SourceJarUpgradeRecipe;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import mekanism.common.recipe.WrappedShapedRecipe;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;

/**
 * 配方序列化器注册表。
 *
 * <p>两个「工作台升级」配方：{@code mekars:imbuement_upgrade}（灌注工厂）与
 * {@code mekars:converter_upgrade}（魔源转化工厂）。JSON 结构与普通 shaped 一致
 * （沿用 {@link RecipeSerializer#SHAPED_RECIPE} 的编解码器），只是合成时额外搬运机器状态，
 * 见 {@link ImbuementUpgradeRecipe} / {@link ConverterUpgradeRecipe} 与它们共同的基类
 * {@code AbstractMachineUpgradeRecipe}。</p>
 *
 * <p>魔源罐与魔源中转器的逐档升级走新生魔艺的附魔装置：{@code mekars:source_jar_upgrade} 与
 * {@code mekars:relay_upgrade} 的 JSON 字段与 {@code ars_nouveau:enchanting_apparatus} 相同
 * （reagent / result / pedestalItems / sourceCost），产物由各自的 {@code assemble} 组装，
 * 这样既能沿用附魔装置的方块与 JEI 页面，又保留本模组「只搬内容物、按容量截断」的规则。</p>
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

    /** 德格米模拟工厂升级配方：{@code mekars:drygmy_upgrade}。 */
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<DrygmyUpgradeRecipe>> DRYGMY_UPGRADE =
            RECIPE_SERIALIZERS.register("drygmy_upgrade", () -> new RecipeSerializer<>() {
                private final MapCodec<DrygmyUpgradeRecipe> codec = RecipeSerializer.SHAPED_RECIPE.codec()
                        .xmap(DrygmyUpgradeRecipe::new, WrappedShapedRecipe::getInternal);
                private final StreamCodec<RegistryFriendlyByteBuf, DrygmyUpgradeRecipe> streamCodec = RecipeSerializer.SHAPED_RECIPE.streamCodec()
                        .map(DrygmyUpgradeRecipe::new, WrappedShapedRecipe::getInternal);

                @Override
                public MapCodec<DrygmyUpgradeRecipe> codec() {
                    return codec;
                }

                @Override
                public StreamCodec<RegistryFriendlyByteBuf, DrygmyUpgradeRecipe> streamCodec() {
                    return streamCodec;
                }
            });

    /** 附魔工厂 / 附魔室的「工作台升级」配方：{@code mekars:enchant_upgrade}。 */
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<EnchantUpgradeRecipe>> ENCHANT_UPGRADE =
            RECIPE_SERIALIZERS.register("enchant_upgrade", () -> new RecipeSerializer<>() {
                private final MapCodec<EnchantUpgradeRecipe> codec = RecipeSerializer.SHAPED_RECIPE.codec()
                        .xmap(EnchantUpgradeRecipe::new, WrappedShapedRecipe::getInternal);
                private final StreamCodec<RegistryFriendlyByteBuf, EnchantUpgradeRecipe> streamCodec = RecipeSerializer.SHAPED_RECIPE.streamCodec()
                        .map(EnchantUpgradeRecipe::new, WrappedShapedRecipe::getInternal);

                @Override
                public MapCodec<EnchantUpgradeRecipe> codec() {
                    return codec;
                }

                @Override
                public StreamCodec<RegistryFriendlyByteBuf, EnchantUpgradeRecipe> streamCodec() {
                    return streamCodec;
                }
            });

    /** 魔源罐逐档升级配方：{@code mekars:source_jar_upgrade}（附魔装置）。 */
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<SourceJarUpgradeRecipe>> SOURCE_JAR_UPGRADE =
            RECIPE_SERIALIZERS.register("source_jar_upgrade", () -> apparatusSerializer(SourceJarUpgradeRecipe::new));

    /** 魔源中转器逐档升级配方：{@code mekars:relay_upgrade}（附魔装置）。 */
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<RelayUpgradeRecipe>> RELAY_UPGRADE =
            RECIPE_SERIALIZERS.register("relay_upgrade", () -> apparatusSerializer(RelayUpgradeRecipe::new));

    /** 附魔装置的基座物品列表在网络上的编码（与 Ars 自己用的写法一致）。 */
    private static final StreamCodec<RegistryFriendlyByteBuf, List<Ingredient>> PEDESTAL_ITEMS_STREAM =
            Ingredient.CONTENTS_STREAM_CODEC.apply(ByteBufCodecs.collection(ArrayList::new));

    /**
     * 附魔装置形态的序列化器。
     *
     * <p>字段与 Ars 的 {@code ars_nouveau:enchanting_apparatus} 完全一致，但不需要
     * {@code keepNbtOfReagent}——产物由子类的 {@code assemble} 自己组装，Ars 的整份组件复制
     * 会把不该搬的东西也搬过去。配方类型仍继承 Ars 的附魔装置类型，所以方块与 JEI 都能识别。</p>
     */
    private static <R extends EnchantingApparatusRecipe> RecipeSerializer<R> apparatusSerializer(Factory<R> factory) {
        return new RecipeSerializer<>() {
            private final MapCodec<R> codec = RecordCodecBuilder.mapCodec(instance -> instance.group(
                    Ingredient.CODEC.fieldOf("reagent").forGetter(EnchantingApparatusRecipe::reagent),
                    ItemStack.CODEC.fieldOf("result").forGetter(EnchantingApparatusRecipe::result),
                    Ingredient.CODEC.listOf().fieldOf("pedestalItems").forGetter(EnchantingApparatusRecipe::pedestalItems),
                    Codec.INT.fieldOf("sourceCost").forGetter(EnchantingApparatusRecipe::sourceCost)
            ).apply(instance, factory::create));

            private final StreamCodec<RegistryFriendlyByteBuf, R> streamCodec = StreamCodec.composite(
                    Ingredient.CONTENTS_STREAM_CODEC, EnchantingApparatusRecipe::reagent,
                    ItemStack.STREAM_CODEC, EnchantingApparatusRecipe::result,
                    PEDESTAL_ITEMS_STREAM, EnchantingApparatusRecipe::pedestalItems,
                    ByteBufCodecs.VAR_INT, EnchantingApparatusRecipe::sourceCost,
                    factory::create);

            @Override
            public MapCodec<R> codec() {
                return codec;
            }

            @Override
            public StreamCodec<RegistryFriendlyByteBuf, R> streamCodec() {
                return streamCodec;
            }
        };
    }

    /** 附魔装置形态配方的构造器。 */
    @FunctionalInterface
    private interface Factory<R extends EnchantingApparatusRecipe> {
        R create(Ingredient reagent, ItemStack result, List<Ingredient> pedestalItems, int sourceCost);
    }

    private ModRecipeSerializers() {
    }
}