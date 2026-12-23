package com.jorgen233.mekars.sourcepipe;

import com.hollingsworth.arsnouveau.api.source.ISourceCap;
import com.hollingsworth.arsnouveau.setup.registry.CapabilityRegistry;
import mekanism.api.math.MathUtils;
import mekanism.common.block.attribute.Attribute;
import mekanism.common.content.network.transmitter.BufferedTransmitter;
import mekanism.common.content.network.transmitter.IUpgradeableTransmitter;
import mekanism.common.content.network.transmitter.Transmitter;
import mekanism.common.lib.transmitter.ConnectionType;
import mekanism.common.lib.transmitter.acceptor.AbstractAcceptorCache;
import mekanism.common.lib.transmitter.acceptor.AcceptorCache;
import mekanism.common.tile.transmitter.TileEntityTransmitter;
import mekanism.common.upgrade.transmitter.TransmitterUpgradeData;
import mekanism.common.util.EnumUtils;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.UUID;

/**
 * 魔源管道本体。
 *
 * <p>连接、建网、拆网、tick 与同步都交给 Mek 的管道基类；这里只把介质换成 Ars 的
 * {@link ISourceCap}（只有数量，没有种类）。不传 {@code TransmissionType}，并通过
 * {@link #supportsTransmissionType(Transmitter)} 只认魔源管道，避免与 Mek 自身的流体 / 化学管道互连。</p>
 */
