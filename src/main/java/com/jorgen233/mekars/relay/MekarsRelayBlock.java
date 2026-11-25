package com.jorgen233.mekars.relay;

import com.hollingsworth.arsnouveau.common.block.Relay;
import com.jorgen233.mekars.block.IWrenchDismantlable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;

/**
 * 四档魔源中转器的方块：一个类配 20 个实例（5 类 × 4 档）。
 *
 * <p>继承 Ars 的 {@link Relay}，因此碰撞箱、含水、放置、红石禁用（{@code disabled}）、
 * {@code RenderShape.ENTITYBLOCK_ANIMATED} 以及 {@code ITickableBlock} 的 ticker 全部照旧，
 * 本类只把方块实体换成按类别 / 档位创建的版本。</p>
 *
 * <p>方块模型只用于粒子（方块本身由方块实体渲染），与 Ars 的做法一致。
 * 实现 {@link IWrenchDismantlable}，于是任意扳手潜行右键都能像 Mek 机器那样快速拆卸。</p>
 */
public class MekarsRelayBlock extends Relay implements IWrenchDismantlable {

    private final RelayKind kind;
    private final RelayTier tier;

    public MekarsRelayBlock(RelayKind kind, RelayTier tier) {
        // 与 Ars 的中转器一致：石质、2/6 硬度、亮度 8、不遮挡相邻面
        super(BlockBehaviour.Properties.of()
                .sound(SoundType.STONE)
                .strength(2.0F, 6.0F)
                .mapColor(MapColor.STONE)
                .lightLevel(state -> 8)
                .noOcclusion());
        this.kind = kind;
        this.tier = tier;
    }

    /** 本方块属于哪一类中转器。 */
    public RelayKind kind() {
        return kind;
    }

    /** 本方块属于哪一档。 */
    public RelayTier tier() {
        return tier;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return kind.createTile(tier, pos, state);
    }
}