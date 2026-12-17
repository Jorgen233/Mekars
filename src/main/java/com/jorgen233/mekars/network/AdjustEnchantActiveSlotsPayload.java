package com.jorgen233.mekars.network;

import com.jorgen233.mekars.MekArsMod;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * C→S：按步长增减附魔机器的整机共享激活红格数量。
 *
 * <p>只携带方块位置和 ±1 步长，不携带客户端算出的目标值；服务端在锁定关闭时顺序应用并夹紧。</p>
 */
public record AdjustEnchantActiveSlotsPayload(BlockPos pos, int delta) implements CustomPacketPayload {

    public static final ResourceLocation ID =
            ResourceLocation.fromNamespaceAndPath(MekArsMod.MODID, "adjust_enchant_active_slots");

    public static final Type<AdjustEnchantActiveSlotsPayload> TYPE = new Type<>(ID);

    public static final StreamCodec<RegistryFriendlyByteBuf, AdjustEnchantActiveSlotsPayload> STREAM_CODEC =
            StreamCodec.of(AdjustEnchantActiveSlotsPayload::encode, AdjustEnchantActiveSlotsPayload::decode);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    private static void encode(RegistryFriendlyByteBuf buffer, AdjustEnchantActiveSlotsPayload payload) {
        buffer.writeBlockPos(payload.pos());
        buffer.writeByte(payload.delta());
    }

    private static AdjustEnchantActiveSlotsPayload decode(RegistryFriendlyByteBuf buffer) {
        return new AdjustEnchantActiveSlotsPayload(buffer.readBlockPos(), buffer.readByte());
    }
}
