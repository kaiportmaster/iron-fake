package com.superheroes;

/** Las cuatro variantes de armadura y sus estadisticas. */
public enum Mark {
    BASIC("basic", "Armadura del Reactor", 33, new int[] { 3, 8, 6, 3 }, 1000, 4F, 40),
    HEAVY("heavy", "Mark pesado", 45, new int[] { 4, 9, 7, 4 }, 1200, 7F, 70),
    AERIAL("aerial", "Mark aereo", 30, new int[] { 3, 7, 5, 2 }, 1100, 3F, 36),
    SWIFT("swift", "Mark rapido", 28, new int[] { 3, 6, 5, 3 }, 900, 3F, 32);

    public final String id, title;
    public final int durability;
    public final int[] protection;
    public final int maxEnergy;
    public final float meleeBonus;
    public final double droneHealth;

    Mark(String id, String title, int durability, int[] protection, int maxEnergy, float meleeBonus,
            double droneHealth) {
        this.id = id;
        this.title = title;
        this.durability = durability;
        this.protection = protection;
        this.maxEnergy = maxEnergy;
        this.meleeBonus = meleeBonus;
        this.droneHealth = droneHealth;
    }

    public static Mark byId(int i) {
        return values()[Math.abs(i) % values().length];
    }
}