public class SourcePipe
        extends BufferedTransmitter<ISourceCap, SourcePipeNetwork, Integer, SourcePipe>
        implements ISourceCap, IUpgradeableTransmitter<SourcePipeUpgradeData> {

    public final SourcePipeTier tier;
    public final SourceTank buffer;
    public int saveShare;

    public SourcePipe(Holder<Block> blockProvider, TileEntityTransmitter tile) {
        super(tile);
        this.tier = Attribute.getTier(blockProvider, SourcePipeTier.class);
        this.buffer = new SourceTank(() -> MathUtils.clampToInt(this.getCapacity()), this::onContentsChanged);
    }

    @Override
    protected AbstractAcceptorCache<ISourceCap, ?> createAcceptorCache() {
        return new AcceptorCache<>(this.getTransmitterTile(), CapabilityRegistry.SOURCE_CAPABILITY);
    }

    @SuppressWarnings("unchecked")
    public AcceptorCache<ISourceCap> getAcceptorCache() {
        return (AcceptorCache<ISourceCap>) super.getAcceptorCache();
    }

    public SourcePipeTier getTier() {
        return this.tier;
    }

    /** 这个面是否处于打开状态：红石未激活且面连接类型不是 {@code NONE}；{@code side == null} 只受红石约束。 */
    public boolean isFaceOpen(@Nullable Direction side) {
        if (this.isRedstoneActivated()) {
            return false;
        }
        return side == null || this.getConnectionTypeRaw(side) != ConnectionType.NONE;
    }

    /** 这个面能否接收魔源；{@code side == null} 只受红石约束。 */
    public boolean canReceiveOnFace(@Nullable Direction side) {
        if (this.isRedstoneActivated()) {
            return false;
        }
        return side == null || this.getConnectionTypeRaw(side).canAccept();
    }

    /** 这个面能否对外抽取魔源；{@code side == null} 只受红石约束。 */
    public boolean canExtractOnFace(@Nullable Direction side) {
        if (this.isRedstoneActivated()) {
            return false;
        }
        return side == null || this.getConnectionTypeRaw(side).canSendTo();
    }

    @Override
    public boolean supportsTransmissionType(Transmitter<?, ?, ?> transmitter) {
        return transmitter instanceof SourcePipe;
    }

    @Override
    protected boolean isValidAcceptor(@Nullable BlockEntity tile, Direction side) {
        return !SourcePipeBlacklist.isBlacklisted(tile) && super.isValidAcceptor(tile, side);
    }

    @Override
    public void pullFromAcceptors() {
        if (!this.hasPullSide || this.getAvailablePull() <= 0) {
            return;
        }
        AcceptorCache<ISourceCap> acceptorCache = this.getAcceptorCache();

        for (Direction side : EnumUtils.DIRECTIONS) {
            if (!this.isConnectionType(side, ConnectionType.PULL)) {
                continue;
            }
            ISourceCap connectedAcceptor = acceptorCache.getConnectedAcceptor(side);
            if (connectedAcceptor == null) {
                continue;
            }
            int available = this.getAvailablePull();
            if (available <= 0) {
                break;
            }
            int extracted = connectedAcceptor.extractSource(available, true);
            if (extracted <= 0) {
                continue;
            }
            int accepted = this.receiveSource(extracted, true);
            if (accepted <= 0) {
                continue;
            }
            int actuallyExtracted = connectedAcceptor.extractSource(accepted, false);
            if (actuallyExtracted > 0) {
                this.receiveSource(actuallyExtracted, false);
            }
        }
    }

    private int getAvailablePull() {
        int pull = this.tier.pull();
        return this.hasTransmitterNetwork()
                ? Math.min(pull, this.getTransmitterNetwork().sourceTank.getNeeded())
                : Math.min(pull, this.buffer.getNeeded());
    }

    @Override
    public long getCapacity() {
        return this.tier.capacity();
    }

    @NotNull
    @Override
    public Integer getBufferWithFallback() {
        int share = this.getShare();
        return share == 0 && this.hasTransmitterNetwork() ? this.getTransmitterNetwork().getBuffer() : share;
    }

    @Override
    public boolean noBufferOrFallback() {
        return this.getBufferWithFallback() == 0;
    }

    @NotNull
    @Override
    public Integer releaseShare() {
        int ret = this.buffer.getSource();
        this.buffer.setEmpty();
        return ret;
    }

    @NotNull
    @Override
    public Integer getShare() {
        return this.buffer.getSource();
    }

    @Override
    public void takeShare() {
        if (this.hasTransmitterNetwork() && this.saveShare > 0) {
            int extracted = this.getTransmitterNetwork().sourceTank.extractSource(this.saveShare, false);
            this.buffer.setSource(extracted);
        }
    }

    @Override
    public void read(Provider provider, @NotNull CompoundTag nbtTags) {
        super.read(provider, nbtTags);
        this.saveShare = nbtTags.getInt("source");
        this.buffer.setSource(this.saveShare);
    }

    @NotNull
    @Override
    public CompoundTag write(Provider provider, @NotNull CompoundTag nbtTags) {
        super.write(provider, nbtTags);
        if (this.hasTransmitterNetwork()) {
            this.getTransmitterNetwork().validateSaveShares(this);
        }
        int toSave = this.saveShare;
        if (toSave == 0 && !this.hasTransmitterNetwork()) {
            toSave = this.buffer.getSource();
        }
        if (toSave == 0) {
            nbtTags.remove("source");
        } else {
            nbtTags.putInt("source", toSave);
        }
        return nbtTags;
    }

    public void onContentsChanged() {
        this.getTransmitterTile().setChanged();
    }

    @Override
    protected void handleContentsUpdateTag(
            @NotNull SourcePipeNetwork network, @NotNull CompoundTag tag, @NotNull Provider provider) {
        super.handleContentsUpdateTag(network, tag, provider);
        if (tag.contains("scale")) {
            network.currentScale = tag.getFloat("scale");
        }
    }

    @Override
    public SourcePipeNetwork createEmptyNetworkWithID(UUID networkID) {
        return new SourcePipeNetwork(networkID);
    }

    @Override
    public SourcePipeNetwork createNetworkByMerging(Collection<SourcePipeNetwork> networks) {
        return new SourcePipeNetwork(networks);
    }

    @Nullable
    @Override
    public SourcePipeUpgradeData getUpgradeData() {
        return new SourcePipeUpgradeData(this.redstoneReactive, this.getConnectionTypesRaw(), this.getShare());
    }

    @Override
    public boolean dataTypeMatches(@NotNull TransmitterUpgradeData data) {
        return data instanceof SourcePipeUpgradeData;
    }

    @Override
    public void parseUpgradeData(@NotNull SourcePipeUpgradeData data) {
        this.redstoneReactive = data.redstoneReactive;
        this.setConnectionTypesRaw(data.connectionTypes);
        this.receiveSource(data.contents, false);
    }

    private SourceTank storage() {
        return this.hasTransmitterNetwork() ? this.getTransmitterNetwork().sourceTank : this.buffer;
    }

    @Override
    public boolean canAcceptSource(int amount) {
        return this.storage().canAcceptSource(amount);
    }

    @Override
    public boolean canProvideSource(int amount) {
        return this.storage().canProvideSource(amount);
    }

    @Override
    public int getMaxExtract() {
        return this.storage().getMaxExtract();
    }

    @Override
    public int getMaxReceive() {
        return this.storage().getMaxReceive();
    }

    @Override
    public int getSource() {
        return this.storage().getSource();
    }

    @Override
    public int getSourceCapacity() {
        return this.storage().getSourceCapacity();
    }

    @Override
    public void setSource(int value) {
        this.storage().setSource(value);
    }

    @Override
    public void setMaxSource(int value) {
        // 管道容量由档位或网络成员决定，不接受外部改写。
    }

    @Override
    public int receiveSource(int amount, boolean simulate) {
        return this.storage().receiveSource(amount, simulate);
    }

    @Override
    public int extractSource(int amount, boolean simulate) {
        return this.storage().extractSource(amount, simulate);
    }
}
