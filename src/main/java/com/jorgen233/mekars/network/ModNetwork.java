package com.jorgen233.mekars.network;

import com.jorgen233.mekars.Config;
import com.jorgen233.mekars.MekArsMod;
import com.jorgen233.mekars.client.data.ClientImbuementData;
import com.jorgen233.mekars.machine.enchanting.EnchantStackMode;
import com.jorgen233.mekars.machine.enchanting.SourceEnchantingRoomTile;
import com.jorgen233.mekars.machine.drygmy.IDrygmyLootNbt;
import com.jorgen233.mekars.machine.imbuement.IImbuementRecipeHolder;
import mekanism.common.inventory.container.tile.MekanismTileContainer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import java.util.function.BiConsumer;

/**
 * 网络包注册。
 *
 * <p>这里注册配方同步 / 选择包与机器开关切换包：</p>
 * <ul>
 *   <li>{@link SyncImbuementRecipesPayload}（S→C）：服务端排好序的配方索引，带幽灵图标；</li>
 *   <li>{@link SelectImbuementRecipePayload}（C→S）：选择 / 清除配方；</li>
 *   <li>德格米 NBT 开关与附魔室锁定开关的 C→S 切换包。</li>
 *   <li>附魔机器激活红格数量的 C→S 增减包。</li>
 *   <li>附魔室与附魔工厂强制堆叠档位的 C→S 设置包。</li>
 * </ul>
 *
 * <p>进度、魔源、基座数、状态位、选中下标与配方代际都走 Mek 的容器追踪器，不再单独发包。</p>
 *
 * <p><b>专用服务器安全</b>：本类是 common 类，对 {@code client.*} 的引用全部写在
 * {@code FMLEnvironment.dist.isClient()} 守卫之后的 {@code enqueueWork} lambda 里，
 * 专用服务器永远不会解析到客户端类。</p>
 */
