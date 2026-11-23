package com.jorgen233.mekars;

import com.jorgen233.mekars.registry.ModBlockEntities;
import com.jorgen233.mekars.registry.ModBlocks;
import com.jorgen233.mekars.registry.ModCreativeTabs;
import com.jorgen233.mekars.registry.ModItems;
import com.jorgen233.mekars.registry.ModMenus;
import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import org.slf4j.Logger;

/**
 * 模组入口（mekars）。
 *
 * <p>只做两件事：把所有 DeferredRegister 挂到 mod 事件总线、注册 COMMON 配置；
 * 方块 / 物品 / 方块实体 / 容器 / 创造页签的条目分别在 registry 包下的类里声明。</p>
 *
 * <p>注册顺序固定为 方块 → 方块实体 → 容器/菜单 → 创造页签：
 * 方块实体类型引用方块，容器类型引用方块实体类，顺序不能颠倒。</p>
 */
@Mod(MekArsMod.MODID)
public class MekArsMod {
    /** 模组 id，必须与 neoforge.mods.toml 中的 modId 一致。 */
    public static final String MODID = "mekars";

    /** 全局日志器。 */
    public static final Logger LOGGER = LogUtils.getLogger();

    public MekArsMod(IEventBus modEventBus, ModContainer modContainer) {
        // 方块：Mek 注册器（发电机）+ 旧注册器（灌注机）
        ModBlocks.MACHINES.register(modEventBus);
        ModBlocks.BLOCKS.register(modEventBus);
        // 物品：只剩灌注机（发电机 BlockItem 由 BlockDeferredRegister 自动注册）
        ModItems.ITEMS.register(modEventBus);
        // 方块实体类型：Mek 注册器（发电机）+ 旧注册器（灌注机）
        ModBlockEntities.TYPES.register(modEventBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modEventBus);
        // 容器/菜单类型：Mek 注册器（发电机）+ 旧注册器（灌注机）
        ModMenus.CONTAINERS.register(modEventBus);
        ModMenus.MENU_TYPES.register(modEventBus);
        // 创造页签
        ModCreativeTabs.CREATIVE_MODE_TABS.register(modEventBus);

        // COMMON 配置（读取逻辑见 Config#onLoad）
        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC);

        LOGGER.info("Mekanism-Ars Nouveau 已加载（mekars）");
    }
}