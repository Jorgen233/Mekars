package com.jorgen233.mekars;

import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.ModConfigSpec;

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
            .defineInRange("sourcePerGem", 500, 0, 100_000);

    private static final ModConfigSpec.ConfigValue<List<? extends String>> SOURCE_PIPE_BLACKLIST = BUILDER
            .comment("魔源管道不连接的方块黑名单（方块注册名）；默认禁用只能进不能出的 Ars 灌注室",
                    "整合包作者可按方块 ID 增删；留空表示不启用任何黑名单")
            .translation(CONFIG_LANG + "general.source_pipe_blacklist")
            .defineListAllowEmpty("sourcePipeBlacklist",
                    List.of("ars_nouveau:imbuement_chamber"),
                    () -> "ars_nouveau:imbuement_chamber",
                    value -> value instanceof String string && ResourceLocation.tryParse(string) != null);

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
            .defineInRange("energyPerTick", 640, 1, 100_000);

    private static final ModConfigSpec.IntValue ENERGY_CAPACITY = BUILDER
            .comment("机器内部能量缓存（内部焦耳；界面 ÷2.5 = 64 kFE），满速 250 tick（12.5 秒）的电量")
            .translation(CONFIG_LANG + "source_generator.energy_capacity")
            .defineInRange("energyCapacity", 160_000, 1_000, 100_000_000);

    private static final ModConfigSpec.IntValue SOURCE_PER_TICK = BUILDER
            .comment("每 tick 消耗的魔源（Source）；4 × 160 J = 640 J，即每 1 点魔源发 64 FE，",
                    "是灌注一颗魔源宝石成本（32 FE/源）的 2 倍",
                    "调档取 256 的约数才能保住整数收益：8 = 保本、2 = 4 倍")
            .translation(CONFIG_LANG + "source_generator.source_per_tick")
            .defineInRange("sourcePerTick", 4, 1, 10_000);

    private static final ModConfigSpec.IntValue SOURCE_CAPACITY = BUILDER
            .comment("发电机内部魔源缓存上限（Source）；默认 20000，够放 5 颗富集魔源宝石（4,000 × 5）")
            .translation(CONFIG_LANG + "source_generator.source_capacity")
            .defineInRange("sourceCapacity", 20_000, 100, 1_000_000);

    private static final ModConfigSpec.IntValue SOURCE_MAX_RECEIVE = BUILDER
            .comment("中继器等外部来源单次可推入的魔源上限（ISourceCap#getMaxReceive）；",
                    "默认 1,000,000 等同不限，实际仍受缓存剩余空间限制")
            .translation(CONFIG_LANG + "source_generator.source_max_receive")
            .defineInRange("sourceMaxReceive", 1_000_000, 1, 1_000_000);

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
            .defineInRange("processTicks", 200, 1, 72_000);

    private static final ModConfigSpec.IntValue IMBUEMENT_ENERGY_PER_TICK = BUILDER
            .comment("魔源灌注机加工时每 tick 耗电（内部焦耳/t；界面 ÷2.5 = 80 FE/t）",
                    "200 tick × 200 J = 40,000 J = 16,000 FE/次")
            .translation(CONFIG_LANG + "imbuement.energy_per_tick")
            .defineInRange("energyPerTick", 200, 1, 100_000);

    private static final ModConfigSpec.IntValue IMBUEMENT_ENERGY_CAPACITY = BUILDER
            .comment("魔源灌注机内部能量缓存（内部焦耳；界面 ÷2.5 = 16 kFE）")
            .translation(CONFIG_LANG + "imbuement.energy_capacity")
            .defineInRange("energyCapacity", 40_000, 1_000, 100_000_000);

    private static final ModConfigSpec.IntValue IMBUEMENT_SOURCE_CAPACITY = BUILDER
            .comment("魔源灌注机魔源缓存上限（Source）；必须 >= 目标配方的 source，否则该配方无法启动")
            .translation(CONFIG_LANG + "imbuement.source_capacity")
            .defineInRange("sourceCapacity", 10_000, 100, 1_000_000);

    private static final ModConfigSpec.IntValue IMBUEMENT_SOURCE_MAX_RECEIVE = BUILDER
            .comment("魔源灌注机单次接收的魔源上限（ISourceCap#getMaxReceive）；",
                    "默认 1,000,000 等同不限，实际仍受缓存剩余空间限制")
            .translation(CONFIG_LANG + "imbuement.source_max_receive")
            .defineInRange("sourceMaxReceive", 1_000_000, 1, 1_000_000);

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
            .defineInRange("processTicks", 100, 1, 72_000);

    private static final ModConfigSpec.IntValue CONVERTER_ENERGY_PER_TICK = BUILDER
            .comment("魔源提炼机每 tick 耗电（内部焦耳/t；界面 ÷2.5 = 80 FE/t）",
                    "100 tick × 200 J = 20,000 J = 8,000 FE/件")
            .translation(CONFIG_LANG + "converter.energy_per_tick")
            .defineInRange("energyPerTick", 200, 1, 100_000);

    private static final ModConfigSpec.IntValue CONVERTER_ENERGY_CAPACITY = BUILDER
            .comment("魔源提炼机内部能量缓存；数值单位与 Mek 的 machine-storage.toml 一致（界面按 FE 显示时再换算），"
                    + "80000 与化学氧化机相同，界面显示 32 kFE")
            .translation(CONFIG_LANG + "converter.energy_capacity")
            .defineInRange("energyCapacity", 80_000, 1_000, 100_000_000);

    private static final ModConfigSpec.IntValue CONVERTER_SOURCE_CAPACITY = BUILDER
            .comment("魔源提炼机魔源缓存上限（Source）；工厂按并行槽数放大，单机 10000 可存 2 枚富集魔源宝石")
            .translation(CONFIG_LANG + "converter.source_capacity")
            .defineInRange("sourceCapacity", 10_000, 100, 1_000_000);

    private static final ModConfigSpec.IntValue CONVERTER_SOURCE_MAX_EMIT = BUILDER
            .comment("外部抽取方单次能抽走的魔源上限（ISourceCap#getMaxExtract）；",
                    "Ars 中转器 / ArsEng 直接把它当单次搬运量，默认 1,000,000 等同不限",
                    "不约束自动弹出：弹出按目标剩余容量一 tick 推完，不看本键")
            .translation(CONFIG_LANG + "converter.source_max_emit")
            .defineInRange("sourceMaxEmit", 1_000_000, 1, 1_000_000);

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
            .defineInRange("processTicks", 1_200, 1, 72_000);

    private static final ModConfigSpec.IntValue DRYGMY_ENERGY_PER_TICK = BUILDER
            .comment("德格米机器每个运行槽每 tick 耗电（内部焦耳，1 FE = 2.5 J）：640 J = 256 FE/t，",
                    "1200 tick 一轮 ≈ 307,200 FE / 次")
            .translation(CONFIG_LANG + "drygmy.energy_per_tick")
            .defineInRange("energyPerTick", 640, 1, 100_000);

    private static final ModConfigSpec.IntValue DRYGMY_ENERGY_CAPACITY = BUILDER
            .comment("单方块模拟仓的能量缓存（内部焦耳，1 FE = 2.5 J）：320,000 J = 128,000 FE；",
                    "工厂按 Mek 工厂公式 max(本值 / 2, 单槽耗电) × 槽数 放大")
            .translation(CONFIG_LANG + "drygmy.energy_capacity")
            .defineInRange("energyCapacity", 320_000, 1_000, 100_000_000);

    private static final ModConfigSpec.IntValue DRYGMY_SOURCE_PER_CYCLE = BUILDER
            .comment("德格米机器每个槽每次结算消耗的魔源；与 Ars 的 drygmyManaCost 默认值一致")
            .translation(CONFIG_LANG + "drygmy.source_per_cycle")
            .defineInRange("sourcePerCycle", 1_000, 0, 1_000_000);

    private static final ModConfigSpec.IntValue DRYGMY_SOURCE_CAPACITY = BUILDER
            .comment("德格米机器**每个槽**对应的魔源缓存额度；整机容量 = 本值 × 槽数")
            .translation(CONFIG_LANG + "drygmy.source_capacity")
            .defineInRange("sourceCapacity", 10_000, 100, 10_000_000);

    private static final ModConfigSpec.IntValue DRYGMY_SOURCE_MAX_RECEIVE = BUILDER
            .comment("德格米机器单次接收的魔源上限（ISourceCap#getMaxReceive）；",
                    "默认 1,000,000 等同不限，实际仍受缓存剩余空间限制")
            .translation(CONFIG_LANG + "drygmy.source_max_receive")
            .defineInRange("sourceMaxReceive", 1_000_000, 1, 1_000_000);

    private static final ModConfigSpec.IntValue DRYGMY_LOOT_PER_CYCLE = BUILDER
            .comment("德格米机器每个槽每次结算的战利品件数（按物品个数计的物资预算）")
            .translation(CONFIG_LANG + "drygmy.loot_per_cycle")
            .defineInRange("lootPerCycle", 4, 1, 1_000);

    private static final ModConfigSpec.BooleanValue DRYGMY_LOOT_NBT_DEFAULT = BUILDER
            .comment("新放置的德格米机器是否默认产出带 NBT（词条）的战利品；每台机器可在界面上单独切换")
            .translation(CONFIG_LANG + "drygmy.loot_nbt_default")
            .define("lootNbtDefault", false);

    private static final ModConfigSpec.DoubleValue DRYGMY_EXP_RATIO = BUILDER
            .comment("经验宝石折算比例；与德格米一致，默认 0.25")
            .translation(CONFIG_LANG + "drygmy.exp_ratio")
            .defineInRange("expRatio", 0.25D, 0.0D, 1.0D);

    private static final ModConfigSpec.BooleanValue DRYGMY_PROFILE_LOG = BUILDER
            .comment("德格米机器的性能打点开关（开发 / 排查用），默认关闭")
            .translation(CONFIG_LANG + "drygmy.profile_log")
            .define("profileLog", false);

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
            .defineInRange("processTicks", 400, 1, 72_000);

    private static final ModConfigSpec.IntValue ENCHANT_ENERGY_PER_TICK = BUILDER
            .comment("魔源附魔室每个运行单元每 tick 耗电（内部焦耳/t；界面 ÷2.5 = 80 FE/t）",
                    "400 tick × 200 J = 80,000 J = 32,000 FE/次")
            .translation(CONFIG_LANG + "enchanting.energy_per_tick")
            .defineInRange("energyPerTick", 200, 1, 100_000);

    private static final ModConfigSpec.IntValue ENCHANT_ENERGY_CAPACITY = BUILDER
            .comment("单方块魔源附魔室的能量缓存（内部焦耳；界面 ÷2.5 = 16 kFE）；",
                    "工厂按 Mek 工厂公式 max(本值 / 2, 单单元耗电) × 单元数放大")
            .translation(CONFIG_LANG + "enchanting.energy_capacity")
            .defineInRange("energyCapacity", 40_000, 1_000, 100_000_000);

    private static final ModConfigSpec.IntValue ENCHANT_SOURCE_PER_UNIT = BUILDER
            .comment("每个单元贡献的魔源缓存额度；整机上限 = 本值 × 单元数 + 魔源罐槽提供的容量")
            .translation(CONFIG_LANG + "enchanting.source_per_unit")
            .defineInRange("sourcePerUnit", 10_000, 100, 10_000_000);

    private static final ModConfigSpec.IntValue ENCHANT_SOURCE_MAX_RECEIVE = BUILDER
            .comment("魔源附魔室单次接收的魔源上限（ISourceCap#getMaxReceive）；",
                    "默认 1,000,000 等同不限，实际仍受缓存剩余空间限制")
            .translation(CONFIG_LANG + "enchanting.source_max_receive")
            .defineInRange("sourceMaxReceive", 1_000_000, 1, 1_000_000);

    static {
        BUILDER.pop();
    }

    public static final ModConfigSpec SPEC = BUILDER.build();

    /** 发电速率（内部焦耳/t；界面 ÷2.5 = 256 FE/t）。 */
    public static int energyPerTick = 640;
    /** 内部能量缓存（内部焦耳；界面 ÷2.5 = 51.2 kFE）。 */
    public static int energyCapacity = 128_000;
    /** 每 tick 消耗的魔源。 */
    public static int sourcePerTick = 4;
    /** 魔源缓存上限。 */
    public static int sourceCapacity = 20_000;
    /** 每枚魔源宝石折算的魔源量。 */
    public static int sourcePerGem = 500;
    /** 外部单次推入的魔源上限；默认 1,000,000 等同不限。 */
    public static int sourceMaxReceive = 1_000_000;
    /** 魔源管道不连接的方块 ID 黑名单。 */
    public static Set<ResourceLocation> sourcePipeBlacklist =
            Set.of(ResourceLocation.fromNamespaceAndPath("ars_nouveau", "imbuement_chamber"));

    // ---- 魔源灌注机（静态默认值与 defineInRange 默认值保持一致）----

    /** 灌注机单次加工耗时（tick）。 */
    public static int imbuementProcessTicks = 200;
    /** 灌注机加工时每 tick 耗电（内部焦耳/t）。 */
    public static int imbuementEnergyPerTick = 200;
    /** 灌注机内部能量缓存（内部焦耳；界面 ÷2.5 = 16 kFE）。 */
    public static int imbuementEnergyCapacity = 40_000;
    /** 灌注机魔源缓存上限（Source）。 */
    public static int imbuementSourceCapacity = 10_000;
    /** 灌注机单次接收魔源上限（Source）；默认 1,000,000 等同不限。 */
    public static int imbuementSourceMaxReceive = 1_000_000;

    // ---- 魔源提炼机（静态默认值与 defineInRange 默认值保持一致）----

    /** 提炼机单件物品的转化耗时（tick）。 */
    public static int converterProcessTicks = 100;
    /** 提炼机每 tick 耗电（内部焦耳/t）。 */
    public static int converterEnergyPerTick = 200;
    /** 提炼机内部能量缓存（与 Mek 的 machine-storage.toml 同口径，80000 = 界面 32 kFE）。 */
    public static int converterEnergyCapacity = 80_000;
    /** 提炼机魔源缓存上限（Source）。 */
    public static int converterSourceCapacity = 10_000;
    /** 外部抽取方单次可抽走的魔源上限（Source）；默认 1,000,000 等同不限。 */
    public static int converterSourceMaxEmit = 1_000_000;

    // ---- 德格米机器（静态默认值与 defineInRange 默认值保持一致）----

    /** 单槽单次结算耗时（tick）。 */
    public static int drygmyProcessTicks = 1_200;
    /** 每个运行槽每 tick 耗电（内部焦耳；640 J = 256 FE/t）。 */
    public static int drygmyEnergyPerTick = 640;
    /** 单方块模拟仓的能量缓存（内部焦耳；320,000 J = 128,000 FE）。 */
    public static int drygmyEnergyCapacity = 320_000;
    /** 每槽每次结算消耗的魔源。 */
    public static int drygmySourcePerCycle = 1_000;
    /** 每槽对应的魔源缓存额度。 */
    public static int drygmySourceCapacity = 10_000;
    /** 单次接收魔源上限；默认 1,000,000 等同不限。 */
    public static int drygmySourceMaxReceive = 1_000_000;
    /** 每槽每次结算的战利品件数。 */
    public static int drygmyLootPerCycle = 4;
    /** 新机器的「产出带 NBT 战利品」默认值。 */
    public static boolean drygmyLootNbtDefault = false;
    /** 经验折算比例。 */
    public static double drygmyExpRatio = 0.25D;
    /** 性能打点开关。 */
    public static boolean drygmyProfileLog = false;

    // ---- 魔源附魔室（静态默认值与 defineInRange 默认值保持一致）----

    /** 单个单元一次的加工耗时（tick）。 */
    public static int enchantProcessTicks = 400;
    /** 每个运行单元每 tick 耗电（内部焦耳/t）。 */
    public static int enchantEnergyPerTick = 200;
    /** 单方块附魔室的能量缓存（内部焦耳；界面 ÷2.5 = 16 kFE）。 */
    public static int enchantEnergyCapacity = 40_000;
    /** 每个单元贡献的魔源缓存额度。 */
    public static int enchantSourcePerUnit = 10_000;
    /** 单次接收魔源上限；默认 1,000,000 等同不限。 */
    public static int enchantSourceMaxReceive = 1_000_000;

    private Config() {
    }

    @SubscribeEvent
    static void onLoad(final ModConfigEvent event) {
        energyPerTick = ENERGY_PER_TICK.get();
        energyCapacity = ENERGY_CAPACITY.get();
        sourcePerTick = SOURCE_PER_TICK.get();
        sourceCapacity = SOURCE_CAPACITY.get();
        sourcePerGem = SOURCE_PER_GEM.get();
        sourceMaxReceive = SOURCE_MAX_RECEIVE.get();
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
        imbuementEnergyCapacity = IMBUEMENT_ENERGY_CAPACITY.get();
        imbuementSourceCapacity = IMBUEMENT_SOURCE_CAPACITY.get();
        imbuementSourceMaxReceive = IMBUEMENT_SOURCE_MAX_RECEIVE.get();

        converterProcessTicks = CONVERTER_PROCESS_TICKS.get();
        converterEnergyPerTick = CONVERTER_ENERGY_PER_TICK.get();
        converterEnergyCapacity = CONVERTER_ENERGY_CAPACITY.get();
        converterSourceCapacity = CONVERTER_SOURCE_CAPACITY.get();
        converterSourceMaxEmit = CONVERTER_SOURCE_MAX_EMIT.get();

        drygmyProcessTicks = DRYGMY_PROCESS_TICKS.get();
        drygmyEnergyPerTick = DRYGMY_ENERGY_PER_TICK.get();
        drygmyEnergyCapacity = DRYGMY_ENERGY_CAPACITY.get();
        drygmySourcePerCycle = DRYGMY_SOURCE_PER_CYCLE.get();
        drygmySourceCapacity = DRYGMY_SOURCE_CAPACITY.get();
        drygmySourceMaxReceive = DRYGMY_SOURCE_MAX_RECEIVE.get();
        drygmyLootPerCycle = DRYGMY_LOOT_PER_CYCLE.get();
        drygmyLootNbtDefault = DRYGMY_LOOT_NBT_DEFAULT.get();
        drygmyExpRatio = DRYGMY_EXP_RATIO.get();
        drygmyProfileLog = DRYGMY_PROFILE_LOG.get();

        enchantProcessTicks = ENCHANT_PROCESS_TICKS.get();
        enchantEnergyPerTick = ENCHANT_ENERGY_PER_TICK.get();
        enchantEnergyCapacity = ENCHANT_ENERGY_CAPACITY.get();
        enchantSourcePerUnit = ENCHANT_SOURCE_PER_UNIT.get();
        enchantSourceMaxReceive = ENCHANT_SOURCE_MAX_RECEIVE.get();

        // 防御：消耗量不能超过缓存上限，否则机器永远无法启动
        if (sourcePerTick > sourceCapacity) {
            sourcePerTick = sourceCapacity;
        }
        if (energyPerTick > energyCapacity) {
            energyPerTick = energyCapacity;
        }

        // 防御：只夹紧自己的键，不跨机器 clamp
        if (imbuementProcessTicks < 1) {
            imbuementProcessTicks = 1;
        }
        if (imbuementEnergyPerTick < 1) {
            imbuementEnergyPerTick = 1;
        }
        if (imbuementEnergyCapacity < 1) {
            imbuementEnergyCapacity = 1;
        }
        if (imbuementSourceCapacity < 1) {
            imbuementSourceCapacity = 1;
        }
        if (imbuementSourceMaxReceive < 1) {
            imbuementSourceMaxReceive = 1;
        }

        // 防御：提炼机各键同样只夹紧自己
        if (converterProcessTicks < 1) {
            converterProcessTicks = 1;
        }
        if (converterEnergyPerTick < 1) {
            converterEnergyPerTick = 1;
        }
        if (converterEnergyCapacity < 1) {
            converterEnergyCapacity = 1;
        }
        if (converterSourceCapacity < 1) {
            converterSourceCapacity = 1;
        }
        if (converterSourceMaxEmit < 1) {
            converterSourceMaxEmit = 1;
        }

        // 防御：德格米机器各键只夹紧自己
        if (drygmyProcessTicks < 1) {
            drygmyProcessTicks = 1;
        }
        if (drygmyEnergyPerTick < 1) {
            drygmyEnergyPerTick = 1;
        }
        if (drygmyEnergyCapacity < 1) {
            drygmyEnergyCapacity = 1;
        }
        if (drygmySourcePerCycle < 0) {
            drygmySourcePerCycle = 0;
        }
        if (drygmySourceCapacity < 1) {
            drygmySourceCapacity = 1;
        }
        if (drygmySourceMaxReceive < 1) {
            drygmySourceMaxReceive = 1;
        }
        if (drygmyLootPerCycle < 1) {
            drygmyLootPerCycle = 1;
        }

        // 防御：附魔室各键只夹紧自己
        if (enchantProcessTicks < 1) {
            enchantProcessTicks = 1;
        }
        if (enchantEnergyPerTick < 1) {
            enchantEnergyPerTick = 1;
        }
        if (enchantEnergyCapacity < 1) {
            enchantEnergyCapacity = 1;
        }
        if (enchantSourcePerUnit < 1) {
            enchantSourcePerUnit = 1;
        }
        if (enchantSourceMaxReceive < 1) {
            enchantSourceMaxReceive = 1;
        }
    }
}
