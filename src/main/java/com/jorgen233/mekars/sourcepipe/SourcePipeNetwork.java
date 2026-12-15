package com.jorgen233.mekars.sourcepipe;

import com.hollingsworth.arsnouveau.api.source.ISourceCap;
import com.jorgen233.mekars.registry.MekarsLang;
import mekanism.api.math.MathUtils;
import mekanism.common.lib.transmitter.DynamicBufferedNetwork;
import mekanism.common.network.PacketUtils;
import mekanism.common.network.to_client.transmitter.PacketNetworkScale;
import mekanism.common.util.EmitUtils;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 魔源管道网络。
 *
 * <p>共享缓冲容量 = 所有成员管道容量之和；每 tick 先把内容均分推给可接收的相邻受体，
 * 剩下的留在缓冲里。推送本身没有额外速率上限，抽取速率由管道的 {@code PULL} 面按档位限制。</p>
 */
public class SourcePipeNetwork
        extends DynamicBufferedNetwork<ISourceCap, SourcePipeNetwork, Integer, SourcePipe> {

    /** 整网共享的魔源缓冲。 */
    public final SourceTank sourceTank;
    private int prevTransferAmount;
    private int intCapacity;

    public SourcePipeNetwork(UUID networkID) {
        super(networkID);
        this.sourceTank = new SourceTank(this::getCapacityAsInt, this::onContentsChanged);
    }

    public SourcePipeNetwork(Collection<SourcePipeNetwork> networks) {
        this(UUID.randomUUID());
        this.adoptAllAndRegister(networks);
    }

    @NotNull
    @Override
    public Integer getBuffer() {
        return this.sourceTank.getSource();
    }

    @Override
    public void absorbBuffer(SourcePipe transmitter) {
        int amount = transmitter.releaseShare();
        if (amount > 0) {
            this.sourceTank.receiveSource(amount, false);
        }
    }

    @Override
    public void clampBuffer() {
        int capacity = this.getCapacityAsInt();
        if (this.sourceTank.getSource() > capacity) {
            this.sourceTank.setSource(capacity);
        }
    }

    @Override
    protected synchronized void updateCapacity(SourcePipe transmitter) {
        super.updateCapacity(transmitter);
        this.intCapacity = MathUtils.clampToInt(this.getCapacity());
    }

    @Override
    public synchronized void updateCapacity() {
        super.updateCapacity();
        this.intCapacity = MathUtils.clampToInt(this.getCapacity());
    }

    public int getCapacityAsInt() {
        return this.intCapacity;
    }

    @Override
    protected void forceScaleUpdate() {
        if (!this.sourceTank.isEmpty() && this.sourceTank.getCapacity() > 0) {
            this.currentScale = Math.min(1.0F, (float) this.sourceTank.getSource() / (float) this.sourceTank.getCapacity());
        } else {
            this.currentScale = 0.0F;
        }
    }

    @Override
    protected float computeContentScale() {
        int capacity = this.sourceTank.getCapacity();
        float scale = capacity <= 0 ? 0.0F : (float) this.sourceTank.getSource() / (float) capacity;
        float ret = Math.max(this.currentScale, scale);
        if (this.prevTransferAmount > 0 && ret < 1.0F) {
            ret = Math.min(1.0F, ret + 0.02F);
        } else if (this.prevTransferAmount <= 0 && ret > 0.0F) {
            ret = Math.max(scale, ret - 0.02F);
        }
        return ret;
    }

    @Override
    protected void updateSaveShares(@Nullable SourcePipe triggerTransmitter) {
        if (this.sourceTank.isEmpty()) {
            return;
        }
        int amount = this.sourceTank.getSource();
        SourcePipeSaveTarget target = new SourcePipeSaveTarget(this.getTransmitters());
        EmitUtils.sendToAcceptors(target, amount, amount);
        target.saveShare();
    }

    @Override
    public List<SourcePipe> adoptTransmittersAndAcceptorsFrom(SourcePipeNetwork net) {
        float prevScale = this.currentScale;
        long prevCapacity = this.getCapacity();
        List<SourcePipe> transmittersToUpdate = super.adoptTransmittersAndAcceptorsFrom(net);
        long newCapacity = this.getCapacity();
        this.currentScale = newCapacity == 0
                ? 0.0F
                : Math.min(1.0F, (this.currentScale * prevCapacity + net.currentScale * net.capacity) / newCapacity);

        if (this.isRemote()) {
            if (this.sourceTank.isEmpty() && !net.sourceTank.isEmpty()) {
                this.sourceTank.setSource(net.sourceTank.getSource());
                net.sourceTank.setEmpty();
            }
        } else if (!net.sourceTank.isEmpty()) {
            this.sourceTank.receiveSource(net.sourceTank.getSource(), false);
            net.sourceTank.setEmpty();
        }

        if (prevScale != this.currentScale) {
            this.needsUpdate = true;
        }
        return transmittersToUpdate;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (this.needsUpdate) {
            if (!this.isRemote() && !this.isEmpty()) {
                PacketUtils.sendToAllTracking(this, new PacketNetworkScale(this));
            }
            this.needsUpdate = false;
        }

        if (this.sourceTank.isEmpty()) {
            this.prevTransferAmount = 0;
        } else {
            this.prevTransferAmount = this.tickEmit(this.sourceTank.getSource());
            this.sourceTank.extractSource(this.prevTransferAmount, false);
        }
    }

    private int tickEmit(int amountToSend) {
        Collection<Map<Direction, ISourceCap>> acceptorValues = this.acceptorCache.getAcceptorValues();
        SourceTarget target = null;

        for (Map<Direction, ISourceCap> acceptors : acceptorValues) {
            for (ISourceCap acceptor : acceptors.values()) {
                if (acceptor != null && acceptor.canAcceptSource(amountToSend)) {
                    if (target == null) {
                        target = new SourceTarget(acceptorValues.size() * 2);
                    }
                    target.addHandler(acceptor);
                }
            }
        }

        return EmitUtils.sendToAcceptors(target, amountToSend, amountToSend);
    }

    public int getPrevTransferAmount() {
        return this.prevTransferAmount;
    }

    protected void onContentsChanged() {
        this.markDirty();
    }

    @NotNull
    @Override
    public Component getTextComponent() {
        return MekarsLang.NETWORK_SOURCE.translate(this.transmittersSize(), this.getAcceptorCount());
    }
}
