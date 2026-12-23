package com.jorgen233.mekars.client.relay;

import com.hollingsworth.arsnouveau.common.block.tile.RelayTile;
import com.jorgen233.mekars.relay.RelayKind;
import com.jorgen233.mekars.relay.RelayTier;

/**
 * 方块形态的中转器模型：模型与动画用 Ars 原版，贴图按档位换成自己的。
 *
 * <p>一个方块实体类型对应一个实例（类别与档位在构造时固定），所以三个资源定位都可以
 * 直接返回常量。渲染由 {@code GeoBlockRenderer} 驱动，方块本身
 * {@code RenderShape.ENTITYBLOCK_ANIMATED}。</p>
 */
public class MekarsRelayBlockGeoModel extends MekarsRelayGeoModel<RelayTile> {

    private final RelayTier tier;

    public MekarsRelayBlockGeoModel(RelayKind kind, RelayTier tier) {
        super(kind);
        this.tier = tier;
    }

    @Override
    protected RelayTier tier(RelayTile animatable) {
        return this.tier;
    }
}
