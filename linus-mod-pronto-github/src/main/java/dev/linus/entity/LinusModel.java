package dev.linus.entity;

import net.minecraft.client.model.*;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;

/** Minimal unsettling humanoid: rigid silhouette, with only small imperfect motion. */
public final class LinusModel extends EntityModel<LinusEntity> {
    private final ModelPart head, body, leftArm, rightArm, leftLeg, rightLeg;
    public LinusModel(ModelPart root) {
        head=root.getChild("head"); body=root.getChild("body");
        leftArm=root.getChild("left_arm"); rightArm=root.getChild("right_arm");
        leftLeg=root.getChild("left_leg"); rightLeg=root.getChild("right_leg");
    }
    public static TexturedModelData getTexturedModelData() {
        ModelData data=new ModelData(); ModelPartData root=data.getRoot();
        root.addChild("head", ModelPartBuilder.create().uv(0,0).cuboid(-4,-8,-4,8,8,8), ModelTransform.pivot(0,0,0));
        root.addChild("body", ModelPartBuilder.create().uv(16,16).cuboid(-4,0,-2,8,12,4), ModelTransform.pivot(0,0,0));
        root.addChild("right_arm", ModelPartBuilder.create().uv(40,16).cuboid(-2,-2,-2,4,12,4), ModelTransform.pivot(-5,2,0));
        root.addChild("left_arm", ModelPartBuilder.create().uv(40,16).cuboid(-2,-2,-2,4,12,4), ModelTransform.pivot(5,2,0));
        root.addChild("right_leg", ModelPartBuilder.create().uv(0,16).cuboid(-2,0,-2,4,12,4), ModelTransform.pivot(-2,12,0));
        root.addChild("left_leg", ModelPartBuilder.create().uv(0,16).cuboid(-2,0,-2,4,12,4), ModelTransform.pivot(2,12,0));
        return TexturedModelData.of(data,64,64);
    }
    @Override public void setAngles(LinusEntity entity,float limbAngle,float limbDistance,float animationProgress,float headYaw,float headPitch) {
        head.yaw=headYaw*MathHelper.RADIANS_PER_DEGREE;
        head.pitch=headPitch*MathHelper.RADIANS_PER_DEGREE;
        float moving=Math.min(1,limbDistance);
        float phase=limbAngle*.52f;
        rightArm.pitch=MathHelper.cos(phase+(float)Math.PI)*.12f*moving;
        leftArm.pitch=MathHelper.cos(phase)*.12f*moving;
        rightLeg.pitch=MathHelper.cos(phase)*.65f*moving;
        leftLeg.pitch=MathHelper.cos(phase+(float)Math.PI)*.65f*moving;
        // A near-invisible delayed head twitch, not a looping monster idle.
        float twitch=(entity.age%173==0)? .045f : 0;
        head.roll=twitch;
        body.yaw=(entity.getMood()==LinusEntity.Mood.OBSERVE)?0:MathHelper.sin(animationProgress*.011f)*.012f;
    }
    @Override public void render(MatrixStack matrices,VertexConsumer vertices,int light,int overlay,float red,float green,float blue,float alpha) {
        head.render(matrices,vertices,light,overlay,red,green,blue,alpha); body.render(matrices,vertices,light,overlay,red,green,blue,alpha);
        leftArm.render(matrices,vertices,light,overlay,red,green,blue,alpha); rightArm.render(matrices,vertices,light,overlay,red,green,blue,alpha);
        leftLeg.render(matrices,vertices,light,overlay,red,green,blue,alpha); rightLeg.render(matrices,vertices,light,overlay,red,green,blue,alpha);
    }
}
