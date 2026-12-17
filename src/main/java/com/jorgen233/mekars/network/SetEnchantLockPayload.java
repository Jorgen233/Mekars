package com.jorgen233.mekars.network;

import com.jorgen233.mekars.MekArsMod;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * C→S：切换魔源附魔室或四档附魔工厂的整机单元锁定开关。
 *
 * <p>只带方块位置与目标状态；服务端校验玩家正开着这台机器的界面、菜单仍有效、
 * 玩家在 8 格内且目标是附魔室或附魔工厂。工厂的一个开关控制该机器的全部单元。</p>
 */
public record SetEnchantLockPayload(BlockPos pos, boolean value) implements CustomPacketPayload {

    public static final ResourceLocation ID =
            ResourceLocation.fromNamespaceAndPath(MekArsMod.MODID, "set_enchant_lock");

    public static final Type<SetEnchantLockPayload> TYPE = new Type<>(ID);

    public static final StreamCodec<RegistryFriendlyByteBuf, SetEnchantLockPayload> STREAM_CODEC =
            StreamCodec.of(SetEnchantLockPayload::encode, SetEnchantLockPayload::decode);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    private static void encode(RegistryFriendlyByteBuf buffer, SetEnchantLockPayload payload) {
        buffer.writeBlockPos(payload.pos());
        buffer.writeBoolean(payload.value());
    }

    private static SetEnchantLockPayload decode(RegistryFriendlyByteBuf buffer) {
        return new SetEnchantLockPayload(buffer.readBlockPos(), buffer.readBoolean());
    }
}
