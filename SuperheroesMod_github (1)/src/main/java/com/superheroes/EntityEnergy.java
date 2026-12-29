package com.superheroes;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

/** Unico proyectil del mod: repulsores, misiles y canon. */
public class EntityEnergy extends EntityThrowable {
    public static final int BLASTER = 0, REPULSOR = 1, MISSILE = 2, CANNON = 3;
    private static final String[] SOUNDS = { "blaster", "repulsor", "missile", "cannon" };
    private float damage;
    private EntityLivingBase target;

    public EntityEnergy(World w) {
        super(w);
    }

    public EntityEnergy(World w, EntityLivingBase owner, int type, float damage) {
        super(w, owner);
        dataWatcher.updateObject(20, Integer.valueOf(type));
        dataWatcher.updateObject(21, Byte.valueOf((byte) (owner instanceof EntitySentinel ? 1 : 0)));
        this.damage = damage;
    }

    @Override
    protected void entityInit() {
        dataWatcher.addObject(20, Integer.valueOf(0));
        dataWatcher.addObject(21, Byte.valueOf((byte) 0));
    }

    public int getType() {
        return dataWatcher.getWatchableObjectInt(20);
    }

    public boolean isPurple() {
        return dataWatcher.getWatchableObjectByte(21) == 1;
    }

    public static void shoot(EntityLivingBase owner, int type, float damage, Vec3 dir, float spread,
            EntityLivingBase homing) {
        EntityEnergy e = new EntityEnergy(owner.worldObj, owner, type, damage);
        double h = owner instanceof net.minecraft.entity.player.EntityPlayer ? 1.3 : owner.height * 0.65;
        e.setPosition(owner.posX + dir.xCoord * 0.8, owner.posY + h, owner.posZ + dir.zCoord * 0.8);
        e.setThrowableHeading(dir.xCoord, dir.yCoord, dir.zCoord, type == MISSILE ? 1.1F : 2.0F, spread);
        e.target = homing;
        owner.worldObj.spawnEntityInWorld(e);
        owner.worldObj.playSoundAtEntity(owner, "superheroes:" + SOUNDS[type], 1F, 1F);
    }

    @Override
    protected float getGravityVelocity() {
        return 0F;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (worldObj.isRemote) return;
        if (ticksExisted > 80 || getThrower() == null) {
            setDead();
            return;
        }
        int type = getType();
        if (type == MISSILE && target != null && target.isEntityAlive() && ticksExisted > 5 && ticksExisted < 60) {
            double dx = target.posX - posX, dy = target.posY + target.height * 0.5 - posY, dz = target.posZ - posZ;
            double len = Math.sqrt(dx * dx + dy * dy + dz * dz) + 0.001;
            motionX = motionX * 0.8 + dx / len * 0.22;
            motionY = motionY * 0.8 + dy / len * 0.22;
            motionZ = motionZ * 0.8 + dz / len * 0.22;
            velocityChanged = true;
        }
        Combat.particles(worldObj, type == MISSILE ? "smoke" : "fireworksSpark", posX, posY, posZ,
                type == CANNON ? 6 : 1, type == CANNON ? 0.3 : 0.02);
    }

    @Override
    protected void onImpact(MovingObjectPosition hit) {
        EntityLivingBase owner = getThrower();
        if (worldObj.isRemote || owner == null) return;
        if (hit.entityHit == owner || hit.entityHit != null && Combat.isAlly(owner, hit.entityHit)) return;
        DamageSource src = DamageSource.causeThrownDamage(this, owner);
        if (getType() == MISSILE) Combat.blast(owner, src, posX, posY, posZ, 2.5, damage);
        else if (getType() == CANNON) Combat.blast(owner, src, posX, posY, posZ, 4.5, damage);
        else if (hit.entityHit instanceof EntityLivingBase)
            Combat.hit((EntityLivingBase) hit.entityHit, src, damage);
        setDead();
    }
}
