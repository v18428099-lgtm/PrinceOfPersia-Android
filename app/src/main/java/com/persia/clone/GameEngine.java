package com.persia.clone;

public class GameEngine {
    public enum Mode {
        TITLE,
        CUTSCENE,
        PLAYING,
        LEVEL_COMPLETE,
        GAME_OVER,
        VICTORY
    }

    public static final float VIRTUAL_W = 320f;
    public static final float VIRTUAL_H = 200f;
    public static final float GRAVITY = 520f;
    public static final float RUN_SPEED = 78f;
    public static final float WALK_SPEED = 36f;
    public static final float JUMP_VY = -195f;
    public static final float JUMP_FWD_VX = 98f;
    public static final float JUMP_FWD_VY = -155f;

    public Mode mode = Mode.TITLE;
    public int currentLevelNumber = 1;
    public LevelData.Level level;
    public int roomCol = 0;
    public int roomRow = 0;
    public Prince prince = new Prince();
    public SoundManager sound;

    public float timeRemaining = 3600f; // 60 minutes classic timer
    public float worldTime = 0f;
    public float slowFallTimer = 0f;
    public float invertTimer = 0f;
    public float cutsceneTimer = 0f;
    public String cutsceneText = "";
    public String bannerText = "";
    public float bannerTimer = 0f;
    public Guard activeGuard = null;

    // Input flags
    public boolean inputLeft = false;
    public boolean inputRight = false;
    public boolean inputUp = false;
    public boolean inputDown = false;
    public boolean inputJump = false;
    public boolean inputAttack = false;
    public boolean inputAction = false;
    public boolean inputWalk = false;

    private boolean prevJump = false;
    private boolean prevAttack = false;
    private boolean prevAction = false;
    private float stepSoundTimer = 0f;
    private float climbTargetY = 0f;
    private float climbTargetX = 0f;

    public GameEngine(SoundManager sound) {
        this.sound = sound;
        loadLevel(1, false, 3);
        mode = Mode.TITLE;
    }

    public void startNewGame() {
        timeRemaining = 3600f;
        loadLevel(1, false, 3);
        startCutscene("THE SANDS OF TIME BEGIN...", 3.2f);
    }

    public void restoreFromSave(int levelNum, int maxHp, float timeLeft) {
        if (levelNum < 1 || levelNum > LevelData.TOTAL_LEVELS) return;
        this.timeRemaining = Math.max(60f, timeLeft);
        loadLevel(levelNum, levelNum > 1, Math.max(3, maxHp));
        mode = Mode.PLAYING;
        showBanner("RESUMED " + level.name, 2.2f);
    }

    public void startCutscene(String text, float duration) {
        this.cutsceneText = text;
        this.cutsceneTimer = duration;
        this.mode = Mode.CUTSCENE;
    }

    public void restartLevel() {
        boolean keepSword = currentLevelNumber > 1;
        loadLevel(currentLevelNumber, keepSword, prince.maxHp);
        mode = Mode.PLAYING;
        showBanner(level.name, 2.0f);
    }

    public void nextLevel() {
        if (currentLevelNumber < LevelData.TOTAL_LEVELS) {
            currentLevelNumber++;
            loadLevel(currentLevelNumber, true, prince.maxHp);
            if (currentLevelNumber == 4 || currentLevelNumber == 7 || currentLevelNumber == 10 || currentLevelNumber == 12) {
                String msg = currentLevelNumber == 12 ? "JAFFAR AWAITS IN THE TOWER..." : "THE PRINCESS WAITS...";
                startCutscene(msg, 3.0f);
            } else {
                mode = Mode.PLAYING;
                showBanner(level.name, 2.5f);
            }
        } else {
            mode = Mode.VICTORY;
            sound.playLevelClear();
        }
    }

    private void loadLevel(int num, boolean keepSword, int maxHp) {
        currentLevelNumber = num;
        level = LevelData.createLevel(num);
        roomCol = level.startRoomCol;
        roomRow = level.startRoomRow;
        prince.reset(level.startX, level.startY, level.startFacing, keepSword, Math.max(3, maxHp));
        activeGuard = null;
        slowFallTimer = 0f;
        invertTimer = 0f;
    }

    public void showBanner(String text, float duration) {
        bannerText = text;
        bannerTimer = duration;
    }

