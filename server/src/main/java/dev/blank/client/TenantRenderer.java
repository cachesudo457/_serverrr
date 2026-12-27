package dev.blank.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.blank.Blank;
import dev.blank.Tenant;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

public class TenantRenderer extends HumanoidMobRenderer<Tenant, HumanoidModel<Tenant>> {
    private static final ResourceLocation[] CORRUPTION = {
            texture("corruption0"), texture("corruption1"), texture("corruption2"), texture("corruption3") };
    private static final ResourceLocation WATCHER = texture("watcher");

    private static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath(Blank.ID, "textures/entity/" + name + ".png");
    }

    public TenantRenderer(EntityRendererProvider.Context context) {
        super(context, new GlitchModel(context.bakeLayer(ModelLayers.PLAYER)), 0f);
        addLayer(new RenderLayer<>(this) {          // black, white and purple on top of your skin
            @Override
            public void render(PoseStack pose, MultiBufferSource buffers, int light, Tenant t, float swing,
                    float swingAmount, float partial, float age, float headYaw, float headPitch) {
                if (t.kind() != 0) return;
                int frame = Math.floorMod((t.tickCount / 4) * 7 + t.getId(), 4);
                getParentModel().renderToBuffer(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(CORRUPTION[frame])),
                        light, OverlayTexture.NO_OVERLAY);
                if ((t.tickCount / 4) % 5 > 1) return;
                // two see-through copies slip out of place: one purple, one white
                for (int side = -1; side <= 1; side += 2) {
                    pose.pushPose();
                    pose.translate(side * 0.18, side * 0.04, 0);
                    getParentModel().renderToBuffer(pose,
                            buffers.getBuffer(RenderType.entityTranslucent(getTextureLocation(t))),
                            light, OverlayTexture.NO_OVERLAY, side < 0 ? 0x669A14D0 : 0x55FFFFFF);
                    pose.popPose();
                }
            }
        });
    }

    @Override
    public void render(Tenant t, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        Vec3 camera = entityRenderDispatcher.camera.getPosition();
        Vec3 look = new Vec3(entityRenderDispatcher.camera.getLookVector());
        Vec3 toIt = t.getEyePosition(partial).subtract(camera).normalize();
        // You cannot look straight at it. Only the corner of your eye works.
        if (t.kind() == 0 && !t.revealed() && look.dot(toIt) > 0.9) return;
        pose.pushPose();
        int step = t.tickCount / 3;
        if (t.kind() == 0 && step % 5 == 0) pose.translate((step % 3 - 1) * 0.04, 0, 0);
        if (t.kind() == 0 && step % 17 == 0) pose.scale(1f, 1.15f, 1f);
        if (t.kind() == 1) pose.scale(0.85f, 1.35f, 0.85f);
        super.render(t, yaw, partial, pose, buffers, light);
        pose.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(Tenant t) {
        if (t.kind() == 1) return WATCHER;
        return Minecraft.getInstance().player.getSkin().texture();     // it is wearing you
    }
}
