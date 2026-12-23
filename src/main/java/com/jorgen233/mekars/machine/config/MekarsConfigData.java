package com.jorgen233.mekars.machine.config;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import org.jetbrains.annotations.Nullable;

/**
 * 配置卡里本模组自有配置的数据快照。
 *
 * <p>Mek 的配置卡在方块实体之间传递一个 {@link CompoundTag}。本模组只占用其中
 * {@value #NBT_ROOT} 子标签，并按机器族分成小节。字段使用可空类型区分「卡里没有这一项」与
 * 「显式为默认值」：缺少某字段时，应用方保持目标机器原值，不会把默认值覆盖进去。</p>
 *
 * <p>本类只承载数据与序列化，不包含应用逻辑；退回物品、换配方等依赖玩家和机器状态的副作用
 * 由各机器自己处理。</p>
 */
public final class MekarsConfigData {

    /** 本模组在配置卡根标签下的专用子标签。 */
    public static final String NBT_ROOT = "mekars";

    // 新格式：按机器族分小节
    private static final String SECTION_IMBUEMENT = "imbuement";
    private static final String SECTION_DRYGMY = "drygmy";
    private static final String SECTION_ENCHANTING = "enchanting";

    private static final String KEY_SELECTED_RECIPE = "selected_recipe";
    private static final String KEY_LOOT_NBT = "loot_nbt";
    private static final String KEY_LOCK_ENABLED = "lock_enabled";
    private static final String KEY_ACTIVE_SLOTS = "active_slots";
    private static final String KEY_STACK_LIMIT = "stack_limit";

    /** 灌注机选中配方 id；空串表示未选择。 */
    @Nullable
    private String selectedRecipe;
    /** 德格米是否产出带 NBT 的战利品。 */
    @Nullable
    private Boolean lootNbt;
    /** 附魔机器是否锁定激活数量。 */
    @Nullable
    private Boolean enchantLockEnabled;
    /** 附魔机器激活的单元数量。 */
    @Nullable
    private Integer enchantActiveSlots;
    /** 附魔机器每格强制堆叠上限。 */
    @Nullable
    private Integer enchantStackLimit;

    /** 灌注机选中配方 id；空串表示未选择。 */
    public String getSelectedRecipe() {
        return selectedRecipe == null ? "" : selectedRecipe;
    }

    /** 卡里是否带了灌注机配方字段。 */
    public boolean hasSelectedRecipe() {
        return selectedRecipe != null;
    }

    /** 设置灌注机选中配方 id；空串表示未选择。 */
    public void setSelectedRecipe(String selectedRecipe) {
        this.selectedRecipe = selectedRecipe == null ? "" : selectedRecipe;
    }

    /** 德格米是否产出带 NBT 的战利品。 */
    public boolean getLootNbt() {
        return lootNbt != null && lootNbt;
    }

    /** 卡里是否带了德格米 NBT 战利品开关。 */
    public boolean hasLootNbt() {
        return lootNbt != null;
    }

    /** 设置德格米 NBT 战利品开关。 */
    public void setLootNbt(boolean lootNbt) {
        this.lootNbt = lootNbt;
    }

    /** 附魔机器是否锁定激活数量。 */
    public boolean getEnchantLockEnabled() {
        return enchantLockEnabled != null && enchantLockEnabled;
    }

    /** 卡里是否带了附魔机器的锁定开关。 */
    public boolean hasEnchantLockEnabled() {
        return enchantLockEnabled != null;
    }

    /** 设置附魔机器锁定开关。 */
    public void setEnchantLockEnabled(boolean enchantLockEnabled) {
        this.enchantLockEnabled = enchantLockEnabled;
    }

    /** 附魔机器激活的单元数量。 */
    public int getEnchantActiveSlots() {
        return enchantActiveSlots == null ? 0 : enchantActiveSlots;
    }

    /** 卡里是否带了附魔机器的激活数量。 */
    public boolean hasEnchantActiveSlots() {
        return enchantActiveSlots != null;
    }

    /** 设置附魔机器激活的单元数量。 */
    public void setEnchantActiveSlots(int enchantActiveSlots) {
        this.enchantActiveSlots = enchantActiveSlots;
    }

    /** 附魔机器每格强制堆叠上限。 */
    public int getEnchantStackLimit() {
        return enchantStackLimit == null ? 0 : enchantStackLimit;
    }

    /** 卡里是否带了附魔机器的堆叠上限。 */
    public boolean hasEnchantStackLimit() {
        return enchantStackLimit != null;
    }

    /** 设置附魔机器每格强制堆叠上限。 */
    public void setEnchantStackLimit(int enchantStackLimit) {
        this.enchantStackLimit = enchantStackLimit;
    }

    /** 从配置卡标签读取本模组配置。 */
    public static MekarsConfigData read(CompoundTag card) {
        MekarsConfigData data = new MekarsConfigData();
        CompoundTag root = card.getCompound(NBT_ROOT);

        CompoundTag imbuement = root.getCompound(SECTION_IMBUEMENT);
        if (imbuement.contains(KEY_SELECTED_RECIPE, Tag.TAG_STRING)) {
            data.selectedRecipe = imbuement.getString(KEY_SELECTED_RECIPE);
        }

        CompoundTag drygmy = root.getCompound(SECTION_DRYGMY);
        if (drygmy.contains(KEY_LOOT_NBT, Tag.TAG_BYTE)) {
            data.lootNbt = drygmy.getBoolean(KEY_LOOT_NBT);
        }

        CompoundTag enchanting = root.getCompound(SECTION_ENCHANTING);
        if (enchanting.contains(KEY_LOCK_ENABLED, Tag.TAG_BYTE)) {
            data.enchantLockEnabled = enchanting.getBoolean(KEY_LOCK_ENABLED);
        }
        if (enchanting.contains(KEY_ACTIVE_SLOTS, Tag.TAG_INT)) {
            data.enchantActiveSlots = enchanting.getInt(KEY_ACTIVE_SLOTS);
        }
        if (enchanting.contains(KEY_STACK_LIMIT, Tag.TAG_INT)) {
            data.enchantStackLimit = enchanting.getInt(KEY_STACK_LIMIT);
        }
        return data;
    }

    /** 把当前数据写进配置卡标签；没有任何本模组字段时不创建 {@code mekars} 子标签。 */
    public void writeTo(CompoundTag card) {
        CompoundTag root = new CompoundTag();

        if (selectedRecipe != null) {
            CompoundTag imbuement = new CompoundTag();
            imbuement.putString(KEY_SELECTED_RECIPE, selectedRecipe);
            root.put(SECTION_IMBUEMENT, imbuement);
        }
        if (lootNbt != null) {
            CompoundTag drygmy = new CompoundTag();
            drygmy.putBoolean(KEY_LOOT_NBT, lootNbt);
            root.put(SECTION_DRYGMY, drygmy);
        }
        if (enchantLockEnabled != null || enchantActiveSlots != null || enchantStackLimit != null) {
            CompoundTag enchanting = new CompoundTag();
            if (enchantLockEnabled != null) {
                enchanting.putBoolean(KEY_LOCK_ENABLED, enchantLockEnabled);
            }
            if (enchantActiveSlots != null) {
                enchanting.putInt(KEY_ACTIVE_SLOTS, enchantActiveSlots);
            }
            if (enchantStackLimit != null) {
                enchanting.putInt(KEY_STACK_LIMIT, enchantStackLimit);
            }
            root.put(SECTION_ENCHANTING, enchanting);
        }
        if (!root.getAllKeys().isEmpty()) {
            card.put(NBT_ROOT, root);
        }
    }
}
