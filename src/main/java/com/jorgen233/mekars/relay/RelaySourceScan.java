package com.jorgen233.mekars.relay;

import com.hollingsworth.arsnouveau.api.source.ISpecialSourceProvider;
import com.hollingsworth.arsnouveau.api.util.SourceUtil;
import com.hollingsworth.arsnouveau.client.particle.ParticleUtil;
import com.hollingsworth.arsnouveau.common.block.tile.RelayTile;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 收集型 / 存放型中转器的邻近 Ars 来源扫描。
 *
 * <p>统一周期判定、已连线端点排除与 Ars 原始来源扫描；返回本轮处理过的位置，
 * 供 {@link RelayCapabilitySweep} 跳过，避免同一容器在一 tick 内被结算两次。</p>
 */
final class RelaySourceScan {

    /** 与 Ars 收集 / 存放型一致的扫描半径（曼哈顿距离）。 */
    static final int RANGE = 5;

    /** 每 20 tick 的服务端扫描周期守卫。 */
    static boolean isDue(RelayTile relay, boolean push) {
        Level level = relay.getLevel();
        if (level == null || level.isClientSide || relay.disabled
                || level.getGameTime() % 20L != 0L) {
            return false;
        }
        return push ? relay.getSource() > 0 : relay.getSource() < relay.getMaxSource();
    }

    /**
     * 跑 Ars 原始来源扫描并返回本轮处理过的位置（包括因已连线或自身已满而跳过的位置）。
     */
    static Set<BlockPos> scanArsProviders(RelayTile relay, boolean push) {
        Level level = relay.getLevel();
        BlockPos origin = relay.getBlockPos();
        List<ISpecialSourceProvider> providers = push
                ? SourceUtil.canGiveSource(origin, level, RANGE)
                : SourceUtil.canTakeSource(origin, level, RANGE);
        Set<BlockPos> handled = new HashSet<>();
        for (ISpecialSourceProvider provider : providers) {
            BlockPos sourcePos = provider.getCurrentPos();
            handled.add(sourcePos);
            if (push ? relay.getSource() <= 0 : relay.getSource() >= relay.getMaxSource()) {
                break;
            }
            if (isLinked(relay, sourcePos, provider.getSource())) {
                continue;
            }
            if (push) {
                if (provider.getSource() instanceof RelayTile) {
                    continue;
                }
                relay.transferSource(relay, provider.getSource());
                ParticleUtil.spawnFollowProjectile(level, origin, sourcePos, relay.getColor());
            } else {
                int moved = relay.transferSource(provider.getSource(), relay);
                if (moved > 0) {
                    ParticleUtil.spawnFollowProjectile(level, sourcePos, origin, relay.getColor());
                }
            }
        }
        return handled;
    }

    /**
     * 已用支配之杖连线到该位置 / 该来源方块实体的端点判定。
     *
     * <p>{@code source} 非空时按方块实体实例比较（与 Ars 原始扫描一致）；
     * 为空时按坐标比较（能力扫描没有固定来源实例）。</p>
     */
    static boolean isLinked(RelayTile relay, BlockPos pos, @Nullable Object source) {
        Level level = relay.getLevel();
        if (level == null) {
            return false;
        }
        return isLinkedEndpoint(level, relay.getToPos(), pos, source)
                || isLinkedEndpoint(level, relay.getFromPos(), pos, source);
    }

    private static boolean isLinkedEndpoint(Level level, @Nullable BlockPos endpoint, BlockPos pos,
                                            @Nullable Object source) {
        if (endpoint == null || !level.isLoaded(endpoint)) {
            return false;
        }
        return source != null ? level.getBlockEntity(endpoint) == source : endpoint.equals(pos);
    }

    private RelaySourceScan() {
    }
}
