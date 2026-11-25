package com.jorgen233.mekars.sourcejar;

import com.jorgen233.mekars.MekArsMod;
import mekanism.common.util.WorldUtils;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * 潜行右键拆卸魔源罐的全局入口。
 *
 * <p>必须挂在 {@link PlayerInteractEvent.RightClickBlock} 上而不是方块自己的 {@code useItemOn}：
 * 原版在潜行持物时会跳过方块交互（{@code flag1}），而多数模组扳手（Pipez、AE2 等）
 * 也没有实现 Mek 的 ItemAbility / 设置 {@code doesSneakBypassUse}。这个事件在所有方块 / 物品交互之前触发，
 * 因此能覆盖任意来源的扳手；识别规则与 {@link MekarsSourceJarBlock#isWrench} 一致。</p>
 */
@EventBusSubscriber(modid = MekArsMod.MODID)
public final class SourceJarWrenchHandler {

    private SourceJarWrenchHandler() {
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        Level level = event.getLevel();
        if (!(level.getBlockState(event.getPos()).getBlock() instanceof MekarsSourceJarBlock)) {
            return;
        }
        Player player = event.getEntity();
        if (!player.isShiftKeyDown() || !MekarsSourceJarBlock.isWrench(event.getItemStack())) {
            return;
        }
        if (!level.isClientSide) {
            WorldUtils.dismantleBlock(level.getBlockState(event.getPos()), level, event.getPos(),
                    level.getBlockEntity(event.getPos()), player, event.getItemStack());
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
    }
}