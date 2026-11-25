package com.jorgen233.mekars.client.relay;

import com.jorgen233.mekars.MekArsMod;
import com.jorgen233.mekars.relay.RelayKind;
import com.jorgen233.mekars.relay.RelayTier;
import net.minecraft.resources.ResourceLocation;

/**
 * 中转器的 GeckoLib 资源定位。
 *
 * <p>模型与动画直接引用 Ars 原版的 {@code geo/source_*.geo.json} 与
 * {@code animations/source_*_animations.json}（本模组只换贴图，不复制模型资源）；
 * 贴图放在 {@code mekars:textures/block/source_<kind>/<tier>_source_<kind>.png}。</p>
 */
public final class RelayGeoAssets {

    /** Ars 的命名空间：模型与动画都从它读取。 */
    private static final String ARS_NAMESPACE = "ars_nouveau";

    /** Ars 的 3D 模型，例如 {@code ars_nouveau:geo/source_relay.geo.json}。 */
    public static ResourceLocation model(RelayKind kind) {
        return ResourceLocation.fromNamespaceAndPath(ARS_NAMESPACE, "geo/" + kind.geoName() + ".geo.json");
    }

    /** Ars 的动画文件，例如 {@code ars_nouveau:animations/source_relay_animations.json}。 */
    public static ResourceLocation animation(RelayKind kind) {
        return ResourceLocation.fromNamespaceAndPath(ARS_NAMESPACE,
                "animations/" + kind.geoName() + "_animations.json");
    }

    /** 本档自己的贴图，例如 {@code mekars:textures/block/source_relay/basic_source_relay.png}。 */
    public static ResourceLocation texture(RelayKind kind, RelayTier tier) {
        return ResourceLocation.fromNamespaceAndPath(MekArsMod.MODID,
                "textures/block/" + kind.geoName() + "/" + tier.id() + "_" + kind.geoName() + ".png");
    }

    private RelayGeoAssets() {
    }
}