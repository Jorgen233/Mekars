package com.jorgen233.mekars.network;

import com.jorgen233.mekars.MekArsMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** S→C：同步四个魔法升级单元的显示上限与归一化纤维槽配置。 */
public record SyncModuleLimitsPayload(
        int manaBoostMaxPerPiece,
        int manaRegenMaxPerPiece,
        int[] helmetFiberSlots,
        int[] chestplateFiberSlots,
        int[] leggingsFiberSlots,
        int[] bootsFiberSlots) implements CustomPacketPayload {

    public static final ResourceLocation ID =
            ResourceLocation.fromNamespaceAndPath(MekArsMod.MODID, "sync_module_limits");

    public static final Type<SyncModuleLimitsPayload> TYPE = new Type<>(ID);

    public static final StreamCodec<RegistryFriendlyByteBuf, SyncModuleLimitsPayload> STREAM_CODEC =
            StreamCodec.of(SyncModuleLimitsPayload::encode, SyncModuleLimitsPayload::decode);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    private static void encode(RegistryFriendlyByteBuf buffer, SyncModuleLimitsPayload payload) {
        buffer.writeVarInt(payload.manaBoostMaxPerPiece());
        buffer.writeVarInt(payload.manaRegenMaxPerPiece());
        writeSlots(buffer, payload.helmetFiberSlots());
        writeSlots(buffer, payload.chestplateFiberSlots());
        writeSlots(buffer, payload.leggingsFiberSlots());
        writeSlots(buffer, payload.bootsFiberSlots());
    }

    private static SyncModuleLimitsPayload decode(RegistryFriendlyByteBuf buffer) {
        int manaBoost = buffer.readVarInt();
        int manaRegen = buffer.readVarInt();
        int[] helmet = readSlots(buffer);
        int[] chestplate = readSlots(buffer);
        int[] leggings = readSlots(buffer);
        int[] boots = readSlots(buffer);
        return new SyncModuleLimitsPayload(manaBoost, manaRegen, helmet, chestplate, leggings, boots);
    }

    private static void writeSlots(RegistryFriendlyByteBuf buffer, int[] slots) {
        int length = slots == null ? 0 : Math.min(3, slots.length);
        buffer.writeVarInt(length);
        for (int i = 0; i < length; i++) {
            buffer.writeVarInt(slots[i]);
        }
    }

    private static int[] readSlots(RegistryFriendlyByteBuf buffer) {
        int length = Mth.clamp(buffer.readVarInt(), 0, 3);
        int[] slots = new int[length];
        for (int i = 0; i < length; i++) {
            slots[i] = Mth.clamp(buffer.readVarInt(), 1, 10);
        }
        return slots;
    }
}
