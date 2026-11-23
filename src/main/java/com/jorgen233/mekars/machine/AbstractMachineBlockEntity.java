package com.jorgen233.mekars.machine;

import com.jorgen233.mekars.Config;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;

/**
 * 机器方块实体基类（后续 4 台机器共用，见 PLAN §5.3）。
 *
 * <p>自带 FE 缓存并实现 NeoForge 的 {@link IEnergyStorage}，因此能力注册时
 * provider 可以直接返回方块实体自身。子类通过
 * {@link #getEnergyCapacity()} / {@link #getMaxExtractPerTick()} / {@link #acceptsEnergy()}
 * 三个钩子描述自己，并在 {@link #serverTick(Level, BlockPos, BlockState)} 中写业务逻辑。</p>
 */
public abstract class AbstractMachineBlockEntity extends BlockEntity implements IEnergyStorage {
    /** NBT 键：内部能量缓存。 */
    public static final String NBT_ENERGY = "Energy";

    /** 内部能量缓存（FE）。 */
    protected int energy;

    protected AbstractMachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    // ------------------------------------------------------------------
    // 子类钩子
    // ------------------------------------------------------------------

    /** 内部能量缓存上限（FE）。默认取 Config，并防御 config 尚未加载时读到 0（PLAN §6.5）。 */
    public int getEnergyCapacity() {
        return Math.max(1, Config.energyCapacity);
    }

    /** 单次 / 单 tick 允许被外部抽取的上限（FE）。默认与发电速率一致。 */
    public int getMaxExtractPerTick() {
        return Math.max(1, Config.energyPerTick);
    }

    /** 是否接受外部输入能量。发电机为 false（PLAN §6.2）。 */
    public boolean acceptsEnergy() {
        return false;
    }

    /**
     * 是否允许外部抽取能量（PLAN-M2 §3.4）。
     *
     * <p>默认 {@code true}：发电机（M1）不覆写该钩子，行为逐字节不变；
     * 耗电机器（如灌注机）覆写为 {@code false}，否则线缆/能量方块会把它的电抽干。</p>
     */
    public boolean canExtractEnergy() {
        return true;
    }

    /** 服务端每 tick 回调；具体机器在子类覆写（发电机已迁到 Mek 框架，不再走这里）。 */
    public void serverTick(Level level, BlockPos pos, BlockState state) {
        // 基类不做任何事：没有机器逻辑的方块实体保持待机
    }

    /** 把缓存里的能量推给邻居（PLAN §6.3）。 */
    protected void pushEnergy() {
        Level level = this.level;
        if (level == null || level.isClientSide || energy <= 0) {
            return;
        }
        // 单 tick 总预算 = getMaxExtractPerTick()，与"允许被外部抽取"的上限一致，
        // 保证主动推 + 被动抽的总量不会超过发电速率（PLAN §4.3）。
        int budget = Math.min(energy, getMaxExtractPerTick());
        if (budget <= 0) {
            return;
        }
        BlockPos pos = this.getBlockPos();
        for (Direction dir : Direction.values()) {
            if (budget <= 0) {
                break;
            }
            IEnergyStorage target = level.getCapability(
                    Capabilities.EnergyStorage.BLOCK,
                    pos.relative(dir),
                    dir.getOpposite());
            if (target == null || target == this) {
                continue;
            }
            // 先模拟拿到"它愿意收多少"，再按实际接受量扣自身缓存
            int accepted = target.receiveEnergy(budget, true);
            if (accepted <= 0) {
                continue;
            }
            int moved = target.receiveEnergy(Math.min(accepted, budget), false);
            if (moved <= 0) {
                continue;
            }
            energy -= moved;
            budget -= moved;
            setChanged();
        }
    }

    // ------------------------------------------------------------------
    // IEnergyStorage（NeoForge FE）
    // ------------------------------------------------------------------

    @Override
    public int getEnergyStored() {
        return energy;
    }

    @Override
    public int getMaxEnergyStored() {
        return getEnergyCapacity();
    }

    @Override
    public boolean canExtract() {
        // 由子类钩子决定（发电机 true / 耗电机器 false，见 PLAN-M2 §3.4）
        return canExtractEnergy();
    }

    @Override
    public boolean canReceive() {
        return acceptsEnergy();
    }

    @Override
    public int receiveEnergy(int toReceive, boolean simulate) {
        // 发电机不吸电：acceptsEnergy() 为 false 时恒返回 0（PLAN §6.2）
        if (toReceive <= 0 || !acceptsEnergy()) {
            return 0;
        }
        int accepted = Math.min(toReceive, getEnergyCapacity() - energy);
        if (accepted <= 0) {
            return 0;
        }
        if (!simulate) {
            energy += accepted;
            setChanged();
        }
        return accepted;
    }

    @Override
    public int extractEnergy(int toExtract, boolean simulate) {
        if (toExtract <= 0) {
            return 0;
        }
        int extracted = Math.min(Math.min(toExtract, energy), getMaxExtractPerTick());
        if (extracted <= 0) {
            return 0;
        }
        if (!simulate) {
            energy -= extracted;
            setChanged();
        }
        return extracted;
    }

    // ------------------------------------------------------------------
    // 存档
    // ------------------------------------------------------------------

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt(NBT_ENERGY, energy);
    }

    @Override
    public void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        energy = Math.max(0, Math.min(tag.getInt(NBT_ENERGY), getEnergyCapacity()));
    }
}