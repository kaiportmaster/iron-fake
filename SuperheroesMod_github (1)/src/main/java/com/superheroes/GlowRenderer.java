package com.superheroes;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.OpenGlHelper;
import org.lwjgl.opengl.GL11;

/** Pieza que brilla en la oscuridad (apagada si lit es false). */
@SideOnly(Side.CLIENT)
public class GlowRenderer extends ModelRenderer {
    static boolean lit = true;

    public GlowRenderer(ModelBase model, int u, int v) {
        super(model, u, v);
    }

    @Override
    public void render(float scale) {
        if (!showModel) return;
        if (!lit) {
            GL11.glColor3f(0.25F, 0.27F, 0.3F);
            super.render(scale);
            GL11.glColor3f(1F, 1F, 1F);
            return;
        }
        float x = OpenGlHelper.lastBrightnessX, y = OpenGlHelper.lastBrightnessY;
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240F, 240F);
        GL11.glDisable(GL11.GL_LIGHTING);
        super.render(scale);
        GL11.glEnable(GL11.GL_LIGHTING);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, x, y);
    }
}
