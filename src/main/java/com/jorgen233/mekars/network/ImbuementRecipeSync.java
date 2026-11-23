package com.jorgen233.mekars.network;

import com.jorgen233.mekars.MekArsMod;
import com.jorgen233.mekars.recipe.ImbuementRecipes;
import net.minecraft.server.MinecraftServer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * 配方索引的数据包同步。
 *
 * <p>{@code /reload}（没有具体玩家）时先把配方代际 +1，让所有机器在下一 tick 重新解析选中的配方；
 * 然后把最新的配方索引推给在线玩家 / 刚登录的玩家。客户端的机器界面凭代际判断幽灵图标是否还对得上。</p>
 */
@EventBusSubscriber(modid = MekArsMod.MODID, bus = EventBusSubscriber.Bus.GAME)
public final class ImbuementRecipeSync {

    private ImbuementRecipeSync() {
    }

    @SubscribeEvent
    public static void onDatapackSync(OnDatapackSyncEvent event) {
        // 只有整包重载（没有指定玩家）才换代际；单个玩家登录不动全局代际
        if (event.getPlayer() == null) {
            ImbuementRecipes.bumpGeneration();
        }
        MinecraftServer server = event.getPlayerList().getServer();
        SyncImbuementRecipesPayload payload = ImbuementRecipes.payload(server);
        if (event.getPlayer() != null) {
            PacketDistributor.sendToPlayer(event.getPlayer(), payload);
        } else {
            // 整包重载：所有在线玩家一起刷新
            PacketDistributor.sendToAllPlayers(payload);
        }
    }
}