package com.jorgen233.mekars.client;

import com.jorgen233.mekars.client.screen.drygmy.DrygmySimulatorFactoryScreen;
import com.jorgen233.mekars.client.screen.drygmy.DrygmySimulatorScreen;
import com.jorgen233.mekars.client.screen.imbuement.ImbuementFactoryScreen;
import com.jorgen233.mekars.client.screen.imbuement.ImbuementScreen;
import com.jorgen233.mekars.client.screen.converter.SourceConverterFactoryScreen;
import com.jorgen233.mekars.client.screen.converter.SourceConverterScreen;
import com.jorgen233.mekars.client.screen.enchanting.SourceEnchantingFactoryScreen;
import com.jorgen233.mekars.client.screen.enchanting.SourceEnchantingRoomScreen;
import com.jorgen233.mekars.client.screen.source.SourceGeneratorScreen;
import com.hollingsworth.arsnouveau.common.block.tile.RelayTile;
import com.jorgen233.mekars.machine.source.SourceJarContents;
import com.jorgen233.mekars.MekArsMod;
import com.jorgen233.mekars.client.relay.MekarsRelayBlockGeoModel;
import com.jorgen233.mekars.client.render.RenderSourcePipe;
import com.jorgen233.mekars.machine.converter.ConverterSourceCache;
import com.jorgen233.mekars.menu.DrygmySimulatorFactoryContainer;
import com.jorgen233.mekars.menu.ImbuementFactoryContainer;
import com.jorgen233.mekars.menu.SourceConverterFactoryContainer;
import com.jorgen233.mekars.menu.SourceEnchantingFactoryContainer;
import com.jorgen233.mekars.registry.ModBlockEntities;
import com.jorgen233.mekars.registry.ModBlocks;
import com.jorgen233.mekars.registry.ModMenus;
import com.jorgen233.mekars.relay.RelayKind;
import com.jorgen233.mekars.relay.RelayTier;
import com.jorgen233.mekars.sourcejar.MekarsSourceJarItem;
import com.jorgen233.mekars.sourcejar.SourceJarTier;
import com.jorgen233.mekars.sourcepipe.SourcePipeTier;
import mekanism.common.registration.impl.ContainerTypeRegistryObject;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RecipesUpdatedEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.TextureAtlasStitchedEvent;
import software.bernie.geckolib.renderer.GeoBlockRenderer;

/**
 * 客户端初始化。
 *
 * <p>职责：把屏幕挂到容器类型上、注册魔源罐物品谓词、注册中转器的方块实体渲染器。
 * 所有 {@code net.minecraft.client.*} 引用都集中在本类（以及 client 包内的屏幕 / 渲染类），
 * common 包不得出现客户端类型。</p>
 */
@EventBusSubscriber(modid = MekArsMod.MODID, value = Dist.CLIENT)
public final class ClientSetup {

    private ClientSetup() {
    }

    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.SOURCE_GENERATOR.get(), SourceGeneratorScreen::new);
        event.register(ModMenus.SOURCE_CONVERTER.get(), SourceConverterScreen::new);
        event.register(ModMenus.IMBUEMENT_MACHINE.get(), ImbuementScreen::new);
        event.register(ModMenus.DRYGMY_SIMULATOR.get(), DrygmySimulatorScreen::new);
        event.register(ModMenus.SOURCE_ENCHANTING_ROOM.get(), SourceEnchantingRoomScreen::new);
        for (ContainerTypeRegistryObject<SourceEnchantingFactoryContainer> factory : ModMenus.getSourceEnchantingFactories()) {
            event.register(factory.get(), SourceEnchantingFactoryScreen::new);
        }
        // 德格米模拟工厂：已实装档位共用一个屏幕类
        for (ContainerTypeRegistryObject<DrygmySimulatorFactoryContainer> factory : ModMenus.getDrygmyFactories()) {
            event.register(factory.get(), DrygmySimulatorFactoryScreen::new);
        }
        // 四档工厂共用一个屏幕类
        for (ContainerTypeRegistryObject<ImbuementFactoryContainer> factory : ModMenus.getImbuementFactories()) {
            event.register(factory.get(), ImbuementFactoryScreen::new);
        }
        // 魔源提炼工厂各档同样共用一个屏幕类
        for (ContainerTypeRegistryObject<SourceConverterFactoryContainer> factory : ModMenus.getSourceConverterFactories()) {
            event.register(factory.get(), SourceConverterFactoryScreen::new);
        }
    }

    /**
     * 中转器的方块实体渲染器：模型与动画引用 Ars 原版，贴图按「类别 + 档位」换成自己的。
     *
     * <p>方块本身是 {@code RenderShape.ENTITYBLOCK_ANIMATED}（继承自 Ars 的 {@code Relay}），
     * 所以这里用 GeckoLib 的 {@link GeoBlockRenderer}，与 Ars 注册同类方块的方式一致。</p>
     */
    @SubscribeEvent
    public static void registerBlockEntityRenderers(EntityRenderersEvent.RegisterRenderers event) {
        for (RelayKind kind : RelayKind.values()) {
            for (RelayTier tier : RelayTier.values()) {
                event.registerBlockEntityRenderer(ModBlockEntities.relay(kind, tier),
                        context -> new GeoBlockRenderer<RelayTile>(new MekarsRelayBlockGeoModel(kind, tier)));
            }
        }
        for (SourcePipeTier tier : SourcePipeTier.values()) {
            event.registerBlockEntityRenderer(ModBlockEntities.sourcePipe(tier).get(), RenderSourcePipe::new);
        }
    }

    /** 方块图集缝合后清掉魔源管道内容模型的缓存。 */
    @SubscribeEvent
    public static void onTextureAtlasStitched(TextureAtlasStitchedEvent event) {
        if (TextureAtlas.LOCATION_BLOCKS.equals(event.getAtlas().location())) {
            RenderSourcePipe.onStitch();
        }
    }

    /** 配方/数据同步后清掉物品级魔源值快照，避免界面侧谓词继续使用旧数据。 */
    @SubscribeEvent
    public static void onRecipesUpdated(RecipesUpdatedEvent event) {
        ConverterSourceCache.invalidate();
    }

    /**
     * 魔源罐物品模型的填充谓词：{@code mekars:source} = 当前魔源量 / 该档容量。
     *
     * <p>Ars 自己的 {@code ars_nouveau:source} 谓词按 10,000 固定容量算，四档罐必须用本谓词，
     * 物品模型里的 overrides 才能在正确的档位切换。容量查询放在渲染期，不在注册期。</p>
     */
    @SubscribeEvent
    public static void registerItemProperties(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            for (SourceJarTier tier : SourceJarTier.values()) {
                MekarsSourceJarItem item = ModBlocks.getSourceJar(tier).asItem();
                ItemProperties.register(item,
                        ResourceLocation.fromNamespaceAndPath(MekArsMod.MODID, "source"),
                        (stack, level, entity, seed) -> {
                            int capacity = tier.capacity();
                            int amount = Math.min(SourceJarContents.get(stack), capacity);
                            return capacity <= 0 ? 0.0F : (float) amount / capacity;
                        });
            }
        });
    }
}
