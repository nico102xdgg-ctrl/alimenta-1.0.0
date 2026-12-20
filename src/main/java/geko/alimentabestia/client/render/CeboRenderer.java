package geko.alimentabestia.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import geko.alimentabestia.entity.CeboEntity;
import geko.alimentabestia.item.CanaItem;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/** Dibuja el cebo y el hilo que lo une a la cana del jugador. */
public class CeboRenderer extends GeoEntityRenderer<CeboEntity> {
    private static final int SEGMENTS = 16;
    private static final float BAIT_ANCHOR_Y = 0.4f;
    private static final double FIRST_PERSON_RIGHT = 0.3;
    private static final double FIRST_PERSON_UP = 0.05;
    private static final double FIRST_PERSON_FORWARD = 1.1;
    private static final double THIRD_PERSON_SIDEWAYS = 0.35;
    private static final double THIRD_PERSON_FORWARDS = 0.8;
    private static final double THIRD_PERSON_DOWN = 0.45;

    public CeboRenderer(EntityRendererProvider.Context context) {
        super(context, new CeboModel());
        this.shadowRadius = 0.0f;
    }

    @Override
    public void render(CeboEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        Player owner = entity.getPlayerOwner();
        if (owner != null) {
            this.renderLine(entity, owner, partialTick, poseStack, bufferSource);
        }
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
    }

    private void renderLine(CeboEntity entity, Player owner, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource) {
        Vec3 hand = this.handPosition(owner, partialTick);
        Vec3 target = entity.getPosition(partialTick).add(0.0, BAIT_ANCHOR_Y, 0.0);
        float dx = (float) (hand.x - target.x);
        float dy = (float) (hand.y - target.y);
        float dz = (float) (hand.z - target.z);
        VertexConsumer buffer = bufferSource.getBuffer(RenderType.lineStrip());
        PoseStack.Pose pose = poseStack.last();
        for (int i = 0; i <= SEGMENTS; ++i) {
            stringVertex(dx, dy, dz, buffer, pose, (float) i / SEGMENTS, (float) (i + 1) / SEGMENTS);
        }
    }

    private Vec3 handPosition(Player owner, float partialTick) {
        int side = owner.getMainArm() == HumanoidArm.RIGHT ? 1 : -1;
        if (!(owner.getMainHandItem().getItem() instanceof CanaItem)) {
            side = -side;
        }
        if (this.entityRenderDispatcher.options.getCameraType().isFirstPerson() && owner == Minecraft.getInstance().player) {
            return this.firstPersonAnchor(side);
        }
        float bodyYaw = Mth.lerp(partialTick, owner.yBodyRotO, owner.yBodyRot) * ((float) Math.PI / 180);
        double sin = Mth.sin(bodyYaw);
        double cos = Mth.cos(bodyYaw);
        double sideways = side * THIRD_PERSON_SIDEWAYS;
        double forwards = THIRD_PERSON_FORWARDS;
        float crouch = owner.isCrouching() ? -0.1875f : 0.0f;
        return owner.getEyePosition(partialTick).add(-cos * sideways - sin * forwards, crouch - THIRD_PERSON_DOWN, -sin * sideways + cos * forwards);
    }

    private Vec3 firstPersonAnchor(int side) {
        Camera camera = this.entityRenderDispatcher.camera;
        Vec3 tip = RodTip.worldAnchor(camera);
        if (tip != null) {
            return tip;
        }
        Vector3f look = camera.getLookVector();
        Vector3f up = camera.getUpVector();
        Vector3f left = camera.getLeftVector();
        return camera.getPosition()
                .add(look.x() * FIRST_PERSON_FORWARD, look.y() * FIRST_PERSON_FORWARD, look.z() * FIRST_PERSON_FORWARD)
                .add(up.x() * FIRST_PERSON_UP, up.y() * FIRST_PERSON_UP, up.z() * FIRST_PERSON_UP)
                .subtract(left.x() * side * FIRST_PERSON_RIGHT, left.y() * side * FIRST_PERSON_RIGHT, left.z() * side * FIRST_PERSON_RIGHT);
    }

    private static void stringVertex(float dx, float dy, float dz, VertexConsumer buffer, PoseStack.Pose pose, float from, float to) {
        float x = dx * from;
        float y = dy * (from * from + from) * 0.5f + BAIT_ANCHOR_Y;
        float z = dz * from;
        float nx = dx * to - x;
        float ny = dy * (to * to + to) * 0.5f + BAIT_ANCHOR_Y - y;
        float nz = dz * to - z;
        float length = Mth.sqrt(nx * nx + ny * ny + nz * nz);
        buffer.vertex(pose.pose(), x, y, z).color(0, 0, 0, 255).normal(pose.normal(), nx / length, ny / length, nz / length).endVertex();
    }
}
