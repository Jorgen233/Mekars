package com.jorgen233.mekars.registry;

import com.jorgen233.mekars.MekArsMod;
import com.jorgen233.mekars.machine.source.SourceGeneratorTile;
import com.jorgen233.mekars.menu.ImbuementMenu;
import com.jorgen233.mekars.menu.SourceGeneratorContainer;
import mekanism.common.registration.impl.ContainerTypeDeferredRegister;
import mekanism.common.registration.impl.ContainerTypeRegistryObject;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * 容器（菜单）类型注册表。
 *
 * <p>机器走 Mek 的 {@link ContainerTypeDeferredRegister}：容器 id、屏幕注册用的 {@code MenuType}
 * 与 GUI 标题打包在一起，{@code Machine} 的 {@code withGui} 直接引用本类常量，右键时由
 * {@code BlockTile} → {@code tile.openGui(player)} 自动打开。</p>
 *
 * <p>灌注机仍在旧的 {@link DeferredRegister} 上，随灌注机菜单重写一起迁移。</p>
 */
public final class ModMenus {

    /** Mek 容器类型注册器。 */
    public static final ContainerTypeDeferredRegister CONTAINERS = new ContainerTypeDeferredRegister(MekArsMod.MODID);

    /** 魔源发电机的容器类型：{@code mekars:source_generator}。 */
    public static final ContainerTypeRegistryObject<SourceGeneratorContainer> SOURCE_GENERATOR =
            CONTAINERS.register("source_generator", SourceGeneratorTile.class, SourceGeneratorContainer::new);

    /** 旧菜单类型注册表（只剩灌注机，带 {@code BlockPos} 附加数据）。 */
    public static final DeferredRegister<MenuType<?>> MENU_TYPES =
            DeferredRegister.create(Registries.MENU, MekArsMod.MODID);

    /** 魔源灌注机的菜单类型：{@code mekars:imbuement_machine}。 */
    public static final DeferredHolder<MenuType<?>, MenuType<ImbuementMenu>> IMBUEMENT_MACHINE =
            MENU_TYPES.register("imbuement_machine",
                    () -> IMenuTypeExtension.create(ImbuementMenu::create));

    private ModMenus() {
    }
}