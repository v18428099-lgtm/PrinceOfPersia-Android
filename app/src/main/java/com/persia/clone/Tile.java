package com.persia.clone;

public class Tile {
    public static final int EMPTY = 0;
    public static final int FLOOR = 1;
    public static final int WALL = 2;
    public static final int SPIKES = 3;
    public static final int LOOSE = 4;
    public static final int GATE = 5;
    public static final int PLATE_OPEN = 6;
    public static final int PLATE_CLOSE = 7;
    public static final int EXIT = 8;
    public static final int TORCH = 9;
    public static final int PILLAR = 10;
    public static final int POTION_HEAL = 11;
    public static final int POTION_LIFE = 12;
    public static final int SWORD = 13;
    public static final int CHOMPER = 14;
    public static final int POTION_POISON = 15;
    public static final int POTION_SLOW_FALL = 16;
    public static final int POTION_INVERT = 17;

    public int type;
    public int targetId; // links pressure plate to gate/exit

    // Dynamic state
    public float openAmount = 0f; // 0 = closed, 1 = open (for GATE and EXIT)
    public boolean gateOpening = false;
    public boolean gateClosing = false;
    public int looseState = 0; // 0 = solid, 1 = shaking, 2 = fallen
    public float looseTimer = 0f;
    public float spikeExtend = 0f; // 0 = retracted, 1 = extended
    public boolean spikeActive = false;
    public float chomperPhase = 0f;
    public boolean platePressed = false;
    public boolean collected = false;

    public Tile(int type) {
        this(type, 0);
    }

    public Tile(int type, int targetId) {
        this.type = type;
        this.targetId = targetId;
        if (type == SPIKES) {
            this.spikeExtend = 0f;
        }
    }

    public boolean isSolidFloor() {
        if (type == FLOOR || type == WALL || type == SPIKES || type == PLATE_OPEN
                || type == PLATE_CLOSE || type == EXIT || type == CHOMPER) {
            return true;
        }
        if (type == LOOSE) {
            return looseState < 2;
        }
        return false;
    }

    public boolean isSolidWall() {
        if (type == WALL) return true;
        if (type == GATE && openAmount < 0.7f) return true;
        return false;
    }
}
