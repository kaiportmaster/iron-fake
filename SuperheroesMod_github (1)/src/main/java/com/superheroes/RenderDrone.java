package com.superheroes;

import net.minecraft.client.renderer.entity.RenderBiped;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

public class RenderDrone extends RenderBiped {
    public RenderDrone() {
        super(new ModelMecha(0F, -1, 0), 0.5F);
    }

    private static final ResourceLocation NORMAL = new ResourceLocation("superheroes",
            "textures/entity/sentinel_drone.png");
    private static final ResourceLocation EPIC = new ResourceLocation("superheroes",
            "textures/entity/sentinel_epic.png");

    @Override
    protected ResourceLocation getEntityTexture(EntityLiving e) {
        return ((EntityDrone) e).isEpic() ? EPIC : NORMAL;
    }

    @Override
    protected void preRenderCallback(EntityLivingBase e, float partial) {
        EntityDrone d = (EntityDrone) e;
        if (d.isEpic()) GL11.glScalef(1.25F, 1.2F, 1.25F);
        else if (d.getMark() == Mark.HEAVY) GL11.glScalef(1.2F, 1.1F, 1.2F);
        else if (d.getMark() == Mark.SWIFT) GL11.glScalef(0.88F, 1.08F, 0.88F);
    }
}
