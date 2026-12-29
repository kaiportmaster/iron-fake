package com.superheroes;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

public class CommonEvents {
    /** Los paquetes llegan en el hilo de red; se ejecutan en el hilo del servidor. */
    public static final ConcurrentLinkedQueue<Object[]> QUEUE = new ConcurrentLinkedQueue<Object[]>();
    private final List<Object[]> looting = new ArrayList<Object[]>();

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent e) {
        if (e.phase == TickEvent.Phase.START) {
            Object[] job;
            while ((job = QUEUE.poll()) != null) {
                if (job[1] == null) activate((EntityPlayerMP) job[0]);
                else Abilities.use((EntityPlayerMP) job[0], (Ability) job[1]);
            }
        } else {
            restoreLooting();
        }
    }

    public static final int BOOT_TICKS = 40;

    private void activate(EntityPlayerMP p) {
        if (!p.isEntityAlive() || Hero.getMark(p) == null || Hero.isActive(p)) return;
        Hero.data(p).setBoolean("shActive", true);
        p.getEntityData().setInteger("shBoot", BOOT_TICKS);
        for (int i = 0; i < 4; i++) {
            ItemStack s = p.getCurrentArmor(i);
            if (!s.hasTagCompound()) s.setTagCompound(new NBTTagCompound());
            s.getTagCompound().setLong("shOn", p.worldObj.getTotalWorldTime());
        }
        p.worldObj.playSoundAtEntity(p, "superheroes:activate", 1F, 1F);
    }

    /** Apaga la armadura al quitar una pieza y anima el arranque. */
    private void tickActivation(EntityPlayerMP p, Mark mark) {
        if (mark == null) Hero.data(p).setBoolean("shActive", false);
        if (!Hero.isActive(p)) {
            p.getEntityData().setInteger("shBoot", 0);
            for (int i = 0; i < 4; i++) {
                ItemStack s = p.getCurrentArmor(i);
                if (s != null && s.getItem() instanceof ItemArmorMark && s.hasTagCompound())
                    s.getTagCompound().removeTag("shOn");
            }
            return;
        }
        int boot = p.getEntityData().getInteger("shBoot");
        if (boot <= 0) return;
        p.getEntityData().setInteger("shBoot", boot - 1);
        // anillo de energia que sube de los pies a la cabeza
        double h = p.posY + 2.0 * (BOOT_TICKS - boot) / BOOT_TICKS;
        for (int i = 0; i < 8; i++) {
            double ang = i * Math.PI / 4 + boot * 0.2;
            Combat.particles(p.worldObj, "fireworksSpark", p.posX + Math.cos(ang) * 0.8, h,
                    p.posZ + Math.sin(ang) * 0.8, 1, 0);
        }
        p.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id, 3, 1, true));
    }

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof EntityPlayerMP)) return;
        EntityPlayerMP p = (EntityPlayerMP) e.player;
        NBTTagCompound temp = p.getEntityData();
        Mark mark = Hero.getMark(p);
        tickActivation(p, mark);
        boolean booting = temp.getInteger("shBoot") > 0;
        Mark powered = mark != null && Hero.isActive(p) && !booting ? mark : null;

        boolean creative = p.capabilities.isCreativeMode;

        float energy = Hero.energy(p);
        if (mark != null) {
            // volando no hay regeneracion: la energia baja
            if (p.capabilities.isFlying && !creative)
                energy = Math.max(0F, energy - 1.2F * Config.costMult);
            else energy = Math.min(mark.maxEnergy, energy + 2F * Config.regenMult);
        }

        boolean canFly = powered != null && !temp.getBoolean("shFlightOff") && energy > 10;
        if (canFly && !p.capabilities.allowFlying) {
            p.capabilities.allowFlying = true;
            temp.setBoolean("shGrantedFly", true);
            p.sendPlayerAbilities();
        } else if (!canFly && temp.getBoolean("shGrantedFly")) {
            temp.setBoolean("shGrantedFly", false);
            if (!creative) {
                p.capabilities.allowFlying = false;
                p.capabilities.isFlying = false;
                p.sendPlayerAbilities();
            }
        }
        if (mark != null) Hero.setEnergy(p, energy);

        if (powered != null && p.capabilities.isFlying && p.ticksExisted % 2 == 0)
            Combat.particles(p.worldObj, "flame", p.posX, p.posY, p.posZ, 3, 0.15);
        if (powered != null && p.capabilities.isFlying && p.ticksExisted % 20 == 0)
            p.worldObj.playSoundAtEntity(p, "superheroes:thruster", 0.6F, 1F);

        tickBeam(p, temp, powered);
        tickUltimate(p, temp, powered);

        int scan = temp.getInteger("shScan");
        if (scan > 0) temp.setInteger("shScan", scan - 1);

        if (p.ticksExisted % 4 == 0) {
            boolean cannon = mark != null && Hero.hasCannon(p.getCurrentArmor(2));
            SuperheroesMod.net.sendTo(new PacketSync(mark == null ? -1 : mark.ordinal(), Hero.energy(p), scan,
                    cannon, !Hero.isActive(p) ? -1 : temp.getInteger("shBoot")), p);
        }
    }

    private void tickBeam(EntityPlayerMP p, NBTTagCompound temp, Mark mark) {
        int t = temp.getInteger("shBeam");
        if (t <= 0) return;
        temp.setInteger("shBeam", t - 1);
        if (mark == null) return;
        Combat.particles(p.worldObj, "fireworksSpark", p.posX, p.posY + 1.2, p.posZ, 4, 0.4);
        if (t == 1) p.worldObj.playSoundAtEntity(p, "superheroes:beam_fire", 1F, 1.2F);
        if (t == 1)
            Combat.beam(p, p.posX, p.posY + 1.2, p.posZ, p.getLookVec(), 24, 0.6, 16F * Config.damageMult);
    }

    private void tickUltimate(EntityPlayerMP p, NBTTagCompound temp, Mark mark) {
        int t = temp.getInteger("shUlt");
        if (t <= 0) return;
        temp.setInteger("shUlt", mark == null ? 0 : t - 1);
        if (mark == null) return;
        p.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id, 5, 3, true));
        if (t > Config.ultimateTicks) {
            Combat.particles(p.worldObj, "fireworksSpark", p.posX, p.posY + 1.2, p.posZ, 12, 0.8);
        } else if (t % 5 == 0) {
            Combat.beam(p, p.posX, p.posY + 1.2, p.posZ, p.getLookVec(), Config.ultimateRange, 1.8,
                    14F * Config.damageMult);
            p.worldObj.playSoundAtEntity(p, "superheroes:beam_fire", 1F, 1F);
        }
    }

    @SubscribeEvent
    public void onHurt(LivingHurtEvent e) {
        // Punetazo mecanico: solo golpes cuerpo a cuerpo directos del jugador
        if ("player".equals(e.source.damageType) && e.source.getEntity() instanceof EntityPlayer) {
            Mark m = Hero.getMark((EntityPlayer) e.source.getEntity());
            if (m != null && Hero.isActive((EntityPlayer) e.source.getEntity())) {
                e.ammount += m.meleeBonus;
                e.entityLiving.worldObj.playSoundAtEntity(e.entityLiving, "superheroes:punch", 0.8F, 1F);
            }
        }
    }

    @SubscribeEvent
    public void onFall(LivingFallEvent e) {
        if (e.entityLiving instanceof EntityPlayer && Hero.getMark((EntityPlayer) e.entityLiving) != null)
            e.setCanceled(true);
    }

    /*
     * Saqueo III: el juego calcula el saqueo justo despues de este evento, mirando el objeto en la mano.
     * Se pone un instante un objeto con Saqueo III y se restaura al generar los drops (o al final del tick).
     * Asi funciona con proyectiles, respeta drops raros y no duplica nada.
     */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onDeath(LivingDeathEvent e) {
        if (e.entityLiving.worldObj.isRemote || e.entityLiving instanceof EntityPlayer) return;
        if (!(e.source.getEntity() instanceof EntityPlayerMP)) return;
        EntityPlayerMP p = (EntityPlayerMP) e.source.getEntity();
        if (Hero.getMark(p) == null) return;
        int slot = p.inventory.currentItem;
        ItemStack original = p.inventory.mainInventory[slot];
        if (EnchantmentHelper.getLootingModifier(p) >= 3) return;
        ItemStack temp = original == null ? new ItemStack(Items.stick) : original.copy();
        Map ench = EnchantmentHelper.getEnchantments(temp);
        ench.put(Integer.valueOf(Enchantment.looting.effectId), Integer.valueOf(3));
        EnchantmentHelper.setEnchantments(ench, temp);
        p.inventory.mainInventory[slot] = temp;
        looting.add(new Object[] { p, Integer.valueOf(slot), original });
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onDrops(LivingDropsEvent e) {
        restoreLooting();
    }

    private void restoreLooting() {
        for (int i = looting.size() - 1; i >= 0; i--) {
            Object[] o = looting.get(i);
            ((EntityPlayer) o[0]).inventory.mainInventory[(Integer) o[1]] = (ItemStack) o[2];
        }
        looting.clear();
    }
}
