package com.jorgen233.mekars;

import com.jorgen233.mekars.network.ModuleLimitsSync;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 模组 COMMON 配置。
 *
 * <p>静态字段先写死默认值，保证 config 尚未加载时业务代码也不会读到 0；
 * 真实数值在 {@link ModConfigEvent.Loading} / {@link ModConfigEvent.Reloading} 时刷新。</p>
 */
@EventBusSubscriber(modid = MekArsMod.MODID)
public class Config {
    private static final String CONFIG_LANG = "mekars.configuration.";
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    // 默认值：spec 与静态字段共用，避免配置尚未加载时与加载后的默认值漂移
    private static final String DEFAULT_SOURCE_PIPE_BLACKLIST = "ars_nouveau:imbuement_chamber";
    private static final int DEFAULT_SOURCE_PER_GEM = 500;

    private static final int DEFAULT_BASIC_SOURCE_PIPE_TRANSFER_RATE = 50;
    private static final int DEFAULT_BASIC_SOURCE_PIPE_CAPACITY = 1_000;
    private static final int DEFAULT_RELAY_UPGRADE_MULTIPLIER = 2;
    private static final int DEFAULT_SOURCE_JAR_CAPACITY_MULTIPLIER = 4;

    private static final int DEFAULT_GENERATOR_ENERGY_PER_TICK = 640;
    private static final int DEFAULT_GENERATOR_ENERGY_CAPACITY = 160_000;
    private static final int DEFAULT_GENERATOR_SOURCE_PER_TICK = 4;
    private static final int DEFAULT_GENERATOR_SOURCE_CAPACITY = 20_000;
    private static final int DEFAULT_GENERATOR_SOURCE_MAX_RECEIVE = 1_000_000;

    private static final int DEFAULT_IMBUEMENT_PROCESS_TICKS = 200;
    private static final int DEFAULT_IMBUEMENT_ENERGY_PER_TICK = 200;
    private static final int DEFAULT_IMBUEMENT_ENERGY_CAPACITY = 40_000;
    private static final int DEFAULT_IMBUEMENT_SOURCE_CAPACITY = 10_000;
    private static final int DEFAULT_IMBUEMENT_SOURCE_MAX_RECEIVE = 1_000_000;

    private static final int DEFAULT_CONVERTER_PROCESS_TICKS = 100;
    private static final int DEFAULT_CONVERTER_ENERGY_PER_TICK = 200;
    private static final int DEFAULT_CONVERTER_ENERGY_CAPACITY = 80_000;
    private static final int DEFAULT_CONVERTER_SOURCE_CAPACITY = 10_000;
    private static final int DEFAULT_CONVERTER_SOURCE_MAX_EMIT = 1_000_000;

    private static final int DEFAULT_DRYGMY_PROCESS_TICKS = 1_200;
    private static final int DEFAULT_DRYGMY_ENERGY_PER_TICK = 640;
    private static final int DEFAULT_DRYGMY_ENERGY_CAPACITY = 320_000;
    private static final int DEFAULT_DRYGMY_SOURCE_PER_CYCLE = 1_000;
    private static final int DEFAULT_DRYGMY_SOURCE_CAPACITY = 10_000;
    private static final int DEFAULT_DRYGMY_SOURCE_MAX_RECEIVE = 1_000_000;
    private static final int DEFAULT_DRYGMY_LOOT_PER_CYCLE = 4;
    private static final boolean DEFAULT_DRYGMY_LOOT_NBT = false;
    private static final double DEFAULT_DRYGMY_EXP_RATIO = 0.25D;

    private static final int DEFAULT_ENCHANT_PROCESS_TICKS = 400;
    private static final int DEFAULT_ENCHANT_ENERGY_PER_TICK = 200;
    private static final int DEFAULT_ENCHANT_ENERGY_CAPACITY = 40_000;
    private static final int DEFAULT_ENCHANT_SOURCE_PER_UNIT = 10_000;
    private static final int DEFAULT_ENCHANT_SOURCE_MAX_RECEIVE = 1_000_000;

    private static final int DEFAULT_MANA_BOOST_MAX_PER_PIECE = 3;
    private static final int DEFAULT_MANA_REGEN_MAX_PER_PIECE = 4;

