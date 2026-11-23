package com.jorgen233.mekars.network;

import com.jorgen233.mekars.MekArsMod;
import com.jorgen233.mekars.machine.imbuement.ImbuementMachineBlockEntity;
import io.netty.handler.codec.DecoderException;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * S→C：灌注配方索引（PLAN-M2 §5.2）。
 *
 * <p>只带"展示用"的最小信息（id / 产物 / 基座数 / 魔源），客户端不再排序、不再解析配方。
 * 由 {@code OnDatapackSyncEvent}（C 在配方同步逻辑里实现）在登录与 {@code /reload} 后推送。</p>
 */
public record SyncImbuementRecipesPayload(List<RecipeEntry> entries) implements CustomPacketPayload {

    /** 条目上限（防御异常/恶意包撑爆内存，PLAN-M2 §5.2）。 */
    public static final int MAX_ENTRIES = 1024;

    public static final ResourceLocation ID =
            ResourceLocation.fromNamespaceAndPath(MekArsMod.MODID, "sync_imbuement_recipes");

    public static final Type<SyncImbuementRecipesPayload> TYPE = new Type<>(ID);

    /** 手写 StreamCodec（不用 composite 组合器，避免版本间命名差异，PLAN-M2 §5.2）。 */
    public static final StreamCodec<RegistryFriendlyByteBuf, SyncImbuementRecipesPayload> STREAM_CODEC =
            StreamCodec.of(SyncImbuementRecipesPayload::encode, SyncImbuementRecipesPayload::decode);

    public SyncImbuementRecipesPayload {
        entries = entries == null ? List.of() : List.copyOf(entries);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    private static void encode(RegistryFriendlyByteBuf buffer, SyncImbuementRecipesPayload payload) {
        int count = Math.min(payload.entries().size(), MAX_ENTRIES);
        buffer.writeVarInt(count);
        for (int i = 0; i < count; i++) {
            RecipeEntry entry = payload.entries().get(i);
            buffer.writeResourceLocation(entry.id());
            ItemStack.STREAM_CODEC.encode(buffer, entry.output());
            buffer.writeVarInt(Mth.clamp(entry.pedestalCount(), 0, ImbuementMachineBlockEntity.PEDESTAL_COUNT_MAX));
            buffer.writeVarInt(Mth.clamp(entry.source(), 0, 10_000_000));
        }
    }

    private static SyncImbuementRecipesPayload decode(RegistryFriendlyByteBuf buffer) {
        int count = buffer.readVarInt();
        if (count < 0 || count > MAX_ENTRIES) {
            // 无法安全跳过未知字节：直接拒绝该包（PLAN-M2 §5.2）
            throw new DecoderException("mekars: 灌注配方条目数非法: " + count);
        }
        List<RecipeEntry> entries = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            ResourceLocation id = buffer.readResourceLocation();
            ItemStack output = ItemStack.STREAM_CODEC.decode(buffer);
            int pedestalCount = Mth.clamp(buffer.readVarInt(), 0, ImbuementMachineBlockEntity.PEDESTAL_COUNT_MAX);
            int source = Mth.clamp(buffer.readVarInt(), 0, 10_000_000);
            if (output.isEmpty()) {
                continue;
            }
            entries.add(new RecipeEntry(id, output, pedestalCount, source));
        }
        return new SyncImbuementRecipesPayload(entries);
    }

    /**
     * 单条配方索引。
     *
     * @param id            配方 id（选中后原样回传）
     * @param output        产物（幽灵图标 + tooltip 用）
     * @param pedestalCount 需要几个基座（0..8）
     * @param source        需要多少魔源
     */
    public record RecipeEntry(ResourceLocation id, ItemStack output, int pedestalCount, int source) {
        public RecipeEntry {
            output = output == null ? ItemStack.EMPTY : output;
        }
    }
}