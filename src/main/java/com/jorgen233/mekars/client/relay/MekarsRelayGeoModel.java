package com.jorgen233.mekars.client.relay;

import com.jorgen233.mekars.relay.RelayKind;
import com.jorgen233.mekars.relay.RelayTier;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.model.GeoModel;

/**
 * 中转器 GeckoLib 模型的公共基类：模型与动画沿用 Ars 原版，贴图按档位取。
 */
abstract class MekarsRelayGeoModel<T extends GeoAnimatable> extends GeoModel<T> {

    private final RelayKind kind;

    protected MekarsRelayGeoModel(RelayKind kind) {
        this.kind = kind;
    }

    protected abstract RelayTier tier(T animatable);

    @Override
    public ResourceLocation getModelResource(T animatable) {
        return RelayGeoAssets.model(kind);
    }

    @Override
    public ResourceLocation getTextureResource(T animatable) {
        return RelayGeoAssets.texture(kind, tier(animatable));
    }

    @Override
    public ResourceLocation getAnimationResource(T animatable) {
        return RelayGeoAssets.animation(kind);
    }
}
