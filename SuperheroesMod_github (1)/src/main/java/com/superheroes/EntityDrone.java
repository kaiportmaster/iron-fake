package com.superheroes;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIAttackOnCollide;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.ai.EntityAIWander;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

/** Armadura autonoma. La variante (Mark) se sincroniza con DataWatcher. */
public class EntityDrone extends EntityMob {
    private int cooldown = 60, shield, burst, charge, slam, series, circle, animTicks;
    private int altitude = 5;

    public EntityDrone(World w) {
        super(w);
        setSize(0.7F, 1.9F);
        getNavigator().setCanSwim(true);
        tasks.addTask(0, new EntityAISwimming(this));
        tasks.addTask(2, new EntityAIAttackOnCollide(this, EntityPlayer.class, 1.0D, false));
        tasks.addTask(5, new EntityAIWander(this, 0.8D));
        tasks.addTask(6, new EntityAIWatchClosest(this, EntityPlayer.class, 12F));
        targetTasks.addTask(1, new EntityAIHurtByTarget(this, false));
        targetTasks.addTask(2, new EntityAINearestAttackableTarget(this, EntityPlayer.class, 0, true));
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(20, Integer.valueOf(0));
        dataWatcher.addObject(21, Byte.valueOf((byte) 0));
        dataWatcher.addObject(22, Byte.valueOf((byte) 0));
    }

    public boolean isEpic() {
        return dataWatcher.getWatchableObjectByte(21) == 1;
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
        worldObj.playSoundAtEntity(this, "superheroes:punch", 1F, 0.8F);
        return super.attackEntityAsMob(target);
    }

    /** Variante legendaria: triple de vida, mas dano y botin garantizado. */
    private void makeEpic() {
        dataWatcher.updateObject(21, Byte.valueOf((byte) 1));
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(getMark().droneHealth * 3);
        getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(12);
        experienceValue = 40;
    }

    public Mark getMark() {
        return Mark.byId(dataWatcher.getWatchableObjectInt(20));
    }