    public LevelData.Room getCurrentRoom() {
        return level.getRoom(roomCol, roomRow);
    }

    public void update(float dt) {
        if (dt > 0.05f) dt = 0.05f;
        worldTime += dt;

        if (bannerTimer > 0f) {
            bannerTimer -= dt;
        }
        if (slowFallTimer > 0f) {
            slowFallTimer = Math.max(0f, slowFallTimer - dt);
        }
        if (invertTimer > 0f) {
            invertTimer = Math.max(0f, invertTimer - dt);
        }

        boolean jumpPressed = inputJump && !prevJump;
        boolean attackPressed = inputAttack && !prevAttack;
        boolean actionPressed = inputAction && !prevAction;
        prevJump = inputJump;
        prevAttack = inputAttack;
        prevAction = inputAction;

        if (mode == Mode.TITLE) {
            if (jumpPressed || attackPressed || actionPressed) {
                startNewGame();
            }
            return;
        }

        if (mode == Mode.CUTSCENE) {
            cutsceneTimer -= dt;
            if (cutsceneTimer <= 0f || jumpPressed || attackPressed || actionPressed) {
                mode = Mode.PLAYING;
                showBanner(level.name, 2.2f);
            }
            return;
        }

        if (mode == Mode.GAME_OVER) {
            if (jumpPressed || attackPressed || actionPressed) {
                restartLevel();
            }
            return;
        }

        if (mode == Mode.LEVEL_COMPLETE) {
            if (jumpPressed || attackPressed || actionPressed) {
                nextLevel();
            }
            return;
        }

        if (mode == Mode.VICTORY) {
            if (jumpPressed || attackPressed || actionPressed) {
                startNewGame();
            }
            return;
        }

        // PLAYING
        timeRemaining -= dt;
        if (timeRemaining <= 0f) {
            timeRemaining = 0f;
            prince.hp = 0;
            prince.state = Prince.State.DEAD;
            mode = Mode.GAME_OVER;
            sound.playDeath();
            return;
        }

        updateRoomTiles(dt);
        updatePrince(dt, jumpPressed, attackPressed, actionPressed);
        updateGuards(dt);

        if (!prince.isAlive() && prince.stateTimer > 1.4f) {
            mode = Mode.GAME_OVER;
        }
    }

    private void updateRoomTiles(float dt) {
        LevelData.Room room = getCurrentRoom();
        if (room == null) return;

        for (int r = 0; r < LevelData.ROOM_ROWS; r++) {
            for (int c = 0; c < LevelData.ROOM_COLS; c++) {
                Tile t = room.tiles[r][c];
                if (t.type == Tile.GATE || t.type == Tile.EXIT) {
                    if (t.gateOpening) {
                        t.openAmount = Math.min(1f, t.openAmount + dt * 0.85f);
                        if (t.openAmount >= 1f) t.gateOpening = false;
                    } else if (t.gateClosing) {
                        t.openAmount = Math.max(0f, t.openAmount - dt * 1.4f);
                        if (t.openAmount <= 0f) t.gateClosing = false;
                    }
                } else if (t.type == Tile.LOOSE) {
                    if (t.looseState == 1) {
                        t.looseTimer += dt;
                        if (t.looseTimer > 0.55f) {
                            t.looseState = 2;
                            sound.playLoose();
                        }
                    }
                } else if (t.type == Tile.SPIKES) {
                    if (t.spikeActive) {
                        t.spikeExtend = Math.min(1f, t.spikeExtend + dt * 7f);
                    } else {
                        t.spikeExtend = Math.max(0f, t.spikeExtend - dt * 2.5f);
                    }
                } else if (t.type == Tile.CHOMPER) {
                    t.chomperPhase += dt * 1.85f;
                }
            }
        }
    }

    private void triggerGates(int targetId, boolean open) {
        for (int rr = 0; rr < level.gridH; rr++) {
            for (int cc = 0; cc < level.gridW; cc++) {
                LevelData.Room room = level.rooms[rr][cc];
                if (room == null) continue;
                for (int r = 0; r < LevelData.ROOM_ROWS; r++) {
                    for (int c = 0; c < LevelData.ROOM_COLS; c++) {
                        Tile t = room.tiles[r][c];
                        if ((t.type == Tile.GATE || t.type == Tile.EXIT) && t.targetId == targetId) {
                            if (open) {
                                t.gateOpening = true;
                                t.gateClosing = false;
                            } else {
                                t.gateClosing = true;
                                t.gateOpening = false;
                            }
                        }
                    }
                }
            }
        }
        sound.playGate();
    }

