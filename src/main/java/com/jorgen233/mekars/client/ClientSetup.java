package com.jorgen233.mekars.client;

import com.jorgen233.mekars.MekArsMod;
import com.jorgen233.mekars.menu.ImbuementFactoryContainer;
import com.jorgen233.mekars.menu.SourceConverterFactoryContainer;
import com.jorgen233.mekars.registry.ModMenus;
import mekanism.common.registration.impl.ContainerTypeRegistryObject;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

/**
 * 客户端初始化。
 *
 * <p>唯一职责：把屏幕挂到容器类型上。所有 {@code net.minecraft.client.*} 引用都集中在本类
 * （以及 client 包内的屏幕类），common 包不得出现客户端类型。</p>
 */
@EventBusSubscriber(modid = MekArsMod.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientSetup {

    private ClientSetup() {
    }

    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.SOURCE_GENERATOR.get(), SourceGeneratorScreen::new);
        event.register(ModMenus.SOURCE_CONVERTER.get(), SourceConverterScreen::new);
        event.register(ModMenus.IMBUEMENT_MACHINE.get(), ImbuementScreen::new);
        // 四档工厂共用一个屏幕类
        for (ContainerTypeRegistryObject<ImbuementFactoryContainer> factory : ModMenus.getImbuementFactories()) {
            event.register(factory.get(), ImbuementFactoryScreen::new);
        }
        // 魔源转化工厂各档同样共用一个屏幕类
        for (ContainerTypeRegistryObject<SourceConverterFactoryContainer> factory : ModMenus.getSourceConverterFactories()) {
            event.register(factory.get(), SourceConverterFactoryScreen::new);
        }
        event.register(ModMenus.DEBUG_MACHINE.get(), DebugMachineScreen::new);
    }
}