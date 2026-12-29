package com.superheroes;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EntityDamageSource;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

/** Rayos y explosiones sin entidades extra y sin romper bloques. */
public class Combat {
    /** Los enemigos del mod no se danan entre si. */
    public static boolean isAlly(Entity owner, Entity target) {
        return isMachine(owner) && isMachine(target);
    }

    private static boolean isMachine(Entity e) {
        return e instanceof EntityDrone || e instanceof EntitySentinel;
    }

    public static void particles(World w, String name, double x, double y, double z, int n, double spread) {
        if (w instanceof WorldServer)
            ((WorldServer) w).func_147487_a(name, x, y, z, n, spread, spread, spread, 0.02D);
    }

    public static List<EntityLivingBase> nearby(Entity owner, double x, double y, double z, double r) {
        List<EntityLivingBase> out = new ArrayList<EntityLivingBase>();
        List found = owner.worldObj.getEntitiesWithinAABB(EntityLivingBase.class,
                AxisAlignedBB.getBoundingBox(x - r, y - r, z - r, x + r, y + r, z + r));
        for (Object o : found) {
            EntityLivingBase e = (EntityLivingBase) o;
            if (e != owner && e.isEntityAlive() && !isAlly(owner, e)) out.add(e);
        }
        return out;
    }

    public static boolean hit(EntityLivingBase target, DamageSource src, float dmg) {
        target.hurtResistantTime = 0;
        return target.attackEntityFrom(src, dmg);
    }

    public static void beam(EntityLivingBase owner, double sx, double sy, double sz, Vec3 dir, double range,
            double radius, float damage) {
        World w = owner.worldObj;
        Vec3 end = Vec3.createVectorHelper(sx + dir.xCoord * range, sy + dir.yCoord * range,
                sz + dir.zCoord * range);
        // rayTraceBlocks modifica el vector inicial: se le pasan copias
        MovingObjectPosition wall = w.rayTraceBlocks(Vec3.createVectorHelper(sx, sy, sz),
                Vec3.createVectorHelper(end.xCoord, end.yCoord, end.zCoord));
        if (wall != null) end = wall.hitVec;
        Vec3 start = Vec3.createVectorHelper(sx, sy, sz);
        double len = start.distanceTo(end);
        for (double d = 1; d < len; d += 0.8) {
            particles(w, owner instanceof EntitySentinel ? "witchMagic" : "fireworksSpark", sx + dir.xCoord * d, sy + dir.yCoord * d, sz + dir.zCoord * d, 3,
                    radius * 0.2);
        }
        String type = owner instanceof EntityPlayer ? "sh.beam" : "sh.mobbeam";
        for (EntityLivingBase e : nearby(owner, (sx + end.xCoord) / 2, (sy + end.yCoord) / 2,
                (sz + end.zCoord) / 2, len / 2 + radius + 2)) {
            AxisAlignedBB box = e.boundingBox.expand(radius, radius, radius);
            if (box.isVecInside(start) || box.calculateIntercept(start, end) != null)
                hit(e, new EntityDamageSource(type, owner), damage);
        }
    }

    public static void blast(Entity owner, DamageSource src, double x, double y, double z, double r, float dmg) {
        particles(owner.worldObj, "largeexplode", x, y, z, 4, r * 0.3);
        owner.worldObj.playSoundEffect(x, y, z, "superheroes:impact", 1F, 1F);
        for (EntityLivingBase e : nearby(owner, x, y, z, r)) {
            if (e.getDistance(x, y, z) <= r + e.width) hit(e, src, dmg);
        }
    }
}
