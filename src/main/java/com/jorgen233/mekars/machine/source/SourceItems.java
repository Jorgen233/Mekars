package com.jorgen233.mekars.machine.source;

import com.jorgen233.mekars.MekArsMod;
import com.jorgen233.mekars.sourcejar.SourceJarTier;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * 「能注入魔源的物品」清单。
 *
 * <p>清单本身是数据包标签 {@code mekars:source_items}，不是写死的常量：往
 * {@code data/mekars/tags/item/source_items.json} 里加注册名即可，整合包也能覆盖。</p>
 *
 * <p>标签里的物品还必须在 {@link SourceSlot} 那边有折算方式，否则机器不会真的收：
 * 魔源宝石 / 魔源宝石块 / 富集魔源宝石按注册名折算，容器类（如 Ars 的源罐）靠 {@code ars_nouveau:block_fill_contents}
 * 数据组件。配方查看器里容器会显示成装满的样子，这样玩家一眼看得出它是个容器。</p>
 */
public final class SourceItems {

    /** 可注入魔源的物品标签。 */
    public static final TagKey<Item> TAG = TagKey.create(Registries.ITEM,
            ResourceLocation.fromNamespaceAndPath(MekArsMod.MODID, "source_items"));

    /**
     * 魔源罐标签：{@code mekars:source_jars}。
     *
     * <p>用途有两处：提炼机的罐子输出槽只收这些物品；提炼机的合成配方用标签当材料，
     * 这样「空罐 / 装了 10% 的罐 / 装满的罐」按同一份材料匹配——标签按物品判定，不看数据组件。</p>
     */
    public static final TagKey<Item> JARS = TagKey.create(Registries.ITEM,
            ResourceLocation.fromNamespaceAndPath(MekArsMod.MODID, "source_jars"));

    /**
     * 魔源附魔室专用的罐子标签：{@code mekars:enchanting_room_jars}。
     *
     * <p>比 {@link #JARS} 多一个创造源罐，用途有两处：附魔室 / 附魔工厂的魔源槽里哪些物品算源罐
     * 并叠加缓存容量，以及附魔室合成表的 D 位材料。单独开标签是为了不动其它机器的抽罐判定
     * （创造罐一旦进 {@code mekars:source_jars}，提炼机与灌注机也会开始接受它）。</p>
     */
    public static final TagKey<Item> ENCHANTING_ROOM_JARS = TagKey.create(Registries.ITEM,
            ResourceLocation.fromNamespaceAndPath(MekArsMod.MODID, "enchanting_room_jars"));

    /** 物品是不是普通魔源罐（按标签判定，不看数据组件，空罐与装满的罐都算）。 */
    public static boolean isJar(ItemStack stack) {
        return !stack.isEmpty() && stack.is(JARS);
    }

    /** 物品是不是附魔室用于叠加缓存容量的源罐（按标签判定，含创造源罐）。 */
    public static boolean isEnchantingRoomJar(ItemStack stack) {
        return !stack.isEmpty() && stack.is(ENCHANTING_ROOM_JARS);
    }

    /** 离槽时需要通知的是不是「源罐类」容器（创造源罐、源罐标签物品或带储量的容器）。 */
    public static boolean isSourceContainer(ItemStack stack) {
        return !stack.isEmpty()
                && (CreativeSourceJar.is(stack) || stack.is(JARS) || SourceJarContents.get(stack) > 0);
    }

    /**
     * 配方查看器用的代表栈（每个物品一个）。
     *
     * <p>标签为空时退回内置的两种宝石，保证界面不会空掉。</p>
     */
    public static List<ItemStack> representatives() {
        List<ItemStack> stacks = new ArrayList<>();
        for (Holder<Item> holder : BuiltInRegistries.ITEM.getTagOrEmpty(TAG)) {
            stacks.add(displayStack(holder.value()));
        }
        if (stacks.isEmpty()) {
            stacks.add(new ItemStack(Items.SOURCE_GEM));
            stacks.add(new ItemStack(Items.SOURCE_GEM_BLOCK));
            stacks.add(new ItemStack(Items.ENRICHED_SOURCE_GEM));
        }
        return stacks;
    }

    /** 单个物品的展示栈：宝石类原样，容器类补一个按自身容量的满罐填充量。 */
    private static ItemStack displayStack(Item item) {
        ItemStack stack = new ItemStack(item);
        if (SourceSlot.getConversionValue(stack) > 0) {
            return stack;
        }
        SourceJarContents.set(stack, SourceJarTier.capacityOf(stack));
        return stack;
    }

    private SourceItems() {
    }

    /** 内置物品引用：只用于标签为空时的兜底，正常走标签。 */
    private static final class Items {

        private static final Item SOURCE_GEM = item("ars_nouveau", "source_gem");
        private static final Item SOURCE_GEM_BLOCK = item("ars_nouveau", "source_gem_block");
        private static final Item ENRICHED_SOURCE_GEM = item(MekArsMod.MODID, "enriched_source_gem");

        private static Item item(String namespace, String path) {
            return BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(namespace, path));
        }

        private Items() {
        }
    }
}