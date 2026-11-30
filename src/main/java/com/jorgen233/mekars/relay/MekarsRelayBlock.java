package com.jorgen233.mekars.relay;

import com.hollingsworth.arsnouveau.common.block.Relay;
import com.jorgen233.mekars.block.IWrenchDismantlable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;

/**
 * 四档魔源中转器的方块：一个类配 20 个实例（5 类 × 4 档）。
 *
 * <p>继承 Ars 的 {@link Relay}，因此碰撞箱、含水、放置、红石禁用（{@code disabled}）、
 * {@code RenderShape.ENTITYBLOCK_ANIMATED} 以及 {@code ITickableBlock} 的 ticker 全部照旧，
 * 本类只把方块实体换成按类别 / 档位创建的版本。</p>
 *
 * <p>方块模型只用于粒子（方块本身由方块实体渲染），与 Ars 的做法一致。
 * 实现 {@link IWrenchDismantlable}，于是任意扳手潜行右键都能像 Mek 机器那样快速拆卸。</p>
 */
public class MekarsRelayBlock extends Relay implements IWrenchDismantlable {

    private final RelayKind kind;
    private final RelayTier tier;

    public MekarsRelayBlock(RelayKind kind, RelayTier tier) {
        // 与 Ars 的中转器一致：石质、2/6 硬度、亮度 8、不遮挡相邻面
        super(BlockBehaviour.Properties.of()
                .sound(SoundType.STONE)
                .strength(2.0F, 6.0F)
                .mapColor(MapColor.STONE)
                .lightLevel(state -> 8)
                .noOcclusion());
        this.kind = kind;
        this.tier = tier;
    }

    /** 本方块属于哪一类中转器。 */
    public RelayKind kind() {
        return kind;
    }

    /** 本方块属于哪一档。 */
    public RelayTier tier() {
        return tier;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return kind.createTile(tier, pos, state);
    }

    /**
     * Create 扳手协议的潜行拆卸入口。
     *
     * <p>签名来自 Create 的 {@code IWrenchable#onSneakWrenched}，编译期不依赖 Create：装了
     * <b>ars_technica</b> 时，它用 {@code @Mixin(Relay.class)} 给 Ars 的中转器补上 {@code IWrenchable}
     * （本类因此也变成 IWrenchable），Create 的 {@code WrenchEventHandler} 随后会在 HIGH 优先级
     * 把任何 {@code c:tools/wrench} 物品（含通用机械的配置工具）对这类方块的右键整块取消，
     * 再回调这里。ars_technica 自带的实现只在「方块类恰好是 Relay」时生效，对本类返回 PASS，
     * 结果就是事件被取消、却没有任何拆卸动作；这里覆盖它，把拆卸接回 Mek 的逻辑。</p>
     *
     * <p>没装 Create / ars_technica 时，本方法只是没有人调用的普通方法。</p>
     */
    public InteractionResult onSneakWrenched(BlockState state, UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        if (player == null || !IWrenchDismantlable.tryDismantle(level, context.getClickedPos(), player, context.getItemInHand())) {
            return InteractionResult.PASS;
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
