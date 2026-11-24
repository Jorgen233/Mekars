package com.jorgen233.mekars.registry;

import com.jorgen233.mekars.MekArsMod;
import com.jorgen233.mekars.machine.debug.DebugMachineTile;
import com.jorgen233.mekars.machine.imbuement.ImbuementFactoryTile;
import com.jorgen233.mekars.machine.imbuement.ImbuementMachineTile;
import com.jorgen233.mekars.machine.source.SourceGeneratorTile;
import com.jorgen233.mekars.menu.DebugMachineContainer;
import com.jorgen233.mekars.menu.ImbuementFactoryContainer;
import com.jorgen233.mekars.menu.ImbuementMachineContainer;
import com.jorgen233.mekars.menu.SourceGeneratorContainer;
import mekanism.common.registration.impl.ContainerTypeDeferredRegister;
import mekanism.common.registration.impl.ContainerTypeRegistryObject;

/**
 * 容器（菜单）类型注册表。
 *
 * <p>机器走 Mek 的 {@link ContainerTypeDeferredRegister}：容器 id、屏幕注册用的 {@code MenuType}
 * 与 GUI 标题打包在一起，{@code Machine} 的 {@code withGui} 直接引用本类常量，右键时由
 * {@code BlockTile} → {@code tile.openGui(player)} 自动打开。</p>
 */
public final class ModMenus {

    /** Mek 容器类型注册器。 */
    public static final ContainerTypeDeferredRegister CONTAINERS = new ContainerTypeDeferredRegister(MekArsMod.MODID);

    /** 魔源发电机的容器类型：{@code mekars:source_generator}。 */
    public static final ContainerTypeRegistryObject<SourceGeneratorContainer> SOURCE_GENERATOR =
            CONTAINERS.register("source_generator", SourceGeneratorTile.class, SourceGeneratorContainer::new);

    /** 魔源灌注机的容器类型：{@code mekars:imbuement_machine}。 */
    public static final ContainerTypeRegistryObject<ImbuementMachineContainer> IMBUEMENT_MACHINE =
            CONTAINERS.register("imbuement_machine", ImbuementMachineTile.class, ImbuementMachineContainer::new);

    /** 调试机器的容器类型：{@code mekars:debug_machine}。 */
    public static final ContainerTypeRegistryObject<DebugMachineContainer> DEBUG_MACHINE =
            CONTAINERS.register("debug_machine", DebugMachineTile.class, DebugMachineContainer::new);

    /** 基础魔源灌注工厂的容器类型：{@code mekars:basic_imbuement_factory}。 */
    public static final ContainerTypeRegistryObject<ImbuementFactoryContainer> BASIC_IMBUEMENT_FACTORY =
            CONTAINERS.register("basic_imbuement_factory", ImbuementFactoryTile.class, ImbuementFactoryContainer::new);

    private ModMenus() {
    }
}