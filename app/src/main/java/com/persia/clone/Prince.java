package com.persia.clone;

public class Prince {
    public enum State {
        IDLE,
        RUN,
        TURN,
        JUMP_UP,
        JUMP_FORWARD,
        FALL,
        LAND,
        HANG,
        CLIMB_UP,
        CROUCH,
        SWORD_IDLE,
        SWORD_ATTACK,
        SWORD_BLOCK,
        SWORD_HIT,
        DRINK,
        DEAD
    }

    public float x; // virtual pixels inside room (0..320)
    public float y; // feet Y position inside room (0..192)
    public float vx;
    public float vy;
    public int facing = 1; // 1 = right, -1 = left

    public State state = State.IDLE;
    public float stateTimer = 0f;
    public float animTime = 0f;

    public int hp = 3;
    public int maxHp = 3;
    public boolean hasSword = false;
    public boolean swordDrawn = false;

    public float fallStartY = 0f;
    public boolean isOnGround = false;
    public float attackCooldown = 0f;
    public float invulnTimer = 0f;
    public boolean attackHitApplied = false;

    // Dimensions in virtual 320x200 space
    public static final float WIDTH = 14f;
    public static final float HEIGHT = 40f;

    public void reset(float startX, float startY, int startFacing, boolean keepSword, int maxHealth) {
        this.x = startX;
        this.y = startY;
        this.vx = 0f;
        this.vy = 0f;
        this.facing = startFacing;
        this.state = State.IDLE;
        this.stateTimer = 0f;
        this.animTime = 0f;
        this.maxHp = maxHealth;
        this.hp = maxHealth;
        this.hasSword = keepSword;
        this.swordDrawn = false;
        this.fallStartY = startY;
        this.isOnGround = true;
        this.attackCooldown = 0f;
        this.invulnTimer = 0f;
        this.attackHitApplied = false;
    }

    public boolean isAlive() {
        return state != State.DEAD && hp > 0;
    }

    public void takeDamage(int amount) {
        if (!isAlive() || invulnTimer > 0f) return;
        hp = Math.max(0, hp - amount);
        invulnTimer = 0.45f;
        if (hp <= 0) {
            state = State.DEAD;
            stateTimer = 0f;
            vx = 0f;
        } else {
            state = State.SWORD_HIT;
            stateTimer = 0.28f;
            vx = -facing * 45f;
        }
    }
}
