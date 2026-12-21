package com.jorgen233.mekars.network;

import com.jorgen233.mekars.MekArsMod;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * C→S：设置魔源附魔室或四档附魔工厂的强制堆叠档位。
 *
 * <p>只带方块位置与目标容量（1 / 4 / 16 / 64）；服务端校验玩家界面、距离与方块实体后，
 * 再由机器校验档位并在降档时把超额物品退回玩家。</p>
 */
public record SetEnchantStackModePayload(BlockPos pos, int limit) implements CustomPacketPayload {

    public static final ResourceLocation ID =
            ResourceLocation.fromNamespaceAndPath(MekArsMod.MODID, "set_enchant_stack_mode");

    public static final Type<SetEnchantStackModePayload> TYPE = new Type<>(ID);

    public static final StreamCodec<RegistryFriendlyByteBuf, SetEnchantStackModePayload> STREAM_CODEC =
            StreamCodec.of(SetEnchantStackModePayload::encode, SetEnchantStackModePayload::decode);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    private static void encode(RegistryFriendlyByteBuf buffer, SetEnchantStackModePayload payload) {
        buffer.writeBlockPos(payload.pos());
        buffer.writeInt(payload.limit());
    }

    private static SetEnchantStackModePayload decode(RegistryFriendlyByteBuf buffer) {
        return new SetEnchantStackModePayload(buffer.readBlockPos(), buffer.readInt());
    }
}
