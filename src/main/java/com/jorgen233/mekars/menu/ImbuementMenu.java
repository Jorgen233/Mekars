package com.jorgen233.mekars.menu;

import com.jorgen233.mekars.machine.imbuement.ImbuementMachineBlockEntity;
import com.jorgen233.mekars.registry.ModBlocks;
import com.jorgen233.mekars.registry.ModMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * 魔源灌注机容器菜单：固定 46 槽（PLAN-M2 §3.5 / §4.3）。
 *
 * <p>槽位索引（构造期固定，运行期不增删）：</p>
 * <ul>
 *   <li>0：主输入</li>
 *   <li>1..8：基座（固定 8 格，"用前 N 个"由 {@code isPedestalSlotEnabled} 决定）</li>
 *   <li>9：输出</li>
 *   <li>10..36：玩家背包 27 格</li>
 *   <li>37..45：快捷栏 9 格</li>
 * </ul>
 *
 * <p>高频数值（能量 / 魔源 / 进度）走 {@link ContainerData} 的 8 项；
 * {@code ClientboundContainerSetDataPacket} 只发 {@code short}，所以大数值拆高低 16 位（PLAN-M2 R4）。
 * 幽灵图标等低频数据走 {@code SyncImbuementStatePayload}（见 network 包）。</p>
 */
public class ImbuementMenu extends AbstractContainerMenu {

    // ------------------------------------------------------------------
    // ContainerData 索引（PLAN-M2 §3.5）
    // ------------------------------------------------------------------

    public static final int DATA_ENERGY_LO = 0;
    public static final int DATA_ENERGY_HI = 1;
    public static final int DATA_SOURCE_LO = 2;
    public static final int DATA_SOURCE_HI = 3;
    public static final int DATA_PROGRESS = 4;
    public static final int DATA_PROGRESS_MAX = 5;
    public static final int DATA_PEDESTALS = 6;
    public static final int DATA_FLAGS = 7;
    public static final int DATA_COUNT = 8;

    /** 菜单总槽数（与方块实体的 10 格 + 玩家 36 格一致）。 */
    public static final int SLOT_COUNT_TOTAL = 46;

    private final BlockPos pos;
    private final Inventory playerInventory;

    /** 服务端为真实方块实体；客户端通常也存在，但字段值是"未同步的 0"，不能当作数据源。 */
    @Nullable
    private final ImbuementMachineBlockEntity machine;

    /** 槽位数据源：服务端用方块实体，方块消失时退化为占位容器。 */
    private final Container container;

    /** 客户端侧缓存（由 {@code set(int,int)} 写入）。 */
    private final int[] clientData = new int[DATA_COUNT];

    private final ContainerData data;

