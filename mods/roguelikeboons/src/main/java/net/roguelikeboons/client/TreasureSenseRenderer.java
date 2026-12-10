package net.roguelikeboons.client;

import net.roguelikeboons.BoonPayloads;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4fStack;

/** Draws golden outlines, seen through walls, around the unopened loot chests the server reported (Treasure Sense). */
public final class TreasureSenseRenderer {
    private static List<BlockPos> chests = List.of();
    private static long received;

    public static void accept(BoonPayloads.Chests payload) {
        chests = payload.positions();
        Minecraft mc = Minecraft.getInstance();
        received = mc.level != null ? mc.level.getGameTime() : 0;
    }

    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        chests = List.of();
    }

    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || chests.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        // Lists come every two seconds while a scan is on (an empty one ends it); an old one (lost packet, other
        // dimension) is dropped.
        if (mc.level == null || Math.abs(mc.level.getGameTime() - received) > 100) {
            chests = List.of();
            return;
        }
        Vec3 camera = event.getCamera().getPosition();
        float pulse = 0.65F + 0.35F * (float) Math.sin((mc.level.getGameTime() + event.getPartialTick().getGameTimeDeltaPartialTick(false)) * 0.15);

        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.LINES, DefaultVertexFormat.POSITION_COLOR_NORMAL);
        PoseStack pose = new PoseStack();
        for (BlockPos pos : chests) {
            AABB box = new AABB(pos).inflate(0.02).move(-camera.x, -camera.y, -camera.z);
            LevelRenderer.renderLineBox(pose, buffer, box, 1.0F, 0.78F, 0.2F, pulse);
        }
        MeshData mesh = buffer.build();
        if (mesh == null) return;

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.lineWidth(3.0F);
        Matrix4fStack modelView = RenderSystem.getModelViewStack();
        modelView.pushMatrix();
        modelView.set(event.getModelViewMatrix());
        RenderSystem.applyModelViewMatrix();
        RenderSystem.setShader(GameRenderer::getRendertypeLinesShader);
        BufferUploader.drawWithShader(mesh);
        modelView.popMatrix();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.lineWidth(1.0F);
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
    }

    private TreasureSenseRenderer() {}
}
