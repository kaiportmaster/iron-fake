package com.superheroes;

import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

/** Un cubo de color; mas barato que un modelo. */
public class RenderEnergy extends Render {
    @Override
    public void doRender(Entity e, double x, double y, double z, float yaw, float partial) {
        int type = ((EntityEnergy) e).getType();
        double s = type == EntityEnergy.CANNON ? 0.35 : type == EntityEnergy.BLASTER ? 0.08 : 0.14;
        GL11.glPushMatrix();
        GL11.glTranslated(x, y, z);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_CULL_FACE);
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        t.setColorOpaque_I(((EntityEnergy) e).isPurple() ? 0xC355FF : type == EntityEnergy.MISSILE ? 0xBBBBBB : 0x66EEFF);
        for (int axis = 0; axis < 3; axis++) {
            for (int side = -1; side <= 1; side += 2) {
                double[][] q = { { -s, -s }, { s, -s }, { s, s }, { -s, s } };
                for (double[] c : q) {
                    double[] v = new double[3];
                    v[axis] = side * s;
                    v[(axis + 1) % 3] = c[0];
                    v[(axis + 2) % 3] = c[1];
                    t.addVertex(v[0], v[1], v[2]);
                }
            }
        }
        t.draw();
        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_LIGHTING);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glPopMatrix();
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        return null;
    }
}