    public ImbuementMenu(int windowId, Inventory playerInventory, BlockPos pos) {
        super(ModMenus.IMBUEMENT_MACHINE.get(), windowId);
        this.pos = pos;
        this.playerInventory = playerInventory;

        Level level = playerInventory.player.level();
        this.machine = level.getBlockEntity(pos) instanceof ImbuementMachineBlockEntity blockEntity
                ? blockEntity
                : null;
        this.container = this.machine != null
                ? this.machine
                : new SimpleContainer(ImbuementMachineBlockEntity.SLOT_COUNT);

        // ---- 槽位（坐标见 PLAN-M2 §4.2）----
        // 0：主输入
        this.addSlot(new Slot(this.container, ImbuementMachineBlockEntity.SLOT_INPUT, 26, 28));
        // 1..8：基座（TODO(C, PLAN-M2 §3.5)：替换为 PedestalSlot，实现 isActive/mayPlace/getMaxStackSize=1）
        for (int i = 0; i < ImbuementMachineBlockEntity.PEDESTAL_COUNT_MAX; i++) {
            int x = 26 + 20 * (i % 4);
            int y = 60 + 20 * (i / 4);
            this.addSlot(new Slot(this.container, ImbuementMachineBlockEntity.SLOT_PEDESTAL_START + i, x, y));
        }
        // 9：输出（TODO(C)：替换为 OutputSlot，mayPlace 永远 false）
        this.addSlot(new Slot(this.container, ImbuementMachineBlockEntity.SLOT_OUTPUT, 96, 28));
        // 10..36：玩家背包
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInventory, col + row * 9 + 9, 11 + col * 18, 116 + row * 18));
            }
        }
        // 37..45：快捷栏
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInventory, col, 11 + col * 18, 174));
        }

        // ---- 数据槽（必须按"侧"分派，不能按 machine != null 判断，见 PLAN-M2 §3.5）----
        this.data = new ContainerData() {
            @Override
            public int get(int index) {
                if (index < 0 || index >= DATA_COUNT) {
                    return 0;
                }
                if (playerInventory.player.level().isClientSide) {
                    // 客户端只读数据包写入的缓存
                    return clientData[index];
                }
                return machine == null ? 0 : readServer(index);
            }

            @Override
            public void set(int index, int value) {
                if (index >= 0 && index < DATA_COUNT) {
                    clientData[index] = value;
                }
            }

            @Override
            public int getCount() {
                return DATA_COUNT;
            }
        };
        this.addDataSlots(this.data);
    }

    /** 客户端工厂：从附加数据里读回 {@code BlockPos}（PLAN-M2 §3.1）。 */
    public static ImbuementMenu create(int windowId, Inventory playerInventory, RegistryFriendlyByteBuf buffer) {
        return new ImbuementMenu(windowId, playerInventory, buffer.readBlockPos());
    }

    /** 机器位置（服务端校验选择配方包时使用，PLAN-M2 §5.4）。 */
    public BlockPos getPos() {
        return pos;
    }

    // ------------------------------------------------------------------
    // 数值读取（服务端读真实字段，客户端读合并后的缓存）
    // ------------------------------------------------------------------

    /** 能量（FE）；客户端由高低 16 位重组。 */
    public int getEnergy() {
        return mergeHalves(DATA_ENERGY_LO, DATA_ENERGY_HI);
    }

    /** 能量上限（FE）；取方块实体当前配置（客户端也读方块实体，该值只用于显示且不随数据包变化）。 */
    public int getEnergyCapacity() {
        return machine == null ? 0 : machine.getEnergyCapacity();
    }

    /** 魔源。 */
    public int getSource() {
        return mergeHalves(DATA_SOURCE_LO, DATA_SOURCE_HI);
    }

    /** 魔源上限。 */
    public int getSourceCapacity() {
        return machine == null ? 0 : machine.getSourceCapacity();
    }

    /** 当前进度（tick）。 */
    public int getProgress() {
        return data.get(DATA_PROGRESS);
    }

    /** 进度上限（tick）。 */
    public int getProgressMax() {
        return Math.max(1, data.get(DATA_PROGRESS_MAX));
    }

    /** 当前配方需要的基座数量（0..8）。 */
    public int getPedestalCount() {
        return data.get(DATA_PEDESTALS);
    }

    /** 状态位域（见 {@link ImbuementMachineBlockEntity} 的 FLAG_* 常量）。 */
    public int getFlags() {
        return data.get(DATA_FLAGS);
    }

    /** 是否正在推进（flags bit0）。 */
    public boolean isRunning() {
        return (getFlags() & ImbuementMachineBlockEntity.FLAG_RUNNING) != 0;
    }

    private int mergeHalves(int lowIndex, int highIndex) {
        int low = data.get(lowIndex) & 0xFFFF;
        int high = data.get(highIndex) << 16;
        return high | low;
    }

    /** 服务端读真实字段：能量 / 魔源拆成高低 16 位（short 值域 ±32767，PLAN-M2 R4）。 */
    private int readServer(int index) {
        if (machine == null) {
            return 0;
        }
        return switch (index) {
            case DATA_ENERGY_LO -> machine.getEnergyStored() & 0xFFFF;
            case DATA_ENERGY_HI -> (machine.getEnergyStored() >>> 16) & 0xFFFF;
            case DATA_SOURCE_LO -> machine.getSource() & 0xFFFF;
            case DATA_SOURCE_HI -> (machine.getSource() >>> 16) & 0xFFFF;
            case DATA_PROGRESS -> machine.getProgress();
            case DATA_PROGRESS_MAX -> machine.getProgressTicks();
            case DATA_PEDESTALS -> machine.getPedestalCount();
            case DATA_FLAGS -> machine.getFlags();
            default -> 0;
        };
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(ContainerLevelAccess.create(player.level(), pos), player, ModBlocks.IMBUEMENT_MACHINE.get());
    }

    /**
     * shift-click 搬运。
     *
     * <p>TODO(C, PLAN-M2 §3.5/§8 R9)：按分区实现（输出 → 玩家背包；玩家背包 → 输入/基座；输入 ↔ 基座），
     * 必须尊重基座槽 {@code getMaxStackSize() == 1}。本轮返回 {@link ItemStack#EMPTY}（不搬运）。</p>
     */
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }
}