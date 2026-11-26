package com.jorgen233.mekars.relay;

import com.hollingsworth.arsnouveau.api.source.ISpecialSourceProvider;
import com.hollingsworth.arsnouveau.api.util.SourceUtil;
import com.hollingsworth.arsnouveau.client.particle.ParticleUtil;
import com.hollingsworth.arsnouveau.common.block.tile.RelayTile;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 四档存放型魔源中转器的方块实体。
 *
 * <p>行为与 Ars 的 {@code RelayDepositTile} 一致：在普通中转器的每秒传输之外，还会把自身缓存
 * 推给 5 格内「未连线」的魔源容器。不同点只有两处：</p>
 *
 * <ol>
 *   <li>因为 Ars 的该类没有接收方块实体类型的构造器，这里改为继承本模组的中转器方块实体
 *       并逐行照搬它的扫描逻辑，保证注册出来的类型是本模组自己的；</li>
 *   <li>扫描之后追加 {@link RelayCapabilitySweep}：Ars 只认自己的魔源罐与特殊来源，
 *       带魔源能力的其他方块（含本模组魔源罐以外的容器）由这一步补上，按位置去重。</li>
 * </ol>
 */
public class MekarsDepositTile extends MekarsRelayTile {

    public MekarsDepositTile(RelayKind kind, RelayTier tier, BlockPos pos, BlockState state) {
        super(kind, tier, pos, state);
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null || level.isClientSide || disabled
                || level.getGameTime() % 20L != 0L || getSource() <= 0) {
            return;
        }
        // Ars 的原始扫描：只处理它认得的魔源罐与特殊来源
        for (ISpecialSourceProvider provider : SourceUtil.canGiveSource(worldPosition, level, 5)) {
            if (getSource() <= 0) {
                break;
            }
            if ((getToPos() != null && level.isLoaded(getToPos())
                    && level.getBlockEntity(getToPos()) == provider.getSource())
                    || (getFromPos() != null && level.isLoaded(getFromPos())
                    && level.getBlockEntity(getFromPos()) == provider.getSource())) {
                continue;
            }
            if (provider.getSource() instanceof RelayTile) {
                continue;
            }
            transferSource(this, provider.getSource());
            ParticleUtil.spawnFollowProjectile(level, worldPosition, provider.getCurrentPos(), getColor());
        }
        // 补全：其他模组（与本模组）带魔源能力的方块
        RelayCapabilitySweep.push(this);
    }
}