    private static final List<Integer> DEFAULT_HELMET_FIBER_SLOTS = List.of(1, 1, 3);
    private static final List<Integer> DEFAULT_CHESTPLATE_FIBER_SLOTS = List.of(1, 2, 3);
    private static final List<Integer> DEFAULT_LEGGINGS_FIBER_SLOTS = List.of(1, 2, 3);
    private static final List<Integer> DEFAULT_BOOTS_FIBER_SLOTS = List.of(1, 2, 2);

    // ------------------------------------------------------------------
    // 通用
    // ------------------------------------------------------------------

    static {
        BUILDER
                .comment("机器与魔源管道共用的设置")
                .translation(CONFIG_LANG + "general")
                .push("general");
    }

    private static final ModConfigSpec.IntValue SOURCE_PER_GEM = BUILDER
            .comment("一枚 ars_nouveau:source_gem 折算的魔源量（魔源宝石块按四倍计算）")
            .translation(CONFIG_LANG + "general.source_per_gem")
            .defineInRange("sourcePerGem", DEFAULT_SOURCE_PER_GEM, 0, 100_000);

    private static final ModConfigSpec.ConfigValue<List<? extends String>> SOURCE_PIPE_BLACKLIST = BUILDER
            .comment("魔源管道不连接的方块黑名单（方块注册名）；默认禁用只能进不能出的 Ars 灌注室",
                    "整合包作者可按方块 ID 增删；留空表示不启用任何黑名单")
            .translation(CONFIG_LANG + "general.source_pipe_blacklist")
            .defineListAllowEmpty("sourcePipeBlacklist",
                    List.of(DEFAULT_SOURCE_PIPE_BLACKLIST),
                    () -> DEFAULT_SOURCE_PIPE_BLACKLIST,
                    value -> value instanceof String string && ResourceLocation.tryParse(string) != null);

    static {
        BUILDER.pop();
    }

    // ------------------------------------------------------------------
    // 存储与传输
    // ------------------------------------------------------------------

    static {
        BUILDER
                .comment("魔源管道、魔源中转器与魔源罐的存储与传输设置")
                .translation(CONFIG_LANG + "transport")
                .push("transport");
    }

    private static final ModConfigSpec.IntValue BASIC_SOURCE_PIPE_TRANSFER_RATE = BUILDER
            .comment("基础魔源管道每 tick 的传输速率（每个 PULL 面的抽取上限）；",
                    "往后每个等级都是上个等级的 2 倍")
            .translation(CONFIG_LANG + "transport.basic_source_pipe_transfer_rate")
            .defineInRange("basicSourcePipeTransferRate", DEFAULT_BASIC_SOURCE_PIPE_TRANSFER_RATE, 1, 10_000);

    private static final ModConfigSpec.IntValue BASIC_SOURCE_PIPE_CAPACITY = BUILDER
            .comment("基础魔源管道的魔源缓存；往后每个等级都是上个等级的 2 倍")
            .translation(CONFIG_LANG + "transport.basic_source_pipe_capacity")
            .defineInRange("basicSourcePipeCapacity", DEFAULT_BASIC_SOURCE_PIPE_CAPACITY, 1, 1_000_000);

    private static final ModConfigSpec.IntValue RELAY_UPGRADE_MULTIPLIER = BUILDER
            .comment("魔源中转器每档相对上一档的倍率（速率与缓存同步放大）；",
                    "默认 2 表示每档翻倍，设为 1 时四档都与 Ars 普通中转器一致")
            .translation(CONFIG_LANG + "transport.relay_upgrade_multiplier")
            .defineInRange("relayUpgradeMultiplier", DEFAULT_RELAY_UPGRADE_MULTIPLIER, 1, 16);

    private static final ModConfigSpec.IntValue SOURCE_JAR_CAPACITY_MULTIPLIER = BUILDER
            .comment("魔源罐每档相对上一档的容量倍率；基础档相对 Ars 源罐也乘该倍率，",
                    "默认 4 即 Ars 源罐的 4 / 16 / 64 / 256 倍")
            .translation(CONFIG_LANG + "transport.source_jar_capacity_multiplier")
            .defineInRange("sourceJarCapacityMultiplier", DEFAULT_SOURCE_JAR_CAPACITY_MULTIPLIER, 2, 8);

    static {
        BUILDER.pop();
    }

    // ------------------------------------------------------------------
    // 魔源发电机
    // ------------------------------------------------------------------

    static {
        BUILDER
                .comment("魔源发电机的设置")
                .translation(CONFIG_LANG + "source_generator")
                .push("sourceGenerator");
    }

