package com.jorgen233.mekars.relay;

import com.hollingsworth.arsnouveau.api.source.AbstractSourceMachine;
import com.hollingsworth.arsnouveau.api.source.ISourceCap;
import com.hollingsworth.arsnouveau.common.block.tile.RelayWarpTile;
import com.hollingsworth.arsnouveau.common.capability.SourceStorage;
import com.hollingsworth.arsnouveau.setup.registry.CapabilityRegistry;
import com.hollingsworth.arsnouveau.api.util.BlockUtil;
import com.jorgen233.mekars.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/**
 * 四档折跃型魔源中转器的方块实体。
 *
 * <p>继承 Ars 的 {@link RelayWarpTile}：多源多目标的均分、折跃粒子、以及「折跃型之间不受 30 格
 * 限制」的连线判定都直接继承（Ars 用的是 {@code instanceof RelayWarpTile}，本类正是它的子类，
 * 所以「我方 ↔ 我方」与「我方 ↔ Ars」都能超过 30 格互连，不需要改 Ars 代码、也不需要 mixin）。</p>
 *
 * <p><b>与 Ars 的差异（按需求修正）</b>：Ars 的 {@code transferSource(ISourceCap, ISourceCap)}
 * 里判断的是 {@code to instanceof RelayWarpTile}，而 {@code to} 是 {@code SourceStorage}，
 * 该判断永远为假——原版的折跃损耗实际上从未触发过，远距离也是 100% 到账。这里在推送阶段
 * （{@link #processToList()}）按目标坐标判断，距离超过 30 格时每秒以 {@code (距离-30)/100}
 * 的概率触发折跃：只到账 70%，且只结算一次（Ars 的旧分支还缺一个 return，会在折跃后再走一遍普通传输）。</p>
 *
 * <p>高低档互连时速率取两者较低值：每档存储的接收上限 {@code maxReceive} 就是本档速率，
 * 高档往低档推时对方只收得下低档的量，低档的缓存本身也只够低档的量。</p>
 */
public class MekarsWarpTile extends RelayWarpTile implements IRelayTile {

    /** Ars 的远程折跃起始距离。 */
    private static final double WARP_DISTANCE = 30.0D;

    /** 折跃后实际到账的比例。 */
    private static final double WARP_RETENTION = 0.7D;

    private final RelayKind kind;
    private final RelayTier tier;

    public MekarsWarpTile(RelayKind kind, RelayTier tier, BlockPos pos, BlockState state) {
        super(ModBlockEntities.relay(kind, tier), pos, state);
        this.kind = kind;
        this.tier = tier;
    }

    @Override
    protected SourceStorage createDefaultStorage() {
        int value = kind.value(tier);
        return new SourceStorage(value, value, value) {
            @Override
            public void onContentsChanged() {
                MekarsWarpTile.this.updateBlock();
            }
        };
    }

    /**
     * 单纯按来源上限结算，不走 Ars 那条「判定永远为假 + 缺少 return」的实现。
     * 折跃损耗统一由 {@link #processToList()} 处理。
     */
    @Override
    public int transferSource(ISourceCap from, ISourceCap to) {
        return transferSource(from, to, from.getMaxExtract());
    }

    /**
     * 推送阶段：与 Ars 的分流型一致地按有效目标数量均分，但对「折跃型目标且距离 > 30 格」
     * 追加折跃判定；触发时只到账 70%，未触发时按普通传输 100%。
     */
    @Override
    public void processToList() {
        List<BlockPos> targets = getToList();
        if (targets.isEmpty() || level == null) {
            return;
        }
        int valid = targets.size();
        for (BlockPos pos : targets) {
            if (!level.isLoaded(pos) || !canReceive(pos)) {
                valid--;
            }
        }
        if (valid <= 0) {
            return;
        }
        int share = getSource() / valid;
        if (share == 0) {
            return;
        }
        List<BlockPos> broken = new ArrayList<>();
        for (BlockPos pos : targets) {
            if (!level.isLoaded(pos)) {
                continue;
            }
            BlockEntity target = level.getBlockEntity(pos);
            int moved;
            if (level.getCapability(CapabilityRegistry.SOURCE_CAPABILITY, pos, null) instanceof ISourceCap cap) {
                moved = warpAwareTransfer(cap, target, pos, share);
            } else if (target instanceof AbstractSourceMachine machine) {
                moved = transferSource(this, machine, share);
            } else {
                broken.add(pos);
                continue;
            }
            if (moved > 0) {
                createParticles(worldPosition, pos);
            }
        }
        for (BlockPos pos : broken) {
            getToList().remove(pos);
            updateBlock();
        }
    }

    /** 目标是否还能接收（与 Ars 的分流型同样的判定口径）。 */
    private boolean canReceive(BlockPos pos) {
        if (level.getCapability(CapabilityRegistry.SOURCE_CAPABILITY, pos, null) instanceof ISourceCap cap) {
            return cap.canReceive();
        }
        return level.getBlockEntity(pos) instanceof AbstractSourceMachine machine
                && machine.getSource() < machine.getMaxSource();
    }

    /**
     * 对折跃型目标的推送：超过 30 格且有概率触发时，抽出目标能接收的量、只投递 70%；
     * 其余情况按普通传输。目标能收下的量由对方存储的 {@code maxReceive} 决定，
     * 因此高低档互通时自动取较低的一档。
     */
    private int warpAwareTransfer(ISourceCap target, BlockEntity targetEntity, BlockPos pos, int share) {
        if (targetEntity instanceof RelayWarpTile) {
            double excess = BlockUtil.distanceFrom(level, pos, worldPosition) - WARP_DISTANCE;
            if (excess > 0.0D && level.getRandom().nextFloat() < (float) (excess / 100.0D)) {
                int accepted = target.receiveSource(getSourceStorage().extractSource(share, true), true);
                if (accepted <= 0) {
                    return 0;
                }
                getSourceStorage().extractSource(accepted, false);
                int delivered = Math.max(1, (int) (accepted * WARP_RETENTION));
                target.receiveSource(delivered, false);
                return delivered;
            }
        }
        return transferSource(getSourceStorage(), target, share);
    }

    @Override
    public RelayKind kind() {
        return kind;
    }

    @Override
    public RelayTier tier() {
        return tier;
    }
}