    public void setMark(Mark m) {
        dataWatcher.updateObject(20, Integer.valueOf(m.ordinal()));
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(m.droneHealth);
        getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(m == Mark.HEAVY ? 9 : 5);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed)
                .setBaseValue(m == Mark.SWIFT ? 0.34 : m == Mark.HEAVY ? 0.2 : 0.26);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(28);
    }

    @Override
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData data) {
        data = super.onSpawnWithEgg(data);
        setMark(Mark.byId(rand.nextInt(4)));
        if (rand.nextInt(Config.epicRarity) == 0) makeEpic();
        setHealth(getMaxHealth());
        return data;
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        fallDistance = 0;
        if (worldObj.isRemote || !isEntityAlive()) return;
        if (animTicks > 0 && --animTicks == 0) anim(Anim.NONE, 0);
        if (shield > 0) {
            shield--;
            Combat.particles(worldObj, "magicCrit", posX, posY + 1, posZ, 2, 0.6);
        }
        EntityLivingBase t = getAttackTarget();
        if (t == null) {
            burst = charge = slam = series = circle = 0;
            return;
        }
        if (isEpic() && ticksExisted % 4 == 0) Combat.particles(worldObj, "flame", posX, posY + 1.2, posZ, 3, 0.5);
        Mark m = getMark();
        double dist = getDistanceToEntity(t);
        boolean enraged = isEpic() || getHealth() < getMaxHealth() * 0.35F;

        if (m == Mark.AERIAL && dist < 24 && charge == 0) {
            motionY = (t.posY + altitude - posY) > 0 ? 0.18 : -0.08;
        }
        if (burst > 0 && --burst % 5 == 0) shoot(t, EntityEnergy.BLASTER, 4F, 3F);
        if (charge > 0) {
            charge--;
            if (dist < 2.8) {
                t.attackEntityFrom(DamageSource.causeMobDamage(this), m == Mark.HEAVY ? 10F : 7F);
                push(t, m == Mark.HEAVY ? 1.8 : 0.8);
                charge = 0;
            }
        }
        // golpe de suelo con aviso: 20 ticks con los brazos en alto
        if (slam > 0 && --slam == 0) {
            Combat.blast(this, DamageSource.causeMobDamage(this), posX, posY, posZ, 5, 12F);
            Combat.particles(worldObj, "largesmoke", posX, posY + 0.2, posZ, 40, 2.0);
        }
        if (series > 0 && --series % 6 == 0 && dist < 3.5) {
            t.hurtResistantTime = 0;
            attackEntityAsMob(t);
        }
        if (circle > 0) {
            circle--;
            double dx = t.posX - posX, dz = t.posZ - posZ, len = Math.sqrt(dx * dx + dz * dz) + 0.01;
            motionX = (-dz / len) * 0.55 + (len > 4 ? dx / len * 0.2 : 0);
            motionZ = (dx / len) * 0.55 + (len > 4 ? dz / len * 0.2 : 0);
            Combat.particles(worldObj, "witchMagic", posX, posY + 1, posZ, 2, 0.2);
        }

        if (slam > 0 || --cooldown > 0 || !canEntityBeSeen(t)) return;
        cooldown = (enraged ? 35 : 70) + rand.nextInt(20);
        int attack = rand.nextInt(4);
        switch (m) {
            case BASIC:
                if (attack == 0 && dist < 3.5) {
                    anim(Anim.KICK, 10);
                    t.attackEntityFrom(DamageSource.causeMobDamage(this), 6F);
                    push(t, 1.0);
                } else if (attack == 1) {
                    anim(Anim.SHOOT, 12);
                    shoot(t, EntityEnergy.REPULSOR, 7F, 2F);
                } else {
                    anim(Anim.SHOOT, 18);
                    burst = 16;
                }
                break;
            case HEAVY:
                if (dist >= 6) dash(t, 1.3);
                else if (attack == 0) {
                    anim(Anim.SLAM, 20);
                    slam = 20;
                } else if (attack == 1) {
                    anim(Anim.POWER, 14);
                    Combat.blast(this, DamageSource.causeMobDamage(this), posX, posY, posZ, 4, 8F);
                    Combat.particles(worldObj, "witchMagic", posX, posY + 1, posZ, 40, 2.0);
                } else if (attack == 2 && dist < 3.5) {
                    swingItem();
                    t.attackEntityFrom(DamageSource.causeMobDamage(this), 14F);
                    push(t, 1.6);
                } else dash(t, 1.0);
                break;
            case AERIAL:
                altitude = 3 + rand.nextInt(5);
                if (attack == 0) {
                    anim(Anim.MISSILES, 20);
                    for (int i = 0; i < 3; i++) shoot(t, EntityEnergy.MISSILE, 5F, 6F);
                } else if (attack == 1 && dist > 4) {
                    dash(t, 1.3);
                    motionY = Math.max(-0.8, (t.posY - posY) * 0.2);
                } else {
                    anim(Anim.SHOOT, 14);
                    burst = 11;
                }
                break;
            case SWIFT:
                if (attack == 0 && dist < 4) series = 24;
                else if (attack == 1 && dist < 4) {
                    motionX = -(t.posX - posX) * 0.4;
                    motionZ = -(t.posZ - posZ) * 0.4;
                    motionY = 0.3;
                    cooldown = 20;
                } else if (attack == 2) circle = 40;
                else dash(t, 1.8);
                break;
        }
        if (rand.nextInt(6) == 0) shield = 60;
    }

    private void push(EntityLivingBase t, double power) {
        double dx = t.posX - posX, dz = t.posZ - posZ, len = Math.sqrt(dx * dx + dz * dz) + 0.01;
        t.addVelocity(dx / len * power, 0.35, dz / len * power);
        t.velocityChanged = true;
    }

    private void dash(EntityLivingBase t, double power) {
        double dx = t.posX - posX, dz = t.posZ - posZ, len = Math.sqrt(dx * dx + dz * dz) + 0.01;
        motionX = dx / len * power;
        motionZ = dz / len * power;
        motionY = 0.3;
        charge = 10;
        anim(Anim.CHARGE, 10);
        worldObj.playSoundAtEntity(this, "superheroes:boost", 1F, 0.7F);
    }

    private void shoot(EntityLivingBase t, int type, float dmg, float spread) {
        Vec3 dir = Vec3.createVectorHelper(t.posX - posX, t.posY + 1 - (posY + height * 0.65), t.posZ - posZ)
                .normalize();
        EntityEnergy.shoot(this, type, dmg, dir, spread, type == EntityEnergy.MISSILE ? t : null);
    }

    @Override
    public boolean attackEntityFrom(DamageSource src, float amount) {
        return super.attackEntityFrom(src, shield > 0 ? amount * 0.4F : amount);
    }

    @Override
    protected void dropFewItems(boolean byPlayer, int looting) {
        if (byPlayer && isEpic()) for (int i = 0; i < 2 + looting; i++) dropItem(net.minecraft.init.Items.diamond, 1);
        if (byPlayer && (isEpic() || rand.nextFloat() < Config.pieceChance + 0.03F * looting))
            entityDropItem(new net.minecraft.item.ItemStack(
                    SuperheroesMod.armor[0][rand.nextInt(4)]), 0.5F);
        int iron = rand.nextInt(3 + looting);
        for (int i = 0; i < iron; i++) dropItem(net.minecraft.init.Items.iron_ingot, 1);
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound nbt) {
        super.writeEntityToNBT(nbt);
        nbt.setInteger("Mark", getMark().ordinal());
        nbt.setBoolean("Epic", isEpic());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound nbt) {
        super.readEntityFromNBT(nbt);
        dataWatcher.updateObject(20, Integer.valueOf(nbt.getInteger("Mark")));
        dataWatcher.updateObject(21, Byte.valueOf((byte) (nbt.getBoolean("Epic") ? 1 : 0)));
    }

    @Override
    protected String getLivingSound() {
        return "superheroes:sentinel_idle";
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