    private void updatePrince(float dt, boolean jumpPressed, boolean attackPressed, boolean actionPressed) {
        prince.animTime += dt;
        prince.stateTimer += dt;
        if (prince.attackCooldown > 0f) prince.attackCooldown -= dt;
        if (prince.invulnTimer > 0f) prince.invulnTimer -= dt;

        if (!prince.isAlive()) {
            prince.vx = 0f;
            return;
        }

        // Check nearby guard for auto sword-draw
        activeGuard = findNearestAliveGuardInRoom();
        boolean nearGuard = activeGuard != null && Math.abs(activeGuard.x - prince.x) < 95f
                && Math.abs(activeGuard.y - prince.y) < 30f;

        if (prince.hasSword && nearGuard) {
            prince.swordDrawn = true;
            prince.facing = activeGuard.x >= prince.x ? 1 : -1;
        } else if (!nearGuard && prince.swordDrawn && !attackPressed) {
            prince.swordDrawn = false;
        }

        if (prince.state == Prince.State.SWORD_HIT) {
            prince.x += prince.vx * dt;
            prince.vx *= 0.85f;
            clampAndTransitionRoom();
            if (prince.stateTimer > 0.28f) {
                prince.state = prince.swordDrawn ? Prince.State.SWORD_IDLE : Prince.State.IDLE;
                prince.stateTimer = 0f;
            }
            return;
        }

        if (prince.state == Prince.State.SWORD_ATTACK) {
            if (prince.stateTimer > 0.14f && !prince.attackHitApplied) {
                prince.attackHitApplied = true;
                tryHitGuard();
            }
            if (prince.stateTimer > 0.34f) {
                prince.state = prince.swordDrawn ? Prince.State.SWORD_IDLE : Prince.State.IDLE;
                prince.stateTimer = 0f;
            }
            return;
        }

        if (prince.state == Prince.State.SWORD_BLOCK) {
            if (prince.stateTimer > 0.26f) {
                prince.state = prince.swordDrawn ? Prince.State.SWORD_IDLE : Prince.State.IDLE;
                prince.stateTimer = 0f;
            }
            return;
        }

        if (prince.state == Prince.State.DRINK) {
            if (prince.stateTimer > 0.55f) {
                prince.state = Prince.State.IDLE;
                prince.stateTimer = 0f;
            }
            return;
        }

        // Handle hanging on a ledge (classic Prince of Persia!)
        if (prince.state == Prince.State.HANG) {
            prince.vx = 0f;
            prince.vy = 0f;
            if (inputUp || jumpPressed) {
                float targetY = findUpperLedgeFloorY(prince.x, prince.y);
                climbTargetY = targetY >= 0f ? targetY : (prince.y - 40f);
                climbTargetX = prince.x + prince.facing * 24f;
                prince.state = Prince.State.CLIMB_UP;
                prince.stateTimer = 0f;
                sound.playStep();
            } else if (inputDown) {
                prince.state = Prince.State.FALL;
                prince.fallStartY = prince.y;
                prince.y += 6f;
                prince.vy = 20f;
                prince.isOnGround = false;
                prince.stateTimer = 0f;
            }
            return;
        }

        // Handle climbing up onto a ledge
        if (prince.state == Prince.State.CLIMB_UP) {
            prince.vx = 0f;
            prince.vy = 0f;
            float climbDuration = 0.36f;
            float progress = Math.min(1f, prince.stateTimer / climbDuration);
            // Pull body smoothly upward and forward onto the locked ledge target
            if (prince.y > climbTargetY) {
                prince.y = Math.max(climbTargetY, prince.y - 95f * dt);
            }
            if ((prince.facing > 0 && prince.x < climbTargetX) || (prince.facing < 0 && prince.x > climbTargetX)) {
                prince.x += prince.facing * 32f * dt;
            }
            if (progress >= 1f || prince.y <= climbTargetY) {
                prince.y = climbTargetY;
                prince.x = climbTargetX;
                prince.isOnGround = true;
                prince.state = Prince.State.IDLE;
                prince.stateTimer = 0f;
                sound.playStep();
            }
            return;
        }

        // Action button: pick up sword / drink potion / enter open exit gate
        if (actionPressed && prince.isOnGround) {
            if (tryInteractWithTile()) {
                return;
            }
        }

        // Combat attack
        if (attackPressed && prince.hasSword && prince.isOnGround && prince.attackCooldown <= 0f) {
            prince.swordDrawn = true;
            prince.state = Prince.State.SWORD_ATTACK;
            prince.stateTimer = 0f;
            prince.attackCooldown = 0.36f;
            prince.attackHitApplied = false;
            prince.vx = 0f;
            sound.playSwordClang();
            return;
        }

        // Horizontal movement
        int moveDir = 0;
        if (inputLeft) moveDir -= 1;
        if (inputRight) moveDir += 1;

        if (prince.isOnGround) {
            if (inputDown && prince.swordDrawn && nearGuard) {
                prince.state = Prince.State.SWORD_BLOCK;
                prince.stateTimer = 0f;
                prince.vx = 0f;
            } else if (inputDown) {
                // Pick up nearby sword or potions when crouching (classic MS-DOS behavior)
                if (tryInteractWithTile()) {
                    return;
                }
                // If near a ledge edge or above an open shaft, lower down into HANG or drop!
                if (tryLowerDownLedge()) {
                    return;
                }
                prince.state = Prince.State.CROUCH;
                prince.vx = 0f;
            } else if (jumpPressed || (inputUp && canGrabLedgeAbove())) {
                if (canGrabLedgeAbove() && !tryEnterExitGate()) {
                    // Jump straight up to grab the upper ledge!
                    prince.vx = 0f;
                    prince.vy = JUMP_VY;
                    prince.state = Prince.State.JUMP_UP;
                    prince.isOnGround = false;
                    prince.fallStartY = prince.y;
                    prince.stateTimer = 0f;
                    sound.playJump();
                } else if (moveDir != 0) {
                    prince.facing = moveDir;
                    prince.vx = moveDir * JUMP_FWD_VX;
                    prince.vy = JUMP_FWD_VY;
                    prince.state = Prince.State.JUMP_FORWARD;
                    prince.isOnGround = false;
                    prince.fallStartY = prince.y;
                    prince.stateTimer = 0f;
                    sound.playJump();
                } else {
                    prince.vx = 0f;
                    prince.vy = JUMP_VY;
                    prince.state = Prince.State.JUMP_UP;
                    prince.isOnGround = false;
                    prince.fallStartY = prince.y;
                    prince.stateTimer = 0f;
                    sound.playJump();
                }
            } else if (moveDir != 0) {
                prince.facing = moveDir;
                float speed = inputWalk ? WALK_SPEED : (prince.swordDrawn ? RUN_SPEED * 0.62f : RUN_SPEED);
                prince.vx = moveDir * speed;
                prince.state = Prince.State.RUN;
                stepSoundTimer -= dt;
                if (stepSoundTimer <= 0f) {
                    stepSoundTimer = inputWalk ? 0.38f : 0.24f;
                    sound.playStep();
                }
            } else {
                prince.vx = 0f;
                prince.state = prince.swordDrawn ? Prince.State.SWORD_IDLE : Prince.State.IDLE;
            }

            // Up enters exit gate if standing in front of an open exit
            if (inputUp && tryEnterExitGate()) {
                return;
            }
        } else {
            // In air: allow grabbing a ledge above/beside Prince when holding UP or JUMP
            if ((inputUp || inputJump) && tryGrabLedge()) {
                return;
            }
            if (moveDir != 0 && prince.state == Prince.State.JUMP_UP) {
                prince.vx += moveDir * 90f * dt;
                prince.vx = Math.max(-70f, Math.min(70f, prince.vx));
            }
            float grav = slowFallTimer > 0f ? GRAVITY * 0.35f : GRAVITY;
            prince.vy += grav * dt;
            if (slowFallTimer > 0f && prince.vy > 75f) {
                prince.vy = 75f;
            }
            if (prince.vy > 20f) {
                prince.state = Prince.State.FALL;
            }
        }

        // Apply horizontal movement & wall collision
        float nextX = prince.x + prince.vx * dt;
        if (!collidesWall(nextX, prince.y)) {
            prince.x = nextX;
        } else {
            prince.vx = 0f;
        }

        // Apply vertical movement & floor collision
        float prevY = prince.y;
        prince.y += prince.vy * dt;

        if (prince.vy >= 0f) {
            float floorY = findFloorBelow(prince.x, prevY, prince.y);
            if (floorY >= 0f) {
                if (!prince.isOnGround) {
                    float fallDist = floorY - prince.fallStartY;
                    if (slowFallTimer <= 0f && fallDist > LevelData.TILE_H * 1.45f) {
                        prince.takeDamage(1);
                        sound.playHit();
                    } else if (fallDist > 20f) {
                        sound.playStep();
                    }
                }
                prince.y = floorY;
                prince.vy = 0f;
                prince.isOnGround = true;
                handleFloorTileEffects();
            } else {
                if (prince.isOnGround) {
                    prince.fallStartY = prince.y;
                }
                prince.isOnGround = false;
            }
        }

        // Ceiling collision
        if (prince.vy < 0f && prince.y - Prince.HEIGHT < 0f) {
            prince.y = Prince.HEIGHT;
            prince.vy = 0f;
        }

        checkTraps();
        clampAndTransitionRoom();
    }