    private static final ModConfigSpec.IntValue ENERGY_PER_TICK = BUILDER
            .comment("发电速率（内部焦耳/t；界面 ÷2.5 = 256 FE/t）",
                    "设计口径：恰好带动 1 台默认速度的德格米模拟仓（640 J/t），",
                    "或本模组其余 3 台单机（灌注 / 提炼 / 附魔各 200 J/t，合计 600 J/t）",
                    "每 1 点魔源发多少电 = 本值 ÷ sourcePerTick ÷ 2.5")
            .translation(CONFIG_LANG + "source_generator.energy_per_tick")
            .defineInRange("energyPerTick", DEFAULT_GENERATOR_ENERGY_PER_TICK, 1, 100_000);

    private static final ModConfigSpec.IntValue SOURCE_PER_TICK = BUILDER
            .comment("每 tick 消耗的魔源（Source）；4 × 160 J = 640 J，即每 1 点魔源发 64 FE，",
                    "是灌注一颗魔源宝石成本（32 FE/源）的 2 倍",
                    "调档取 256 的约数才能保住整数收益：8 = 保本、2 = 4 倍")
            .translation(CONFIG_LANG + "source_generator.source_per_tick")
            .defineInRange("sourcePerTick", DEFAULT_GENERATOR_SOURCE_PER_TICK, 1, 10_000);

    private static final ModConfigSpec.IntValue SOURCE_CAPACITY = BUILDER
            .comment("发电机内部魔源缓存上限（Source）；默认 20000，够放 5 颗富集魔源宝石（4,000 × 5）")
            .translation(CONFIG_LANG + "source_generator.source_capacity")
            .defineInRange("sourceCapacity", DEFAULT_GENERATOR_SOURCE_CAPACITY, 100, 1_000_000);

    static {
        BUILDER.pop();
    }

    // ------------------------------------------------------------------
    // 魔源灌注机
    // ------------------------------------------------------------------

    static {
        BUILDER
                .comment("魔源灌注机及各级工厂共用的设置")
                .translation(CONFIG_LANG + "imbuement")
                .push("imbuement");
    }

    private static final ModConfigSpec.IntValue IMBUEMENT_PROCESS_TICKS = BUILDER
            .comment("魔源灌注机单次加工耗时（tick）；默认 200 = 10 秒，与 Mek 冶金灌注机一致")
            .translation(CONFIG_LANG + "imbuement.process_ticks")
            .defineInRange("processTicks", DEFAULT_IMBUEMENT_PROCESS_TICKS, 1, 72_000);

    private static final ModConfigSpec.IntValue IMBUEMENT_ENERGY_PER_TICK = BUILDER
            .comment("魔源灌注机加工时每 tick 耗电（内部焦耳/t；界面 ÷2.5 = 80 FE/t）",
                    "200 tick × 200 J = 40,000 J = 16,000 FE/次")
            .translation(CONFIG_LANG + "imbuement.energy_per_tick")
            .defineInRange("energyPerTick", DEFAULT_IMBUEMENT_ENERGY_PER_TICK, 1, 100_000);

    private static final ModConfigSpec.IntValue IMBUEMENT_SOURCE_CAPACITY = BUILDER
            .comment("魔源灌注机魔源缓存上限（Source）；必须 >= 目标配方的 source，否则该配方无法启动")
            .translation(CONFIG_LANG + "imbuement.source_capacity")
            .defineInRange("sourceCapacity", DEFAULT_IMBUEMENT_SOURCE_CAPACITY, 100, 1_000_000);

    static {
        BUILDER.pop();
    }

    // ------------------------------------------------------------------
    // 魔源提炼机与四档魔源提炼工厂
    // ------------------------------------------------------------------

    static {
        BUILDER
                .comment("魔源提炼机及各级工厂共用的设置")
                .translation(CONFIG_LANG + "converter")
                .push("converter");
    }

    private static final ModConfigSpec.IntValue CONVERTER_PROCESS_TICKS = BUILDER
            .comment("魔源提炼机单件物品的转化耗时（tick）；默认 100 = 5 秒，与 Mek 化学氧化机一致")
            .translation(CONFIG_LANG + "converter.process_ticks")
            .defineInRange("processTicks", DEFAULT_CONVERTER_PROCESS_TICKS, 1, 72_000);

    private static final ModConfigSpec.IntValue CONVERTER_ENERGY_PER_TICK = BUILDER
            .comment("魔源提炼机每 tick 耗电（内部焦耳/t；界面 ÷2.5 = 80 FE/t）",
                    "100 tick × 200 J = 20,000 J = 8,000 FE/件")
            .translation(CONFIG_LANG + "converter.energy_per_tick")
            .defineInRange("energyPerTick", DEFAULT_CONVERTER_ENERGY_PER_TICK, 1, 100_000);

