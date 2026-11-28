package quaternary.simpletrophies.client.fx;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

/**
 * Additive glow geometry for the trophy effects.
 *
 * <p>The glow is built out of triangles whose corner alphas fade to zero, which
 * is what lets it look soft without sampling a texture. Drawing goes through
 * {@link RenderType#dragonRays()}: it is the only vanilla type that is additive,
 * depth-write free and reachable through public API, and staying on public API
 * keeps the offline javac build working (the access transformers that make
 * {@code RenderType.create} usable only apply in a Gradle userdev environment).
 *
 * <p>Everything here is placed in the world, never rotated towards the camera: a
 * shaft built from camera-facing quads swings around as the player orbits, which
 * reads as the effect following the view instead of standing still.
 */
public final class FxGeometry {

    /** Crossed planes in a shaft: four are enough that one of them always faces the viewer within 45°. */
    private static final int SHAFT_PLANES = 4;
    /** Horizontal falloff across a shaft plane: edge, core, core, edge. */
    private static final float[] SHAFT_OFFSETS = {-1.0F, -0.34F, 0.34F, 1.0F};
    private static final float[] SHAFT_ALPHAS = {0.0F, 1.0F, 1.0F, 0.0F};

    private FxGeometry() {
    }

    public static RenderType additive() {
        return RenderType.dragonRays();
    }

    /** One flat ring in the pose's local XY plane, split into {@code arcs} lit segments with gaps. */
    public static void ring(Matrix4f matrix, VertexConsumer vertex, float r0, float a0, float r1, float a1,
            float r2, float a2, int rgb, float alpha, int segments, int arcs) {
        for (int i = 0; i < segments; i++) {
            if (arcs > 1) {
                float position = (float) i / segments * arcs;
                if (position - (int) position > 0.62F) {
                    continue;
                }
            }
            float angle0 = (float) (i * Math.PI * 2.0 / segments);
            float angle1 = (float) ((i + 1) * Math.PI * 2.0 / segments);
            float cos0 = (float) Math.cos(angle0);
            float sin0 = (float) Math.sin(angle0);
            float cos1 = (float) Math.cos(angle1);
            float sin1 = (float) Math.sin(angle1);
            band(matrix, vertex, rgb, alpha,
                    r0 * cos0, r0 * sin0, 0.0F, a0, r1 * cos0, r1 * sin0, 0.0F, a1,
                    r1 * cos1, r1 * sin1, 0.0F, a1, r0 * cos1, r0 * sin1, 0.0F, a0);
            band(matrix, vertex, rgb, alpha,
                    r1 * cos0, r1 * sin0, 0.0F, a1, r2 * cos0, r2 * sin0, 0.0F, a2,
                    r2 * cos1, r2 * sin1, 0.0F, a2, r1 * cos1, r1 * sin1, 0.0F, a1);
        }
    }

    /** A flat glow disc: brightest in the middle, gone by the rim. */
    public static void disc(Matrix4f matrix, VertexConsumer vertex, float radius, int rgb, float alpha,
            int segments) {
        ring(matrix, vertex, 0.0F, 1.0F, radius * 0.45F, 0.55F, radius, 0.0F, rgb, alpha, segments, 1);
    }

    /**
     * A vertical shaft centred on the local origin, built from crossed world-fixed
     * planes so it stays put when the camera moves. The glow fades out to both
     * sides of each plane and towards the top of the shaft.
     */
    public static void column(Matrix4f matrix, VertexConsumer vertex, float halfWidth, float halfHeight, int rgb,
            float alphaBottom) {
        for (int plane = 0; plane < SHAFT_PLANES; plane++) {
            float angle = (float) (plane * Math.PI / SHAFT_PLANES);
            float cos = Mth.cos(angle);
            float sin = Mth.sin(angle);
            for (int i = 0; i < SHAFT_OFFSETS.length - 1; i++) {
                float near = SHAFT_OFFSETS[i] * halfWidth;
                float far = SHAFT_OFFSETS[i + 1] * halfWidth;
                float nearAlpha = SHAFT_ALPHAS[i];
                float farAlpha = SHAFT_ALPHAS[i + 1];
                band(matrix, vertex, rgb, alphaBottom,
                        near * cos, -halfHeight, near * sin, nearAlpha,
                        far * cos, -halfHeight, far * sin, farAlpha,
                        far * cos, halfHeight, far * sin, 0.0F,
                        near * cos, halfHeight, near * sin, 0.0F);
            }
        }
    }

    /**
     * A quad between two points with per-corner alpha, emitted as two triangles in
     * both windings so it shows up whatever direction it is viewed from.
     */
    private static void band(Matrix4f matrix, VertexConsumer vertex, int rgb, float alpha,
            float x0, float y0, float z0, float a0, float x1, float y1, float z1, float a1,
            float x2, float y2, float z2, float a2, float x3, float y3, float z3, float a3) {
        float red = ((rgb >> 16) & 0xFF) / 255.0F;
        float green = ((rgb >> 8) & 0xFF) / 255.0F;
        float blue = (rgb & 0xFF) / 255.0F;
        triangle(matrix, vertex, red, green, blue,
                x0, y0, z0, a0 * alpha, x1, y1, z1, a1 * alpha, x2, y2, z2, a2 * alpha);
        triangle(matrix, vertex, red, green, blue,
                x0, y0, z0, a0 * alpha, x2, y2, z2, a2 * alpha, x3, y3, z3, a3 * alpha);
        triangle(matrix, vertex, red, green, blue,
                x2, y2, z2, a2 * alpha, x1, y1, z1, a1 * alpha, x0, y0, z0, a0 * alpha);
        triangle(matrix, vertex, red, green, blue,
                x3, y3, z3, a3 * alpha, x2, y2, z2, a2 * alpha, x0, y0, z0, a0 * alpha);
    }

    private static void triangle(Matrix4f matrix, VertexConsumer vertex, float red, float green, float blue,
            float x0, float y0, float z0, float a0, float x1, float y1, float z1, float a1,
            float x2, float y2, float z2, float a2) {
        vertex.addVertex(matrix, x0, y0, z0).setColor(red, green, blue, a0);
        vertex.addVertex(matrix, x1, y1, z1).setColor(red, green, blue, a1);
        vertex.addVertex(matrix, x2, y2, z2).setColor(red, green, blue, a2);
    }
}