@EventBusSubscriber(modid = MekArsMod.MODID)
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
                SyncModuleLimitsPayload.TYPE,
                SyncModuleLimitsPayload.STREAM_CODEC,
                ModNetwork::handleModuleLimits);
        registrar.playToServer(
                SelectImbuementRecipePayload.TYPE,
                SelectImbuementRecipePayload.STREAM_CODEC,
                ModNetwork::handleSelectRecipe);
        registrar.playToServer(
                SetDrygmyNbtPayload.TYPE,
                SetDrygmyNbtPayload.STREAM_CODEC,
                ModNetwork::handleSetDrygmyNbt);
        registrar.playToServer(
                SetEnchantLockPayload.TYPE,
                SetEnchantLockPayload.STREAM_CODEC,
                ModNetwork::handleSetEnchantLock);
        registrar.playToServer(
                SetEnchantStackModePayload.TYPE,
                SetEnchantStackModePayload.STREAM_CODEC,
                ModNetwork::handleSetEnchantStackMode);
        registrar.playToServer(
                AdjustEnchantActiveSlotsPayload.TYPE,
                AdjustEnchantActiveSlotsPayload.STREAM_CODEC,
                ModNetwork::handleAdjustEnchantActiveSlots);
    }

    private static void handleRecipes(SyncImbuementRecipesPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!FMLEnvironment.dist.isClient()) {
                // 专用服务器不该收到这个包；即使收到也直接忽略，避免加载 client 包下的类
                return;
            }
            ClientImbuementData.setRecipes(payload.generation(), payload.entries());
        });
    }

    private static void handleModuleLimits(SyncModuleLimitsPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!FMLEnvironment.dist.isClient()) {
                return;
            }
            Config.applySyncedModuleLimits(
                    payload.manaBoostMaxPerPiece(),
                    payload.manaRegenMaxPerPiece(),
                    payload.helmetFiberSlots(),
                    payload.chestplateFiberSlots(),
                    payload.leggingsFiberSlots(),
                    payload.bootsFiberSlots());
        });
    }

    /**
     * C→S 菜单操作共用的校验链：服务端玩家 → 机器菜单 → 菜单仍有效 → 8 格距离 → 目标方块类型与位置。
     * 任一步不通过即丢弃，动作只在服务端执行。
     */
    private static <T> void handleMenuAction(IPayloadContext context, BlockPos pos, Class<T> tileType,
                                             BiConsumer<T, ServerPlayer> action) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            // 1) 必须正开着机器界面（伪造包被挡）
            if (!(player.containerMenu instanceof MekanismTileContainer<?> menu)) {
                return;
            }
            // 2) 菜单仍然有效（方块还在、玩家在 8 格内）
            if (!menu.stillValid(player)) {
                return;
            }
            if (player.distanceToSqr(
                    pos.getX() + 0.5D,
                    pos.getY() + 0.5D,
                    pos.getZ() + 0.5D) > 64.0D) {
                return;
            }
            // 3) 目标方块必须是指定类型，且就是当前界面开着的那台
            BlockEntity blockEntity = player.level().getBlockEntity(pos);
            if (!tileType.isInstance(blockEntity)) {
                return;
            }
            if (!blockEntity.getBlockPos().equals(menu.getTileEntity().getBlockPos())) {
                return;
            }
            action.accept(tileType.cast(blockEntity), player);
        });
    }

    /** 附魔室与四档附魔工厂共用同一个方块实体基类。 */
    private static void handleEnchantingMenuAction(IPayloadContext context, BlockPos pos,
                                                   BiConsumer<SourceEnchantingRoomTile, ServerPlayer> action) {
        handleMenuAction(context, pos, SourceEnchantingRoomTile.class, action);
    }

    // ------------------------------------------------------------------
    // C→S：选择配方（配方 id 的真实性由 setSelectedRecipe 内部解析时校验）
    // ------------------------------------------------------------------

    private static void handleSelectRecipe(SelectImbuementRecipePayload payload, IPayloadContext context) {
        handleMenuAction(context, payload.pos(), IImbuementRecipeHolder.class,
                (holder, player) -> holder.setSelectedRecipe(payload.recipeId().orElse(null), player));
    }

    // ------------------------------------------------------------------
    // C→S：切换德格米机器的「产出带 NBT 战利品」开关
    // ------------------------------------------------------------------

    private static void handleSetDrygmyNbt(SetDrygmyNbtPayload payload, IPayloadContext context) {
        handleMenuAction(context, payload.pos(), IDrygmyLootNbt.class,
                (tile, player) -> tile.setLootNbt(payload.value()));
    }

    // ------------------------------------------------------------------
    // C→S：切换附魔室或附魔工厂的整机单元锁定开关
    // ------------------------------------------------------------------

    private static void handleSetEnchantLock(SetEnchantLockPayload payload, IPayloadContext context) {
        handleEnchantingMenuAction(context, payload.pos(),
                (tile, player) -> tile.setLockEnabled(payload.value()));
    }

    // ------------------------------------------------------------------
    // C→S：设置附魔室或附魔工厂的强制堆叠档位
    // ------------------------------------------------------------------

    private static void handleSetEnchantStackMode(SetEnchantStackModePayload payload, IPayloadContext context) {
        handleEnchantingMenuAction(context, payload.pos(), (tile, player) -> {
            EnchantStackMode mode = EnchantStackMode.byLimit(payload.limit());
            if (mode == null) {
                return;
            }
            tile.setStackMode(mode, player);
        });
    }

    private static void handleAdjustEnchantActiveSlots(AdjustEnchantActiveSlotsPayload payload,
                                                        IPayloadContext context) {
        handleEnchantingMenuAction(context, payload.pos(), (tile, player) -> {
            if (payload.delta() != 1 && payload.delta() != -1) {
                return;
            }
            if (tile.isLockEnabled()) {
                return;
            }
            tile.adjustActiveSlotCount(payload.delta(), player);
        });
    }
}
