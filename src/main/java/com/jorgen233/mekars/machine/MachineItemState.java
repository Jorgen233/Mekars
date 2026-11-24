package com.jorgen233.mekars.machine;

import com.jorgen233.mekars.registry.ModDataComponents;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import org.jetbrains.annotations.Nullable;

import java.util.function.Consumer;

/**
 * 机器自定义状态在「方块实体 ↔ 物品」之间的搬运。
 *
 * <p>Mek 的机器靠数据组件把内容物（物品 / 能量 / 升级卡 / 侧配置）带在物品上：
 * 拆下时由 {@code BlockEntity#collectImplicitComponents} 收集、战利品表的 {@code copy_components}
 * 过滤后写进物品组件；放下时 {@code BlockItem} 调 {@code BlockEntity#applyComponentsFromItemStack}
 * → {@code applyImplicitComponents} 装回方块实体。</p>
 *
 * <p>本模组机器自己的状态（魔源、加工进度、选中配方）不在这套容器模型里，所以额外注册一个
 * {@code mekars:machine_state} 组件：装拆两侧各调一次这里的方法即可，具体字段由机器自己写读。</p>
 */
public final class MachineItemState {

    /**
     * 收集阶段：把机器状态写进 {@code mekars:machine_state}。
     *
     * @param writer 机器自己的写入逻辑；什么都没写（tag 为空）时不挂组件
     */
    public static void collect(DataComponentMap.Builder builder, Consumer<CompoundTag> writer) {
        CompoundTag state = new CompoundTag();
        writer.accept(state);
        if (!state.isEmpty()) {
            builder.set(ModDataComponents.MACHINE_STATE, state);
        }
    }

    /**
     * 装回阶段：把 {@code mekars:machine_state} 的内容交给机器自己解释。
     *
     * <p>组件由调用方用 {@code DataComponentInput#get} 取出后传进来：{@code BlockEntity.DataComponentInput}
     * 是 {@code BlockEntity} 的 protected 嵌套类型，只有方块实体子类能引用它。</p>
     *
     * @param state  组件内容，可能为 {@code null}（物品上没有该组件）
     * @param reader 机器自己的读取逻辑；组件缺失或为空时不调用
     */
    public static void apply(@Nullable CompoundTag state, Consumer<CompoundTag> reader) {
        if (state != null && !state.isEmpty()) {
            reader.accept(state);
        }
    }

    private MachineItemState() {
    }
}
