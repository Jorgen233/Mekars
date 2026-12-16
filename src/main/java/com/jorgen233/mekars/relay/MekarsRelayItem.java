package com.jorgen233.mekars.relay;

import com.jorgen233.mekars.client.relay.MekarsRelayItemGeoModel;
import mekanism.common.item.block.ItemBlockMekanism;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.world.item.Item;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.animatable.client.GeoRenderProvider;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.renderer.GeoItemRenderer;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.function.Consumer;

/**
 * 四档魔源中转器的方块物品。
 *
 * <p>Ars 的中转器物品是 GeckoLib 物品（物品模型 {@code builtin/entity}，由
 * {@link GeoItemRenderer} 直接渲染 3D 模型），这里照搬同一套：实现 {@link GeoItem} 并在
 * {@link #createGeoRenderer} 里给出渲染器。GeckoLib 会拦 {@code BlockEntityWithoutLevelRenderer}
 * 的渲染，所以不需要再注册 {@code IClientItemExtensions}。渲染类只在客户端被加载。</p>
 *
 * <p>按需求不加数值 tooltip：档位信息统一由 Jade 面板显示。</p>
 *
 * <p>物品名由 Mek 的物品基类按档位着色，与 Mek 自家的四档物品一致。</p>
 */
public class MekarsRelayItem extends ItemBlockMekanism<MekarsRelayBlock> implements GeoItem {

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final RelayKind kind;
    private final RelayTier tier;

    public MekarsRelayItem(MekarsRelayBlock block, Item.Properties properties) {
        super(block, properties);
        this.kind = block.kind();
        this.tier = block.tier();
    }

    /** 本物品属于哪一类中转器。 */
    public RelayKind kind() {
        return kind;
    }

    /** 本物品属于哪一档。 */
    public RelayTier tier() {
        return tier;
    }

    @Override
    public RelayTier getTier() {
        return tier;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        // 物品形态只做静态展示，不需要控制器
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    @Override
    public void createGeoRenderer(Consumer<GeoRenderProvider> consumer) {
        consumer.accept(new GeoRenderProvider() {
            @Override
            public BlockEntityWithoutLevelRenderer getGeoItemRenderer() {
                return new GeoItemRenderer<>(new MekarsRelayItemGeoModel(kind));
            }
        });
    }
}
