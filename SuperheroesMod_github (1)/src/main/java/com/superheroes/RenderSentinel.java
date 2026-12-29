package com.superheroes;

import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderBiped;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.boss.BossStatus;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

public class RenderSentinel extends RenderBiped {
    private static final ResourceLocation TEX = new ResourceLocation("superheroes", "textures/entity/sentinel.png");

    private static final ResourceLocation SHIELD = new ResourceLocation("superheroes", "textures/entity/shield.png");

    public RenderSentinel() {
        super(new ModelMecha(0F, -1, ModelMecha.SENTINEL), 1.0F);
    }

    @Override
    public void doRender(EntityLiving e, double x, double y, double z, float yaw, float partial) {
        BossStatus.setBossStatus((EntitySentinel) e, true);
        super.doRender(e, x, y, z, yaw, partial);
        if (((EntitySentinel) e).isShielded()) shield(x, y, z, e.ticksExisted + partial);
    }

    /** Barrera translucida mientras dura el escudo. */
    private void shield(double x, double y, double z, float time) {
        bindTexture(SHIELD);
        GL11.glPushMatrix();
        GL11.glTranslated(x, y + 1.8, z);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glDepthMask(false);
        GL11.glColor4f(1F, 1F, 1F, 0.3F);
        // dos cubos girados forman una esfera aproximada
        for (int i = 0; i < 2; i++) {
            GL11.glRotatef(time * 2F + i * 45F, 0F, 1F, 0F);
            Tessellator t = Tessellator.instance;
            double r = 1.7, h = 1.9;
            t.startDrawingQuads();
            double[][] c = { { -r, -r }, { r, -r }, { r, r }, { -r, r } };
            for (int s = 0; s < 4; s++) {
                double[] a = c[s], b = c[(s + 1) % 4];
                t.addVertexWithUV(a[0], -h, a[1], 0, 1);
                t.addVertexWithUV(b[0], -h, b[1], 1, 1);
                t.addVertexWithUV(b[0], h, b[1], 1, 0);
                t.addVertexWithUV(a[0], h, a[1], 0, 0);
            }
            t.draw();
        }
        GL11.glColor4f(1F, 1F, 1F, 1F);
        GL11.glDepthMask(true);
        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glPopMatrix();
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityLiving e) {
        return TEX;
    }

    @Override
    protected void preRenderCallback(EntityLivingBase e, float partial) {
        GL11.glScalef(1.8F, 1.7F, 1.8F);
    }
}
