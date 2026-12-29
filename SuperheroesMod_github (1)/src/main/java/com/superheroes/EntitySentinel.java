package com.superheroes;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIAttackOnCollide;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.ai.EntityAIWander;
import net.minecraft.entity.boss.IBossDisplayData;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

/** Minijefe. Ataques: misiles, Unibeam, carga y escudo; segunda fase al 50%. */
public class EntitySentinel extends EntityMob implements IBossDisplayData {
    private int cooldown = 60, beam, charge, shield, flight, last = -1, animTicks;
    private boolean roared;
    private Vec3 beamDir;

    public EntitySentinel(World w) {
        super(w);
        setSize(1.2F, 3.2F);
        experienceValue = 100;
        tasks.addTask(0, new EntityAISwimming(this));
        tasks.addTask(2, new EntityAIAttackOnCollide(this, EntityPlayer.class, 1.0D, false));
        tasks.addTask(5, new EntityAIWander(this, 0.7D));
        targetTasks.addTask(1, new EntityAIHurtByTarget(this, false));
        targetTasks.addTask(2, new EntityAINearestAttackableTarget(this, EntityPlayer.class, 0, true));
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(Config.sentinelHealth);
        getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(12);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.24);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(40);
        getEntityAttribute(SharedMonsterAttributes.knockbackResistance).setBaseValue(1);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(20, Byte.valueOf((byte) 0));
        dataWatcher.addObject(22, Byte.valueOf((byte) 0));
        dataWatcher.addObject(23, Byte.valueOf((byte) 0));
    }

    public boolean isShielded() {
        return dataWatcher.getWatchableObjectByte(20) == 1;
    }

    public boolean isPhase2() {
        return dataWatcher.getWatchableObjectByte(23) == 1;
    }

    public int getAnim() {
        return dataWatcher.getWatchableObjectByte(22);
    }

    private void anim(int id, int ticks) {
        dataWatcher.updateObject(22, Byte.valueOf((byte) id));
        animTicks = ticks;
    }

    @Override
    public boolean attackEntityAsMob(net.minecraft.entity.Entity target) {
        swingItem();
        worldObj.playSoundAtEntity(this, "superheroes:punch", 1.5F, 0.6F);
        return super.attackEntityAsMob(target);
    }

    private boolean phase2() {
        return getHealth() <= getMaxHealth() * 0.5F;
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        fallDistance = 0;
        if (worldObj.isRemote || !isEntityAlive()) return;
        boolean two = phase2();
        dataWatcher.updateObject(23, Byte.valueOf((byte) (two ? 1 : 0)));
        if (animTicks > 0 && --animTicks == 0) anim(Anim.NONE, 0);
        // transicion: rugido, pose de sobrecarga y estallido
        if (two && !roared) {
            roared = true;
            beam = charge = 0;
            cooldown = 50;
            anim(Anim.POWER, 40);
            worldObj.playSoundAtEntity(this, "superheroes:boss_roar", 3F, 1F);
            Combat.particles(worldObj, "hugeexplosion", posX, posY + 1.5, posZ, 3, 1.0);
        }
        if (two && ticksExisted % 4 == 0) Combat.particles(worldObj, "witchMagic", posX, posY + 2, posZ, 4, 0.8);
        if (shield > 0) {
            shield--;
            Combat.particles(worldObj, "portal", posX, posY + 1.5, posZ, 6, 1.2);
        }
        dataWatcher.updateObject(20, Byte.valueOf((byte) (shield > 0 ? 1 : 0)));
        EntityLivingBase t = getAttackTarget();
        if (t == null) {
            beam = charge = flight = 0;
            return;
        }
        if (flight > 0) {
            flight--;
            motionY = posY < t.posY + 5 ? 0.2 : 0;
        }
        if (beam > 0) {
            tickBeam(t);
            return;
        }
        if (charge > 0 && --charge == 0 && getDistanceToEntity(t) < 4.5)
            Combat.blast(this, DamageSource.causeMobDamage(this), t.posX, t.posY, t.posZ, 2.5, 14F);

        if (cooldown == 20) {
            if (getDistanceToEntity(t) < 4.5) {
                anim(Anim.KICK, 10);
                t.attackEntityFrom(DamageSource.causeMobDamage(this), 9F);
                t.addVelocity((t.posX - posX) * 0.3, 0.4, (t.posZ - posZ) * 0.3);
                t.velocityChanged = true;
            } else {
                anim(Anim.SHOOT, 10);
                shot(t, EntityEnergy.REPULSOR, 7F, 3F);
            }
        }
        if (--cooldown > 0) return;
        cooldown = two ? 45 : 80;
        int attack;
        do {
            attack = rand.nextInt(4);
        } while (attack == last);
        last = attack;
        switch (attack) {
            case 0:
                anim(Anim.MISSILES, 25);
                missiles(t, two ? 6 : 4);
                if (two) shot(t, EntityEnergy.REPULSOR, 6F, 2F);
                break;
            case 1:
                beam = 50;
                anim(Anim.POWER, 50);
                worldObj.playSoundAtEntity(this, "superheroes:beam_charge", 2F, 0.7F);
                break;
            case 2:
                double dx = t.posX - posX, dz = t.posZ - posZ, len = Math.sqrt(dx * dx + dz * dz) + 0.01;
                motionX = dx / len * 2.0;
                motionZ = dz / len * 2.0;
                motionY = 0.4;
                charge = 10;
                anim(Anim.CHARGE, 12);
                worldObj.playSoundAtEntity(this, "superheroes:boost", 2F, 0.6F);
                break;
            default:
                shield = 80;
                anim(Anim.POWER, 20);
                worldObj.playSoundAtEntity(this, "superheroes:shield", 2F, 0.8F);
                // en fase 2 combina escudo y repulsores
                if (two) for (int i = 0; i < 3; i++) shot(t, EntityEnergy.REPULSOR, 6F, 5F);
        }
        if (two && rand.nextInt(3) == 0) flight = 60;
    }

    /** 30 ticks de aviso; la direccion se fija 10 ticks antes del disparo para poder esquivarlo. */
    private void tickBeam(EntityLivingBase t) {
        beam--;
        getNavigator().clearPathEntity();
        motionX = motionZ = 0;
        getLookHelper().setLookPositionWithEntity(t, 30F, 30F);
        double sy = posY + 2.2;
        if (beam >= 20) {
            beamDir = Vec3.createVectorHelper(t.posX - posX, t.posY + 1 - sy, t.posZ - posZ).normalize();
            Combat.particles(worldObj, "witchMagic", posX, sy, posZ, 10, 0.8);
        }
        if (beamDir == null) return;
        if (beam < 20 && beam >= 10 && beam % 3 == 0) {
            for (int d = 2; d < 30; d += 2)
                Combat.particles(worldObj, "reddust", posX + beamDir.xCoord * d, sy + beamDir.yCoord * d,
                        posZ + beamDir.zCoord * d, 1, 0);
        }
        if (beam == 9) {
            Combat.beam(this, posX, sy, posZ, beamDir, 30, 0.8, phase2() ? 18F : 14F);
            worldObj.playSoundAtEntity(this, "superheroes:beam_fire", 2F, 0.7F);
        }
    }

    private void missiles(EntityLivingBase t, int n) {
        for (int i = 0; i < n; i++) shot(t, EntityEnergy.MISSILE, 6F, 10F);
    }

    private void shot(EntityLivingBase t, int type, float dmg, float spread) {
        Vec3 dir = Vec3.createVectorHelper(t.posX - posX, t.posY + 1 - (posY + 2.1), t.posZ - posZ).normalize();
        EntityEnergy.shoot(this, type, dmg, dir, spread, type == EntityEnergy.MISSILE ? t : null);
    }

    @Override
    public boolean attackEntityFrom(DamageSource src, float amount) {
        return super.attackEntityFrom(src, shield > 0 ? amount * 0.3F : amount);
    }

    @Override
    public boolean getCanSpawnHere() {
        return rand.nextInt(Config.sentinelRarity) == 0 && super.getCanSpawnHere() && worldObj
                .getEntitiesWithinAABB(EntitySentinel.class, boundingBox.expand(128, 64, 128)).isEmpty();
    }

    @Override
    protected boolean canDespawn() {
        return false;
    }

    @Override
    protected void dropFewItems(boolean byPlayer, int looting) {
        if (byPlayer && rand.nextFloat() < Config.moduleChance)
            entityDropItem(new ItemStack(SuperheroesMod.module), 1F);
        int n = 4 + rand.nextInt(3 + looting);
        for (int i = 0; i < n; i++) dropItem(net.minecraft.init.Items.diamond, 1);
    }

    @Override
    protected String getLivingSound() {
        return "superheroes:sentinel_idle";
    }

    @Override
    protected float getSoundPitch() {
        return 0.7F;
    }

    @Override
    protected String getHurtSound() {
        return "superheroes:sentinel_hurt";
    }

    @Override
    protected String getDeathSound() {
        return "superheroes:sentinel_death";
    }
}
