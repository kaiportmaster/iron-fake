package com.superheroes;

import org.lwjgl.input.Keyboard;

/** Teclas, coste de energia y recarga (ticks) de cada habilidad. */
public enum Ability {
    BLASTER("Repulsor basico", Keyboard.KEY_R, 0, 8),
    KICK("Patada", Keyboard.KEY_G, 0, 15),
    FLIGHT("Vuelo on/off", Keyboard.KEY_V, 0, 5),
    REPULSOR("Repulsores", Keyboard.KEY_Z, 60, 15),
    UNIBEAM("Unibeam", Keyboard.KEY_X, 250, 100),
    MISSILES("Misiles", Keyboard.KEY_C, 180, 80),
    BOOST("Propulsores", Keyboard.KEY_B, 80, 30),
    SCANNER("Escaner", Keyboard.KEY_N, 50, 200),
    CANNON("Canon de energia", Keyboard.KEY_M, 220, 100),
    ULTIMATE("Descarga maxima", Keyboard.KEY_H, 0, 200);

    public final String title;
    public final int key, cost, cooldown;

    Ability(String title, int key, int cost, int cooldown) {
        this.title = title;
        this.key = key;
        this.cost = cost;
        this.cooldown = cooldown;
    }
}
