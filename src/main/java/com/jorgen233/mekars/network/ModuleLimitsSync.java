package com.jorgen233.mekars.network;

import com.jorgen233.mekars.Config;
import com.jorgen233.mekars.MekArsMod;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/** 服务端模块上限配置向客户端同步。 */
@EventBusSubscriber(modid = MekArsMod.MODID)
public final class ModuleLimitsSync {
    private ModuleLimitsSync() {
    }

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            PacketDistributor.sendToPlayer(player, currentPayload());
        }
    }

    /** 配置加载/重载后，如果当前存在服务端则广播最新值。 */
    public static void broadcastIfServer() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server != null) {
            PacketDistributor.sendToAllPlayers(currentPayload());
        }
    }

    public static SyncModuleLimitsPayload currentPayload() {
        return new SyncModuleLimitsPayload(
                Config.manaBoostMaxPerPiece,
                Config.manaRegenMaxPerPiece,
                Config.helmetFiberSlots,
                Config.chestplateFiberSlots,
                Config.leggingsFiberSlots,
                Config.bootsFiberSlots);
    }
}