    private static final ModConfigSpec.IntValue CONVERTER_SOURCE_CAPACITY = BUILDER
            .comment("魔源提炼机魔源缓存上限（Source）；工厂按并行槽数放大，单机 10000 可存 2 枚富集魔源宝石")
            .translation(CONFIG_LANG + "converter.source_capacity")
            .defineInRange("sourceCapacity", DEFAULT_CONVERTER_SOURCE_CAPACITY, 100, 1_000_000);

    static {
        BUILDER.pop();
    }

    // ------------------------------------------------------------------
    // 德格米模拟仓与四档模拟工厂
    // ------------------------------------------------------------------

    static {
        BUILDER
                .comment("德格米模拟仓及各级工厂共用的设置")
                .translation(CONFIG_LANG + "drygmy")
                .push("drygmy");
    }

    private static final ModConfigSpec.IntValue DRYGMY_PROCESS_TICKS = BUILDER
            .comment("德格米模拟仓单槽单次结算耗时（tick）；默认 1200 = 60 秒")
            .translation(CONFIG_LANG + "drygmy.process_ticks")
            .defineInRange("processTicks", DEFAULT_DRYGMY_PROCESS_TICKS, 1, 72_000);

    private static final ModConfigSpec.IntValue DRYGMY_ENERGY_PER_TICK = BUILDER
            .comment("德格米机器每个运行槽每 tick 耗电（内部焦耳，1 FE = 2.5 J）：640 J = 256 FE/t，",
                    "1200 tick 一轮 ≈ 307,200 FE / 次")
            .translation(CONFIG_LANG + "drygmy.energy_per_tick")
            .defineInRange("energyPerTick", DEFAULT_DRYGMY_ENERGY_PER_TICK, 1, 100_000);

    private static final ModConfigSpec.IntValue DRYGMY_SOURCE_PER_CYCLE = BUILDER
            .comment("德格米机器每个槽每次结算消耗的魔源；与 Ars 的 drygmyManaCost 默认值一致")
            .translation(CONFIG_LANG + "drygmy.source_per_cycle")
            .defineInRange("sourcePerCycle", DEFAULT_DRYGMY_SOURCE_PER_CYCLE, 0, 1_000_000);

    private static final ModConfigSpec.IntValue DRYGMY_LOOT_PER_CYCLE = BUILDER
            .comment("德格米机器每个槽每次结算的战利品件数（按物品个数计的物资预算）")
            .translation(CONFIG_LANG + "drygmy.loot_per_cycle")
            .defineInRange("lootPerCycle", DEFAULT_DRYGMY_LOOT_PER_CYCLE, 1, 1_000);

    private static final ModConfigSpec.BooleanValue DRYGMY_LOOT_NBT_DEFAULT = BUILDER
            .comment("新放置的德格米机器是否默认产出带 NBT（词条）的战利品；每台机器可在界面上单独切换")
            .translation(CONFIG_LANG + "drygmy.loot_nbt_default")
            .define("lootNbtDefault", DEFAULT_DRYGMY_LOOT_NBT);

    static {
        BUILDER.pop();
    }

    // ------------------------------------------------------------------
    // 魔源附魔室与附魔工厂
    // ------------------------------------------------------------------

    static {
        BUILDER
                .comment("魔源附魔室及各级工厂共用的设置")
                .translation(CONFIG_LANG + "enchanting")
                .push("enchanting");
    }

    private static final ModConfigSpec.IntValue ENCHANT_PROCESS_TICKS = BUILDER
            .comment("魔源附魔室单个单元一次的加工耗时（tick）；默认 400 = 20 秒")
            .translation(CONFIG_LANG + "enchanting.process_ticks")
            .defineInRange("processTicks", DEFAULT_ENCHANT_PROCESS_TICKS, 1, 72_000);

    private static final ModConfigSpec.IntValue ENCHANT_ENERGY_PER_TICK = BUILDER
            .comment("魔源附魔室每个运行单元每 tick 耗电（内部焦耳/t；界面 ÷2.5 = 80 FE/t）",
                    "400 tick × 200 J = 80,000 J = 32,000 FE/次")
            .translation(CONFIG_LANG + "enchanting.energy_per_tick")
            .defineInRange("energyPerTick", DEFAULT_ENCHANT_ENERGY_PER_TICK, 1, 100_000);