    private void handleFloorTileEffects() {
        LevelData.Room room = getCurrentRoom();
        if (room == null) return;
        int col = (int) (prince.x / LevelData.TILE_W);
        int row = Math.round(prince.y / LevelData.TILE_H) - 1;
        Tile t = room.get(row, col);
        if (t == null) return;

        if (t.type == Tile.LOOSE && t.looseState == 0) {
            t.looseState = 1;
            t.looseTimer = 0f;
            sound.playLoose();
        } else if (t.type == Tile.PLATE_OPEN && !t.platePressed) {
            t.platePressed = true;
            triggerGates(t.targetId, true);
        } else if (t.type == Tile.PLATE_CLOSE && !t.platePressed) {
            t.platePressed = true;
            triggerGates(t.targetId, false);
        }
    }

    private void checkTraps() {
        LevelData.Room room = getCurrentRoom();
        if (room == null) return;
        int col = (int) (prince.x / LevelData.TILE_W);
        int row = Math.round(prince.y / LevelData.TILE_H) - 1;

        // Retract spikes that the Prince is not currently standing on (and safe during careful walk!)
        for (int r = 0; r < LevelData.ROOM_ROWS; r++) {
            for (int c = 0; c < LevelData.ROOM_COLS; c++) {
                Tile tile = room.tiles[r][c];
                if (tile.type == Tile.SPIKES) {
                    tile.spikeActive = (r == row && c == col && prince.isOnGround && !inputWalk);
                }
            }
        }

        Tile t = room.get(row, col);
        if (t == null) return;

        if (t.type == Tile.SPIKES) {
            if (!inputWalk && t.spikeExtend > 0.65f && prince.isOnGround
                    && Math.abs(prince.y - (row + 1) * LevelData.TILE_H) < 10f) {
                if (prince.invulnTimer <= 0f) {
                    prince.takeDamage(1);
                    sound.playHit();
                }
            }
        } else if (t.type == Tile.CHOMPER) {
            float bladeOpen = (float) Math.abs(Math.sin(t.chomperPhase));
            float tileCenterX = col * LevelData.TILE_W + LevelData.TILE_W * 0.5f;
            if (bladeOpen < 0.22f && Math.abs(prince.x - tileCenterX) < 8f
                    && Math.abs(prince.y - (row + 1) * LevelData.TILE_H) < 16f) {
                if (prince.invulnTimer <= 0f) {
                    prince.takeDamage(1);
                    sound.playHit();
                }
            }
        }
    }

