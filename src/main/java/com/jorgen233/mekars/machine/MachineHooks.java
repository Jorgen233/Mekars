package com.jorgen233.mekars.machine;

import com.jorgen233.mekars.client.sound.MekarsMachineSound;
import mekanism.common.tile.base.TileEntityMekanism;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import org.jetbrains.annotations.Nullable;

import java.util.function.Consumer;

/**
 * 直接继承 Mek 基类的机器与 {@link MekarsMachineTile} 共用的声音 / 随身状态钩子。
 */
public final class MachineHooks {

    private MachineHooks() {
    }

    /** 客户端每 tick 统一调度运转声。 */
    public static void onClientTick(TileEntityMekanism tile) {
        if (tile.getLevel() != null && tile.getLevel().isClientSide) {
            MekarsMachineSound.tick(tile);
        }
    }

    /** 拆下时收集机器随身状态；在 {@code super.collectImplicitComponents} 之后调用。 */
    public static void collectState(DataComponentMap.Builder builder, Consumer<CompoundTag> writer) {
        MachineItemState.collect(builder, writer);
    }

    /** 放下时装回机器随身状态；在侧配置重置与 {@code super.applyImplicitComponents} 之后调用。 */
    public static void applyState(@Nullable CompoundTag state, Consumer<CompoundTag> reader) {
        MachineItemState.apply(state, reader);
    }
}
