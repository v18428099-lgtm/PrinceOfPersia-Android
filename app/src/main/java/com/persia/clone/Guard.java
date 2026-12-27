package com.persia.clone;

public class Guard {
    public enum State {
        IDLE,
        APPROACH,
        ATTACK,
        BLOCK,
        HIT,
        DEAD
    }

    public int roomCol;
    public int roomRow;
    public float x;
    public float y;
    public float vx;
    public int facing = -1;
    public int hp;
    public int maxHp;
    public int tier; // 1 = purple/grey, 2 = teal/gold, 3 = crimson vizier, 4 = skeleton, 5 = shadow prince
    public float reviveTimer = 0f;

    public State state = State.IDLE;
    public float stateTimer = 0f;
    public float animTime = 0f;
    public float aiTimer = 0f;
    public boolean attackHitApplied = false;

    public Guard(int roomCol, int roomRow, float x, float y, int maxHp, int tier) {
        this.roomCol = roomCol;
        this.roomRow = roomRow;
        this.x = x;
        this.y = y;
        this.maxHp = maxHp;
        this.hp = maxHp;
        this.tier = tier;
    }

    public boolean isSkeleton() {
        return tier == 4;
    }

    public boolean isShadow() {
        return tier == 5;
    }

    public boolean isAlive() {
        return state != State.DEAD && hp > 0;
    }
}