    private boolean tryInteractWithTile() {
        LevelData.Room room = getCurrentRoom();
        if (room == null) return false;
        int col = (int) (prince.x / LevelData.TILE_W);
        int row = Math.round(prince.y / LevelData.TILE_H) - 1;

        for (int dc = -1; dc <= 1; dc++) {
            Tile t = room.get(row, col + dc);
            if (t == null || t.collected) continue;
            float tileCenterX = (col + dc) * LevelData.TILE_W + LevelData.TILE_W * 0.5f;
            if (Math.abs(prince.x - tileCenterX) > 26f) continue;

            if (t.type == Tile.SWORD) {
                t.collected = true;
                prince.hasSword = true;
                sound.playSwordPickup();
                showBanner("SWORD ACQUIRED!", 1.8f);
                return true;
            } else if (t.type == Tile.POTION_HEAL) {
                t.collected = true;
                prince.hp = Math.min(prince.maxHp, prince.hp + 1);
                prince.state = Prince.State.DRINK;
                prince.stateTimer = 0f;
                sound.playPotion();
                showBanner("+1 HEALTH", 1.3f);
                return true;
            } else if (t.type == Tile.POTION_LIFE) {
                t.collected = true;
                prince.maxHp = Math.min(8, prince.maxHp + 1);
                prince.hp = prince.maxHp;
                prince.state = Prince.State.DRINK;
                prince.stateTimer = 0f;
                sound.playPotion();
                showBanner("MAX LIFE INCREASED!", 1.8f);
                return true;
            } else if (t.type == Tile.POTION_POISON) {
                t.collected = true;
                prince.state = Prince.State.DRINK;
                prince.stateTimer = 0f;
                prince.takeDamage(1);
                sound.playHit();
                showBanner("POISON! -1 HEALTH", 1.6f);
                return true;
            } else if (t.type == Tile.POTION_SLOW_FALL) {
                t.collected = true;
                slowFallTimer = 12f;
                prince.state = Prince.State.DRINK;
                prince.stateTimer = 0f;
                sound.playPotion();
                showBanner("FEATHER FALL (12S)", 1.8f);
                return true;
            } else if (t.type == Tile.POTION_INVERT) {
                t.collected = true;
                invertTimer = 10f;
                prince.state = Prince.State.DRINK;
                prince.stateTimer = 0f;
                sound.playPotion();
                showBanner("UPSIDE DOWN (10S)", 1.8f);
                return true;
            } else if (t.type == Tile.EXIT && t.openAmount >= 0.75f) {
                return tryEnterExitGate();
            }
        }
        return false;
    }