    static {
        BUILDER.pop();
    }

    // ------------------------------------------------------------------
    // 魔法升级单元
    // ------------------------------------------------------------------

    static {
        BUILDER
                .comment("Mekasuit 升级的设置")
                .translation(CONFIG_LANG + "modules")
                .push("modules");
    }

    private static final ModConfigSpec.IntValue MANA_BOOST_MAX_PER_PIECE = BUILDER
            .comment("每件 MekaSuit 最多安装的魔力提升单元数（1–8）；默认 3，每个启用的单元增加 40 点最大魔力")
            .translation(CONFIG_LANG + "modules.mana_boost_max_per_piece")
            .defineInRange("manaBoostMaxPerPiece", DEFAULT_MANA_BOOST_MAX_PER_PIECE, 1, 8);

    private static final ModConfigSpec.IntValue MANA_REGEN_MAX_PER_PIECE = BUILDER
            .comment("每件 MekaSuit 最多安装的魔力回复单元数（1–8）；默认 4，每个启用的单元增加 1 点魔力再生")
            .translation(CONFIG_LANG + "modules.mana_regen_max_per_piece")
            .defineInRange("manaRegenMaxPerPiece", DEFAULT_MANA_REGEN_MAX_PER_PIECE, 1, 8);

    private static final ModConfigSpec.ConfigValue<List<? extends Integer>> HELMET_FIBER_SLOTS = BUILDER
            .comment("头盔的纤维槽等级列表（1–10）；可从低到高书写，加载时自动降序取前 3 个，重复值保留；小于 1 的等级会被丢弃，超过 10 的等级会被截断；空列表表示该部位不支持纤维")
            .translation(CONFIG_LANG + "modules.helmet_fiber_slots")
            .defineListAllowEmpty("helmetFiberSlots", DEFAULT_HELMET_FIBER_SLOTS, () -> 1,
                    Config::isFiberSlotElement);

    private static final ModConfigSpec.ConfigValue<List<? extends Integer>> CHESTPLATE_FIBER_SLOTS = BUILDER
            .comment("胸甲的纤维槽等级列表（1–10）；可从低到高书写，加载时自动降序取前 3 个，重复值保留；小于 1 的等级会被丢弃，超过 10 的等级会被截断；空列表表示该部位不支持纤维")
            .translation(CONFIG_LANG + "modules.chestplate_fiber_slots")
            .defineListAllowEmpty("chestplateFiberSlots", DEFAULT_CHESTPLATE_FIBER_SLOTS, () -> 1,
                    Config::isFiberSlotElement);

    private static final ModConfigSpec.ConfigValue<List<? extends Integer>> LEGGINGS_FIBER_SLOTS = BUILDER
            .comment("护腿的纤维槽等级列表（1–10）；可从低到高书写，加载时自动降序取前 3 个，重复值保留；小于 1 的等级会被丢弃，超过 10 的等级会被截断；空列表表示该部位不支持纤维")
            .translation(CONFIG_LANG + "modules.leggings_fiber_slots")
            .defineListAllowEmpty("leggingsFiberSlots", DEFAULT_LEGGINGS_FIBER_SLOTS, () -> 1,
                    Config::isFiberSlotElement);

    private static final ModConfigSpec.ConfigValue<List<? extends Integer>> BOOTS_FIBER_SLOTS = BUILDER
            .comment("靴子的纤维槽等级列表（1–10）；可从低到高书写，加载时自动降序取前 3 个，重复值保留；小于 1 的等级会被丢弃，超过 10 的等级会被截断；空列表表示该部位不支持纤维")
            .translation(CONFIG_LANG + "modules.boots_fiber_slots")
            .defineListAllowEmpty("bootsFiberSlots", DEFAULT_BOOTS_FIBER_SLOTS, () -> 1,
                    Config::isFiberSlotElement);

    static {
        BUILDER.pop();
    }

    public static final ModConfigSpec SPEC = BUILDER.build();

    /** 基础魔源管道每 tick 的抽取速率（每个 PULL 面）。 */
    public static int basicSourcePipeTransferRate = DEFAULT_BASIC_SOURCE_PIPE_TRANSFER_RATE;
    /** 基础魔源管道的魔源缓存。 */
    public static int basicSourcePipeCapacity = DEFAULT_BASIC_SOURCE_PIPE_CAPACITY;
    /** 魔源中转器每档相对上一档的倍率。 */
    public static int relayUpgradeMultiplier = DEFAULT_RELAY_UPGRADE_MULTIPLIER;
    /** 魔源罐每档相对上一档的容量倍率。 */
    public static int sourceJarCapacityMultiplier = DEFAULT_SOURCE_JAR_CAPACITY_MULTIPLIER;

