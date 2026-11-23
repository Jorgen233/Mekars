package com.jorgen233.mekars.machine.source;

import com.hollingsworth.arsnouveau.api.source.ISourceTile;
import com.jorgen233.mekars.Config;
import com.jorgen233.mekars.block.SourceGeneratorBlock;
import com.jorgen233.mekars.machine.AbstractMachineBlockEntity;
import com.jorgen233.mekars.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 魔源发电机方块实体：mekars:source_generator。
 *
 * <p>行为见 PLAN §6.3：魔源不足时节流扫描附近的 {@link ISourceTile}（源罐 / 源井 / 继电器）
 * 拉取魔源；每 tick 消耗固定魔源发电到内部 FE 缓存；再把 FE 推给相邻的能量能力；LIT 与运行同步。</p>
 */
public class SourceGeneratorBlockEntity extends AbstractMachineBlockEntity {
    /** NBT 键：魔源缓存。 */
    public static final String NBT_SOURCE = "Source";

    /** 魔源缓存（Source）。 */
    private int source;

    /** 拉取扫描节流计数器（不持久化）。 */
    private int pullCooldown;

    public SourceGeneratorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SOURCE_GENERATOR.get(), pos, state);
    }

    /** 当前魔源缓存。 */
    public int getSource() {
        return source;
    }

    /** 魔源缓存上限（Config 驱动，至少为 1，避免 config 未加载时读到 0）。 */
    public int getSourceCapacity() {
        return Math.max(1, Config.sourceCapacity);
    }

    /** 直接设置魔源缓存（自动夹到 [0, 容量]）。 */
    public void setSource(int value) {
        this.source = Mth.clamp(value, 0, getSourceCapacity());
    }

    /** 剩余扫描冷却 tick。 */
    public int getPullCooldown() {
        return pullCooldown;
    }

    /** 设置扫描冷却 tick（不会为负）。 */
    public void setPullCooldown(int value) {
        this.pullCooldown = Math.max(0, value);
    }

    /** 每 tick 消耗的魔源量，clamp 到 [1, 缓存上限]（PLAN §6.5 的防御要求）。 */
    public int getSourcePerTick() {
        return Mth.clamp(Config.sourcePerTick, 1, getSourceCapacity());
    }

    @Override
    public void serverTick(Level level, BlockPos pos, BlockState state) {
        if (level.isClientSide) {
            return;
        }

        boolean changed = false;
        final int capacity = getSourceCapacity();
        final int perTick = getSourcePerTick();

        // 1) 补魔源：只在"不够发电"且冷却结束时扫描一次，避免每 tick 扫 729 个方块（PLAN §6.3）
        if (source < perTick && pullCooldown <= 0) {
            int want = capacity - source;
            if (want > 0) {
                int got = pullSourceFromNearby(level, want);
                if (got > 0) {
                    setSource(source + got);
                    changed = true;
                }
            }
            setPullCooldown(Math.max(1, Config.sourcePullInterval));
        }
        pullCooldown = Math.max(0, pullCooldown - 1);

        // 2) 发电：魔源够且电池未满；满电即停、掉 1 FE 即续（无滞回）
        boolean running = false;
        final int energyCapacity = Math.max(1, getEnergyCapacity());
        final int energyPerTick = Math.max(1, Math.min(Config.energyPerTick, energyCapacity));
        if (energy < energyCapacity && source >= perTick) {
            source -= perTick;
            energy = Math.min(energyCapacity, energy + energyPerTick);
            running = true;
            changed = true;
        }

        // 3) 推到相邻能量能力（单 tick 总量 <= getMaxExtractPerTick()）
        if (energy > 0) {
            pushEnergy();
        }

        // 4) LIT 与运行状态同步（只改客户端可见状态，不需要 setChanged）
        if (state.hasProperty(SourceGeneratorBlock.LIT)
                && state.getValue(SourceGeneratorBlock.LIT) != running) {
            level.setBlock(pos, state.setValue(SourceGeneratorBlock.LIT, running), Block.UPDATE_CLIENTS);
        }

        if (changed) {
            setChanged();
        }
    }

    /**
     * 扫描以自身为中心的立方体区域，从实现 {@link ISourceTile} 的方块实体里抽取魔源（PLAN §6.3）。
     *
     * <p>只依赖 Ars 的公开接口 {@code api.source.ISourceTile}，不引用任何 {@code common.*} 具体类；
     * 单次最多抽 {@code want} 点，够用即提前 break。</p>
     *
     * @return 实际抽到的魔源量
     */
    protected int pullSourceFromNearby(Level level, int want) {
        if (want <= 0) {
            return 0;
        }
        final int radius = Mth.clamp(Config.sourceSearchRadius, 1, 16);
        final BlockPos origin = getBlockPos();
        int remaining = want;
        for (BlockPos cursor : BlockPos.betweenClosed(
                origin.offset(-radius, -radius, -radius),
                origin.offset(radius, radius, radius))) {
            if (remaining <= 0) {
                break;
            }
            if (cursor.equals(origin)) {
                continue;
            }
            if (!level.isLoaded(cursor)) {
                continue;
            }
            BlockEntity target = level.getBlockEntity(cursor);
            if (!(target instanceof ISourceTile tile)) {
                continue;
            }
            int available = tile.getSource();
            if (available <= 0) {
                continue;
            }
            // removeSource(int) 返回实际移除量（PLAN §2.2，已 javap 核实）
            int taken = tile.removeSource(Math.min(available, remaining));
            if (taken > 0) {
                remaining -= taken;
                // Ars 的 removeSource 不保证会标脏，这里补一次，避免源罐数值在存盘重载后回滚
                if (target instanceof BlockEntity targetEntity) {
                    targetEntity.setChanged();
                }
            }
        }
        return want - remaining;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt(NBT_SOURCE, source);
    }

    @Override
    public void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        setSource(tag.getInt(NBT_SOURCE));
    }
}