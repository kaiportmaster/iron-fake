package com.superheroes;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EntityDamageSource;
import net.minecraft.util.Vec3;

/** Toda la validacion y ejecucion ocurre en el servidor. */
public class Abilities {
    public static void use(EntityPlayerMP p, Ability a) {
        Mark mark = Hero.getMark(p);
        if (mark == null || !p.isEntityAlive() || !Hero.isActive(p) || p.getEntityData().getInteger("shBoot") > 0)
            return;
        NBTTagCompound temp = p.getEntityData();
        long now = p.worldObj.getTotalWorldTime();
        if (now < temp.getLong("shCd" + a.ordinal()) || temp.getInteger("shUlt") > 0) return;
        if (a == Ability.CANNON && !Hero.hasCannon(p.getCurrentArmor(2))) return;
        float cost = a.cost * Config.costMult;
        float energy = Hero.energy(p);
        if (a == Ability.ULTIMATE && energy < mark.maxEnergy) return;
        if (energy < cost) return;

        float m = Config.damageMult;
        Vec3 look = p.getLookVec();
        switch (a) {
            case BLASTER:
                EntityEnergy.shoot(p, EntityEnergy.BLASTER, 4F * m, look, 0F, null);
                break;
            case KICK:
                for (EntityLivingBase e : Combat.nearby(p, p.posX + look.xCoord * 1.5, p.posY + 1,
                        p.posZ + look.zCoord * 1.5, 1.5)) {
                    if (Combat.hit(e, new EntityDamageSource("sh.kick", p), (5F + mark.meleeBonus) * m))
                        e.addVelocity(look.xCoord * 1.2, 0.4, look.zCoord * 1.2);
                    e.velocityChanged = true;
                }
                p.swingItem();
                p.worldObj.playSoundAtEntity(p, "superheroes:punch", 1F, 0.9F);
                break;
            case FLIGHT:
                temp.setBoolean("shFlightOff", !temp.getBoolean("shFlightOff"));
                break;
            case REPULSOR:
                EntityEnergy.shoot(p, EntityEnergy.REPULSOR, 10F * m, look, 0F, null);
                break;
            case UNIBEAM:
                temp.setInteger("shBeam", 20);
                p.worldObj.playSoundAtEntity(p, "superheroes:beam_charge", 1F, 1F);
                break;
            case MISSILES:
                EntityLivingBase t = aimed(p, look);
                int count = mark == Mark.AERIAL ? 6 : 4;
                for (int i = 0; i < count; i++)
                    EntityEnergy.shoot(p, EntityEnergy.MISSILE, 7F * m, look, 8F, t);
                break;
            case BOOST:
                double power = mark == Mark.SWIFT ? 3.0 : mark == Mark.HEAVY ? 1.4 : 2.2;
                p.motionX = look.xCoord * power;
                p.motionY = look.yCoord * power * 0.6 + 0.2;
                p.motionZ = look.zCoord * power;
                p.velocityChanged = true;
                Combat.particles(p.worldObj, "cloud", p.posX, p.posY, p.posZ, 15, 0.3);
                p.worldObj.playSoundAtEntity(p, "superheroes:boost", 1F, 1F);
                break;
            case SCANNER:
                temp.setInteger("shScan", 200);
                p.worldObj.playSoundAtEntity(p, "superheroes:scanner", 1F, 1F);
                break;
            case CANNON:
                EntityEnergy.shoot(p, EntityEnergy.CANNON, 22F * m, look, 0F, null);
                break;
            case ULTIMATE:
                cost = energy;
                temp.setInteger("shUlt", 40 + Config.ultimateTicks);
                p.worldObj.playSoundAtEntity(p, "superheroes:beam_charge", 1.5F, 0.6F);
                break;
        }
        Hero.setEnergy(p, energy - cost);
        temp.setLong("shCd" + a.ordinal(), now + a.cooldown);
    }

    /** Criatura mas centrada en la mira, a 32 bloques como maximo. */
    private static EntityLivingBase aimed(EntityPlayerMP p, Vec3 look) {
        EntityLivingBase best = null;
        double bestDot = 0.85;
        for (EntityLivingBase e : Combat.nearby(p, p.posX, p.posY, p.posZ, 32)) {
            Vec3 to = Vec3.createVectorHelper(e.posX - p.posX, e.posY + e.height * 0.5 - (p.posY + 1.6),
                    e.posZ - p.posZ).normalize();
            double dot = to.dotProduct(look);
            if (dot > bestDot && p.canEntityBeSeen(e)) {
                bestDot = dot;
                best = e;
            }
        }
        return best;
    }
}