    /** 发电速率（内部焦耳/t；界面 ÷2.5 = 256 FE/t）。 */
    public static int energyPerTick = DEFAULT_GENERATOR_ENERGY_PER_TICK;
    /** 内部能量缓存（内部焦耳；界面 ÷2.5 = 64 kFE）。 */
    public static final int energyCapacity = DEFAULT_GENERATOR_ENERGY_CAPACITY;
    /** 每 tick 消耗的魔源。 */
    public static int sourcePerTick = DEFAULT_GENERATOR_SOURCE_PER_TICK;
    /** 魔源缓存上限。 */
    public static int sourceCapacity = DEFAULT_GENERATOR_SOURCE_CAPACITY;
    /** 每枚魔源宝石折算的魔源量。 */
    public static int sourcePerGem = DEFAULT_SOURCE_PER_GEM;
    /** 外部单次推入的魔源上限；默认 1,000,000 等同不限。 */
    public static final int sourceMaxReceive = DEFAULT_GENERATOR_SOURCE_MAX_RECEIVE;
    /** 魔源管道不连接的方块 ID 黑名单。 */
    public static Set<ResourceLocation> sourcePipeBlacklist =
            Set.of(ResourceLocation.parse(DEFAULT_SOURCE_PIPE_BLACKLIST));

    // ---- 魔源灌注机 ----

    /** 灌注机单次加工耗时（tick）。 */
    public static int imbuementProcessTicks = DEFAULT_IMBUEMENT_PROCESS_TICKS;
    /** 灌注机加工时每 tick 耗电（内部焦耳/t）。 */
    public static int imbuementEnergyPerTick = DEFAULT_IMBUEMENT_ENERGY_PER_TICK;
    /** 灌注机内部能量缓存（内部焦耳；界面 ÷2.5 = 16 kFE）。 */
    public static final int imbuementEnergyCapacity = DEFAULT_IMBUEMENT_ENERGY_CAPACITY;
    /** 灌注机魔源缓存上限（Source）。 */
    public static int imbuementSourceCapacity = DEFAULT_IMBUEMENT_SOURCE_CAPACITY;
    /** 灌注机单次接收魔源上限（Source）；默认 1,000,000 等同不限。 */
    public static final int imbuementSourceMaxReceive = DEFAULT_IMBUEMENT_SOURCE_MAX_RECEIVE;

    // ---- 魔源提炼机 ----

    /** 提炼机单件物品的转化耗时（tick）。 */
    public static int converterProcessTicks = DEFAULT_CONVERTER_PROCESS_TICKS;
    /** 提炼机每 tick 耗电（内部焦耳/t）。 */
    public static int converterEnergyPerTick = DEFAULT_CONVERTER_ENERGY_PER_TICK;
    /** 提炼机内部能量缓存（与 Mek 的 machine-storage.toml 同口径，80000 = 界面 32 kFE）。 */
    public static final int converterEnergyCapacity = DEFAULT_CONVERTER_ENERGY_CAPACITY;
    /** 提炼机魔源缓存上限（Source）。 */
    public static int converterSourceCapacity = DEFAULT_CONVERTER_SOURCE_CAPACITY;
    /** 外部抽取方单次可抽走的魔源上限（Source）；默认 1,000,000 等同不限。 */
    public static final int converterSourceMaxEmit = DEFAULT_CONVERTER_SOURCE_MAX_EMIT;

    // ---- 德格米机器 ----

