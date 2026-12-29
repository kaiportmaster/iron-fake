package com.superheroes;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;

public class ItemArmorMark extends ItemArmor {
    public final Mark mark;

    public ItemArmorMark(ArmorMaterial mat, int type, Mark mark) {
        super(mat, 0, type);
        this.mark = mark;
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, int slot, String type) {
        return "superheroes:textures/models/armor/" + mark.id + "_layer_" + (slot == 2 ? 2 : 1) + ".png";
    }

    @Override
    @SideOnly(Side.CLIENT)
    public ModelBiped getArmorModel(EntityLivingBase entity, ItemStack stack, int slot) {
        return SuperheroesMod.proxy.armorModel(mark, slot, entity, slot == 1 && Hero.hasCannon(stack));
    }
}
