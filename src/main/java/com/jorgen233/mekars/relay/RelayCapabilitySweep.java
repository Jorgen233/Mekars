package com.jorgen233.mekars.relay;

import com.hollingsworth.arsnouveau.api.source.ISourceCap;
import com.hollingsworth.arsnouveau.api.source.ISpecialSourceProvider;
import com.hollingsworth.arsnouveau.api.util.SourceUtil;
import com.hollingsworth.arsnouveau.client.particle.ParticleUtil;
import com.hollingsworth.arsnouveau.common.block.tile.RelayTile;
import com.hollingsworth.arsnouveau.setup.registry.CapabilityRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 收集型 / 存放型的邻近扫描补全。
 *
 * <p>Ars 的这两类只认「Ars 自己的魔源罐 + {@code SourceManager} 里登记的特殊来源」，
 * 对其他模组带 Ars 魔源能力的方块（包括本模组的魔源罐以外、其他模组注册的容器）一律看不见。
 * 这里在原扫描之外再扫一次 5 格内带 {@code ars_nouveau:source} 能力的方块：</p>
 *
 * <ol>
 *   <li>去重：先取 Ars 自己那一轮会处理的位置（{@code SourceUtil.canTakeSource / canGiveSource}），
 *       这些位置直接跳过，避免同一个容器在一 tick 内被结算两次；</li>
 *   <li>跳过其他中转器（防止两台机器互相喂源形成回路）与已连线的 to / from 端点（与 Ars 的判断一致）；</li>
 *   <li>按方向取「能收 / 能抽」的能力，用与 Ars 同名的 {@code transferSource} 重载搬源，并照抄粒子效果。</li>
 * </ol>
 *
 * <p>只在服务端、且每 20 tick 由方块实体调用一次。</p>
 */
final class RelayCapabilitySweep {

    /** 与 Ars 收集 / 存放型一致的扫描半径（曼哈顿距离）。 */
    private static final int RANGE = 5;

    /** 存放型：把自身缓存推给邻近的魔源容器。 */
    static void push(RelayTile relay) {
        sweep(relay, true);
    }

    /** 收集型：从邻近的魔源容器抽取。 */
    static void pull(RelayTile relay) {
        sweep(relay, false);
    }

    private static void sweep(RelayTile relay, boolean push) {
        Level level = relay.getLevel();
        if (level == null || level.isClientSide) {
            return;
        }
        BlockPos origin = relay.getBlockPos();
        // Ars 自己那一轮处理的位置：不重复结算
        List<ISpecialSourceProvider> known = push
                ? SourceUtil.canGiveSource(origin, level, RANGE)
                : SourceUtil.canTakeSource(origin, level, RANGE);
        Set<BlockPos> handled = new HashSet<>();
        for (ISpecialSourceProvider provider : known) {
            handled.add(provider.getCurrentPos());
        }

        for (BlockPos pos : BlockPos.withinManhattan(origin, RANGE, RANGE, RANGE)) {
            if (push ? relay.getSource() <= 0 : relay.getSource() >= relay.getMaxSource()) {
                return;
            }
            if (pos.equals(origin) || handled.contains(pos)) {
                continue;
            }
            if (level.getBlockEntity(pos) instanceof RelayTile) {
                continue;
            }
            if (isLinked(relay, pos)) {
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

    /** 与 Ars 相同的排除条件：已经用支配之杖连线到该位置的端点。 */
    private static boolean isLinked(RelayTile relay, BlockPos pos) {
        Level level = relay.getLevel();
        if (level == null) {
            return false;
        }
        BlockPos to = relay.getToPos();
        if (to != null && level.isLoaded(to) && to.equals(pos)) {
            return true;
        }
        BlockPos from = relay.getFromPos();
        return from != null && level.isLoaded(from) && from.equals(pos);
    }

    private RelayCapabilitySweep() {
    }
}