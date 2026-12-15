package com.jorgen233.mekars.client.render;

import com.jorgen233.mekars.sourcepipe.SourcePipe;
import com.jorgen233.mekars.sourcepipe.SourcePipeNetwork;
import com.jorgen233.mekars.sourcepipe.SourcePipeTile;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import mekanism.client.render.MekanismRenderer;
import mekanism.client.render.ModelRenderer;
import mekanism.client.render.RenderResizableCuboid;
import mekanism.client.render.transmitter.RenderTransmitterBase;
import mekanism.common.lib.transmitter.ConnectionType;
import mekanism.common.util.EnumUtils;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.Direction.AxisDirection;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 魔源管道的方块实体渲染器：几何与机械管道一致，内容改成固定魔力流动贴图。
 */
public class RenderSourcePipe extends RenderTransmitterBase<SourcePipeTile> {

    private static final ResourceLocation SOURCE_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("ars_nouveau", "block/mana_still");
    private static final int STAGES = 100;
    private static final float HEIGHT = 0.45F;
    private static final int SOURCE_GLOW = 15;
    private static final Map<Integer, Int2ObjectMap<MekanismRenderer.Model3D>> CACHED_MODELS = new HashMap<>();

    public RenderSourcePipe(Context context) {
        super(context);
    }

    /** 图集重载后清掉按「面 + 阶段」缓存的模型。 */
    public static void onStitch() {
        CACHED_MODELS.clear();
    }

    @Override
    protected void render(
            SourcePipeTile tile, float partialTick, PoseStack matrix, MultiBufferSource renderer, int light, int overlayLight,
            ProfilerFiller profiler) {
        SourcePipe pipe = tile.getTransmitter();
        SourcePipeNetwork network = pipe.getTransmitterNetwork();
        if (network == null || network.currentScale <= 0.0F) {
            return;
        }

        float sourceScale = network.currentScale;
        int stage = Math.max(3, ModelRenderer.getStage(false, STAGES, (double) sourceScale));
        int glow = MekanismRenderer.calculateGlowLight(light, SOURCE_GLOW);
        int color = 0xFFFFFFFF;
        TextureAtlasSprite texture = MekanismRenderer.getSprite(SOURCE_TEXTURE);
        List<String> connectionContents = new ArrayList<>();
        boolean[] renderSides = new boolean[6];
        boolean hasHorizontalSide = false;
        int verticalSides = 0;
        VertexConsumer buffer = renderer.getBuffer(Sheets.translucentCullBlockSheet());
        Camera camera = this.getCamera();

        for (Direction side : EnumUtils.DIRECTIONS) {
            ConnectionType connectionType = pipe.getConnectionType(side);
            if (connectionType == ConnectionType.NORMAL) {
                MekanismRenderer.renderObject(
                        this.getModel(side, stage, false, texture),
                        matrix,
                        buffer,
                        color,
                        glow,
                        overlayLight,
                        RenderResizableCuboid.FaceDisplay.FRONT,
                        camera,
                        tile.getBlockPos());
            } else if (connectionType != ConnectionType.NONE) {
                connectionContents.add(
                        side.getSerializedName() + connectionType.getSerializedName().toUpperCase(Locale.ROOT));
            }

            renderSides[side.ordinal()] = connectionType != ConnectionType.NORMAL;
            if (connectionType != ConnectionType.NONE) {
                if (side.getAxis().isHorizontal()) {
                    hasHorizontalSide = true;
                } else {
                    verticalSides++;
                }
            }
        }

        boolean renderBase = hasHorizontalSide || verticalSides < 2;
        MekanismRenderer.Model3D model = this.getModel(null, stage, renderBase, texture);

        for (Direction side : EnumUtils.DIRECTIONS) {
            model.setSideRender(
                    side, renderSides[side.ordinal()] || side.getAxis().isVertical() && renderBase && stage != STAGES - 1);
        }

        MekanismRenderer.renderObject(
                model, matrix, buffer, color, glow, overlayLight, RenderResizableCuboid.FaceDisplay.FRONT, camera, tile.getBlockPos());
        if (!connectionContents.isEmpty()) {
            matrix.pushPose();
            matrix.translate(0.5, 0.5, 0.5);
            this.renderModel(
                    tile,
                    matrix,
                    buffer,
                    1.0F,
                    1.0F,
                    1.0F,
                    1.0F,
                    glow,
                    overlayLight,
                    texture,
                    connectionContents);
            matrix.popPose();
        }
    }

    @Override
    protected String getProfilerSection() {
        return "sourcePipe";
    }

    @Override
    protected boolean shouldRenderTransmitter(SourcePipeTile tile, Vec3 camera) {
        if (super.shouldRenderTransmitter(tile, camera)) {
            SourcePipe pipe = tile.getTransmitter();
            if (pipe.hasTransmitterNetwork()) {
                SourcePipeNetwork network = pipe.getTransmitterNetwork();
                return network.currentScale > 0.0F;
            }
        }
        return false;
    }

    private MekanismRenderer.Model3D getModel(
            @Nullable Direction side, int stage, boolean renderBase, TextureAtlasSprite texture) {
        int sideOrdinal = side == null ? (renderBase ? 7 : 6) : side.ordinal();
        Int2ObjectMap<MekanismRenderer.Model3D> modelMap =
                CACHED_MODELS.computeIfAbsent(sideOrdinal, s -> new Int2ObjectOpenHashMap<>());
        MekanismRenderer.Model3D model = modelMap.get(stage);
        if (model != null) {
            return model;
        }

        model = new MekanismRenderer.Model3D().setTexture(texture);
        float stageRatio = (float) stage / STAGES * HEIGHT;
        if (side == null) {
            float min;
            float max;
            if (renderBase) {
                min = 0.27F;
                max = 0.73F;
            } else {
                min = 0.5F - stageRatio / 2.0F;
                max = 0.5F + stageRatio / 2.0F;
            }
            model.xBounds(min, max).yBounds(0.27F, 0.27F + stageRatio).zBounds(min, max);
        } else {
            model.setSideRender(side, false).setSideRender(side.getOpposite(), false);
            if (side.getAxis().isHorizontal()) {
                model.yBounds(0.27F, 0.27F + stageRatio);
                if (side.getAxis() == Axis.Z) {
                    setHorizontalBounds(side, model::xBounds, model::zBounds);
                } else {
                    setHorizontalBounds(side, model::zBounds, model::xBounds);
                }
            } else {
                float min = 0.5F - stageRatio / 2.0F;
                float max = 0.5F + stageRatio / 2.0F;
                model.xBounds(min, max).zBounds(min, max);
                if (side == Direction.DOWN) {
                    model.yBounds(0.0F, 0.27F);
                } else {
                    model.yBounds(0.27F + stageRatio, 1.0F);
                }
            }
        }

        modelMap.put(stage, model);
        return model;
    }

    private static void setHorizontalBounds(
            Direction horizontal, MekanismRenderer.Model3D.ModelBoundsSetter axisBased,
            MekanismRenderer.Model3D.ModelBoundsSetter directionBased) {
        axisBased.set(0.27F, 0.73F);
        if (horizontal.getAxisDirection() == AxisDirection.POSITIVE) {
            directionBased.set(0.73F, 1.0F);
        } else {
            directionBased.set(0.0F, 0.27F);
        }
    }
}
