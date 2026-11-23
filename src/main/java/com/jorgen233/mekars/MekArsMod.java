package com.jorgen233.mekars;

import com.jorgen233.mekars.registry.ModBlockEntities;
import com.jorgen233.mekars.registry.ModBlocks;
import com.jorgen233.mekars.registry.ModCreativeTabs;
import com.jorgen233.mekars.registry.ModItems;
import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import org.slf4j.Logger;

/**
 * 模组入口（mekars）。
 *
 * <p>只做三件事：把所有 DeferredRegister 挂到 mod 事件总线、注册 COMMON 配置；
 * 方块 / 物品 / 方块实体 / 创造页签的具体条目分别在 registry 包下的类里声明。</p>
 */
@Mod(MekArsMod.MODID)
public class MekArsMod {
    /** 模组 id，必须与 neoforge.mods.toml 中的 modId 一致。 */
    public static final String MODID = "mekars";

    /** 全局日志器。 */
    public static final Logger LOGGER = LogUtils.getLogger();

    public MekArsMod(IEventBus modEventBus, ModContainer modContainer) {
        // 注册表：方块 / 物品 / 方块实体类型 / 创造页签
        ModBlocks.BLOCKS.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modEventBus);
        ModCreativeTabs.CREATIVE_MODE_TABS.register(modEventBus);

        // COMMON 配置（读取逻辑见 Config#onLoad）
        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC);

        LOGGER.info("Mekanism-Ars Nouveau 已加载（mekars）");
    }
}