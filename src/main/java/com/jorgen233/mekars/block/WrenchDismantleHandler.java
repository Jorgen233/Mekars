package com.jorgen233.mekars.block;

import com.jorgen233.mekars.MekArsMod;
import mekanism.common.util.WorldUtils;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * 潜行右键拆卸本模组机器类方块的全局入口。
 *
 * <p>必须挂在 {@link PlayerInteractEvent.RightClickBlock} 上而不是方块自己的 {@code useItemOn}：
 * 原版在潜行持物时会跳过方块交互（{@code flag1}），而多数模组扳手（Pipez、AE2 等）
 * 也没有实现 Mek 的 ItemAbility / 设置 {@code doesSneakBypassUse}。这个事件在所有方块 / 物品交互之前触发，
 * 因此能覆盖任意来源的扳手；识别规则见 {@link IWrenchDismantlable#isWrench}。</p>
 *
 * <p>覆盖的方块：魔源罐与五类魔源中转器。两者都实现 {@link IWrenchDismantlable}。</p>
 */
@EventBusSubscriber(modid = MekArsMod.MODID)
public final class WrenchDismantleHandler {

    private WrenchDismantleHandler() {
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        Level level = event.getLevel();
        if (!(level.getBlockState(event.getPos()).getBlock() instanceof IWrenchDismantlable)) {
            return;
        }
        Player player = event.getEntity();
        if (!player.isShiftKeyDown() || !IWrenchDismantlable.isWrench(event.getItemStack())) {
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