package com.jorgen233.mekars.machine.converter;

import com.jorgen233.mekars.MekArsMod;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/**
 * 物品级魔源值快照的生命周期。
 *
 * <p>服务器启动时建表；整包数据重载、配置重载和服务器停止时失效。缓存只保存派生数据，
 * 失效后由下一次查询或机器 tick 一次性重建。</p>
 */
@EventBusSubscriber(modid = MekArsMod.MODID)
public final class ConverterSourceCacheEvents {

    private ConverterSourceCacheEvents() {
    }

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        ConverterSourceCache.rebuild();
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        ConverterSourceCache.invalidate();
    }

    @SubscribeEvent
    public static void onDatapackSync(OnDatapackSyncEvent event) {
        // 只有整包重载（没有指定玩家）才改变标签/燃料数据；单个玩家登录不动全局快照。
        if (event.getPlayer() == null) {
            ConverterSourceCache.invalidate();
        }
    }

    @SubscribeEvent
    public static void onConfig(ModConfigEvent event) {
        ConverterSourceCache.invalidate();
    }
}
