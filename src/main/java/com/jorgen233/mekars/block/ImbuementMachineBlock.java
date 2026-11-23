package com.jorgen233.mekars.block;

import com.jorgen233.mekars.machine.imbuement.ImbuementMachineBlockEntity;
import com.jorgen233.mekars.menu.ImbuementMenu;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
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
 * 魔源灌注机方块：mekars:imbuement_machine（PLAN-M2 §3.1）。
 *
 * <p>状态：水平朝向（继承自 {@code AbstractMachineBlock}）+ {@link #LIT}（运行中发光 6 并切换 _active 模型）。
 * 空手右键打开 GUI（46 槽菜单，数据见 {@link ImbuementMenu}）；
 * 破坏时由 {@code playerWillDestroy} 掉落 10 格内容物（战利品表只掉方块自身，避免双份）。</p>
 */
public class ImbuementMachineBlock extends AbstractMachineBlock {
    public static final MapCodec<ImbuementMachineBlock> CODEC = simpleCodec(ImbuementMachineBlock::new);

    /** 运行中状态：为 true 时方块发光 6，并切换到 _active 模型。 */
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    public ImbuementMachineBlock(BlockBehaviour.Properties properties) {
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
        return new ImbuementMachineBlockEntity(pos, state);
    }

    // ------------------------------------------------------------------
    // 交互（PLAN-M2 §3.1）
    // ------------------------------------------------------------------

    /**
     * 空手右键：服务端打开机器 GUI，并把 {@link BlockPos} 写进菜单的附加数据
     * （1.21.1 的 {@code IPlayerExtension#openMenu(MenuProvider, Consumer<RegistryFriendlyByteBuf>)}）。
     */
    @Override
    public InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof ImbuementMachineBlockEntity) {
            player.openMenu(
                    new SimpleMenuProvider(
                            (windowId, inventory, playerEntity) -> new ImbuementMenu(windowId, inventory, pos),
                            Component.translatable("block.mekars.imbuement_machine")),
                    buffer -> buffer.writeBlockPos(pos));
        }
        // 客户端返回 SUCCESS 让手臂摆动；服务端返回 CONSUME（真正逻辑在服务端，上面的 openMenu）
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /**
     * 破坏前把 10 格内容物掉落在原方块位置（PLAN-M2 §3.1 / V15）。
     *
     * <p>内容物不进战利品表，避免"方块掉落 + 内容物掉落"双份。</p>
     */
    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof ImbuementMachineBlockEntity machine) {
            machine.dropAllItems();
        }
        return super.playerWillDestroy(level, pos, state, player);
    }
}