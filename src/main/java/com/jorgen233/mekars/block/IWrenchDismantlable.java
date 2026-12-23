package com.jorgen233.mekars.block;

import mekanism.api.MekanismItemAbilities;
import mekanism.common.tags.MekanismTags;
import mekanism.common.util.WorldUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * 标记接口：本模组里「按 Mek 机器规整」的方块，支持任意扳手潜行右键快速拆卸。
 *
 * <p>实现该接口的方块统一由 {@link WrenchDismantleHandler} 接管，拆卸走 Mek 的
 * {@code WorldUtils.dismantleBlock}：掉落物直接塞进玩家背包、背包满时才丢到脚下，
 * 并且走战利品表，因此方块实体自有的内容物（如魔源罐 / 中转器里的魔源、自定义名称）
 * 只要在战利品表里声明了 {@code copy_components} 就会一并保留。</p>
 *
 * <p>识别规则照 {@code TileEntityMekanism#tryWrench}：物品声明了 {@code WRENCH_DISMANTLE} /
 * {@code WRENCH_ROTATE} 能力，或属于 Mek 的配置器标签；再兜底识别常见扳手标签与注册名。
 * 因此其他模组只要支持 Mek 的扳手能力，或使用了带 {@code wrench} 的标签 / 物品名，就能自动生效。</p>
 */
public interface IWrenchDismantlable {

    /** 与 Mek 的 {@code tryWrench} 相同的能力 / 配置器判定，再兜底识别常见扳手标签与物品名。 */
    static boolean isWrench(ItemStack stack) {
        if (stack.canPerformAction(MekanismItemAbilities.WRENCH_DISMANTLE)
                || stack.canPerformAction(MekanismItemAbilities.WRENCH_ROTATE)
                || stack.is(MekanismTags.Items.CONFIGURATORS)) {
            return true;
        }
        // 其他模组的扳手不一定实现 Mek 的 ItemAbility：只要物品带有路径含 wrench 的标签，或注册名含 wrench，就当作扳手
        if (stack.getItem().builtInRegistryHolder().tags()
                .anyMatch(tag -> tag.location().getPath().contains("wrench"))) {
            return true;
        }
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return id.getPath().contains("wrench");
    }

    /**
     * 潜行持扳手右键时的统一拆卸动作。
     *
     * <p>所有入口（{@code RightClickBlock} 事件、方块的 {@code useItemOn}、Create 扳手协议的
     * {@code onSneakWrenched}）都走这里，保证掉落物一律按 Mek 的方式塞进玩家背包、背包满时才丢在脚下。</p>
     *
     * @return true 表示已接管这次交互，调用方应把结果标成成功并阻止后续逻辑
     */
    static boolean tryDismantle(Level level, BlockPos pos, Player player, ItemStack stack) {
        if (!player.isShiftKeyDown() || !isWrench(stack)) {
            return false;
        }
        if (!level.isClientSide) {
            WorldUtils.dismantleBlock(level.getBlockState(pos), level, pos, level.getBlockEntity(pos), player, stack);
        }
        return true;
    }

    /** 按拆卸结果返回客户端成功 / 服务端消费；未满足扳手拆卸条件时返回 {@link InteractionResult#PASS}。 */
    static InteractionResult dismantleResult(Level level, BlockPos pos, Player player, ItemStack stack) {
        return tryDismantle(level, pos, player, stack)
                ? InteractionResult.sidedSuccess(level.isClientSide)
                : InteractionResult.PASS;
    }
}
