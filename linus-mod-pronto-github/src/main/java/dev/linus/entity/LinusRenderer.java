package dev.linus.entity;

import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.util.Identifier;

public final class LinusRenderer extends MobEntityRenderer<LinusEntity, LinusModel> {
    private static final Identifier TEXTURE=new Identifier("linus","textures/entity/linus.png");
    public LinusRenderer(EntityRendererFactory.Context ctx) { super(ctx,new LinusModel(ctx.getPart(LinusClientLayer.LINUS)),.35f); }
    @Override public Identifier getTexture(LinusEntity entity) { return TEXTURE; }
}
