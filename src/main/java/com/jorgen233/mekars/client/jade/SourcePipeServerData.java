package com.jorgen233.mekars.client.jade;

import com.jorgen233.mekars.MekArsMod;
import com.jorgen233.mekars.sourcepipe.SourcePipe;
import com.jorgen233.mekars.sourcepipe.SourcePipeTile;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IServerDataProvider;

/**
 * 魔源管道的 Jade 服务端数据。
 *
 * <p>管道的魔源存在网络共享缓冲里，只有 {@code currentScale} 会随网络同步包发给客户端，
 * 余量和总容量都不在方块实体更新包里，因此必须由服务端按需打包。</p>
 *
 * <p>管道已入网时返回整网的魔源余量与容量；未入网时（刚放置、尚未建网）回退到单管缓冲，
 * 与管道自己的能力接口一致。</p>
 */
public enum SourcePipeServerData implements IServerDataProvider<BlockAccessor> {

    INSTANCE;

    private static final ResourceLocation UID = ResourceLocation.fromNamespaceAndPath(MekArsMod.MODID, "source_pipe");

    static final String SOURCE = "Source";
    static final String CAPACITY = "Capacity";

    static boolean supports(@Nullable BlockEntity blockEntity) {
        return blockEntity instanceof SourcePipeTile;
    }

    @Override
    public void appendServerData(CompoundTag data, BlockAccessor accessor) {
        if (!(accessor.getBlockEntity() instanceof SourcePipeTile tile)) {
            return;
        }
        SourcePipe pipe = tile.getTransmitter();
        data.putInt(SOURCE, pipe.getSource());
        data.putInt(CAPACITY, pipe.getSourceCapacity());
    }

    @Override
    public boolean shouldRequestData(BlockAccessor accessor) {
        return supports(accessor.getBlockEntity());
    }

    @Override
    public ResourceLocation getUid() {
        return UID;
    }
}
