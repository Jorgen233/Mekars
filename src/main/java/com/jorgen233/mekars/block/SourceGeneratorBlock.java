package com.jorgen233.mekars.block;

import com.jorgen233.mekars.Config;
import com.jorgen233.mekars.machine.source.SourceGeneratorBlockEntity;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * 魔源发电机方块：mekars:source_generator。
 *
 * <p>状态：水平朝向 + LIT（运行中发光 7 并切换 _active 模型）。
 * 交互（PLAN §6.1）：空手右键输出状态到动作栏；手持 {@code ars_nouveau:source_gem}
 * 右键注入魔源（创造模式不消耗物品）。发电逻辑在同名方块实体里。</p>
 */
public class SourceGeneratorBlock extends AbstractMachineBlock {
    public static final MapCodec<SourceGeneratorBlock> CODEC = simpleCodec(SourceGeneratorBlock::new);

    /** 运行中状态：为 true 时方块发光 7，并切换到 _active 模型。 */
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    /** 可注入魔源的物品：ars_nouveau:source_gem（用注册键比较，避免硬引用 Ars 的物品类）。 */
    private static final ResourceLocation SOURCE_GEM_ID =
            ResourceLocation.fromNamespaceAndPath("ars_nouveau", "source_gem");

    public SourceGeneratorBlock(BlockBehaviour.Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(LIT, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(LIT);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SourceGeneratorBlockEntity(pos, state);
    }

    // ------------------------------------------------------------------
    // 交互（PLAN §6.1）
    // ------------------------------------------------------------------

    /** 空手右键：动作栏显示能量 / 魔源 / 运行状态（V6 的无 GUI 验证路径）。 */
    @Override
    public InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof SourceGeneratorBlockEntity generator) {
            player.displayClientMessage(createStatusMessage(state, generator), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** 手持魔源宝石右键：往机器里注入 Config.sourcePerGem 点魔源（创造模式不消耗物品）。 */
    @Override
    public ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
        if (!isSourceGem(stack)) {
            return super.useItemOn(stack, state, level, pos, player, hand, hitResult);
        }
        if (level.isClientSide) {
            // 客户端返回 SUCCESS 让手臂摆动；真正逻辑在服务端
            return ItemInteractionResult.sidedSuccess(true);
        }
        if (!(level.getBlockEntity(pos) instanceof SourceGeneratorBlockEntity generator)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        final int capacity = generator.getSourceCapacity();
        final int perGem = Math.max(0, Config.sourcePerGem);
        final int current = generator.getSource();
        if (perGem <= 0) {
            // 功能被 Config 关闭：提示用法，不消耗物品
            player.displayClientMessage(Component.translatable("mekars.status.hint"), true);
            return ItemInteractionResult.sidedSuccess(false);
        }
        if (current >= capacity) {
            // 魔源缓存已满：不消耗物品（PLAN §7.6 的 full 键说的是能量缓存，这里用专用键）
            player.displayClientMessage(Component.translatable("mekars.status.source_full"), true);
            return ItemInteractionResult.sidedSuccess(false);
        }

        int accepted = Math.min(perGem, capacity - current);
        generator.setSource(current + accepted);
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        generator.setChanged();
        player.displayClientMessage(
                Component.translatable("mekars.status.source", generator.getSource()), true);
        return ItemInteractionResult.sidedSuccess(false);
    }

    /** 物品是否为 ars_nouveau:source_gem（按注册键比较，不依赖 Ars 的类）。 */
    private static boolean isSourceGem(ItemStack stack) {
        return !stack.isEmpty() && SOURCE_GEM_ID.equals(BuiltInRegistries.ITEM.getKey(stack.getItem()));
    }

    /** 拼装动作栏状态文本：Energy: x / y FE, Source: n, Running/Idle（满电时追加原因）。 */
    private static Component createStatusMessage(BlockState state, SourceGeneratorBlockEntity generator) {
        boolean running = state.hasProperty(LIT) && state.getValue(LIT);
        MutableComponent message = Component.translatable("mekars.status.energy",
                generator.getEnergyStored(), generator.getMaxEnergyStored());
        message.append(Component.literal(", "))
                .append(Component.translatable("mekars.status.source", generator.getSource()))
                .append(Component.literal(", "))
                .append(Component.translatable(running ? "mekars.status.running" : "mekars.status.idle"));
        if (!running && generator.getEnergyStored() >= generator.getMaxEnergyStored()) {
            // 电池满导致停机时给出原因，避免误判为"有魔源却不发电"
            message.append(Component.literal(", "))
                    .append(Component.translatable("mekars.status.full"));
        }
        return message;
    }
}