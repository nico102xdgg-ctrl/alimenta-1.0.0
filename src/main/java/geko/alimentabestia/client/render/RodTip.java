package geko.alimentabestia.client.render;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.Util;
import net.minecraft.client.Camera;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

import javax.annotation.Nullable;

/** Captura donde queda la punta de la cana en pantalla (1a persona) para anclar el hilo del cebo. */
public final class RodTip {
    private static final long MAX_AGE_MS = 500L;
    private static boolean captured;
    private static long capturedAt;
    private static float screenX;
    private static float screenY;
    private static float depth;

    private RodTip() {
    }

    static void capture(Matrix4f pose, float x, float y, float z) {
        Vector3f view = pose.transformPosition(x, y, z, new Vector3f());
        RenderSystem.getModelViewMatrix().transformPosition(view);
        Vector4f clip = new Vector4f(view, 1.0f);
        RenderSystem.getProjectionMatrix().transform(clip);
        if (clip.w <= 0.0f) {
            return;
        }
        screenX = clip.x / clip.w;
        screenY = clip.y / clip.w;
        depth = -view.z;
        capturedAt = Util.getMillis();
        captured = true;
    }

    @Nullable
    static Vec3 worldAnchor(Camera camera) {
        if (!captured || Util.getMillis() - capturedAt > MAX_AGE_MS) {
            return null;
        }
        Matrix4f unproject = new Matrix4f(RenderSystem.getProjectionMatrix()).invert();
        Vector3f near = unproject.transformProject(screenX, screenY, -1.0f, new Vector3f());
        Vector3f far = unproject.transformProject(screenX, screenY, 0.0f, new Vector3f());
        if (far.z == near.z) {
            return null;
        }
        Vector3f view = near.lerp(far, (-depth - near.z) / (far.z - near.z), new Vector3f());
        camera.rotation().transform(view);
        return camera.getPosition().add(view.x, view.y, view.z);
    }
}