    private boolean tryEnterExitGate() {
        LevelData.Room room = getCurrentRoom();
        if (room == null) return false;
        int col = (int) (prince.x / LevelData.TILE_W);
        int row = Math.round(prince.y / LevelData.TILE_H) - 1;
        Tile t = room.get(row, col);
        if (t != null && t.type == Tile.EXIT && t.openAmount >= 0.75f) {
            sound.playLevelClear();
            if (currentLevelNumber >= LevelData.TOTAL_LEVELS) {
                mode = Mode.VICTORY;
            } else {
                mode = Mode.LEVEL_COMPLETE;
            }
            return true;
        }
        return false;
    }

    private void tryHitGuard() {
        Guard g = findNearestAliveGuardInRoom();
        if (g == null) return;
        float dist = Math.abs(g.x - prince.x);
        if (dist < 42f && Math.abs(g.y - prince.y) < 25f) {
            if (g.state == Guard.State.BLOCK) {
                sound.playSwordClang();
                g.vx = -g.facing * 25f;
            } else {
                g.hp -= 1;
                g.stateTimer = 0f;
                sound.playHit();
                if (g.hp <= 0) {
                    g.state = Guard.State.DEAD;
                    showBanner("GUARD DEFEATED!", 1.4f);
                } else {
                    g.state = Guard.State.HIT;
                    g.vx = -g.facing * 40f;
                }
            }
        }
    }

    private Guard findNearestAliveGuardInRoom() {
        Guard best = null;
        float bestDist = Float.MAX_VALUE;
        for (Guard g : level.guards) {
            if (g.roomCol == roomCol && g.roomRow == roomRow && g.isAlive()) {
                float d = Math.abs(g.x - prince.x);
                if (d < bestDist) {
                    bestDist = d;
                    best = g;
                }
            }
        }
        return best;
    }

