package com.jorgen233.mekars.block;

import com.jorgen233.mekars.Config;
import com.jorgen233.mekars.machine.ISourceMachine;
import mekanism.common.block.prefab.BlockTile;
import mekanism.common.content.blocktype.BlockTypeTile;
import mekanism.common.tile.base.TileEntityMekanism;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import java.util.function.UnaryOperator;

/**
 * 通用机器方块外壳。
 *
 * <p>只保留一块本模组特有的能力：手持 {@code ars_nouveau:source_gem} 右键往机器里注入魔源。
 * 其余行为全部来自 Mek：</p>
 * <ul>
 *   <li>右键开 GUI 与扳手逻辑 → {@code BlockTile}；</li>
 *   <li>破坏掉落（含内容物）→ 战利品表的 {@code copy_components}，因此这里不写手动掉落，避免复制物品；</li>
 *   <li>朝向、{@code active} 状态、亮度、硬度与抗爆 → {@code Machine} 属性 + {@code BlockTile} 默认值。</li>
 * </ul>
 */
public class MekarsMachineBlock<TILE extends TileEntityMekanism, TYPE extends BlockTypeTile<TILE>>
        extends BlockTile<TILE, TYPE> {

    /** 可注入魔源的物品：ars_nouveau:source_gem（按注册键比较，不硬引用 Ars 的物品类）。 */
    private static final ResourceLocation SOURCE_GEM_ID =
            ResourceLocation.fromNamespaceAndPath("ars_nouveau", "source_gem");

    public MekarsMachineBlock(TYPE type, UnaryOperator<BlockBehaviour.Properties> properties) {
        super(type, properties);
    }

    /**
     * 手持魔源宝石右键：注入 {@code Config.sourcePerGem} 点魔源（创造模式不消耗物品）。
     *
     * <p>只对声明接受这种注入的机器生效（灌注机接受、发电机拒绝）；其余机器与非宝石物品一律交给
     * {@code super}，保证 Mek 的扳手 / 配置卡逻辑不会被抢。</p>
     */
    @Override
    public ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                          Player player, InteractionHand hand, BlockHitResult hitResult) {
        if (!isSourceGem(stack)) {
            return super.useItemOn(stack, state, level, pos, player, hand, hitResult);
        }
        if (!(level.getBlockEntity(pos) instanceof ISourceMachine machine) || !machine.acceptsSourceGemInjection()) {
            return super.useItemOn(stack, state, level, pos, player, hand, hitResult);
        }
        if (level.isClientSide) {
            // 客户端返回 SUCCESS 让手臂摆动；真正逻辑在服务端
            return ItemInteractionResult.sidedSuccess(true);
        }
        final int perGem = Math.max(0, Config.sourcePerGem);
        if (perGem <= 0) {
            // 功能被 Config 关闭：提示用法，不消耗物品
            player.displayClientMessage(Component.translatable("mekars.status.hint"), true);
            return ItemInteractionResult.sidedSuccess(false);
        }
        int added = machine.addSourceFromGem(perGem);
        if (added <= 0) {
            // 魔源缓存已满：不消耗物品
            player.displayClientMessage(Component.translatable("mekars.status.source_full"), true);
            return ItemInteractionResult.sidedSuccess(false);
        }
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        player.displayClientMessage(Component.translatable("mekars.status.source", machine.getSource()), true);
        return ItemInteractionResult.sidedSuccess(false);
    }

    /** 物品是否为 ars_nouveau:source_gem（按注册键比较，不依赖 Ars 的类）。 */
    private static boolean isSourceGem(ItemStack stack) {
        return !stack.isEmpty() && SOURCE_GEM_ID.equals(BuiltInRegistries.ITEM.getKey(stack.getItem()));
    }
}