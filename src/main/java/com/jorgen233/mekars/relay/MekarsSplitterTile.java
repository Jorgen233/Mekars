package com.jorgen233.mekars.relay;

import com.hollingsworth.arsnouveau.common.block.tile.RelaySplitterTile;
import com.hollingsworth.arsnouveau.common.capability.SourceStorage;
import com.jorgen233.mekars.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 四档分流型魔源中转器的方块实体。
 *
 * <p>继承 Ars 的 {@link RelaySplitterTile}：多源 / 多目标的连线、每秒「按有效端点数量均分」的
 * 抽取与推送、NBT、GeckoLib 控制器全部沿用 Ars，本类只把存储换成按档位放大的版本
 * （基础档是 Ars 2,500 的两倍，之后每档再翻倍）。</p>
 */
public class MekarsSplitterTile extends RelaySplitterTile implements IRelayTile {

    private final RelayKind kind;
    private final RelayTier tier;

    public MekarsSplitterTile(RelayKind kind, RelayTier tier, BlockPos pos, BlockState state) {
        super(ModBlockEntities.relay(kind, tier), pos, state);
        this.kind = kind;
        this.tier = tier;
    }

    /** 本档的魔源存储；内容变化时同步方块实体，Jade 面板才能读到实时值。 */
    @Override
    protected SourceStorage createDefaultStorage() {
        int value = kind.value(tier);
        return new SourceStorage(value, value, value) {
            @Override
            public void onContentsChanged() {
                MekarsSplitterTile.this.updateBlock();
            }
        };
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