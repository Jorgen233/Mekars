package com.jorgen233.mekars.relay;

import com.hollingsworth.arsnouveau.api.source.ISpecialSourceProvider;
import com.hollingsworth.arsnouveau.api.util.SourceUtil;
import com.hollingsworth.arsnouveau.client.particle.ParticleUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 四档收集型魔源中转器的方块实体。
 *
 * <p>行为与 Ars 的 {@code RelayCollectorTile} 一致：在普通中转器的每秒传输之外，还会从 5 格内
 * 「未连线」的魔源容器抽取。因为 Ars 的该类同样没有接收方块实体类型的构造器，这里改为继承
 * 本模组的中转器方块实体并逐行照搬扫描逻辑；扫描之后追加 {@link RelayCapabilitySweep}，
 * 把「带 Ars 魔源能力的其他方块」也纳入收集范围（按位置去重，不重复结算）。</p>
 */
public class MekarsCollectorTile extends MekarsRelayTile {

    public MekarsCollectorTile(RelayKind kind, RelayTier tier, BlockPos pos, BlockState state) {
        super(kind, tier, pos, state);
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null || level.isClientSide || disabled
                || level.getGameTime() % 20L != 0L || getSource() >= getMaxSource()) {
            return;
        }
        // Ars 的原始扫描：只处理它认得的魔源罐与特殊来源
        for (ISpecialSourceProvider provider : SourceUtil.canTakeSource(worldPosition, level, 5)) {
            if (getSource() >= getMaxSource()) {
                break;
            }
            if ((getToPos() != null && level.isLoaded(getToPos())
                    && level.getBlockEntity(getToPos()) == provider.getSource())
                    || (getFromPos() != null && level.isLoaded(getFromPos())
                    && level.getBlockEntity(getFromPos()) == provider.getSource())) {
                continue;
            }
            int moved = transferSource(provider.getSource(), this);
            if (moved > 0) {
                ParticleUtil.spawnFollowProjectile(level, provider.getCurrentPos(), worldPosition, getColor());
            }
        }
        // 补全：其他模组（与本模组）带魔源能力的方块
        RelayCapabilitySweep.pull(this);
    }
}