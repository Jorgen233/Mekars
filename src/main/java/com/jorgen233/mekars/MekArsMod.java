package com.jorgen233.mekars;

import com.jorgen233.mekars.registry.ModBlockEntities;
import com.jorgen233.mekars.registry.ModBlocks;
import com.jorgen233.mekars.registry.ModCreativeTabs;
import com.jorgen233.mekars.registry.ModDataComponents;
import com.jorgen233.mekars.registry.ModItems;
import com.jorgen233.mekars.registry.ModMenus;
import com.jorgen233.mekars.registry.ModModules;
import com.jorgen233.mekars.registry.ModRecipeSerializers;
import com.jorgen233.mekars.registry.ModSoundEvents;
import com.mojang.logging.LogUtils;
import mekanism.api.MekanismIMC;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.InterModEnqueueEvent;
import org.slf4j.Logger;

/**
 * 模组入口（mekars）。
 *
 * <p>把所有 DeferredRegister 挂到 mod 事件总线、声明 MekaSuit 模块的 IMC 支持、注册 COMMON 配置；
 * 方块 / 方块实体 / 容器 / 创造页签 / 模块的条目分别在 registry 包下的类里声明。</p>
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

    /** 实测兼容的 Mekanism 主版本线；不匹配时只告警，不阻止加载。 */
    private static final String TESTED_MEKANISM_PREFIX = "10.7.";

    public MekArsMod(IEventBus modEventBus, ModContainer modContainer) {
        // MekaSuit 魔法升级单元模块
        ModModules.MODULES.register(modEventBus);
        // 物品（富集魔源宝石、魔法升级单元这类不依附方块的物品）
        ModItems.ITEMS.register(modEventBus);
        // 方块（BlockItem 由 BlockDeferredRegister 自动注册）
        ModBlocks.MACHINES.register(modEventBus);
        // 四档魔源罐方块（同样是 Block + BlockItem 成对注册）
        ModBlocks.JARS.register(modEventBus);
        // 五类魔源中转器方块（Block + GeckoLib 物品成对注册）
        ModBlocks.RELAYS.register(modEventBus);
        // 魔源管道方块（Block + 工具提示物品成对注册）
        ModBlocks.PIPES.register(modEventBus);
        // 方块实体类型
        ModBlockEntities.TYPES.register(modEventBus);
        // 四档魔源罐的方块实体类型（普通 NeoForge 注册器，不是 Mek 机器）
        ModBlockEntities.SOURCE_JAR_TYPES.register(modEventBus);
        // 五类魔源中转器的方块实体类型（同样是普通 NeoForge 注册器）
        ModBlockEntities.RELAY_TYPES.register(modEventBus);
        // 容器/菜单类型（屏幕在 ClientSetup 里按容器类型挂载）
        ModMenus.CONTAINERS.register(modEventBus);
        // 物品数据组件（机器拆装时随身携带的自有状态）
        ModDataComponents.COMPONENTS.register(modEventBus);
        // 配方序列化器（灌注工厂的工作台升级配方）
        ModRecipeSerializers.RECIPE_SERIALIZERS.register(modEventBus);
        // 声音事件（机器运转声复用富集仓音频，注册自己的事件只为了让字幕写出我们的机器名）
        ModSoundEvents.SOUND_EVENTS.register(modEventBus);
        // 创造页签
        ModCreativeTabs.CREATIVE_MODE_TABS.register(modEventBus);

        // 声明四件 MekaSuit 都支持四个魔法升级单元
        modEventBus.addListener(InterModEnqueueEvent.class, event -> MekanismIMC.addMekaSuitModules(
                ModModules.asHolder(ModModules.MANA_BOOST_UNIT),
                ModModules.asHolder(ModModules.MANA_REGEN_UNIT),
                ModModules.asHolder(ModModules.SPELL_FIBER_UNIT),
                ModModules.asHolder(ModModules.FIBER_UPGRADE_UNIT)));

        // COMMON 配置（读取逻辑见 Config#onLoad）
        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC);

        warnIfUntestedMekanism();
        LOGGER.info("Mekanism-Ars Nouveau 已加载（mekars）");
    }

    /** 机器框架直接建立在 Mekanism 内部类之上，版本越界时给出可定位的提示。 */
    private static void warnIfUntestedMekanism() {
        ModList.get().getModContainerById("mekanism").ifPresent(container -> {
            String version = container.getModInfo().getVersion().toString();
            if (!version.startsWith(TESTED_MEKANISM_PREFIX)) {
                LOGGER.warn("Mekanism 版本 {} 不在实测范围 {}* 内；若机器表现异常，请回退到 10.7.x",
                        version, TESTED_MEKANISM_PREFIX);
            }
        });
    }
}
