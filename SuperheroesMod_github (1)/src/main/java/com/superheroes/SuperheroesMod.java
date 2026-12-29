package com.superheroes;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.SidedProxy;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import cpw.mods.fml.common.registry.EntityRegistry;
import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.common.util.EnumHelper;

@Mod(modid = SuperheroesMod.ID, name = "Superheroes Mod", version = "0.1", acceptedMinecraftVersions = "[1.7.10]")
public class SuperheroesMod {
    public static final String ID = "superheroes";

    @Mod.Instance(ID)
    public static SuperheroesMod instance;

    @SidedProxy(clientSide = "com.superheroes.ClientProxy", serverSide = "com.superheroes.CommonProxy")
    public static CommonProxy proxy;

    public static SimpleNetworkWrapper net;
    public static Item[][] armor = new Item[1][4];
    public static Item module;

    public static final CreativeTabs TAB = new CreativeTabs("superheroes") {
        @Override
        public Item getTabIconItem() {
            return armor[0][0];
        }
    };

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent e) {
        Config.load(new Configuration(e.getSuggestedConfigurationFile()));

        String[] pieces = { "helmet", "chest", "legs", "boots" };
        for (Mark m : new Mark[] { Mark.BASIC }) {
            ItemArmor.ArmorMaterial mat = EnumHelper.addArmorMaterial("SH_" + m.name(), m.durability,
                    m.protection, 10);
            for (int i = 0; i < 4; i++) {
                String name = m.id + "_" + pieces[i];
                armor[m.ordinal()][i] = new ItemArmorMark(mat, i, m).setUnlocalizedName(name)
                        .setTextureName(ID + ":" + name).setCreativeTab(TAB);
                GameRegistry.registerItem(armor[m.ordinal()][i], name);
            }
        }
        module = new ItemModule().setUnlocalizedName("artillery_module").setTextureName(ID + ":artillery_module")
                .setCreativeTab(TAB);
        GameRegistry.registerItem(module, "artillery_module");

        net = NetworkRegistry.INSTANCE.newSimpleChannel(ID);
        net.registerMessage(PacketAbility.Handler.class, PacketAbility.class, 0, Side.SERVER);
        net.registerMessage(PacketSync.Handler.class, PacketSync.class, 1, Side.CLIENT);
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent e) {
        entity(EntityDrone.class, "Drone", 1, 0x8899AA, 0x22CCCC);
        entity(EntitySentinel.class, "Sentinel", 2, 0x222222, 0xFF8800);
        EntityRegistry.registerModEntity(EntityEnergy.class, "Energy", 3, this, 80, 1, true);

        CommonEvents events = new CommonEvents();
        MinecraftForge.EVENT_BUS.register(events);
        FMLCommonHandler.instance().bus().register(events);
        proxy.init();
    }

    private void entity(Class c, String name, int modId, int eggA, int eggB) {
        int global = EntityRegistry.findGlobalUniqueEntityId();
        EntityRegistry.registerGlobalEntityID(c, "superheroes." + name, global, eggA, eggB);
        EntityRegistry.registerModEntity(c, name, modId, this, 80, 3, true);
    }

    @Mod.EventHandler
    public void postInit(FMLPostInitializationEvent e) {
        List<BiomeGenBase> biomes = new ArrayList<BiomeGenBase>();
        for (BiomeGenBase b : BiomeGenBase.getBiomeGenArray()) {
            if (b != null && b != BiomeGenBase.hell && b != BiomeGenBase.sky) biomes.add(b);
        }
        BiomeGenBase[] all = biomes.toArray(new BiomeGenBase[0]);
        if (Config.droneWeight > 0)
            EntityRegistry.addSpawn(EntityDrone.class, Config.droneWeight, 1, 1, EnumCreatureType.monster, all);
        if (Config.sentinelWeight > 0)
            EntityRegistry.addSpawn(EntitySentinel.class, Config.sentinelWeight, 1, 1, EnumCreatureType.monster, all);
    }
}
