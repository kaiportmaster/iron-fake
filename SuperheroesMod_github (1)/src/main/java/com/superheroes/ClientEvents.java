package com.superheroes;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.InputEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.entity.EntityLivingBase;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import java.util.Locale;
import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.GL11;

public class ClientEvents {
    @SubscribeEvent
    public void onKey(InputEvent.KeyInputEvent e) {
        // se lee la tecla directamente: registrar "A" como control quitaria el movimiento a la izquierda
        int activation = Keyboard.getKeyIndex(Config.activationKey.toUpperCase(Locale.ROOT));
        if (Keyboard.getEventKeyState() && Keyboard.getEventKey() == activation && PacketSync.mark >= 0
                && PacketSync.boot < 0 && Minecraft.getMinecraft().currentScreen == null)
            SuperheroesMod.net.sendToServer(PacketAbility.activate());
        for (Ability a : Ability.values()) {
            if (ClientProxy.KEYS[a.ordinal()].isPressed())
                SuperheroesMod.net.sendToServer(new PacketAbility(a));
        }
    }

    @SubscribeEvent
    public void onHud(RenderGameOverlayEvent.Post e) {
        if (e.type != RenderGameOverlayEvent.ElementType.ALL || PacketSync.mark < 0) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.gameSettings.showDebugInfo) return;
        Mark m = Mark.byId(PacketSync.mark);
        if (PacketSync.boot != 0) {
            activationHud(mc, e.resolution.getScaledWidth(), e.resolution.getScaledHeight());
            return;
        }
        float pct = Math.min(1F, PacketSync.energy / m.maxEnergy);
        mc.fontRenderer.drawStringWithShadow(m.title + "  " + (int) PacketSync.energy + "/" + m.maxEnergy, 6, 6,
                0xFFFFFF);
        Gui.drawRect(6, 17, 108, 25, 0xAA000000);
        Gui.drawRect(7, 18, 7 + (int) (100 * pct), 24, pct >= 1F ? 0xFFFFCC33 : 0xFF33DDFF);
        int y = 29;
        for (Ability a : Ability.values()) {
            if (a == Ability.CANNON && !PacketSync.cannon) continue;
            boolean ready = a == Ability.ULTIMATE ? pct >= 1F : PacketSync.energy >= a.cost * Config.costMult;
            String key = GameSettings.getKeyDisplayString(ClientProxy.KEYS[a.ordinal()].getKeyCode());
            mc.fontRenderer.drawStringWithShadow("[" + key + "] " + a.title + (a.cost > 0 ? " " + a.cost : ""), 6,
                    y, ready ? 0xDDDDDD : 0x777777);
            y += 10;
        }
    }

    private void activationHud(Minecraft mc, int w, int h) {
        if (PacketSync.boot < 0) {
            mc.fontRenderer.drawStringWithShadow("[" + Config.activationKey + "] Activar armadura", 6, 6, 0x55EEFF);
            return;
        }
        float done = 1F - PacketSync.boot / (float) CommonEvents.BOOT_TICKS;
        String step = done < 0.3F ? "Ajustando placas" : done < 0.7F ? "Encendiendo reactor" : "Sistemas en linea";
        int cx = w / 2, cy = h / 2 + 30;
        // linea de barrido sobre la pantalla
        int scanY = (int) (h * done);
        Gui.drawRect(0, scanY, w, scanY + 2, 0x6655EEFF);
        mc.fontRenderer.drawStringWithShadow(step, cx - mc.fontRenderer.getStringWidth(step) / 2, cy, 0x55EEFF);
        Gui.drawRect(cx - 61, cy + 12, cx + 61, cy + 18, 0xAA000000);
        Gui.drawRect(cx - 60, cy + 13, cx - 60 + (int) (120 * done), cy + 17, 0xFF55EEFF);
    }

    /** Escaner: cajas visibles a traves de las paredes, sin crear entidades. */
    @SubscribeEvent
    public void onWorld(RenderWorldLastEvent e) {
        if (PacketSync.scan <= 0) return;
        Minecraft mc = Minecraft.getMinecraft();
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glLineWidth(2F);
        for (Object o : mc.theWorld.loadedEntityList) {
            if (!(o instanceof EntityLivingBase) || o == mc.thePlayer) continue;
            EntityLivingBase t = (EntityLivingBase) o;
            if (t.getDistanceToEntity(mc.thePlayer) > 32) continue;
            RenderGlobal.drawOutlinedBoundingBox(t.boundingBox.getOffsetBoundingBox(-RenderManager.renderPosX,
                    -RenderManager.renderPosY, -RenderManager.renderPosZ), 0x33FFEE);
        }
        GL11.glEnable(GL11.GL_LIGHTING);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
    }
}
