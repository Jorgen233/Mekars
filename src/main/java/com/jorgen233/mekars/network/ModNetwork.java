package com.jorgen233.mekars.network;

import com.hollingsworth.arsnouveau.common.crafting.recipes.ImbuementRecipe;
import com.jorgen233.mekars.MekArsMod;
import com.jorgen233.mekars.client.ClientImbuementData;
import com.jorgen233.mekars.machine.imbuement.ImbuementMachineBlockEntity;
import com.jorgen233.mekars.menu.ImbuementMenu;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * 网络包注册（PLAN-M2 §5）。
 *
 * <p>三个包：</p>
 * <ul>
 *   <li>{@link SyncImbuementRecipesPayload}（S→C）：配方索引列表</li>
 *   <li>{@link SyncImbuementStatePayload}（S→C）：单机选中配方 + 幽灵图标</li>
 *   <li>{@link SelectImbuementRecipePayload}（C→S）：选择 / 清除配方</li>
 * </ul>
 *
 * <p><b>专用服务器安全（PLAN-M2 §8.1 R2）</b>：handler 是 common 类里的静态方法，
 * 对 {@code client.*} 的引用全部写在 {@code FMLEnvironment.dist.isClient()} 守卫之后的
 * {@code enqueueWork} lambda 里 —— 类解析延迟到 lambda 真正执行时，专用服务器永远不会触发。</p>
 */
@EventBusSubscriber(modid = MekArsMod.MODID, bus = EventBusSubscriber.Bus.MOD)
public final class ModNetwork {

    private ModNetwork() {
    }

    @SubscribeEvent
    public static void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToClient(
                SyncImbuementRecipesPayload.TYPE,
                SyncImbuementRecipesPayload.STREAM_CODEC,
                ModNetwork::handleRecipes);
        registrar.playToClient(
                SyncImbuementStatePayload.TYPE,
                SyncImbuementStatePayload.STREAM_CODEC,
                ModNetwork::handleState);
        registrar.playToServer(
                SelectImbuementRecipePayload.TYPE,
                SelectImbuementRecipePayload.STREAM_CODEC,
                ModNetwork::handleSelectRecipe);
    }

    // ------------------------------------------------------------------
    // S→C
    // ------------------------------------------------------------------

    private static void handleRecipes(SyncImbuementRecipesPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!FMLEnvironment.dist.isClient()) {
                // 专用服务器不该收到这个包；即使收到也直接忽略，避免加载 client 包下的类
                return;
            }
            ClientImbuementData.setRecipes(payload.entries());
        });
    }

    private static void handleState(SyncImbuementStatePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!FMLEnvironment.dist.isClient()) {
                return;
            }
            ClientImbuementData.setState(
                    payload.pos(), payload.recipeId(), payload.inputGhost(), payload.pedestalGhosts());
        });
    }

    // ------------------------------------------------------------------
    // C→S：选择配方（安全边界，PLAN-M2 §5.4 的校验链，缺一不可）
    // ------------------------------------------------------------------

    private static void handleSelectRecipe(SelectImbuementRecipePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            // 1) 必须正开着这台机器的菜单
            if (!(player.containerMenu instanceof ImbuementMenu menu)) {
                return;
            }
            if (!menu.getPos().equals(payload.pos())) {
                return;
            }
            // 2) 容器仍然有效（8 格内、方块还在）
            if (!menu.stillValid(player)) {
                return;
            }
            if (player.distanceToSqr(
                    payload.pos().getX() + 0.5D,
                    payload.pos().getY() + 0.5D,
                    payload.pos().getZ() + 0.5D) > 64.0D) {
                return;
            }
            if (!(player.level().getBlockEntity(payload.pos()) instanceof ImbuementMachineBlockEntity machine)) {
                return;
            }
            // 3) 配方 id 必须真实存在且确实是灌注配方（伪造 id 被挡）
            if (payload.recipeId().isPresent()) {
                if (player.getServer() == null) {
                    return;
                }
                RecipeHolder<?> holder = player.getServer().getRecipeManager()
                        .byKey(payload.recipeId().get())
                        .orElse(null);
                if (holder == null || !(holder.value() instanceof ImbuementRecipe)) {
                    return;
                }
            }
            machine.setSelectedRecipe(payload.recipeId().orElse(null), player);
        });
    }
}