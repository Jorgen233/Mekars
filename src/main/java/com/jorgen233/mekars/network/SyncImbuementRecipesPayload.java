package com.jorgen233.mekars.network;

import com.jorgen233.mekars.MekArsMod;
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
 * S→C：灌注配方索引（服务端排好序，客户端只读）。
 *
 * <p>每条记录带上产物、主输入幽灵图标与基座幽灵图标，客户端因此不再需要单独的状态包：
 * 选中哪一条由容器追踪器同步的 {@code selectedIndex} 决定，幽灵图标直接取本列表里的对应项。</p>
 *
 * <p>登录与 {@code /reload} 时由数据包同步事件推送；{@code generation} 与机器同步的配方代际对比，
 * 不一致时不画幽灵图标，避免重载后错位。</p>
 */
public record SyncImbuementRecipesPayload(int generation, List<RecipeEntry> entries)
        implements CustomPacketPayload {

    /** 条目上限（防御异常包撑爆内存）。 */
    public static final int MAX_ENTRIES = 512;
    /** 每条配方的基座幽灵图标上限。 */
    public static final int MAX_GHOSTS = 8;

    public static final ResourceLocation ID =
            ResourceLocation.fromNamespaceAndPath(MekArsMod.MODID, "sync_imbuement_recipes");

    public static final Type<SyncImbuementRecipesPayload> TYPE = new Type<>(ID);

    /** 手写 StreamCodec：条目带列表，组合器写起来反而更长。 */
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
        buffer.writeVarInt(Math.max(0, payload.generation()));
        int count = Math.min(payload.entries().size(), MAX_ENTRIES);
        buffer.writeVarInt(count);
        for (int i = 0; i < count; i++) {
            RecipeEntry entry = payload.entries().get(i);
            buffer.writeResourceLocation(entry.id());
            ItemStack.STREAM_CODEC.encode(buffer, entry.output());
            ItemStack.STREAM_CODEC.encode(buffer, entry.inputGhost());
            List<ItemStack> ghosts = entry.pedestalGhosts();
            int ghostCount = Math.min(ghosts.size(), MAX_GHOSTS);
            buffer.writeVarInt(ghostCount);
            for (int g = 0; g < ghostCount; g++) {
                ItemStack.STREAM_CODEC.encode(buffer, ghosts.get(g));
            }
            buffer.writeVarInt(Mth.clamp(entry.source(), 0, 10_000_000));
        }
    }

    private static SyncImbuementRecipesPayload decode(RegistryFriendlyByteBuf buffer) {
        int generation = buffer.readVarInt();
        int count = buffer.readVarInt();
        if (count < 0 || count > MAX_ENTRIES) {
            // 无法安全跳过未知字节：直接拒绝该包
            throw new DecoderException("mekars: 灌注配方条目数非法: " + count);
        }
        List<RecipeEntry> entries = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            ResourceLocation id = buffer.readResourceLocation();
            ItemStack output = ItemStack.STREAM_CODEC.decode(buffer);
            ItemStack inputGhost = ItemStack.STREAM_CODEC.decode(buffer);
            int ghostCount = Mth.clamp(buffer.readVarInt(), 0, MAX_GHOSTS);
            List<ItemStack> ghosts = new ArrayList<>(ghostCount);
            for (int g = 0; g < ghostCount; g++) {
                ghosts.add(ItemStack.STREAM_CODEC.decode(buffer));
            }
            int source = Mth.clamp(buffer.readVarInt(), 0, 10_000_000);
            if (output.isEmpty()) {
                continue;
            }
            entries.add(new RecipeEntry(id, output, inputGhost, ghosts, source));
        }
        return new SyncImbuementRecipesPayload(generation, entries);
    }

    /**
     * 单条配方索引。
     *
     * @param id             配方 id（选中后原样回传）
     * @param output         产物（列表图标 + tooltip）
     * @param inputGhost     主输入的代表物品（幽灵图标）
     * @param pedestalGhosts 每个基座的代表物品（幽灵图标，下标与基座槽对应）
     * @param source         单次消耗的魔源量
     */
    public record RecipeEntry(ResourceLocation id, ItemStack output, ItemStack inputGhost,
                              List<ItemStack> pedestalGhosts, int source) {
        public RecipeEntry {
            output = output == null ? ItemStack.EMPTY : output;
            inputGhost = inputGhost == null ? ItemStack.EMPTY : inputGhost;
            pedestalGhosts = pedestalGhosts == null ? List.of() : List.copyOf(pedestalGhosts);
        }
    }
}