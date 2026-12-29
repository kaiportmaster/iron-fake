package com.superheroes;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

public class Hero {
    /** La armadura, o null si no lleva las 4 piezas. */
    public static Mark getMark(EntityPlayer p) {
        for (int i = 0; i < 4; i++) {
            ItemStack s = p.getCurrentArmor(i);
            if (s == null || !(s.getItem() instanceof ItemArmorMark)) return null;
        }
        return ((ItemArmorMark) p.getCurrentArmor(2).getItem()).mark;
    }

    public static boolean hasCannon(ItemStack chest) {
        return chest != null && chest.hasTagCompound() && chest.getTagCompound().getBoolean("cannon");
    }

    public static boolean isActive(EntityPlayer p) {
        return data(p).getBoolean("shActive");
    }

    /** Datos que sobreviven a la muerte y al reinicio. */
    public static NBTTagCompound data(EntityPlayer p) {
        NBTTagCompound root = p.getEntityData();
        if (!root.hasKey(EntityPlayer.PERSISTED_NBT_TAG))
            root.setTag(EntityPlayer.PERSISTED_NBT_TAG, new NBTTagCompound());
        return root.getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG);
    }

    public static float energy(EntityPlayer p) {
        return data(p).getFloat("shEnergy");
    }

    public static void setEnergy(EntityPlayer p, float v) {
        data(p).setFloat("shEnergy", Math.max(0F, v));
    }
}
