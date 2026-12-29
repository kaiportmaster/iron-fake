package com.superheroes;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentText;
import net.minecraft.world.World;

/** Modulo de Artilleria Experimental: clic derecho con la armadura completa puesta. */
public class ItemModule extends Item {
    public ItemModule() {
        setMaxStackSize(1);
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        if (world.isRemote) return stack;
        ItemStack chest = player.getCurrentArmor(2);
        if (Hero.getMark(player) == null) {
            say(player, "Necesitas una armadura completa.");
        } else if (Hero.hasCannon(chest)) {
            say(player, "Esta pechera ya tiene el canon.");
        } else {
            if (!chest.hasTagCompound()) chest.setTagCompound(new NBTTagCompound());
            chest.getTagCompound().setBoolean("cannon", true);
            stack.stackSize--;
            say(player, "Canon instalado. Tecla M para disparar.");
        }
        return stack;
    }

    private void say(EntityPlayer p, String msg) {
        p.addChatMessage(new ChatComponentText(msg));
    }
}
