package com.clickgui;

import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

public class Render3DUtil {

    /**
     * Rysuje 3D obrys gracza w zadanej pozycji swiata (tryb "Sylwetka" lub "Hitbox").
     */
    public static void drawPlayerOutline(
            MatrixStack matrices,
            VertexConsumerProvider consumers,
            Vec3d camPos,
            Vec3d worldPos,
            float yawDegrees,
            int argbColor,
            String style
    ) {
        if (matrices == null || consumers == null || worldPos == null) return;

        float a = ((argbColor >> 24) & 0xFF) / 255f;
        float r = ((argbColor >> 16) & 0xFF) / 255f;
        float g = ((argbColor >> 8) & 0xFF) / 255f;
        float b = (argbColor & 0xFF) / 255f;
        if (a <= 0.01f) a = 1.0f;

        VertexConsumer lines = consumers.getBuffer(RenderLayer.getLines());

        matrices.push();
        matrices.translate(worldPos.x - camPos.x, worldPos.y - camPos.y, worldPos.z - camPos.z);

        if ("Sylwetka".equals(style)) {
            // Obrot zgodnie z kierunkiem patrzenia gracza
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-yawDegrees));

            // Glowa (0.5 x 0.5 x 0.5 na wysokosci 1.38 - 1.88)
            drawWireBox(matrices, lines, -0.25f, 1.38f, -0.25f, 0.25f, 1.88f, 0.25f, r, g, b, a);
            // Tulow (0.5 x 0.72 x 0.25 na wysokosci 0.66 - 1.38)
            drawWireBox(matrices, lines, -0.25f, 0.66f, -0.125f, 0.25f, 1.38f, 0.125f, r, g, b, a);
            // Lewa reka
            drawWireBox(matrices, lines, 0.25f, 0.66f, -0.125f, 0.45f, 1.38f, 0.125f, r, g, b, a * 0.9f);
            // Prawa reka
            drawWireBox(matrices, lines, -0.45f, 0.66f, -0.125f, -0.25f, 1.38f, 0.125f, r, g, b, a * 0.9f);
            // Lewa noga
            drawWireBox(matrices, lines, 0.01f, 0.0f, -0.125f, 0.24f, 0.66f, 0.125f, r, g, b, a * 0.9f);
            // Prawa noga
            drawWireBox(matrices, lines, -0.24f, 0.0f, -0.125f, -0.01f, 0.66f, 0.125f, r, g, b, a * 0.9f);
        } else {
            // Klasyczny pelny obrys hitboxa gracza (0.6 x 1.8 x 0.6)
            drawWireBox(matrices, lines, -0.3f, 0.0f, -0.3f, 0.3f, 1.8f, 0.3f, r, g, b, a);
        }

        matrices.pop();
    }

    public static void drawBoxOutline(
            MatrixStack matrices,
            VertexConsumerProvider consumers,
            Vec3d camPos,
            Box box,
            int argbColor
    ) {
        if (matrices == null || consumers == null || box == null) return;
        float a = ((argbColor >> 24) & 0xFF) / 255f;
        float r = ((argbColor >> 16) & 0xFF) / 255f;
        float g = ((argbColor >> 8) & 0xFF) / 255f;
        float b = (argbColor & 0xFF) / 255f;
        if (a <= 0.01f) a = 1.0f;

        VertexConsumer lines = consumers.getBuffer(RenderLayer.getLines());
        matrices.push();
        matrices.translate(-camPos.x, -camPos.y, -camPos.z);
        drawWireBox(matrices, lines,
                (float) box.minX, (float) box.minY, (float) box.minZ,
                (float) box.maxX, (float) box.maxY, (float) box.maxZ,
                r, g, b, a);
        matrices.pop();
    }

    private static void drawWireBox(
            MatrixStack matrices,
            VertexConsumer vc,
            float minX, float minY, float minZ,
            float maxX, float maxY, float maxZ,
            float r, float g, float b, float a
    ) {
        MatrixStack.Entry entry = matrices.peek();
        Matrix4f mat = entry.getPositionMatrix();

        // Dolna podstawa
        line(vc, mat, entry, minX, minY, minZ, maxX, minY, minZ, r, g, b, a);
        line(vc, mat, entry, maxX, minY, minZ, maxX, minY, maxZ, r, g, b, a);
        line(vc, mat, entry, maxX, minY, maxZ, minX, minY, maxZ, r, g, b, a);
        line(vc, mat, entry, minX, minY, maxZ, minX, minY, minZ, r, g, b, a);

        // Gorna podstawa
        line(vc, mat, entry, minX, maxY, minZ, maxX, maxY, minZ, r, g, b, a);
        line(vc, mat, entry, maxX, maxY, minZ, maxX, maxY, maxZ, r, g, b, a);
        line(vc, mat, entry, maxX, maxY, maxZ, minX, maxY, maxZ, r, g, b, a);
        line(vc, mat, entry, minX, maxY, maxZ, minX, maxY, minZ, r, g, b, a);

        // Pionowe krawedzie
        line(vc, mat, entry, minX, minY, minZ, minX, maxY, minZ, r, g, b, a);
        line(vc, mat, entry, maxX, minY, minZ, maxX, maxY, minZ, r, g, b, a);
        line(vc, mat, entry, maxX, minY, maxZ, maxX, maxY, maxZ, r, g, b, a);
        line(vc, mat, entry, minX, minY, maxZ, minX, maxY, maxZ, r, g, b, a);
    }

    private static void line(
            VertexConsumer vc, Matrix4f mat, MatrixStack.Entry entry,
            float x1, float y1, float z1,
            float x2, float y2, float z2,
            float r, float g, float b, float a
    ) {
        float dx = x2 - x1;
        float dy = y2 - y1;
        float dz = z2 - z1;
        float len = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1e-6f) len = 1f;
        float nx = dx / len;
        float ny = dy / len;
        float nz = dz / len;

        vc.vertex(mat, x1, y1, z1).color(r, g, b, a).normal(entry, nx, ny, nz);
        vc.vertex(mat, x2, y2, z2).color(r, g, b, a).normal(entry, nx, ny, nz);
    }
}
