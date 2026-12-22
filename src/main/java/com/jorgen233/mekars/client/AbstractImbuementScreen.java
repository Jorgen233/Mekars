package com.jorgen233.mekars.client;

import com.jorgen233.mekars.machine.imbuement.IImbuementPedestals;
import com.jorgen233.mekars.machine.imbuement.PedestalContainerSlot;
import com.jorgen233.mekars.machine.source.SourceFaces;
import mekanism.client.gui.GuiMekanismTile;
import mekanism.client.gui.element.slot.GuiSlot;
import mekanism.client.gui.element.slot.SlotType;
import mekanism.client.gui.element.tab.window.GuiSideConfigurationTab;
import mekanism.client.gui.element.tab.window.GuiTransporterConfigTab;
import mekanism.common.inventory.container.slot.SlotOverlay;
import mekanism.common.inventory.container.tile.MekanismTileContainer;
import mekanism.common.inventory.warning.IWarningTracker;
import mekanism.common.tile.base.TileEntityMekanism;
import mekanism.common.tile.interfaces.ISideConfiguration;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * 灌注类机器（单方块灌注机 / 灌注工厂）屏幕的公共基类。
 *
 * <p>集中两处完全一样、与机器形态无关的东西：</p>
 * <ol>
 *   <li><b>基座格</b>：按配方只显示前 N 格；未启用的格子连悬停高亮与点击一起消失。
 *       槽位由机器在服务端建、界面只在客户端收起显示，所以要覆写
 *       {@link #findSlot} / {@link #isMouseOverSlot} 把隐藏下标也排除掉，
 *       否则容器里的槽位还在原位、鼠标扫过仍会高亮。</li>
 *   <li><b>基座格的幽灵物品</b>：当前配方的基座原料以客户端容器槽的正常物品形式显示在空格子里，
 *       再叠一层红色半透明蒙层。这样物品提示、JEI 查询与收藏都走原版槽位路径。</li>
 * </ol>
 *
 * <p>基座坐标不写在这里：由机器通过 {@link IImbuementPedestals#pedestalX(int)} /
 * {@link IImbuementPedestals#pedestalY(int)} 提供，工厂按档位的面板宽度算出来的位置与单方块机器不同。</p>
 *
 * <p>槽底一律由屏幕自己画（{@code dynamicSlots = false}）：只有自己持有 {@link GuiSlot} 的引用，
 * 才能按配方数量逐格收起。</p>
 *
 * <p>基类用 {@link GuiMekanismTile} 而不是 Mek 的 {@code GuiConfigurableTile}：后者内部的侧配置页签
 * 写死且不可替换（图钉时还会自动重开 Mek 原生窗口），本模组需要用带「魔源」页的窗口，
 * 于是自己挂侧配置与物流两个页签，位置与 Mek 一致。</p>
 */
public abstract class AbstractImbuementScreen<TILE extends TileEntityMekanism & ISideConfiguration & IImbuementPedestals,
        CONTAINER extends MekanismTileContainer<TILE>> extends GuiMekanismTile<TILE, CONTAINER> {

    /**
     * 基座幽灵物品上叠的蒙层：红色 + 55% 不透明度。
     *
     * <p>用红色而不是中性灰是刻意的：这层蒙层只在「配方要这个基座物品、槽里还空着」时出现，
     * 也就是「当前配方缺哪一格」的直接提示，红色一眼就能扫出来。灰色会被误认为单纯的压暗效果。</p>
     */
    private static final int GHOST_VEIL = 0x8CFF3B30;
    /** 蒙层的 z：原版槽位渲染先抬 100，物品自身再抬 150（共 250），蒙层必须比 250 更高。 */
    private static final int GHOST_VEIL_Z = 260;
    /** 快捷栏相对背包首行的 y 偏移（与 {@code MekanismTileContainer} 一致）。 */
    private static final int HOTBAR_OFFSET = 58;

    /** 基座格（按配方基座数量切换可见性）。 */
    private final List<GuiSlot> pedestalSlots = new ArrayList<>(IImbuementPedestals.PEDESTAL_MAX);
    /** 与基座格一一对应的容器槽，用于写入客户端幽灵物品。 */
    private final List<PedestalContainerSlot> pedestalContainerSlots = new ArrayList<>(IImbuementPedestals.PEDESTAL_MAX);
    /** 左侧栏「选择配方」页签；必须是字段，关窗时 Mek 会通过它把页签复活。 */
    @Nullable
    private GuiImbuementTab pickerTab;
    /** 左侧栏侧配置页签（带魔源页的窗口）；同样必须存字段。 */
    @Nullable
    private GuiSourceSideConfigTab<TILE> sideConfigTab;
    /** 没有魔源承载类型时退回 Mek 原生侧配置页签（灌注工厂用）。 */
    @Nullable
    private GuiSideConfigurationTab<TILE> plainSideConfigTab;
    /** 左侧栏物流配置页签。 */
    @Nullable
    private GuiTransporterConfigTab<TILE> transporterTab;

    protected AbstractImbuementScreen(CONTAINER container, Inventory inventory, Component title) {
        super(container, inventory, title);
        // 槽底自己画：基座格要按配方数量整格隐藏
        this.dynamicSlots = false;
    }

    /**
     * 「选择配方」页签在左侧栏的 y 坐标。
     *
     * <p>单方块灌注机用 62（侧配置 6、物流 34 之后的空位）；灌注工厂用 97
     * （自动均分页签 62 + 高 35 的正下方）。</p>
     */
    protected abstract int pickerTabY();

    /**
     * 侧栏页签：侧配置（6）与物流配置（34），与 Mek 的机器界面同位置同外观。
     *
     * <p>声明了魔源承载类型的方块用带「魔源」页的窗口；没有声明的（灌注工厂）退回 Mek 原生侧配置页签，
     * 保证物品 / 能量的六面配置照旧可用。</p>
     */
    @Override
    protected void addGuiElements() {
        super.addGuiElements();
        if (tile.getConfig().supports(SourceFaces.TYPE)) {
            this.sideConfigTab = addRenderableWidget(new GuiSourceSideConfigTab<>(this, tile, () -> this.sideConfigTab));
        } else {
            this.plainSideConfigTab = addRenderableWidget(
                    new GuiSideConfigurationTab<>(this, tile, () -> this.plainSideConfigTab));
        }
        this.transporterTab = addRenderableWidget(new GuiTransporterConfigTab<>(this, tile, () -> this.transporterTab));
    }

    /** 建基座槽底并登记引用，子类在自己的 {@code addGuiElements} 里调一次。 */
    protected void addPedestalSlots() {
        // 改窗口分辨率或从配方查看器返回时整个界面会重建，先清掉上一轮的引用，
        // 否则重复登记会让同步循环的后半段把幽灵当成「隐藏槽位」清空。
        pedestalSlots.clear();
        pedestalContainerSlots.clear();
        for (int i = 0; i < IImbuementPedestals.PEDESTAL_MAX; i++) {
            int x = tile.pedestalX(i);
            int y = tile.pedestalY(i);
            pedestalSlots.add(addSlotWidget(SlotType.NORMAL, null, x, y));
            pedestalContainerSlots.add(findPedestalContainerSlot(x, y));
        }
    }

    /** 按坐标找回基座槽对应的容器槽（由 {@code PedestalSlot#createContainerSlot} 创建）。 */
    private PedestalContainerSlot findPedestalContainerSlot(int x, int y) {
        for (Slot slot : menu.slots) {
            if (slot.x == x && slot.y == y && slot instanceof PedestalContainerSlot pedestal) {
                return pedestal;
            }
        }
        throw new IllegalStateException("Missing pedestal container slot at " + x + ", " + y);
    }

    /** 挂上「选择配方」页签并记进字段，子类在 {@code addGuiElements} 里调一次。 */
    protected void addPickerTab() {
        this.pickerTab = addRenderableWidget(new GuiImbuementTab(this, tile, pickerTabY(), () -> this.pickerTab));
    }

    /**
     * 不挂 Mek 自动生成的警告页签。
     *
     * <p>Mek 会把容器追踪到的警告（缺红石信号、缺电等）做成页签放在左侧栏 <b>y=109</b>，
     * 而「选择配方」页签要占左侧 97 起的 26 格高，两者会叠在一起。</p>
     *
     * <p>这些警告不会丢：本机自己的警告页签（右侧 109）由 {@link GuiImbuementWarnings} 提供内容，
     * 其中已经包含红石控制条件与停机原因，所以这里直接吞掉 Mek 的那个，避免同一屏出现两个警告页签。</p>
     */
    @Override
    protected void addWarningTab(IWarningTracker warningTracker) {
        // 见方法注释：内容已并入本机自己的警告页签
    }

    /** 建一个槽底（槽底比物品坐标左上各多 1px）。 */
    protected GuiSlot addSlotWidget(SlotType type, @Nullable SlotOverlay overlay, int slotX, int slotY) {
        GuiSlot widget = new GuiSlot(type, this, slotX - 1, slotY - 1);
        if (overlay != null) {
            widget.with(overlay);
        }
        addRenderableWidget(widget);
        return widget;
    }

    /** 画玩家背包 3 行 + 快捷栏的槽底；坐标必须与容器的背包偏移一致。 */
    protected void addPlayerInventorySlots(int inventoryX, int inventoryY) {
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlotWidget(SlotType.NORMAL, null, inventoryX + col * 18, inventoryY + row * 18);
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlotWidget(SlotType.NORMAL, null, inventoryX + col * 18, inventoryY + HOTBAR_OFFSET);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        updatePedestalSlots();
        syncPedestalGhosts();
        super.render(graphics, mouseX, mouseY, partialTick);
        renderGhostVeils(graphics);
    }

    /**
     * 把当前配方的基座幽灵写进客户端容器槽。
     *
     * <p>隐藏的多余基座槽也必须显式清空：原版渲染循环会遍历所有激活的容器槽，
     * 不会因为界面层收起了 {@link GuiSlot} 就跳过它。</p>
     */
    private void syncPedestalGhosts() {
        int generation = tile.getCatalogGeneration();
        int index = tile.getSelectedIndex();
        List<ItemStack> ghosts = index < 0 || generation < 0
                ? List.of()
                : ClientImbuementData.pedestalGhosts(generation, index);
        int count = Math.min(tile.getPedestalCount(), ghosts.size());
        for (int i = 0; i < pedestalContainerSlots.size(); i++) {
            pedestalContainerSlots.get(i).setClientGhost(i < count ? ghosts.get(i) : ItemStack.EMPTY);
        }
    }

    /**
     * 第二行缺失提示只对幽灵槽位追加，并且只影响本屏幕的物品提示。
     */
    @Override
    protected List<Component> getTooltipFromContainerItem(ItemStack stack) {
        List<Component> lines = new ArrayList<>(super.getTooltipFromContainerItem(stack));
        if (hoveredSlot instanceof PedestalContainerSlot pedestal && pedestal.isShowingGhost()) {
            lines.add(Math.min(1, lines.size()),
                    Component.translatable("mekars.gui.missing_pedestal").withStyle(ChatFormatting.RED));
        }
        return lines;
    }

    /**
     * 基座槽只在「当前配方用得到的下标」上出现。
     *
     * <p>第 N+1 个坑完全不存在：无边框、无空槽；点击与悬停高亮另由
     * {@link #findSlot(double, double)} / {@link #isMouseOverSlot(Slot, double, double)} 挡住。</p>
     */
    private void updatePedestalSlots() {
        int pedestalCount = tile.getPedestalCount();
        for (int i = 0; i < pedestalSlots.size(); i++) {
            GuiSlot widget = pedestalSlots.get(i);
            boolean present = i < pedestalCount;
            widget.visible = present;
            if (present) {
                if (!renderables.contains(widget)) {
                    renderables.add(widget);
                }
            } else {
                renderables.remove(widget);
            }
        }
    }

    /**
     * 未启用的基座槽在容器里依然存在，必须在命中判定上排除，
     * 否则鼠标扫过那些位置仍会高亮、也还能点进去。
     */
    private boolean isHiddenPedestal(@Nullable Slot slot) {
        if (slot == null) {
            return false;
        }
        int pedestalCount = tile.getPedestalCount();
        for (int i = pedestalCount; i < IImbuementPedestals.PEDESTAL_MAX; i++) {
            if (slot.x == tile.pedestalX(i) && slot.y == tile.pedestalY(i)) {
                return true;
            }
        }
        return false;
    }

    @Nullable
    @Override
    protected Slot findSlot(double mouseX, double mouseY) {
        Slot slot = super.findSlot(mouseX, mouseY);
        return isHiddenPedestal(slot) ? null : slot;
    }

    @Override
    protected boolean isMouseOverSlot(@NotNull Slot slot, double mouseX, double mouseY) {
        return !isHiddenPedestal(slot) && super.isMouseOverSlot(slot, mouseX, mouseY);
    }

    // ------------------------------------------------------------------
    // 占位蒙层
    // ------------------------------------------------------------------

    /**
     * 给显示幽灵物品的基座槽叠红色蒙层。
     *
     * <p>物品本体由原版槽位渲染画在 z=250（槽位 +100，物品 +150），蒙层用更高的 z 压在物品之上；
     * 不能直接给物品渲染上 alpha：方块类物品（雪块、火把这类有 3D 模型的）走的是不透明渲染类型，
     * shader 颜色里的 alpha 对它们无效。</p>
     */
    private void renderGhostVeils(GuiGraphics graphics) {
        for (int i = 0; i < pedestalContainerSlots.size(); i++) {
            if (!pedestalContainerSlots.get(i).isShowingGhost()) {
                continue;
            }
            int x = leftPos + tile.pedestalX(i);
            int y = topPos + tile.pedestalY(i);
            graphics.fill(x, y, x + 16, y + 16, GHOST_VEIL_Z, GHOST_VEIL);
        }
    }
}