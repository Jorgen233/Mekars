package com.jorgen233.mekars.machine;

import mekanism.api.IContentsListener;
import mekanism.common.capabilities.holder.slot.IInventorySlotHolder;
import mekanism.common.tile.base.TileEntityMekanism;
import mekanism.common.tile.prefab.TileEntityConfigurableMachine;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 本模组机器方块实体的公共基类。
 *
 * <p>集中「所有 Mek 机器都要做、但每台机器一模一样」的部分：</p>
 * <ul>
 *   <li>统一继承 {@link TileEntityConfigurableMachine}，白拿安全 / 红石 / 频率 / 比较器 /
 *       侧配置 / 弹出组件 / 升级组件 / 容器追踪器；</li>
 *   <li>默认没有物品槽（{@link #getInitialInventory} 返回 {@code null}）。有槽的机器覆写它，
 *       槽位坐标写在 BE 里，容器侧不再新建 {@code Slot}；</li>
 *   <li>{@link #onUpdateServer()} 必须以 {@code super.onUpdateServer()} 开头，基类在里面 tick 弹出组件；</li>
 *   <li>魔源相关的三个方法供机器方块与 GUI 使用，由子类实现（见 {@link ISourceMachine}）。</li>
 * </ul>
 *
 * <p>本类及其子类不得引用 {@code net.minecraft.client.*}，否则专用服务器会 {@code NoClassDefFoundError}。</p>
 */
public abstract class MekarsMachineTile extends TileEntityConfigurableMachine implements ISourceMachine {

    protected MekarsMachineTile(Holder<Block> block, BlockPos pos, BlockState state) {
        super(block, pos, state);
    }

    /**
     * 通用机器默认没有物品槽（发电机只有 2 个升级虚拟槽，由 {@code MekanismTileContainer} 自动加）。
     */
    @Override
    protected IInventorySlotHolder getInitialInventory(IContentsListener listener) {
        return null;
    }

    /** 服务端每 tick 回调骨架：子类覆写时必须先调基类。 */
    @Override
    protected boolean onUpdateServer() {
        return super.onUpdateServer();
    }

    /**
     * 从魔源宝石注入魔源。
     *
     * @return 实际注入量（0 表示已满或参数非法，调用方据此决定是否消耗物品）
     */
    @Override
    public abstract int addSourceFromGem(int amount);

    /** 当前魔源缓存。 */
    @Override
    public abstract int getSource();

    /** 魔源缓存上限（Config 驱动，至少为 1）。 */
    @Override
    public abstract int getSourceCapacity();

    /** 判断某个方块实体是否为本模组机器。 */
    protected static boolean isMachine(TileEntityMekanism tile) {
        return tile instanceof MekarsMachineTile;
    }
}