    private void updateGuards(float dt) {
        for (Guard g : level.guards) {
            if (g.roomCol != roomCol || g.roomRow != roomRow) continue;
            g.animTime += dt;
            g.stateTimer += dt;
            if (!g.isAlive()) continue;

            float dx = prince.x - g.x;
            float dist = Math.abs(dx);
            float dy = Math.abs(prince.y - g.y);
            g.facing = dx >= 0 ? 1 : -1;

            if (g.state == Guard.State.HIT) {
                g.x += g.vx * dt;
                g.vx *= 0.85f;
                if (g.stateTimer > 0.30f) {
                    g.state = Guard.State.IDLE;
                    g.stateTimer = 0f;
                }
                continue;
            }

            if (g.state == Guard.State.ATTACK) {
                if (g.stateTimer > 0.22f && !g.attackHitApplied) {
                    g.attackHitApplied = true;
                    if (dist < 38f && dy < 25f && prince.isAlive()) {
                        if (prince.state == Prince.State.SWORD_BLOCK) {
                            sound.playSwordClang();
                        } else {
                            prince.takeDamage(1);
                            sound.playHit();
                        }
                    }
                }
                if (g.stateTimer > 0.55f) {
                    g.state = Guard.State.IDLE;
                    g.stateTimer = 0f;
                }
                continue;
            }

            if (g.state == Guard.State.BLOCK) {
                if (g.stateTimer > 0.35f) {
                    g.state = Guard.State.IDLE;
                    g.stateTimer = 0f;
                }
                continue;
            }

            // AI decision
            if (dy < 30f && dist < 120f && prince.isAlive()) {
                if (dist > 34f) {
                    g.state = Guard.State.APPROACH;
                    g.x += g.facing * (32f + g.tier * 6f) * dt;
                } else {
                    g.aiTimer -= dt;
                    if (g.aiTimer <= 0f) {
                        g.aiTimer = Math.max(0.55f, 1.25f - g.tier * 0.18f);
                        if (prince.state == Prince.State.SWORD_ATTACK && Math.random() < 0.38) {
                            g.state = Guard.State.BLOCK;
                            g.stateTimer = 0f;
                        } else {
                            g.state = Guard.State.ATTACK;
                            g.stateTimer = 0f;
                            g.attackHitApplied = false;
                            sound.playSwordClang();
                        }
                    }
                }
            } else {
                g.state = Guard.State.IDLE;
            }
        }
    }

    private boolean collidesWall(float x, float y) {
        LevelData.Room room = getCurrentRoom();
        if (room == null) return false;
        int col = (int) (x / LevelData.TILE_W);
        int row = Math.max(0, Math.min(LevelData.ROOM_ROWS - 1, Math.round(y / LevelData.TILE_H) - 1));
        if (col < 0 || col >= LevelData.ROOM_COLS) return false;
        Tile t = room.get(row, col);
        return t != null && t.isSolidWall();
    }

    private float findFloorBelow(float x, float prevY, float newY) {
        LevelData.Room room = getCurrentRoom();
        if (room == null) return -1f;
        int col = Math.max(0, Math.min(LevelData.ROOM_COLS - 1, (int) (x / LevelData.TILE_W)));
        for (int r = 0; r < LevelData.ROOM_ROWS; r++) {
            Tile t = room.get(r, col);
            if (t != null && t.isSolidFloor()) {
                float floorY = (r + 1) * LevelData.TILE_H;
                if (prevY <= floorY + 8f && newY >= floorY) {
                    return floorY;
                }
            }
        }
        return -1f;
    }

    private boolean tryLowerDownLedge() {
        LevelData.Room room = getCurrentRoom();
        if (room == null) return false;
        int col = Math.max(0, Math.min(LevelData.ROOM_COLS - 1, (int) (prince.x / LevelData.TILE_W)));
        int row = Math.round(prince.y / LevelData.TILE_H) - 1;
        if (row < 0 || row >= LevelData.ROOM_ROWS - 1) return false;

        // Check if current tile is a gap/fallen loose tile OR an adjacent tile in facing direction is open
        int checkCol = col;
        Tile here = room.get(row, col);
        boolean gapHere = (here == null || !here.isSolidFloor());
        if (!gapHere) {
            int nextCol = col + prince.facing;
            Tile adj = room.get(row, nextCol);
            if (adj != null && !adj.isSolidFloor()) {
                float edgeX = prince.facing > 0 ? (col + 1) * LevelData.TILE_W : col * LevelData.TILE_W;
                if (Math.abs(prince.x - edgeX) < 18f) {
                    checkCol = nextCol;
                    gapHere = true;
                }
            }
        }
        if (gapHere) {
            // Lower Prince into HANG state with hands gripping the exact ledge surface (ledgeY - 7)
            float ledgeY = (row + 1) * LevelData.TILE_H;
            prince.x = checkCol * LevelData.TILE_W + LevelData.TILE_W * 0.5f;
            prince.y = ledgeY + 40f;
            prince.vx = 0f;
            prince.vy = 0f;
            prince.isOnGround = false;
            prince.fallStartY = prince.y;
            prince.state = Prince.State.HANG;
            prince.stateTimer = 0f;
            sound.playStep();
            return true;
        }
        return false;
    }