    /** 单槽单次结算耗时（tick）。 */
    public static int drygmyProcessTicks = DEFAULT_DRYGMY_PROCESS_TICKS;
    /** 每个运行槽每 tick 耗电（内部焦耳；640 J = 256 FE/t）。 */
    public static int drygmyEnergyPerTick = DEFAULT_DRYGMY_ENERGY_PER_TICK;
    /** 单方块模拟仓的能量缓存（内部焦耳；320,000 J = 128,000 FE）。 */
    public static final int drygmyEnergyCapacity = DEFAULT_DRYGMY_ENERGY_CAPACITY;
    /** 每槽每次结算消耗的魔源。 */
    public static int drygmySourcePerCycle = DEFAULT_DRYGMY_SOURCE_PER_CYCLE;
    /** 每槽对应的魔源缓存额度。 */
    public static final int drygmySourceCapacity = DEFAULT_DRYGMY_SOURCE_CAPACITY;
    /** 单次接收魔源上限；默认 1,000,000 等同不限。 */
    public static final int drygmySourceMaxReceive = DEFAULT_DRYGMY_SOURCE_MAX_RECEIVE;
    /** 每槽每次结算的战利品件数。 */
    public static int drygmyLootPerCycle = DEFAULT_DRYGMY_LOOT_PER_CYCLE;
    /** 新机器的「产出带 NBT 战利品」默认值。 */
    public static boolean drygmyLootNbtDefault = DEFAULT_DRYGMY_LOOT_NBT;
    /** 经验折算比例。 */
    public static final double drygmyExpRatio = DEFAULT_DRYGMY_EXP_RATIO;

    // ---- 魔源附魔室 ----

    /** 单个单元一次的加工耗时（tick）。 */
    public static int enchantProcessTicks = DEFAULT_ENCHANT_PROCESS_TICKS;
    /** 每个运行单元每 tick 耗电（内部焦耳/t）。 */
    public static int enchantEnergyPerTick = DEFAULT_ENCHANT_ENERGY_PER_TICK;
    /** 单方块附魔室的能量缓存（内部焦耳；界面 ÷2.5 = 16 kFE）。 */
    public static final int enchantEnergyCapacity = DEFAULT_ENCHANT_ENERGY_CAPACITY;
    /** 每个单元贡献的魔源缓存额度。 */
    public static final int enchantSourcePerUnit = DEFAULT_ENCHANT_SOURCE_PER_UNIT;
    /** 单次接收魔源上限；默认 1,000,000 等同不限。 */
    public static final int enchantSourceMaxReceive = DEFAULT_ENCHANT_SOURCE_MAX_RECEIVE;

    // ---- 魔法升级单元 ----

    /** 每件 MekaSuit 最多安装的魔力提升单元数。 */
    public static int manaBoostMaxPerPiece = DEFAULT_MANA_BOOST_MAX_PER_PIECE;
    /** 每件 MekaSuit 最多安装的魔力回复单元数。 */
    public static int manaRegenMaxPerPiece = DEFAULT_MANA_REGEN_MAX_PER_PIECE;

    /** 头盔纤维槽等级（已按降序归一化）。 */
    public static int[] helmetFiberSlots = {3, 1, 1};
    /** 胸甲纤维槽等级（已按降序归一化）。 */
    public static int[] chestplateFiberSlots = {3, 2, 1};
    /** 护腿纤维槽等级（已按降序归一化）。 */
    public static int[] leggingsFiberSlots = {3, 2, 1};
    /** 靴子纤维槽等级（已按降序归一化）。 */
    public static int[] bootsFiberSlots = {2, 2, 1};

    private Config() {
    }

