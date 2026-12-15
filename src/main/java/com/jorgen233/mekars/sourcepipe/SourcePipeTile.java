package com.jorgen233.mekars.sourcepipe;

import com.hollingsworth.arsnouveau.api.source.ISourceCap;
import com.hollingsworth.arsnouveau.setup.registry.CapabilityRegistry;
import com.jorgen233.mekars.registry.ModBlocks;
import mekanism.api.tier.BaseTier;
import mekanism.common.block.states.BlockStateHelper;
import mekanism.common.block.states.TransmitterType;
import mekanism.common.lib.transmitter.ConnectionType;
import mekanism.common.tile.transmitter.TileEntityTransmitter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * 魔源管道方块实体。
 *
 * <p>方块模型与碰撞箱沿用 Mek 的大号管道，{@code getTransmitterType()} 返回机械管道类别只取尺寸；
 * 魔源能力按面返回 {@link SourcePipeCap}，面关闭或红石激活时返回 {@code null}。</p>
 */
public class SourcePipeTile extends TileEntityTransmitter {

    private final ISourceCap[] sourceCaps = new ISourceCap[Direction.values().length];

    public SourcePipeTile(Holder<Block> blockProvider, BlockPos pos, BlockState state) {
        super(blockProvider, pos, state);
        for (Direction direction : Direction.values()) {
            this.sourceCaps[direction.ordinal()] = new SourcePipeCap(this.getTransmitter(), direction);
        }
    }

    @Override
    protected SourcePipe createTransmitter(Holder<Block> blockProvider) {
        return new SourcePipe(blockProvider, this);
    }

    @Override
    public SourcePipe getTransmitter() {
        return (SourcePipe) super.getTransmitter();
    }

    @Override
    protected void onUpdateServer() {
        this.getTransmitter().pullFromAcceptors();
        super.onUpdateServer();
    }

    @Override
    public TransmitterType getTransmitterType() {
        return TransmitterType.MECHANICAL_PIPE;
    }

    @NotNull
    @Override
    protected BlockState upgradeResult(@NotNull BlockState current, @NotNull BaseTier tier) {
        SourcePipeTier target = SourcePipeTier.fromBaseTier(tier);
        if (target == null) {
            return current;
        }
        return BlockStateHelper.copyStateData(current, ModBlocks.getSourcePipe(target));
    }

    /**
     * 某个面暴露的魔源能力；无方向查询仍对红石以外的条件放行。
     */
    @Nullable
    public ISourceCap getSourceCapForSide(@Nullable Direction side) {
        SourcePipe pipe = this.getTransmitter();
        if (pipe.isRedstoneActivated()) {
            return null;
        }
        if (side == null) {
            return pipe;
        }
        if (pipe.getConnectionTypeRaw(side) == ConnectionType.NONE) {
            return null;
        }
        return this.sourceCaps[side.ordinal()];
    }

    @Override
    public void sideChanged(@NotNull Direction side, @NotNull ConnectionType old, @NotNull ConnectionType type) {
        super.sideChanged(side, old, type);
        if (type == ConnectionType.NONE) {
            this.invalidateCapability(CapabilityRegistry.SOURCE_CAPABILITY, side);
        } else if (old == ConnectionType.NONE) {
            this.invalidateCapabilities();
        }
    }

    @Override
    public void redstoneChanged(boolean powered) {
        super.redstoneChanged(powered);
        if (powered) {
            this.invalidateCapabilityAll(CapabilityRegistry.SOURCE_CAPABILITY);
        } else {
            this.invalidateCapabilities();
        }
    }

    @NotNull
    @Override
    public CompoundTag getUpdateTag(@NotNull Provider provider) {
        CompoundTag updateTag = super.getUpdateTag(provider);
        SourcePipe pipe = this.getTransmitter();
        if (pipe.hasTransmitterNetwork()) {
            updateTag.putFloat("scale", pipe.getTransmitterNetwork().currentScale);
        }
        return updateTag;
    }
}
