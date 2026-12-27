package dev.blank.client;

import dev.blank.Tenant;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;

/** A player model whose pieces will not stay where they belong. */
public class GlitchModel extends HumanoidModel<Tenant> {
    public GlitchModel(ModelPart root) { super(root); }

    @Override
    public void setupAnim(Tenant t, float swing, float swingAmount, float age, float headYaw, float headPitch) {
        super.setupAnim(t, swing, swingAmount, age, headYaw, headPitch);
        head.x = 0;          // put everything back before breaking it again
        head.zRot = 0;
        body.x = 0;
        if (t.kind() != 0) return;
        int beat = t.tickCount / 4;
        switch (Math.floorMod(beat * 13 + t.getId(), 11)) {
            case 0 -> { head.x = 4; head.zRot = 0.7f; }        // head slides off
            case 1 -> rightArm.xRot = -2.8f;                   // arm snaps up
            case 2 -> { leftArm.x = 9; leftArm.zRot = -0.5f; } // arm comes loose
            case 3 -> body.x = 3;                              // body shifts sideways
            case 4 -> head.yRot += 3.14f;                      // head on backwards
            case 5 -> { rightLeg.xRot = 1.2f; leftArm.xRot = 1.9f; }
            default -> { }                                     // almost normal
        }
        hat.copyFrom(head);
    }
}
