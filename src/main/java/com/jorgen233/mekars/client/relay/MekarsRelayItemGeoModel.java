package com.jorgen233.mekars.client.relay;

import com.jorgen233.mekars.relay.MekarsRelayItem;
import com.jorgen233.mekars.relay.RelayKind;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

/**
 * 物品形态的中转器模型：模型与动画用 Ars 原版，贴图按物品的档位取。
 *
 * <p>物品没有固定的方块实体类型，同一个渲染器要服务所有档位，所以贴图从
 * {@link MekarsRelayItem#tier()} 取；类别由构造参数固定（每个物品各有一个渲染器实例）。</p>
 */
public class MekarsRelayItemGeoModel extends GeoModel<MekarsRelayItem> {

    private final RelayKind kind;

    public MekarsRelayItemGeoModel(RelayKind kind) {
        this.kind = kind;
    }

    @Override
    public ResourceLocation getModelResource(MekarsRelayItem animatable) {
        return RelayGeoAssets.model(kind);
    }

    @Override
    public ResourceLocation getTextureResource(MekarsRelayItem animatable) {
        return RelayGeoAssets.texture(kind, animatable.tier());
    }

    @Override
    public ResourceLocation getAnimationResource(MekarsRelayItem animatable) {
        return RelayGeoAssets.animation(kind);
    }
}