    private boolean canGrabLedgeAbove() {
        LevelData.Room room = getCurrentRoom();
        if (room == null) return false;
        int col = Math.max(0, Math.min(LevelData.ROOM_COLS - 1, (int) (prince.x / LevelData.TILE_W)));
        int row = Math.round(prince.y / LevelData.TILE_H) - 1;
        int aboveRow = row - 1;
        if (aboveRow < 0) return false;

        Tile above = room.get(aboveRow, col);
        // Must have an open shaft right above head, and a solid ledge adjacent to it
        if (above != null && !above.isSolidFloor()) {
            Tile left = room.get(aboveRow, col - 1);
            Tile right = room.get(aboveRow, col + 1);
            return (left != null && left.isSolidFloor()) || (right != null && right.isSolidFloor());
        }
        return false;
    }

    private boolean tryGrabLedge() {
        LevelData.Room room = getCurrentRoom();
        if (room == null) return false;
        int col = Math.max(0, Math.min(LevelData.ROOM_COLS - 1, (int) (prince.x / LevelData.TILE_W)));
        int headRow = (int) ((prince.y - Prince.HEIGHT) / LevelData.TILE_H);
        if (headRow < 0 || headRow >= LevelData.ROOM_ROWS) return false;

        // Check if Prince's hands are near the bottom of an upper solid ledge
        float ledgeFloorY = (headRow + 1) * LevelData.TILE_H;
        float distToLedge = Math.abs((prince.y - Prince.HEIGHT) - ledgeFloorY);
        if (distToLedge > 16f && Math.abs(prince.y - (ledgeFloorY + 40f)) > 16f) return false;

        Tile here = room.get(headRow, col);
        if (here != null && !here.isSolidFloor()) {
            Tile left = room.get(headRow, col - 1);
            Tile right = room.get(headRow, col + 1);
            if (left != null && left.isSolidFloor() && prince.facing <= 0) {
                prince.facing = -1;
            } else if (right != null && right.isSolidFloor() && prince.facing >= 0) {
                prince.facing = 1;
            } else if (right != null && right.isSolidFloor()) {
                prince.facing = 1;
            } else if (left != null && left.isSolidFloor()) {
                prince.facing = -1;
            } else {
                return false;
            }
            prince.x = col * LevelData.TILE_W + LevelData.TILE_W * 0.5f;
            prince.y = ledgeFloorY + 40f;
            prince.vx = 0f;
            prince.vy = 0f;
            prince.isOnGround = false;
            prince.state = Prince.State.HANG;
            prince.stateTimer = 0f;
            sound.playStep();
            return true;
        }
        return false;
    }

    private float findUpperLedgeFloorY(float x, float y) {
        LevelData.Room room = getCurrentRoom();
        if (room == null) return -1f;
        int row = (int) ((y - 50f) / LevelData.TILE_H);
        if (row >= 0 && row < LevelData.ROOM_ROWS) {
            return (row + 1) * LevelData.TILE_H;
        }
        return -1f;
    }

    private void clampAndTransitionRoom() {
        // Horizontal room transitions
        if (prince.x < 4f) {
            if (roomCol > 0 && level.getRoom(roomCol - 1, roomRow) != null) {
                roomCol--;
                prince.x = VIRTUAL_W - 10f;
            } else {
                prince.x = 4f;
                prince.vx = 0f;
            }
        } else if (prince.x > VIRTUAL_W - 4f) {
            if (roomCol < level.gridW - 1 && level.getRoom(roomCol + 1, roomRow) != null) {
                roomCol++;
                prince.x = 10f;
            } else {
                prince.x = VIRTUAL_W - 4f;
                prince.vx = 0f;
            }
        }

        // Vertical room transitions
        if (prince.y > LevelData.TILE_H * LevelData.ROOM_ROWS + 8f) {
            if (roomRow < level.gridH - 1 && level.getRoom(roomCol, roomRow + 1) != null) {
                roomRow++;
                prince.y = 20f;
                prince.fallStartY = prince.y;
            } else {
                prince.y = LevelData.TILE_H * LevelData.ROOM_ROWS;
                prince.vy = 0f;
                prince.isOnGround = true;
            }
        }
    }
}
