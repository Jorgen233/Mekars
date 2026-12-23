package com.jorgen233.mekars.relay;

import com.hollingsworth.arsnouveau.api.source.ISourceCap;
import com.hollingsworth.arsnouveau.client.particle.ParticleUtil;
import com.hollingsworth.arsnouveau.common.block.tile.RelayTile;
import com.hollingsworth.arsnouveau.setup.registry.CapabilityRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

import java.util.Set;

/**
 * 收集型 / 存放型的邻近扫描补全。
 *
 * <p>Ars 的这两类只认「Ars 自己的魔源罐 + {@code SourceManager} 里登记的特殊来源」，
 * 对其他模组带 Ars 魔源能力的方块（包括本模组的魔源罐以外、其他模组注册的容器）一律看不见。
 * 这里在原扫描之外再扫一次 5 格内带 {@code ars_nouveau:source} 能力的方块：</p>
 *
 * <ol>
 *   <li>去重：直接使用 {@link RelaySourceScan} 返回的已处理位置，这些位置跳过，
 *       避免同一个容器在一 tick 内被结算两次；</li>
 *   <li>跳过其他中转器（防止两台机器互相喂源形成回路）与已连线的 to / from 端点（与 Ars 的判断一致）；</li>
 *   <li>按方向取「能收 / 能抽」的能力，用与 Ars 同名的 {@code transferSource} 重载搬源，并照抄粒子效果。</li>
 * </ol>
 *
 * <p>只在服务端、且每 20 tick 由方块实体调用一次。</p>
 */
final class RelayCapabilitySweep {

    /** 存放型：把自身缓存推给邻近的魔源容器。 */
    static void push(RelayTile relay, Set<BlockPos> handled) {
        sweep(relay, true, handled);
    }

    /** 收集型：从邻近的魔源容器抽取。 */
    static void pull(RelayTile relay, Set<BlockPos> handled) {
        sweep(relay, false, handled);
    }

    static void sweep(RelayTile relay, boolean push, Set<BlockPos> handled) {
        Level level = relay.getLevel();
        if (level == null || level.isClientSide) {
            return;
        }
        BlockPos origin = relay.getBlockPos();
        for (BlockPos pos : BlockPos.withinManhattan(origin, RelaySourceScan.RANGE, RelaySourceScan.RANGE,
                RelaySourceScan.RANGE)) {
            if (push ? relay.getSource() <= 0 : relay.getSource() >= relay.getMaxSource()) {
                return;
            }
            if (pos.equals(origin) || handled.contains(pos)) {
                continue;
            }
            if (level.getBlockEntity(pos) instanceof RelayTile) {
                continue;
            }
            if (RelaySourceScan.isLinked(relay, pos, null)) {
                continue;
            }
            if (!(level.getCapability(CapabilityRegistry.SOURCE_CAPABILITY, pos, null) instanceof ISourceCap cap)) {
                continue;
            }
            if (push ? !cap.canReceive() : !cap.canExtract()) {
                continue;
            }
            int moved = push
                    ? relay.transferSource(relay.getSourceStorage(), cap)
                    : relay.transferSource(cap, relay.getSourceStorage());
            if (moved > 0) {
                if (push) {
                    ParticleUtil.spawnFollowProjectile(level, origin, pos, relay.getColor());
                } else {
                    ParticleUtil.spawnFollowProjectile(level, pos, origin, relay.getColor());
                }
            }
        }
    }

    private RelayCapabilitySweep() {
    }
}
