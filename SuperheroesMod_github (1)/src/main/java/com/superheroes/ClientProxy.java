package com.superheroes;

import cpw.mods.fml.client.registry.ClientRegistry;
import cpw.mods.fml.client.registry.RenderingRegistry;
import cpw.mods.fml.common.FMLCommonHandler;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.common.MinecraftForge;

public class ClientProxy extends CommonProxy {
    public static final KeyBinding[] KEYS = new KeyBinding[Ability.values().length];

    @Override
    public void init() {
        for (Ability a : Ability.values()) {
            KEYS[a.ordinal()] = new KeyBinding(a.title, a.key, "Superheroes");
            ClientRegistry.registerKeyBinding(KEYS[a.ordinal()]);
        }
        ClientEvents events = new ClientEvents();
        MinecraftForge.EVENT_BUS.register(events);
        FMLCommonHandler.instance().bus().register(events);
        RenderingRegistry.registerEntityRenderingHandler(EntityDrone.class, new RenderDrone());
        RenderingRegistry.registerEntityRenderingHandler(EntitySentinel.class, new RenderSentinel());
        RenderingRegistry.registerEntityRenderingHandler(EntityEnergy.class, new RenderEnergy());
    }

    private final ModelMecha[] armorModels = new ModelMecha[4];

    @Override
    public ModelBiped armorModel(Mark mark, int slot, EntityLivingBase e, boolean cannon) {
        ModelMecha m = armorModels[slot];
        if (m == null) {
            m = new ModelMecha(slot == 2 ? 0.25F : 0.4F, slot, ModelMecha.PLAYER);
            armorModels[slot] = m;
        }
        // el momento de activacion viaja en el NBT de la pieza, asi lo ven tambien los demas jugadores
        ItemStack piece = e.getEquipmentInSlot(4 - slot);
        float progress = -1F;
        if (piece != null && piece.hasTagCompound() && piece.getTagCompound().hasKey("shOn")) {
            long since = e.worldObj.getTotalWorldTime() - piece.getTagCompound().getLong("shOn");
            progress = Math.max(0F, Math.min(1F, since / (float) CommonEvents.BOOT_TICKS));
        }
        m.setBoot(progress);
        m.setCannon(cannon);
        m.isSneak = e.isSneaking();
        m.heldItemRight = e.getHeldItem() != null ? 1 : 0;
        return m;
    }
}