    @SubscribeEvent
    static void onLoad(final ModConfigEvent event) {
        basicSourcePipeTransferRate = BASIC_SOURCE_PIPE_TRANSFER_RATE.get();
        basicSourcePipeCapacity = BASIC_SOURCE_PIPE_CAPACITY.get();
        relayUpgradeMultiplier = RELAY_UPGRADE_MULTIPLIER.get();
        sourceJarCapacityMultiplier = SOURCE_JAR_CAPACITY_MULTIPLIER.get();

        energyPerTick = ENERGY_PER_TICK.get();
        sourcePerTick = SOURCE_PER_TICK.get();
        sourceCapacity = SOURCE_CAPACITY.get();
        sourcePerGem = SOURCE_PER_GEM.get();
        Set<ResourceLocation> pipeBlacklist = new HashSet<>();
        for (String id : SOURCE_PIPE_BLACKLIST.get()) {
            ResourceLocation location = ResourceLocation.tryParse(id);
            if (location != null) {
                pipeBlacklist.add(location);
            }
        }
        sourcePipeBlacklist = Set.copyOf(pipeBlacklist);

        imbuementProcessTicks = IMBUEMENT_PROCESS_TICKS.get();
        imbuementEnergyPerTick = IMBUEMENT_ENERGY_PER_TICK.get();
        imbuementSourceCapacity = IMBUEMENT_SOURCE_CAPACITY.get();

        converterProcessTicks = CONVERTER_PROCESS_TICKS.get();
        converterEnergyPerTick = CONVERTER_ENERGY_PER_TICK.get();
        converterSourceCapacity = CONVERTER_SOURCE_CAPACITY.get();

        drygmyProcessTicks = DRYGMY_PROCESS_TICKS.get();
        drygmyEnergyPerTick = DRYGMY_ENERGY_PER_TICK.get();
        drygmySourcePerCycle = DRYGMY_SOURCE_PER_CYCLE.get();
        drygmyLootPerCycle = DRYGMY_LOOT_PER_CYCLE.get();
        drygmyLootNbtDefault = DRYGMY_LOOT_NBT_DEFAULT.get();

        enchantProcessTicks = ENCHANT_PROCESS_TICKS.get();
        enchantEnergyPerTick = ENCHANT_ENERGY_PER_TICK.get();

        manaBoostMaxPerPiece = MANA_BOOST_MAX_PER_PIECE.get();
        manaRegenMaxPerPiece = MANA_REGEN_MAX_PER_PIECE.get();

        helmetFiberSlots = normalizeFiberSlots(HELMET_FIBER_SLOTS.get(), "modules.helmetFiberSlots");
        chestplateFiberSlots = normalizeFiberSlots(CHESTPLATE_FIBER_SLOTS.get(), "modules.chestplateFiberSlots");
        leggingsFiberSlots = normalizeFiberSlots(LEGGINGS_FIBER_SLOTS.get(), "modules.leggingsFiberSlots");
        bootsFiberSlots = normalizeFiberSlots(BOOTS_FIBER_SLOTS.get(), "modules.bootsFiberSlots");

        // 防御：消耗量不能超过缓存上限，否则机器永远无法启动
        if (sourcePerTick > sourceCapacity) {
            sourcePerTick = sourceCapacity;
        }
        if (energyPerTick > energyCapacity) {
            energyPerTick = energyCapacity;
        }

        ModuleLimitsSync.broadcastIfServer();
    }

    /** 客户端收到服务端同步后，用服务端值覆盖本地显示与客户端侧计算使用的模块上限。 */
    public static void applySyncedModuleLimits(int boostMaxPerPiece, int regenMaxPerPiece,
            int[] helmetSlots, int[] chestplateSlots, int[] leggingsSlots, int[] bootsSlots) {
        manaBoostMaxPerPiece = Math.max(1, Math.min(8, boostMaxPerPiece));
        manaRegenMaxPerPiece = Math.max(1, Math.min(8, regenMaxPerPiece));
        helmetFiberSlots = copySyncedSlots(helmetSlots);
        chestplateFiberSlots = copySyncedSlots(chestplateSlots);
        leggingsFiberSlots = copySyncedSlots(leggingsSlots);
        bootsFiberSlots = copySyncedSlots(bootsSlots);
    }

    private static int[] copySyncedSlots(int[] raw) {
        if (raw == null || raw.length == 0) {
            return new int[0];
        }
        int count = Math.min(3, raw.length);
        int[] result = new int[count];
        for (int i = 0; i < count; i++) {
            result[i] = Math.max(1, Math.min(10, raw[i]));
        }
        return result;
    }

    private static boolean isFiberSlotElement(Object value) {
        if (value instanceof Integer) {
            return true;
        }
        MekArsMod.LOGGER.warn("纤维槽配置含非整数值 {}，已忽略该项", value);
        return false;
    }

    private static int[] normalizeFiberSlots(List<? extends Integer> raw, String key) {
        if (raw == null || raw.isEmpty()) {
            return new int[0];
        }
        List<Integer> values = new ArrayList<>(raw.size());
        for (Object element : raw) {
            if (!(element instanceof Integer value)) {
                MekArsMod.LOGGER.warn("{} 含非整数纤维槽等级 {}，已忽略", key, element);
                continue;
            }
            if (value <= 0) {
                MekArsMod.LOGGER.warn("{} 的纤维槽等级 {} 小于 1，已丢弃", key, value);
                continue;
            }
            if (value > 10) {
                MekArsMod.LOGGER.warn("{} 的纤维槽等级 {} 超过 10，已截断为 10", key, value);
                value = 10;
            }
            values.add(value);
        }
        if (values.isEmpty()) {
            return new int[0];
        }
        values.sort(Comparator.reverseOrder());
        int count = Math.min(3, values.size());
        int[] result = new int[count];
        for (int i = 0; i < count; i++) {
            result[i] = values.get(i);
        }
        return result;
    }
}
