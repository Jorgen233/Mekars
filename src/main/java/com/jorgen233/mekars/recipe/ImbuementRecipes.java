package com.jorgen233.mekars.recipe;

import com.hollingsworth.arsnouveau.common.crafting.recipes.ImbuementRecipe;
import com.hollingsworth.arsnouveau.setup.registry.RecipeRegistry;
import com.jorgen233.mekars.MekArsMod;
import com.jorgen233.mekars.machine.imbuement.IImbuementPedestals;
import com.jorgen233.mekars.machine.imbuement.SelectedImbuement;
import com.jorgen233.mekars.network.SyncImbuementRecipesPayload;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 灌注配方索引工具。
 *
 * <p>只使用 {@code ImbuementRecipe} 的 {@code getInput()/getOutput()/getSource()/getPedestalItems()}
 * 四个 getter，不触碰需要 Ars 方块实体实例的重载。</p>
 *
 * <p>列表由服务端统一排序（产物注册 id、再按配方 id），客户端只按收到顺序展示，
 * 因此机器同步的 {@code selectedIndex} 与列表下标天然一致。</p>
 */
public final class ImbuementRecipes {

    /** 配方索引代际：数据包重载后 +1，机器据此丢弃缓存快照。 */
    private static final AtomicInteger GENERATION = new AtomicInteger();

    private ImbuementRecipes() {
    }

    /** Ars 的灌注配方类型。 */
    public static RecipeType<ImbuementRecipe> recipeType() {
        return (RecipeType<ImbuementRecipe>) (RecipeType<?>) RecipeRegistry.IMBUEMENT_TYPE.get();
    }

    /** 当前配方索引代际。 */
    public static int generation() {
        return GENERATION.get();
    }

    /** 代际 +1（数据包重载时调用，让所有机器重新解析选中的配方）。 */
    public static void bumpGeneration() {
        GENERATION.incrementAndGet();
    }

    /**
     * 按 id 解析选中配方。
     *
     * @return 配方快照；id 为空、不存在或不是灌注配方时返回 null
     */
    @Nullable
    public static SelectedImbuement resolve(@Nullable MinecraftServer server, @Nullable ResourceLocation id) {
        if (server == null || id == null) {
            return null;
        }
        RecipeHolder<?> holder = server.getRecipeManager().byKey(id).orElse(null);
        return SelectedImbuement.of(holder);
    }

    /**
     * 全部灌注配方的展示索引（服务端排序）。
     *
     * <p>排序键：产物注册 id → 配方 id。过滤掉产物为空的配方，以及基座数量超过机器槽位
     * （{@link IImbuementPedestals#PEDESTAL_MAX}）的配方——Ars 允许数据包注册这种配方，
     * 但本机永远凑不齐材料，列出来只会让玩家反复试。</p>
     */
    public static List<SyncImbuementRecipesPayload.RecipeEntry> sortedIndex(@Nullable MinecraftServer server) {
        if (server == null) {
            return List.of();
        }
        List<RecipeHolder<ImbuementRecipe>> holders =
                server.getRecipeManager().getAllRecipesFor(recipeType());
        List<RecipeHolder<ImbuementRecipe>> sorted = new ArrayList<>(holders.size());
        int skipped = 0;
        for (RecipeHolder<ImbuementRecipe> holder : holders) {
            if (holder.value().getOutput().isEmpty()) {
                continue;
            }
            if (holder.value().getPedestalItems().size() > IImbuementPedestals.PEDESTAL_MAX) {
                skipped++;
                continue;
            }
            sorted.add(holder);
        }
        if (skipped > 0) {
            MekArsMod.LOGGER.debug("灌注配方索引跳过 {} 条基座多于 {} 的配方（本机槽位放不下）",
                    skipped, IImbuementPedestals.PEDESTAL_MAX);
        }
        sorted.sort(Comparator
                .comparing((RecipeHolder<ImbuementRecipe> holder) -> itemKey(holder.value().getOutput()))
                .thenComparing(holder -> holder.id().toString()));

        List<SyncImbuementRecipesPayload.RecipeEntry> entries = new ArrayList<>(sorted.size());
        for (RecipeHolder<ImbuementRecipe> holder : sorted) {
            SelectedImbuement snapshot = SelectedImbuement.of(holder);
            if (snapshot == null) {
                continue;
            }
            entries.add(new SyncImbuementRecipesPayload.RecipeEntry(
                    snapshot.id(),
                    snapshot.output().copy(),
                    snapshot.inputGhost(),
                    snapshot.ghosts(),
                    snapshot.source()));
        }
        return List.copyOf(entries);
    }

    /** 组装一份可直接发给客户端的配方索引（代际取当前值）。 */
    public static SyncImbuementRecipesPayload payload(@Nullable MinecraftServer server) {
        return new SyncImbuementRecipesPayload(generation(), sortedIndex(server));
    }

    /** 配方在 {@link #sortedIndex(MinecraftServer)} 里的下标；找不到返回 -1。 */
    public static int indexOf(@Nullable MinecraftServer server, @Nullable ResourceLocation id) {
        if (server == null || id == null) {
            return -1;
        }
        List<SyncImbuementRecipesPayload.RecipeEntry> entries = sortedIndex(server);
        for (int i = 0; i < entries.size(); i++) {
            if (id.equals(entries.get(i).id())) {
                return i;
            }
        }
        return -1;
    }

    private static String itemKey(ItemStack stack) {
        if (stack.isEmpty()) {
            return "";
        }
        ResourceLocation key = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return (key == null ? "" : key.toString()).toLowerCase(Locale.ROOT);
    }
}