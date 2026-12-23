package com.jorgen233.mekars.machine;

import com.jorgen233.mekars.machine.config.MekarsConfigurable;
import com.jorgen233.mekars.registry.ModDataComponents;
import mekanism.api.IContentsListener;
import mekanism.api.RelativeSide;
import mekanism.api.Upgrade;
import mekanism.common.attachments.component.AttachedSideConfig;
import mekanism.common.capabilities.holder.slot.IInventorySlotHolder;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.registries.MekanismDataComponents;
import mekanism.common.tile.base.TileEntityMekanism;
import mekanism.common.tile.component.config.ConfigInfo;
import mekanism.common.tile.component.config.DataType;
import mekanism.common.tile.prefab.TileEntityConfigurableMachine;
import mekanism.common.util.UpgradeUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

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
public abstract class MekarsMachineTile extends TileEntityConfigurableMachine implements ISourceMachine,
        MekarsConfigurable {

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
     * 客户端每 tick 回调：运转声由本模组自己调度（见 {@code MekarsMachineSound}）。
     *
     * <p>Mek 的 {@code TileEntityMekanism#updateSound} 在本版本有缺陷：它把实例播出去之后从一张
     * 永远为空的表里取实例，取回 {@code null} 就当没播过，于是 20 tick 后再建一个、旧的全部停不掉。
     * 高速机器上这会叠出十几层循环音。这里关掉 Mek 那条路径，改由我们「同坐标只留一个实例」。</p>
     */
    @Override
    protected void onUpdateClient() {
        super.onUpdateClient();
        MachineHooks.onClientTick(this);
    }

    /** 关掉 Mek 自己的发声路径，避免它继续创建停不掉的实例（声音改由 {@link #onUpdateClient()} 驱动）。 */
    @Override
    protected boolean canPlaySound() {
        return false;
    }

    /**
     * 升级窗口里的效果行。
     *
     * <p>默认实现（{@code ITileUpgradable#getInfo}）对速度用的是<b>指数</b>显示（2^卡数），
     * 而 Mek 自己的进度机器与工厂都覆写成 {@link UpgradeUtils#getMultScaledInfo}，显示的是
     * {@code maxUpgradeMultiplier^(卡数/上限)}——8 张 = 10 倍、32 张 = 10000 倍。本模组统一按
     * Mek 进度机器的读法显示，避免出现 2^n 的读数。</p>
     */
    @Override
    public List<Component> getInfo(Upgrade upgrade) {
        return UpgradeUtils.getMultScaledInfo(this, upgrade);
    }

    /**
     * 写「跟着机器走」的自有状态：机器被拆下时写进物品的 {@code mekars:machine_state} 组件。
     *
     * <p>默认什么都不写。子类把魔源、进度、选中配方这类<b>不进容器</b>的字段写在这里，
     * 并让 {@code saveAdditional} 复用同一段逻辑，保证「方块存档」与「物品组件」两边字段一致。</p>
     */
    protected void writeItemState(CompoundTag tag) {
    }

    /** 读回 {@link #writeItemState(CompoundTag)} 写下的内容（机器重新放下时调用）。 */
    protected void readItemState(CompoundTag tag) {
    }

    /**
     * 拆下时收集随身状态。
     *
     * <p>战利品表的 {@code copy_components} 会从这个列表里按白名单取组件写进掉落物，
     * 所以新增字段要同时加进对应方块战利品表的 {@code include}。</p>
     */
    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder builder) {
        super.collectImplicitComponents(builder);
        MachineHooks.collectState(builder, this::writeItemState);
    }

    /**
     * 放下时把随身状态装回方块实体（在 Mek 恢复容器 / 能量 / 升级卡之后调用）。
     *
     * <p>侧配置先按「默认全无」重置一遍，再交给 Mek 的组件写回：本模组各机器在构造里给面设了默认
     * （输入 / 输出 / 能量…），而 Mek 的组件只存「不是无」的面，不重置的话玩家设成「无」的面会丢，
     * 详见 {@link SideConfigPersistence}。</p>
     */
    @Override
    protected void applyImplicitComponents(BlockEntity.DataComponentInput input) {
        SideConfigPersistence.resetToNoneBeforeApply(input.get(MekanismDataComponents.SIDE_CONFIG), this);
        super.applyImplicitComponents(input);
        MachineHooks.applyState(input.get(ModDataComponents.MACHINE_STATE), this::readItemState);
    }

    /**
     * 取配置卡：先让 Mek 写入侧配置 / 弹出 / 红石 / 频率等，再追加本模组自有配置。
     *
     * <p>本模组配置走统一的 {@code MekarsConfigData}；子类只覆写
     * {@link #writeMekarsConfig}，不再各自操作配置卡标签。</p>
     */
    @Override
    public CompoundTag getConfigurationData(HolderLookup.Provider provider, Player player) {
        return writeMekarsConfigCard(super.getConfigurationData(provider, player), player);
    }

    /** 用配置卡：先让 Mek 写回原有设置，再应用本模组配置。 */
    @Override
    public void setConfigurationData(HolderLookup.Provider provider, Player player, CompoundTag data) {
        super.setConfigurationData(provider, player, data);
        applyMekarsConfigCard(data, player);
    }

    /** 当前魔源缓存。 */
    @Override
    public abstract int getSource();

    /** 魔源缓存上限（Config 驱动，至少为 1）。 */
    @Override
    public abstract int getSourceCapacity();
}