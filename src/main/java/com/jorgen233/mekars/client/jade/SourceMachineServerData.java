package com.jorgen233.mekars.client.jade;

import com.jorgen233.mekars.MekArsMod;
import com.jorgen233.mekars.machine.ISourceMachine;
import com.jorgen233.mekars.machine.converter.SourceConverterFactoryTile;
import com.jorgen233.mekars.machine.converter.SourceConverterTile;
import com.jorgen233.mekars.machine.drygmy.DrygmySimulatorFactoryTile;
import com.jorgen233.mekars.machine.drygmy.DrygmySimulatorTile;
import com.jorgen233.mekars.machine.enchanting.SourceEnchantingRoomTile;
import com.jorgen233.mekars.machine.imbuement.IImbuementPedestals;
import com.jorgen233.mekars.machine.imbuement.IImbuementRecipeHolder;
import com.jorgen233.mekars.machine.imbuement.SelectedImbuement;
import com.jorgen233.mekars.machine.source.SourceGeneratorTile;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IServerDataProvider;

/**
 * 有魔源缓存的机器的 Jade 服务端数据。
 *
 * <p>覆盖灌注机 / 灌注工厂、提炼机 / 提炼工厂、附魔室 / 附魔工厂、德格米模拟仓 / 德格米模拟工厂，
 * 以及魔源发电机。
 * 这些机器的魔源余量与上限只在打开容器时走容器同步，不随方块实体更新包同步，所以 Jade 必须由
 * 服务端按需打包；面板只在准星对着本机时请求一次数据。</p>
 *
 * <p>判断类型时不能只看 {@code MekarsMachineTile}：灌注与提炼两类工厂的方块实体直接继承 Mek 的
 * {@code TileEntityFactory}，不是本模组的机器基类。这里用接口 / 具体类型判断：
 * 灌注工厂与灌注机都实现 {@link IImbuementPedestals}，其余按具体类判断。</p>
 *
 * <p>除了魔源余量，本类还按机器类型附带附魔工厂的「单元数 / 有效配方数」，以及灌注机的
 * 「选中配方产物」；产物以 {@link net.minecraft.world.item.ItemStack} 的形式写进数据包，
 * 客户端解析后取显示名，能保留自定义名称与组件。</p>
 */
public enum SourceMachineServerData implements IServerDataProvider<BlockAccessor> {

    INSTANCE;

    private static final ResourceLocation UID =
            ResourceLocation.fromNamespaceAndPath(MekArsMod.MODID, "source_machine");

    static final String SOURCE = "Source";
    static final String CAPACITY = "Capacity";
    static final String UNITS = "Units";
    static final String RECIPES = "Recipes";
    static final String RECIPE_OUTPUT = "RecipeOutput";

    /** 本提供器负责的方块实体：四类机器（含各自工厂）与魔源发电机。 */
    static boolean supports(@Nullable BlockEntity blockEntity) {
        return blockEntity instanceof IImbuementPedestals
                || blockEntity instanceof SourceConverterTile
                || blockEntity instanceof SourceConverterFactoryTile
                || blockEntity instanceof SourceEnchantingRoomTile
                || blockEntity instanceof DrygmySimulatorTile
                || blockEntity instanceof DrygmySimulatorFactoryTile
                || blockEntity instanceof SourceGeneratorTile;
    }

    @Override
    public void appendServerData(CompoundTag data, BlockAccessor accessor) {
        BlockEntity blockEntity = accessor.getBlockEntity();
        if (!supports(blockEntity) || !(blockEntity instanceof ISourceMachine machine)) {
            return;
        }
        data.putInt(SOURCE, machine.getSource());
        data.putInt(CAPACITY, machine.getSourceCapacity());

        if (blockEntity instanceof SourceEnchantingRoomTile enchanting) {
            data.putInt(UNITS, enchanting.getUnitCount());
            data.putInt(RECIPES, enchanting.validRecipeUnits());
        }

        if (blockEntity instanceof IImbuementRecipeHolder holder) {
            SelectedImbuement recipe = holder.getSelectedRecipe();
            if (recipe != null && !recipe.output().isEmpty()) {
                HolderLookup.Provider registries = accessor.getLevel().registryAccess();
                data.put(RECIPE_OUTPUT, recipe.output().copyWithCount(1).saveOptional(registries));
            }
        }
    }

    @Override
    public boolean shouldRequestData(BlockAccessor accessor) {
        return supports(accessor.getBlockEntity());
    }

    @Override
    public ResourceLocation getUid() {
        return UID;
    }
}
