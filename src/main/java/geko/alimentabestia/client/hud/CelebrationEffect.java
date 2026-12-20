package geko.alimentabestia.client.hud;

import com.mojang.blaze3d.vertex.VertexConsumer;
import geko.alimentabestia.ModSounds;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

/** Destello verde en los bordes de la pantalla al alimentar a la foca. */
public final class CelebrationEffect {
    private static final long PEAK_AT_MS = 360L;
    private static final long HOLD_UNTIL_MS = 600L;
    private static final long END_AT_MS = 1000L;
    private static final float MAX_ALPHA = 0.36862746f;
    private static final float CLEAR_RADIUS = 0.29f;
    private static final float SOLID_RADIUS = 0.92f;
    private static final int COLUMNS = 48;
    private static final int ROWS = 27;
    private static final float[] vertexAlpha = new float[(COLUMNS + 1) * (ROWS + 1)];
    private static boolean active;
    private static long startedAt;

    private CelebrationEffect() {
    }

    public static void trigger() {
        active = true;
        startedAt = Util.getMillis();
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.PLAYER_PASS.get(), 1.0f, 1.0f));
    }

    public static void reset() {
        active = false;
    }

    public static void render(GuiGraphics graphics) {
        if (!active) {
            return;
        }
        long elapsed = Util.getMillis() - startedAt;
        if (elapsed >= END_AT_MS) {
            active = false;
            return;
        }
        if (Minecraft.getInstance().options.hideGui) {
            return;
        }
        float fade = envelope(elapsed);
        if (fade <= 0.0f) {
            return;
        }
        int width = graphics.guiWidth();
        int height = graphics.guiHeight();
        computeVertexAlpha(width, height);
        VertexConsumer buffer = graphics.bufferSource().getBuffer(RenderType.gui());
        Matrix4f pose = graphics.pose().last().pose();
        for (int row = 0; row < ROWS; ++row) {
            float top = (float) (height * row) / ROWS;
            float bottom = (float) (height * (row + 1)) / ROWS;
            for (int column = 0; column < COLUMNS; ++column) {
                float topLeft = alphaAt(column, row);
                float bottomLeft = alphaAt(column, row + 1);
                float bottomRight = alphaAt(column + 1, row + 1);
                float topRight = alphaAt(column + 1, row);
                if (topLeft + bottomLeft + bottomRight + topRight <= 0.0f) {
                    continue;
                }
                float left = (float) (width * column) / COLUMNS;
                float right = (float) (width * (column + 1)) / COLUMNS;
                buffer.vertex(pose, left, top, 0.0f).color(colour(topLeft, fade)).endVertex();
                buffer.vertex(pose, left, bottom, 0.0f).color(colour(bottomLeft, fade)).endVertex();
                buffer.vertex(pose, right, bottom, 0.0f).color(colour(bottomRight, fade)).endVertex();
                buffer.vertex(pose, right, top, 0.0f).color(colour(topRight, fade)).endVertex();
            }
        }
        graphics.flush();
    }

    private static float envelope(long elapsed) {
        if (elapsed < PEAK_AT_MS) {
            return smoothstep((float) elapsed / PEAK_AT_MS);
        }
        if (elapsed < HOLD_UNTIL_MS) {
            return 1.0f;
        }
        return 1.0f - smoothstep((float) (elapsed - HOLD_UNTIL_MS) / (END_AT_MS - HOLD_UNTIL_MS));
    }

    private static void computeVertexAlpha(int width, int height) {
        float centreX = width / 2.0f;
        float centreY = height / 2.0f;
        float halfDiagonal = Mth.sqrt(centreX * centreX + centreY * centreY);
        for (int row = 0; row <= ROWS; ++row) {
            float dy = (float) (height * row) / ROWS - centreY;
            for (int column = 0; column <= COLUMNS; ++column) {
                float dx = (float) (width * column) / COLUMNS - centreX;
                float distance = Mth.sqrt(dx * dx + dy * dy) / halfDiagonal;
                vertexAlpha[row * (COLUMNS + 1) + column] = MAX_ALPHA * smoothstep((distance - CLEAR_RADIUS) / (SOLID_RADIUS - CLEAR_RADIUS));
            }
        }
    }

    private static float alphaAt(int column, int row) {
        return vertexAlpha[row * (COLUMNS + 1) + column];
    }

    private static int colour(float alpha, float fade) {
        int a = Math.round(alpha * fade * 255.0f);
        return a << 24 | 0x24DA00;
    }

    private static float smoothstep(float t) {
        float x = Mth.clamp(t, 0.0f, 1.0f);
        return x * x * (3.0f - 2.0f * x);
    }
}
