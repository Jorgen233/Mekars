package com.jorgen233.mekars.network;

import com.jorgen233.mekars.MekArsMod;
import com.jorgen233.mekars.machine.imbuement.ImbuementMachineBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * S→C：单台机器的"选中配方 + 幽灵图标"状态（PLAN-M2 §5.3）。
 *
 * <p>只在必要时刻发（菜单打开、选中变化、基座数变化），不每 tick 发；
 * 能量 / 魔源 / 进度走 {@code ContainerData}。</p>
 */
public record SyncImbuementStatePayload(
        BlockPos pos,
        Optional<ResourceLocation> recipeId,
        ItemStack inputGhost,
        List<ItemStack> pedestalGhosts) implements CustomPacketPayload {

    public static final ResourceLocation ID =
            ResourceLocation.fromNamespaceAndPath(MekArsMod.MODID, "sync_imbuement_state");

    public static final Type<SyncImbuementStatePayload> TYPE = new Type<>(ID);

    public static final StreamCodec<RegistryFriendlyByteBuf, SyncImbuementStatePayload> STREAM_CODEC =
            StreamCodec.of(SyncImbuementStatePayload::encode, SyncImbuementStatePayload::decode);

    public SyncImbuementStatePayload {
        recipeId = recipeId == null ? Optional.empty() : recipeId;
        inputGhost = inputGhost == null ? ItemStack.EMPTY : inputGhost;
        pedestalGhosts = pedestalGhosts == null ? List.of() : List.copyOf(pedestalGhosts);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    private static void encode(RegistryFriendlyByteBuf buffer, SyncImbuementStatePayload payload) {
        buffer.writeBlockPos(payload.pos());
        buffer.writeBoolean(payload.recipeId().isPresent());
        payload.recipeId().ifPresent(buffer::writeResourceLocation);
        ItemStack.STREAM_CODEC.encode(buffer, payload.inputGhost());
        int count = Math.min(payload.pedestalGhosts().size(), ImbuementMachineBlockEntity.PEDESTAL_COUNT_MAX);
        buffer.writeVarInt(count);
        for (int i = 0; i < count; i++) {
            ItemStack.STREAM_CODEC.encode(buffer, payload.pedestalGhosts().get(i));
        }
    }

    private static SyncImbuementStatePayload decode(RegistryFriendlyByteBuf buffer) {
        BlockPos pos = buffer.readBlockPos();
        Optional<ResourceLocation> recipeId = buffer.readBoolean()
                ? Optional.of(buffer.readResourceLocation())
                : Optional.empty();
        ItemStack inputGhost = ItemStack.STREAM_CODEC.decode(buffer);
        int count = Mth.clamp(buffer.readVarInt(), 0, ImbuementMachineBlockEntity.PEDESTAL_COUNT_MAX);
        List<ItemStack> ghosts = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            ghosts.add(ItemStack.STREAM_CODEC.decode(buffer));
        }
        return new SyncImbuementStatePayload(pos, recipeId, inputGhost, ghosts);
    }
}