package com.jorgen233.mekars.client.relay;

import com.jorgen233.mekars.relay.MekarsRelayItem;
import com.jorgen233.mekars.relay.RelayKind;
import com.jorgen233.mekars.relay.RelayTier;

/**
 * 物品形态的中转器模型：模型与动画用 Ars 原版，贴图按物品的档位取。
 *
 * <p>物品没有固定的方块实体类型，同一个渲染器要服务所有档位，所以贴图从
 * {@link MekarsRelayItem#tier()} 取；类别由构造参数固定（每个物品各有一个渲染器实例）。</p>
 */
public class MekarsRelayItemGeoModel extends MekarsRelayGeoModel<MekarsRelayItem> {

    public MekarsRelayItemGeoModel(RelayKind kind) {
        super(kind);
    }

    @Override
    protected RelayTier tier(MekarsRelayItem animatable) {
        return animatable.tier();
    }
}
