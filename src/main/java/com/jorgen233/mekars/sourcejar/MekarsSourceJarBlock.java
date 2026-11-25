package com.jorgen233.mekars.sourcejar;

import mekanism.api.MekanismItemAbilities;
import mekanism.common.tags.MekanismTags;
import mekanism.common.util.WorldUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * 四档魔源罐方块。
 *
 * <p>行为照搬 {@code ars_nouveau:source_jar}：{@code fill} 0–11 的方块状态、含水、比较器输出、
 * 创造模式右键 ±1000、被活塞破坏；魔源本体存在方块实体里，物品形态用
 * {@code ars_nouveau:block_fill_contents} 组件往返。唯一的区别是容量由 {@link SourceJarTier} 给出。</p>
 *
 * <p>碰撞箱与 Ars 源罐完全一致（4 个 box 合并）；模型也复用 Ars 的 12 个 fill 模型，
 * 只在资源包里覆盖罐体框体贴图 {@code #2}。</p>
 */
public class MekarsSourceJarBlock extends Block implements EntityBlock, SimpleWaterloggedBlock {

    /** 魔源罐的填充档位，0 = 空，11 = 满（与 Ars 源罐的模型档位一致）。 */
    public static final IntegerProperty FILL = IntegerProperty.create("fill", 0, 11);

    /** Ars 源罐的碰撞箱。 */
    private static final VoxelShape SHAPE = Shapes.or(
            Block.box(4.0, 13.0, 4.0, 12.0, 14.0, 12.0),
            Block.box(2.0, 0.0, 2.0, 14.0, 2.0, 14.0),
            Block.box(3.0, 2.0, 3.0, 13.0, 13.0, 13.0),
            Block.box(3.0, 14.0, 3.0, 13.0, 16.0, 13.0));

    private final SourceJarTier tier;

    public MekarsSourceJarBlock(SourceJarTier tier) {
        super(BlockBehaviour.Properties.of()
                .sound(SoundType.STONE)
                .strength(2.0F, 6.0F)
                .mapColor(MapColor.STONE)
                .noOcclusion());
        this.tier = tier;
        registerDefaultState(defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, false));
    }

    /** 本方块对应的等级。 */
    public SourceJarTier tier() {
        return tier;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FILL, BlockStateProperties.WATERLOGGED);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MekarsSourceJarTile(tier, pos, state);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public PushReaction getPistonPushReaction(BlockState state) {
        return PushReaction.DESTROY;
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType pathComputationType) {
        return false;
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return state.getValue(BlockStateProperties.WATERLOGGED)
                ? Fluids.WATER.getSource(false)
                : super.getFluidState(state);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        FluidState fluidState = context.getLevel().getFluidState(context.getClickedPos());
        // 放置时方块实体还没就绪，先排一个 tick：等物品上的 block_fill_contents 装进 BE 后再同步 fill 状态
        context.getLevel().scheduleTick(context.getClickedPos(), this, 1);
        return defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, fluidState.getType() == Fluids.WATER);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState,
                                     LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (state.getValue(BlockStateProperties.WATERLOGGED)) {
            level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
        return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        super.tick(state, level, pos, random);
        if (level.getBlockEntity(pos) instanceof MekarsSourceJarTile tile) {
            tile.updateBlock();
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        // 与 Ars 源罐一致：仅创造模式空手右键 ±1000，方便测试
        if (!level.isClientSide && player.isCreative() && level.getBlockEntity(pos) instanceof MekarsSourceJarTile tile) {
            tile.addSource(player.isCrouching() ? -1000 : 1000);
        }
        return super.useWithoutItem(state, level, pos, player, hitResult);
    }

    /**
     * 扳手拆卸：与 Mek 机器一致，潜行右键时走 Mek 的拆卸逻辑。
     *
     * <p>识别方式照 {@code TileEntityMekanism#tryWrench}：物品声明了
     * {@code WRENCH_DISMANTLE} / {@code WRENCH_ROTATE} 能力，或属于 Mek 的配置器标签；
     * 因此其他模组只要支持 Mek 的扳手能力就能自动生效。
     * {@link WorldUtils#dismantleBlock} 会把掉落物直接塞进玩家背包、背包满时才丢到脚下，
     * 并且走战利品表，罐内魔源与自定义名称都保留。</p>
     */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hitResult) {
        if (player.isShiftKeyDown() && isWrench(stack)) {
            if (!level.isClientSide) {
                WorldUtils.dismantleBlock(state, level, pos, level.getBlockEntity(pos), player, stack);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hitResult);
    }

    /** 与 Mek 的 {@code tryWrench} 相同的能力 / 配置器判定，再兜底识别常见扳手标签与物品名。 */
    public static boolean isWrench(ItemStack stack) {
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

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof MekarsSourceJarTile tile && tile.getSource() > 0) {
            int capacity = Math.max(1, tile.getMaxSource());
            int step = (capacity - 1) / 14;
            return step <= 0 ? 15 : (tile.getSource() - 1) / step + 1;
        }
        return 0;
    }
}