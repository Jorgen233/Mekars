package com.jorgen233.mekars.sourcejar;

import com.hollingsworth.arsnouveau.api.source.AbstractSourceMachine;
import com.hollingsworth.arsnouveau.api.source.ISpecialSourceProvider;
import com.hollingsworth.arsnouveau.api.source.SourceManager;
import com.hollingsworth.arsnouveau.common.capability.SourceStorage;
import com.hollingsworth.nuggets.client.overlay.IWorldTooltipProvider;
import com.jorgen233.mekars.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/**
 * 四档魔源罐的方块实体。
 *
 * <p>直接继承 Ars 的 {@link AbstractSourceMachine}，因此魔源 NBT 读写、{@code ISourceCap}、
 * 物品组件的 {@code applyImplicitComponents} / {@code collectImplicitComponents}（破坏 / 放置往返）
 * 全部与 Ars 源罐一致；本类做三件事：按等级给出容量、把容量换算成 {@code fill} 方块状态、
 * 以及把自己登记成 Ars 的「特殊魔源提供者」让附魔装置认得它。
 * 另外实现 Nuggets 的 {@link IWorldTooltipProvider}，让准心指向罐子时沿用 Ars 的「充满程度：x%」文本；
 * Jade 面板的容量条由客户端插件单独绘制。</p>
 */
public class MekarsSourceJarTile extends AbstractSourceMachine implements IWorldTooltipProvider {

    private final SourceJarTier tier;

    /** 登记进 Ars {@code SourceManager} 的包装；只在服务端使用。 */
    private final ISpecialSourceProvider provider = new MekarsSourceJarProvider(this);

    public MekarsSourceJarTile(SourceJarTier tier, BlockPos pos, BlockState state) {
        super(ModBlockEntities.sourceJar(tier), pos, state);
        this.tier = tier;
    }

    /**
     * 罐子加载时登记为 Ars 的「特殊魔源提供者」。
     *
     * <p>Ars 的附魔装置与收集型 / 存放型中转器只扫描 {@code SourceJarTile} 与
     * {@code SourceManager} 登记项，本模组的罐子必须自己登记才会被识别。失效（被拆、区块重载后换成
     * 新实例）时由 {@code SourceManager} 每 60 tick 清理，不会从已消失的罐子里扣源。</p>
     */
    @Override
    public void onLoad() {
        super.onLoad();
        if (level != null && !level.isClientSide) {
            SourceManager.INSTANCE.addInterface(level, provider);
        }
    }

    /** 本方块实体的等级。 */
    public SourceJarTier tier() {
        return tier;
    }

    /**
     * 容量在本档等级上惰性求值；传输速率与 Ars 源罐一样等于容量。
     */
    @Override
    protected SourceStorage createDefaultStorage() {
        int capacity = tier.capacity();
        return new SourceStorage(capacity, capacity) {
            @Override
            public void onContentsChanged() {
                MekarsSourceJarTile.this.updateBlock();
            }
        };
    }

    /**
     * 同步服务端容器状态，并按容量换算出 {@code fill} 档位。
     *
     * <p>换算与 Ars 对 10,000 容量的结果逐档一致：非空时每 1/10 容量进一档，
     * 满仓固定为 11。</p>
     */
    @Override
    public boolean updateBlock() {
        boolean changed = super.updateBlock();
        if (level != null && !level.isClientSide) {
            BlockState state = getBlockState();
            if (state.hasProperty(MekarsSourceJarBlock.FILL)) {
                int fill = computeFill();
                if (state.getValue(MekarsSourceJarBlock.FILL) != fill) {
                    level.setBlock(worldPosition, state.setValue(MekarsSourceJarBlock.FILL, fill), Block.UPDATE_ALL);
                }
            }
        }
        return changed;
    }

    /** 当前魔源量对应的模型档位（0–11）。 */
    private int computeFill() {
        int source = getSource();
        if (source <= 0) {
            return 0;
        }
        int step = Math.max(1, getMaxSource() / 10);
        return Math.min(11, source / step + 1);
    }

    /** 准心 HUD（Ars 的 {@code GuiEntityInfoHUD}）沿用 Ars 源罐的百分比文本。 */
    @Override
    public void getTooltip(List<Component> tooltip) {
        int capacity = Math.max(1, getMaxSource());
        int amount = Math.min(Math.max(0, getSource()), capacity);
        tooltip.add(Component.translatable("ars_nouveau.source_jar.fullness", amount * 100 / capacity));
    }
}