package com.jorgen233.mekars.network;

import com.jorgen233.mekars.MekArsMod;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.Optional;

/**
 * C→S：选中 / 清除灌注配方。
 *
 * <p>只带方块位置与配方 id；服务端的校验链（是否正开着灌注机界面、菜单是否仍有效、
 * 玩家是否在 8 格内、id 是否真实存在）在包处理逻辑里逐条执行，缺一不可。</p>
 */
public record SelectImbuementRecipePayload(BlockPos pos, Optional<ResourceLocation> recipeId)
        implements CustomPacketPayload {

    public static final ResourceLocation ID =
            ResourceLocation.fromNamespaceAndPath(MekArsMod.MODID, "select_imbuement_recipe");

    public static final Type<SelectImbuementRecipePayload> TYPE = new Type<>(ID);

    public static final StreamCodec<RegistryFriendlyByteBuf, SelectImbuementRecipePayload> STREAM_CODEC =
            StreamCodec.of(SelectImbuementRecipePayload::encode, SelectImbuementRecipePayload::decode);

    public SelectImbuementRecipePayload {
        recipeId = recipeId == null ? Optional.empty() : recipeId;
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    private static void encode(RegistryFriendlyByteBuf buffer, SelectImbuementRecipePayload payload) {
        buffer.writeBlockPos(payload.pos());
        buffer.writeBoolean(payload.recipeId().isPresent());
        payload.recipeId().ifPresent(buffer::writeResourceLocation);
    }

    private static SelectImbuementRecipePayload decode(RegistryFriendlyByteBuf buffer) {
        BlockPos pos = buffer.readBlockPos();
        Optional<ResourceLocation> recipeId = buffer.readBoolean()
                ? Optional.of(buffer.readResourceLocation())
                : Optional.empty();
        return new SelectImbuementRecipePayload(pos, recipeId);
    }
}