package com.jorgen233.mekars.client;

import com.jorgen233.mekars.MekArsMod;
import com.jorgen233.mekars.registry.ModMenus;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

/**
 * 客户端初始化。
 *
 * <p>唯一职责：把屏幕挂到容器类型上。所有 {@code net.minecraft.client.*} 引用都集中在本类
 * （以及 client 包内的屏幕类），common 包不得出现客户端类型。</p>
 *
 * <ul>
 *   <li>{@code mekars:source_generator} → {@link SourceGeneratorScreen}（Mek 框架）；</li>
 *   <li>{@code mekars:imbuement_machine} → {@link ImbuementScreen}（旧框架，待重写）。</li>
 * </ul>
 */
@EventBusSubscriber(modid = MekArsMod.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientSetup {

    private ClientSetup() {
    }

    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.SOURCE_GENERATOR.get(), SourceGeneratorScreen::new);
        event.register(ModMenus.IMBUEMENT_MACHINE.get(), ImbuementScreen::new);
    }
}