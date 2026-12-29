package com.superheroes;

import net.minecraftforge.common.config.Configuration;

public class Config {
    public static int droneWeight, sentinelWeight, ultimateTicks, sentinelRarity, epicRarity;
    public static float pieceChance, moduleChance, damageMult, regenMult, costMult, ultimateRange, sentinelHealth;

    public static String activationKey;

    public static void load(Configuration c) {
        c.load();
        droneWeight = c.getInt("droneSpawnWeight", "spawn", 8, 0, 1000, "Peso de aparicion de armaduras autonomas");
        sentinelWeight = c.getInt("sentinelSpawnWeight", "spawn", 1, 0, 1000, "Peso de aparicion del Iron Sentinel");
        sentinelRarity = c.getInt("sentinelRarity", "spawn", 25, 1, 10000, "1 de cada N intentos tiene exito");
        epicRarity = c.getInt("epicRarity", "spawn", 30, 1, 10000, "1 de cada N centinelas es epico");
        pieceChance = c.getFloat("pieceDropChance", "drops", 0.15F, 0F, 1F, "Probabilidad de soltar una pieza");
        moduleChance = c.getFloat("moduleDropChance", "drops", 1.0F, 0F, 1F, "Probabilidad del modulo");
        damageMult = c.getFloat("damageMultiplier", "balance", 1F, 0.1F, 10F, "Dano de habilidades");
        regenMult = c.getFloat("regenMultiplier", "balance", 1F, 0.1F, 10F, "Regeneracion de energia");
        costMult = c.getFloat("costMultiplier", "balance", 1F, 0F, 10F, "Consumo de energia");
        sentinelHealth = c.getFloat("sentinelHealth", "balance", 400F, 20F, 2000F, "Vida del Sentinel");
        ultimateTicks = c.getInt("ultimateTicks", "balance", 40, 10, 200, "Duracion del Unibeam maximo");
        ultimateRange = c.getFloat("ultimateRange", "balance", 40F, 5F, 96F, "Alcance del Unibeam maximo");
        activationKey = c.getString("activationKey", "controles", "A", "Tecla que activa la armadura");
        if (c.hasChanged()) c.save();
    }
}
