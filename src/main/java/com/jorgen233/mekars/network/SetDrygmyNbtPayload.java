package com.jorgen233.mekars.network;

import com.jorgen233.mekars.MekArsMod;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * C→S：切换「产出带 NBT 战利品」开关。
 *
 * <p>只带方块位置与目标状态；服务端在包处理里校验「玩家正开着这台机器的界面、菜单仍有效、
 * 玩家在 8 格内、方块实体类型正确」，与配方选择包同一套校验链。</p>
 */
public record SetDrygmyNbtPayload(BlockPos pos, boolean value) implements CustomPacketPayload {

    public static final ResourceLocation ID =
            ResourceLocation.fromNamespaceAndPath(MekArsMod.MODID, "set_drygmy_nbt");

    public static final Type<SetDrygmyNbtPayload> TYPE = new Type<>(ID);

    public static final StreamCodec<RegistryFriendlyByteBuf, SetDrygmyNbtPayload> STREAM_CODEC =
            StreamCodec.of(SetDrygmyNbtPayload::encode, SetDrygmyNbtPayload::decode);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    private static void encode(RegistryFriendlyByteBuf buffer, SetDrygmyNbtPayload payload) {
        buffer.writeBlockPos(payload.pos());
        buffer.writeBoolean(payload.value());
    }

    private static SetDrygmyNbtPayload decode(RegistryFriendlyByteBuf buffer) {
        return new SetDrygmyNbtPayload(buffer.readBlockPos(), buffer.readBoolean());
    }
}