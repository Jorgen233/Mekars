package com.jorgen233.mekars.registry;

import com.hollingsworth.arsnouveau.common.items.data.ArmorPerkHolder;
import com.jorgen233.mekars.MekArsMod;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * 本模组的物品数据组件注册表。
 *
 * <p>目前只有一个 {@code mekars:machine_state}：机器被拆下时，把「不属于方块实体容器、
 * 只在机器 NBT 里」的状态（魔源缓存、加工进度、选中配方）附在物品上，重新放下时原样装回去。
 * 容器内容 / 能量 / 升级卡走 Mek 自己的组件，不在这里。</p>
 */
public final class ModDataComponents {

    /** 数据组件注册器。 */
    public static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, MekArsMod.MODID);

    /**
     * 机器自带状态：{@code mekars:machine_state}，内容是本模组机器自己的 NBT 子集。
     *
     * <p>键由 {@code MachineItemState} 的写读钩子决定；不同机器的键互不冲突（每个键都有机器自带的含意）。
     * 该组件同时参与网络同步，避免客户端看到的物品与服务端不一致。</p>
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<CompoundTag>> MACHINE_STATE =
            COMPONENTS.registerComponentType("machine_state", builder -> builder
                    .persistent(CompoundTag.CODEC)
                    .networkSynchronized(ByteBufCodecs.COMPOUND_TAG));

    /**
     * 暂存的 Ars 盔甲纤维：{@code mekars:stored_threads}。
     *
     * <p>拆下法术纤维单元时把 {@code ARMOR_PERKS} 搬到这里；正常从改动台拆下时由改动台退回纤维并清空，
     * 非改动台路径则保留并在重新装上法术纤维单元时恢复。</p>
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ArmorPerkHolder>> STORED_THREADS =
            COMPONENTS.registerComponentType("stored_threads", builder -> builder
                    .persistent(ArmorPerkHolder.CODEC));

    private ModDataComponents() {
    }
}
