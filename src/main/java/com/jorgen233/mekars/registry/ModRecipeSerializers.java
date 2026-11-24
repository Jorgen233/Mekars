package com.jorgen233.mekars.registry;

import com.jorgen233.mekars.MekArsMod;
import com.jorgen233.mekars.recipe.ImbuementUpgradeRecipe;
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
 * <p>{@code mekars:imbuement_upgrade} 是灌注工厂的「工作台升级」配方：JSON 结构与普通 shaped 一致
 * （沿用 {@link RecipeSerializer#SHAPED_RECIPE} 的编解码器），只是合成时额外搬运机器状态，
 * 见 {@link ImbuementUpgradeRecipe}。</p>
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

    private ModRecipeSerializers() {
    }
}
