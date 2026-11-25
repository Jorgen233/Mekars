package com.jorgen233.mekars.relay;

import com.hollingsworth.arsnouveau.common.block.tile.RelayTile;
import com.hollingsworth.arsnouveau.common.capability.SourceStorage;
import com.jorgen233.mekars.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 四档普通魔源中转器的方块实体。
 *
 * <p>直接继承 Ars 的 {@link RelayTile}：连线（支配之杖）、每 20 tick 一次的传输、NBT、
 * {@code ISourceCap}、GeckoLib 控制器与准心提示全部沿用 Ars 的行为，本类只做两件事：
 * 按档位给出更大的 {@link SourceStorage}，以及暴露类别 / 档位给界面。</p>
 *
 * <p>存储的三个值（容量、单次接收、单次抽取）都取同一档位值：Ars 的中转器就是
 * 「缓存容量 == 每秒传输上限」，1 秒一跳的缓冲只有在两者相等时才能达到标称吞吐。</p>
 */
public class MekarsRelayTile extends RelayTile implements IRelayTile {

    private final RelayKind kind;
    private final RelayTier tier;

    public MekarsRelayTile(RelayKind kind, RelayTier tier, BlockPos pos, BlockState state) {
        super(ModBlockEntities.relay(kind, tier), pos, state);
        this.kind = kind;
        this.tier = tier;
    }

    /**
     * 本档的魔源存储。内容变化时同步方块实体，Jade 面板与准心才能读到实时值
     * （Ars 原版靠 tick 里的偶发 {@code updateBlock()} 同步，这里改成每次都同步）。
     */
    @Override
    protected SourceStorage createDefaultStorage() {
        int value = kind.value(tier);
        return new SourceStorage(value, value, value) {
            @Override
            public void onContentsChanged() {
                MekarsRelayTile.this.updateBlock();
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