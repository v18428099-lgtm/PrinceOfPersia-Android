package com.persia.clone;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;

/**
 * Renders the 320x200 virtual MS-DOS Prince of Persia scene onto the Android Canvas.
 */
public class Renderer {
    private final Paint paint = new Paint();
    private final Path path = new Path();
    private final RectF rect = new RectF();

    // Dungeon / Catacombs / Palace palettes
    private static final int[] BG_COLORS = {
            Color.rgb(22, 16, 20),
            Color.rgb(12, 18, 30),
            Color.rgb(32, 22, 14)
    };
    private static final int[] STONE_DARK = {
            Color.rgb(58, 46, 42),
            Color.rgb(36, 48, 66),
            Color.rgb(92, 68, 44)
    };
    private static final int[] STONE_LIGHT = {
            Color.rgb(98, 82, 74),
            Color.rgb(66, 86, 112),
            Color.rgb(154, 120, 76)
    };
    private static final int[] FLOOR_TOP = {
            Color.rgb(138, 120, 102),
            Color.rgb(96, 122, 148),
            Color.rgb(206, 172, 114)
    };

    public Renderer() {
        paint.setAntiAlias(false);
        paint.setTypeface(Typeface.MONOSPACE);
    }

    public void render(Canvas canvas, GameEngine engine) {
        if (engine.mode == GameEngine.Mode.CUTSCENE) {
            drawCutscene(canvas, engine.cutsceneText, engine.worldTime);
            return;
        }

        LevelData.Room room = engine.getCurrentRoom();
        int theme = room != null ? room.theme : 0;

        boolean inverted = engine.invertTimer > 0f;
        if (inverted) {
            canvas.save();
            canvas.translate(0, 186f);
            canvas.scale(1f, -1f);
        }

        // Background fill
        paint.setColor(BG_COLORS[theme]);
        canvas.drawRect(0, 0, GameEngine.VIRTUAL_W, GameEngine.VIRTUAL_H, paint);

        if (room != null) {
            drawBackgroundBricks(canvas, theme);
            drawTiles(canvas, room, theme, engine.worldTime);
        }

        // Draw guards
        if (engine.level != null) {
            for (Guard g : engine.level.guards) {
                if (g.roomCol == engine.roomCol && g.roomRow == engine.roomRow) {
                    drawGuard(canvas, g, engine.worldTime);
                }
            }
        }

        // Draw Prince
        drawPrince(canvas, engine.prince, engine.worldTime);

        if (inverted) {
            canvas.restore();
        }

        // Classic MS-DOS bottom HUD bar
        drawHud(canvas, engine);

        // Banner message
        if (engine.bannerTimer > 0f && engine.mode == GameEngine.Mode.PLAYING) {
            drawBanner(canvas, engine.bannerText);
        }

        // Overlays for Title / Level Complete / Game Over / Victory
        if (engine.mode == GameEngine.Mode.TITLE) {
            drawTitleOverlay(canvas, engine.worldTime);
        } else if (engine.mode == GameEngine.Mode.LEVEL_COMPLETE) {
            drawOverlay(canvas, "LEVEL " + engine.currentLevelNumber + " COMPLETE!", "TAP ACTION OR JUMP");
        } else if (engine.mode == GameEngine.Mode.GAME_OVER) {
            drawOverlay(canvas, "THE PRINCE HAS FALLEN", "TAP ACTION OR JUMP");
        } else if (engine.mode == GameEngine.Mode.VICTORY) {
            drawOverlay(canvas, "PRINCESS SAVED!", "VICTORY - TAP TO REPLAY");
        }
    }

    private void drawBackgroundBricks(Canvas canvas, int theme) {
        paint.setColor(STONE_DARK[theme]);
        int bh = 16;
        int bw = 32;
        for (int y = 0; y < 186; y += bh) {
            int offset = ((y / bh) % 2 == 0) ? 0 : 16;
            for (int x = -offset; x < 320; x += bw) {
                canvas.drawRect(x + 1, y + 1, x + bw - 1, y + bh - 1, paint);
            }
        }
        // Subtle darker recessed arches in background
        paint.setColor(Color.argb(90, 0, 0, 0));
        for (int i = 0; i < 3; i++) {
            float ax = 28 + i * 104;
            canvas.drawRect(ax, 76, ax + 56, 124, paint);
            canvas.drawOval(ax, 58, ax + 56, 94, paint);
        }
    }

    private void drawTiles(Canvas canvas, LevelData.Room room, int theme, float time) {
        for (int r = 0; r < LevelData.ROOM_ROWS; r++) {
            for (int c = 0; c < LevelData.ROOM_COLS; c++) {
                Tile t = room.tiles[r][c];
                float x = c * LevelData.TILE_W;
                float y = r * LevelData.TILE_H;
                float floorY = y + LevelData.TILE_H;

                // Floor slab
                if (t.isSolidFloor()) {
                    float shakeY = (t.type == Tile.LOOSE && t.looseState == 1)
                            ? (float) Math.sin(time * 55f) * 1.5f : 0f;
                    paint.setColor(FLOOR_TOP[theme]);
                    canvas.drawRect(x, floorY - 7 + shakeY, x + LevelData.TILE_W, floorY - 3 + shakeY, paint);
                    paint.setColor(STONE_LIGHT[theme]);
                    canvas.drawRect(x, floorY - 3 + shakeY, x + LevelData.TILE_W, floorY + shakeY, paint);
                }

                // Special tile visuals
                switch (t.type) {
                    case Tile.WALL:
                        paint.setColor(STONE_LIGHT[theme]);
                        canvas.drawRect(x + 2, y, x + LevelData.TILE_W - 2, floorY, paint);
                        paint.setColor(STONE_DARK[theme]);
                        canvas.drawRect(x + 5, y + 4, x + LevelData.TILE_W - 5, floorY - 4, paint);
                        break;

                    case Tile.PILLAR:
                        paint.setColor(STONE_LIGHT[theme]);
                        canvas.drawRect(x + 11, y, x + 21, floorY - 7, paint);
                        paint.setColor(FLOOR_TOP[theme]);
                        canvas.drawRect(x + 8, y, x + 24, y + 5, paint);
                        canvas.drawRect(x + 8, floorY - 11, x + 24, floorY - 7, paint);
                        break;

                    case Tile.TORCH:
                        drawTorch(canvas, x + 16, y + 26, time + c);
                        break;

                    case Tile.SPIKES:
                        if (t.spikeExtend > 0.05f) {
                            paint.setColor(Color.rgb(210, 210, 220));
                            float sh = 14f * t.spikeExtend;
                            for (int s = 0; s < 4; s++) {
                                float sx = x + 4 + s * 7;
                                path.reset();
                                path.moveTo(sx, floorY - 7);
                                path.lineTo(sx + 3, floorY - 7 - sh);
                                path.lineTo(sx + 6, floorY - 7);
                                path.close();
                                canvas.drawPath(path, paint);
                            }
                        }
                        break;

                    case Tile.GATE: {
                        float openH = (LevelData.TILE_H - 10) * t.openAmount;
                        float gateBottom = floorY - 7 - openH;
                        paint.setColor(Color.rgb(120, 120, 130));
                        for (int bx = 6; bx <= 26; bx += 5) {
                            canvas.drawRect(x + bx, y + 2, x + bx + 2, gateBottom, paint);
                        }
                        paint.setColor(Color.rgb(165, 165, 175));
                        canvas.drawRect(x + 4, gateBottom - 3, x + 28, gateBottom, paint);
                        break;
                    }

                    case Tile.EXIT: {
                        // Tall golden arched doorway
                        paint.setColor(Color.rgb(185, 145, 70));
                        canvas.drawRect(x + 3, y + 12, x + 29, floorY - 7, paint);
                        paint.setColor(Color.rgb(18, 12, 22));
                        canvas.drawRect(x + 6, y + 16, x + 26, floorY - 7, paint);
                        // Raising portcullis door
                        float doorBottom = floorY - 7 - (floorY - 7 - (y + 16)) * t.openAmount;
                        paint.setColor(Color.rgb(130, 100, 55));
                        canvas.drawRect(x + 6, y + 16, x + 26, doorBottom, paint);
                        break;
                    }

                    case Tile.PLATE_OPEN:
                    case Tile.PLATE_CLOSE:
                        paint.setColor(t.platePressed ? Color.rgb(90, 80, 70) : Color.rgb(210, 185, 110));
                        float py = t.platePressed ? floorY - 8 : floorY - 10;
                        canvas.drawRect(x + 5, py, x + 27, floorY - 7, paint);
                        break;

                    case Tile.CHOMPER: {
                        float open = (float) Math.abs(Math.sin(t.chomperPhase));
                        float gap = 14f * open;
                        float cx = x + 16;
                        paint.setColor(Color.rgb(190, 195, 205));
                        canvas.drawRect(cx - 2 - gap * 0.5f - 3, y + 16, cx - 2 - gap * 0.5f, floorY - 7, paint);
                        canvas.drawRect(cx + 2 + gap * 0.5f, y + 16, cx + 2 + gap * 0.5f + 3, floorY - 7, paint);
                        paint.setColor(Color.rgb(160, 20, 20));
                        canvas.drawRect(cx - 2 - gap * 0.5f - 1, y + 36, cx - 2 - gap * 0.5f, floorY - 7, paint);
                        break;
                    }

                    case Tile.POTION_HEAL:
                        if (!t.collected) drawPotion(canvas, x + 16, floorY - 7, Color.rgb(240, 55, 65), time);
                        break;

                    case Tile.POTION_LIFE:
                        if (!t.collected) drawPotion(canvas, x + 16, floorY - 7, Color.rgb(80, 220, 255), time);
                        break;

                    case Tile.POTION_POISON:
                        if (!t.collected) drawPotion(canvas, x + 16, floorY - 7, Color.rgb(70, 210, 80), time);
                        break;

                    case Tile.POTION_SLOW_FALL:
                        if (!t.collected) drawPotion(canvas, x + 16, floorY - 7, Color.rgb(245, 215, 70), time);
                        break;

                    case Tile.POTION_INVERT:
                        if (!t.collected) drawPotion(canvas, x + 16, floorY - 7, Color.rgb(190, 95, 240), time);
                        break;

                    case Tile.SWORD:
                        if (!t.collected) {
                            paint.setColor(Color.rgb(220, 225, 235));
                            canvas.drawRect(x + 8, floorY - 11, x + 25, floorY - 9, paint);
                            paint.setColor(Color.rgb(230, 185, 60));
                            canvas.drawRect(x + 7, floorY - 13, x + 9, floorY - 7, paint);
                        }
                        break;
                }
            }
        }
    }

    private void drawTorch(Canvas canvas, float x, float y, float t) {
        paint.setColor(Color.rgb(90, 60, 35));
        canvas.drawRect(x - 2, y, x + 2, y + 12, paint);
        float flick = (float) Math.sin(t * 14f) * 1.8f;
        paint.setColor(Color.argb(45, 255, 160, 40));
        canvas.drawCircle(x, y - 2, 11 + flick * 0.5f, paint);
        paint.setColor(Color.rgb(255, 150, 30));
        canvas.drawCircle(x, y - 2, 4, paint);
        paint.setColor(Color.rgb(255, 240, 130));
        canvas.drawCircle(x, y - 3 + flick * 0.3f, 2, paint);
    }

    private void drawPotion(Canvas canvas, float cx, float floorY, int color, float time) {
        float bob = (float) Math.sin(time * 5f) * 1f;
        paint.setColor(Color.rgb(180, 180, 195));
        canvas.drawRect(cx - 2, floorY - 11 + bob, cx + 2, floorY - 8 + bob, paint);
        paint.setColor(color);
        canvas.drawCircle(cx, floorY - 4 + bob, 4.5f, paint);
        paint.setColor(Color.WHITE);
        canvas.drawCircle(cx - 1.5f, floorY - 5.5f + bob, 1f, paint);
    }

    private void drawLimb(Canvas canvas, float x1, float y1, float x2, float y2, float x3, float y3,
                          float width, int color, int tipColor, float tipRadius) {
        paint.setColor(color);
        paint.setStrokeWidth(width);
        paint.setStrokeCap(Paint.Cap.ROUND);
        canvas.drawLine(x1, y1, x2, y2, paint);
        canvas.drawLine(x2, y2, x3, y3, paint);
        paint.setStrokeWidth(1f);
        paint.setStrokeCap(Paint.Cap.BUTT);
        if (tipRadius > 0f) {
            paint.setColor(tipColor);
            canvas.drawCircle(x3, y3, tipRadius, paint);
        }
    }

    private void drawPrince(Canvas canvas, Prince p, float time) {
        float x = p.x;
        float y = p.y - 7f; // stand on top of floor slab
        int f = p.facing;

        if (p.invulnTimer > 0f && ((int) (time * 20) % 2 == 0)) {
            paint.setAlpha(140);
        } else {
            paint.setAlpha(255);
        }

        int skin = Color.rgb(225, 175, 130);
        int tunic = Color.rgb(245, 238, 224);
        int sash = Color.rgb(195, 38, 45);
        int trouser = Color.rgb(235, 230, 218);
        int boot = Color.rgb(92, 58, 36);
        int hair = Color.rgb(42, 26, 20);

        if (p.state == Prince.State.DEAD) {
            paint.setColor(tunic);
            canvas.drawRect(x - 14, y - 5, x + 10, y - 1, paint);
            paint.setColor(skin);
            canvas.drawCircle(x + 12, y - 4, 3.5f, paint);
            paint.setAlpha(255);
            return;
        }

        float crouch = 0f;
        float bodyLean = 0f;
        float phase = p.animTime * 13f;

        // Default standing joint offsets relative to hip (x, hipY)
        float lKneeX = -f * 1f, lKneeY = 7f, lFootX = -f * 2f, lFootY = 14f;
        float rKneeX = f * 2f, rKneeY = 7f, rFootX = f * 2f, rFootY = 14f;
        float bElbowX = -f * 4f, bElbowY = 6f, bHandX = -f * 5f, bHandY = 12f;
        float fElbowX = f * 4f, fElbowY = 6f, fHandX = f * 5f, fHandY = 12f;

        switch (p.state) {
            case RUN: {
                float s = (float) Math.sin(phase);
                bodyLean = f * 2.5f;
                lKneeX = -s * 6f; lKneeY = 6f; lFootX = -s * 10f; lFootY = 13f - Math.max(0f, -s) * 2f;
                rKneeX = s * 6f; rKneeY = 6f; rFootX = s * 10f; rFootY = 13f - Math.max(0f, s) * 2f;
                bElbowX = s * 5f; bElbowY = 5f; bHandX = s * 9f; bHandY = 2f + Math.abs(s) * 3f;
                fElbowX = -s * 5f; fElbowY = 5f; fHandX = -s * 9f; fHandY = 2f + Math.abs(s) * 3f;
                break;
            }
            case CROUCH:
                crouch = 10f;
                bodyLean = f * 3f;
                lKneeX = f * 6f; lKneeY = 3f; lFootX = -f * 1f; lFootY = 5f;
                rKneeX = f * 7f; rKneeY = 2f; rFootX = f * 3f; rFootY = 5f;
                bElbowX = -f * 3f; bElbowY = 5f; bHandX = -f * 1f; bHandY = 10f;
                fElbowX = f * 5f; fElbowY = 6f; fHandX = f * 8f; fHandY = 11f;
                break;
            case JUMP_UP:
                bodyLean = f * 1f;
                lKneeX = -f * 3f; lKneeY = 5f; lFootX = -f * 4f; lFootY = 11f;
                rKneeX = f * 4f; rKneeY = 4f; rFootX = f * 3f; rFootY = 10f;
                bElbowX = -f * 3f; bElbowY = -5f; bHandX = -f * 2f; bHandY = -12f;
                fElbowX = f * 4f; fElbowY = -6f; fHandX = f * 5f; fHandY = -13f;
                break;
            case JUMP_FORWARD:
                bodyLean = f * 4f;
                lKneeX = -f * 6f; lKneeY = 4f; lFootX = -f * 12f; lFootY = 9f;
                rKneeX = f * 7f; rKneeY = 3f; rFootX = f * 10f; rFootY = 10f;
                bElbowX = -f * 6f; bElbowY = 2f; bHandX = -f * 10f; bHandY = -2f;
                fElbowX = f * 6f; fElbowY = -1f; fHandX = f * 12f; fHandY = -4f;
                break;
            case FALL:
                lKneeX = -f * 3f; lKneeY = 6f; lFootX = -f * 6f; lFootY = 12f;
                rKneeX = f * 4f; rKneeY = 6f; rFootX = f * 6f; rFootY = 13f;
                bElbowX = -f * 5f; bElbowY = -4f; bHandX = -f * 8f; bHandY = -10f;
                fElbowX = f * 5f; fElbowY = -4f; fHandX = f * 8f; fHandY = -10f;
                break;
            case HANG: {
                float sway = (float) Math.sin(time * 3.5f) * 1.8f;
                bodyLean = f * 1f;
                lKneeX = -f * 2f + sway; lKneeY = 7f; lFootX = -f * 3f + sway * 1.4f; lFootY = 14f;
                rKneeX = f * 2f + sway; rKneeY = 6f; rFootX = f * 2f + sway * 1.2f; rFootY = 13f;
                // Arms straight up gripping the ledge!
                bElbowX = -f * 2f; bElbowY = -7f; bHandX = -f * 1f; bHandY = -14f;
                fElbowX = f * 3f; fElbowY = -7f; fHandX = f * 4f; fHandY = -14f;
                break;
            }
            case CLIMB_UP: {
                bodyLean = f * 3f;
                lKneeX = f * 6f; lKneeY = 2f; lFootX = f * 2f; lFootY = 9f;
                rKneeX = -f * 2f; rKneeY = 6f; rFootX = -f * 4f; rFootY = 13f;
                bElbowX = f * 2f; bElbowY = -4f; bHandX = f * 6f; bHandY = -8f;
                fElbowX = f * 6f; fElbowY = -3f; fHandX = f * 10f; fHandY = -6f;
                break;
            }
            case SWORD_IDLE:
                lKneeX = -f * 4f; lKneeY = 7f; lFootX = -f * 6f; lFootY = 14f;
                rKneeX = f * 4f; rKneeY = 7f; rFootX = f * 6f; rFootY = 14f;
                bElbowX = -f * 5f; bElbowY = 3f; bHandX = -f * 8f; bHandY = -1f;
                fElbowX = f * 5f; fElbowY = 3f; fHandX = f * 9f; fHandY = 2f;
                break;
            case SWORD_ATTACK:
                bodyLean = f * 3f;
                lKneeX = -f * 6f; lKneeY = 7f; lFootX = -f * 9f; lFootY = 14f;
                rKneeX = f * 7f; rKneeY = 6f; rFootX = f * 10f; rFootY = 14f;
                bElbowX = -f * 6f; bElbowY = 2f; bHandX = -f * 10f; bHandY = -2f;
                fElbowX = f * 7f; fElbowY = 0f; fHandX = f * 13f; fHandY = 0f;
                break;
            case SWORD_BLOCK:
                lKneeX = -f * 4f; lKneeY = 7f; lFootX = -f * 6f; lFootY = 14f;
                rKneeX = f * 4f; rKneeY = 7f; rFootX = f * 6f; rFootY = 14f;
                bElbowX = -f * 4f; bElbowY = 4f; bHandX = -f * 6f; bHandY = 1f;
                fElbowX = f * 5f; fElbowY = -2f; fHandX = f * 8f; fHandY = -8f;
                break;
            case DRINK:
                fElbowX = f * 5f; fElbowY = 1f; fHandX = f * 4f; fHandY = -4f;
                break;
            default:
                break;
        }

        float hipX = x;
        float hipY = y - 14f + crouch;
        float shX = hipX + bodyLean;
        float shY = hipY - 12f;

        // Back arm
        drawLimb(canvas, shX, shY, shX + bElbowX, shY + bElbowY, shX + bHandX, shY + bHandY, 2.4f, tunic, skin, 1.4f);

        // Back leg & Front leg (articulated thigh + shin + boot)
        drawLimb(canvas, hipX, hipY, hipX + lKneeX, hipY + lKneeY, hipX + lFootX, hipY + lFootY, 3.0f, trouser, boot, 1.7f);
        drawLimb(canvas, hipX, hipY, hipX + rKneeX, hipY + rKneeY, hipX + rFootX, hipY + rFootY, 3.0f, trouser, boot, 1.7f);

        // Red sash & Tunic torso
        paint.setColor(sash);
        canvas.drawRect(hipX - 4f, hipY - 3f, hipX + 4f, hipY + 1f, paint);
        paint.setColor(tunic);
        paint.setStrokeWidth(7f);
        paint.setStrokeCap(Paint.Cap.ROUND);
        canvas.drawLine(hipX, hipY - 3f, shX, shY + 1f, paint);
        paint.setStrokeWidth(1f);
        paint.setStrokeCap(Paint.Cap.BUTT);

        // Head & dark hair
        float headX = shX + bodyLean * 0.35f;
        float headY = shY - 5f;
        paint.setColor(skin);
        canvas.drawCircle(headX, headY, 4.0f, paint);
        paint.setColor(hair);
        canvas.drawRect(headX - 4f, headY - 4f, headX + 4f, headY - 1f, paint);

        // Front arm
        float handAbsX = shX + fHandX;
        float handAbsY = shY + fHandY;
        drawLimb(canvas, shX, shY, shX + fElbowX, shY + fElbowY, handAbsX, handAbsY, 2.5f, tunic, skin, 1.5f);

        // Sword if drawn (attached to Prince's hand!)
        if (p.swordDrawn) {
            paint.setColor(Color.rgb(225, 235, 245));
            float tipX = handAbsX + f * 16f;
            float tipY = handAbsY - 2f;
            if (p.state == Prince.State.SWORD_ATTACK) {
                tipX = handAbsX + f * 20f;
                tipY = handAbsY;
            } else if (p.state == Prince.State.SWORD_BLOCK) {
                tipX = handAbsX + f * 4f;
                tipY = handAbsY - 14f;
            }
            paint.setStrokeWidth(1.8f);
            canvas.drawLine(handAbsX, handAbsY, tipX, tipY, paint);
            paint.setColor(Color.rgb(230, 185, 60));
            canvas.drawCircle(handAbsX, handAbsY, 1.5f, paint);
            paint.setStrokeWidth(1f);
        }

        paint.setAlpha(255);
    }

    private void drawGuard(Canvas canvas, Guard g, float time) {
        float x = g.x;
        float y = g.y - 7f;
        int f = g.facing;

        if (!g.isAlive()) {
            paint.setColor(Color.rgb(95, 75, 95));
            canvas.drawRect(x - 14, y - 4, x + 10, y, paint);
            return;
        }

        int tunicColor = g.tier == 3 ? Color.rgb(170, 28, 36)
                : (g.tier == 2 ? Color.rgb(40, 125, 130) : Color.rgb(110, 82, 130));
        int turbanColor = g.tier == 3 ? Color.rgb(235, 195, 65) : Color.rgb(215, 205, 190);
        int trouser = Color.rgb(62, 52, 58);
        int boot = Color.rgb(42, 32, 30);
        int skin = Color.rgb(205, 155, 110);

        float hipX = x;
        float hipY = y - 14f;
        float shX = x;
        float shY = hipY - 12f;
        float swing = (g.state == Guard.State.APPROACH) ? (float) Math.sin(g.animTime * 10f) * 5f : 0f;

        // Back arm
        drawLimb(canvas, shX, shY, shX - f * 5f, shY + 4f, shX - f * 7f, shY + 1f, 2.5f, tunicColor, skin, 1.4f);

        // Articulated legs
        drawLimb(canvas, hipX, hipY, hipX - swing * 0.6f - f * 2f, hipY + 7f, hipX - swing - f * 4f, y, 3.1f, trouser, boot, 1.7f);
        drawLimb(canvas, hipX, hipY, hipX + swing * 0.6f + f * 3f, hipY + 7f, hipX + swing + f * 4f, y, 3.1f, trouser, boot, 1.7f);

        // Tunic torso
        paint.setColor(tunicColor);
        paint.setStrokeWidth(8f);
        paint.setStrokeCap(Paint.Cap.ROUND);
        canvas.drawLine(hipX, hipY - 2f, shX, shY + 1f, paint);
        paint.setStrokeWidth(1f);
        paint.setStrokeCap(Paint.Cap.BUTT);

        // Head & turban
        paint.setColor(skin);
        canvas.drawCircle(shX, shY - 5f, 4.1f, paint);
        paint.setColor(turbanColor);
        canvas.drawRect(shX - 5f, shY - 11f, shX + 5f, shY - 6f, paint);

        // Front sword arm
        float fElbowX = f * 5f, fElbowY = 3f, fHandX = f * 9f, fHandY = 2f;
        if (g.state == Guard.State.ATTACK) {
            fElbowX = f * 7f; fElbowY = 0f; fHandX = f * 13f; fHandY = 1f;
        } else if (g.state == Guard.State.BLOCK) {
            fElbowX = f * 5f; fElbowY = -2f; fHandX = f * 8f; fHandY = -8f;
        }
        float handAbsX = shX + fHandX;
        float handAbsY = shY + fHandY;
        drawLimb(canvas, shX, shY, shX + fElbowX, shY + fElbowY, handAbsX, handAbsY, 2.6f, tunicColor, skin, 1.5f);

        // Sword
        paint.setColor(Color.rgb(220, 225, 235));
        float tipX = handAbsX + f * 15f;
        float tipY = handAbsY - 2f;
        if (g.state == Guard.State.ATTACK) {
            tipX = handAbsX + f * 20f;
            tipY = handAbsY;
        } else if (g.state == Guard.State.BLOCK) {
            tipX = handAbsX + f * 3f;
            tipY = handAbsY - 14f;
        }
        paint.setStrokeWidth(1.8f);
        canvas.drawLine(handAbsX, handAbsY, tipX, tipY, paint);
        paint.setStrokeWidth(1f);
    }

    private void drawHud(Canvas canvas, GameEngine engine) {
        paint.setColor(Color.BLACK);
        canvas.drawRect(0, 186, 320, 200, paint);

        // Prince HP triangles (red)
        for (int i = 0; i < engine.prince.maxHp; i++) {
            float tx = 6 + i * 9;
            paint.setColor(i < engine.prince.hp ? Color.rgb(235, 45, 45) : Color.rgb(70, 25, 25));
            path.reset();
            path.moveTo(tx, 196);
            path.lineTo(tx + 3.5f, 189);
            path.lineTo(tx + 7, 196);
            path.close();
            canvas.drawPath(path, paint);
        }

        // Remaining time
        int mins = (int) (engine.timeRemaining / 60f);
        int secs = (int) (engine.timeRemaining % 60f);
        String timeStr = String.format("%02d:%02d  LVL %d", mins, secs, engine.currentLevelNumber);
        paint.setColor(Color.rgb(230, 220, 195));
        paint.setTextSize(8f);
        paint.setTextAlign(Paint.Align.CENTER);
        canvas.drawText(timeStr, 160, 195, paint);

        // Guard HP triangles (green/gold)
        if (engine.activeGuard != null && engine.activeGuard.isAlive()) {
            for (int i = 0; i < engine.activeGuard.maxHp; i++) {
                float tx = 310 - i * 9;
                paint.setColor(i < engine.activeGuard.hp ? Color.rgb(65, 210, 95) : Color.rgb(25, 60, 35));
                path.reset();
                path.moveTo(tx - 7, 196);
                path.lineTo(tx - 3.5f, 189);
                path.lineTo(tx, 196);
                path.close();
                canvas.drawPath(path, paint);
            }
        }
        paint.setTextAlign(Paint.Align.LEFT);
    }

    private void drawBanner(Canvas canvas, String text) {
        paint.setColor(Color.argb(190, 0, 0, 0));
        canvas.drawRect(60, 16, 260, 32, paint);
        paint.setColor(Color.rgb(255, 215, 110));
        paint.setTextSize(9f);
        paint.setTextAlign(Paint.Align.CENTER);
        canvas.drawText(text, 160, 27, paint);
        paint.setTextAlign(Paint.Align.LEFT);
    }

    private void drawTitleOverlay(Canvas canvas, float time) {
        paint.setColor(Color.argb(185, 8, 4, 12));
        canvas.drawRect(0, 0, 320, 186, paint);

        paint.setColor(Color.rgb(245, 200, 85));
        paint.setTextSize(20f);
        paint.setTextAlign(Paint.Align.CENTER);
        canvas.drawText("PRINCE OF PERSIA", 160, 68, paint);

        paint.setColor(Color.rgb(210, 185, 150));
        paint.setTextSize(9f);
        canvas.drawText("MS-DOS EDITION - ANDROID", 160, 86, paint);

        if (((int) (time * 2.5f)) % 2 == 0) {
            paint.setColor(Color.WHITE);
            paint.setTextSize(10f);
            canvas.drawText("TAP JUMP OR ACTION TO START", 160, 132, paint);
        }
        paint.setTextAlign(Paint.Align.LEFT);
    }

    private void drawOverlay(Canvas canvas, String title, String sub) {
        paint.setColor(Color.argb(195, 8, 4, 10));
        canvas.drawRect(30, 56, 290, 132, paint);
        paint.setColor(Color.rgb(245, 200, 85));
        paint.setTextSize(13f);
        paint.setTextAlign(Paint.Align.CENTER);
        canvas.drawText(title, 160, 86, paint);

        paint.setColor(Color.WHITE);
        paint.setTextSize(9f);
        canvas.drawText(sub, 160, 112, paint);
        paint.setTextAlign(Paint.Align.LEFT);
    }

    private void drawCutscene(Canvas canvas, String text, float time) {
        // Dark palace chamber backdrop
        paint.setColor(Color.rgb(18, 10, 26));
        canvas.drawRect(0, 0, 320, 200, paint);

        // Tall arched moonlit window
        paint.setColor(Color.rgb(38, 46, 82));
        canvas.drawRect(195, 34, 255, 118, paint);
        canvas.drawOval(195, 18, 255, 52, paint);
        paint.setColor(Color.rgb(235, 230, 200));
        canvas.drawCircle(235, 42, 8f, paint);

        // Chamber floor
        paint.setColor(Color.rgb(92, 68, 52));
        canvas.drawRect(0, 134, 320, 200, paint);
        paint.setColor(Color.rgb(140, 108, 76));
        canvas.drawRect(0, 134, 320, 140, paint);

        // Animated Hourglass (left side)
        float hx = 88f, hy = 82f;
        paint.setColor(Color.rgb(210, 175, 95));
        canvas.drawRect(hx - 18, hy - 26, hx + 18, hy - 22, paint);
        canvas.drawRect(hx - 18, hy + 22, hx + 18, hy + 26, paint);
        // Glass triangles
        paint.setColor(Color.rgb(160, 190, 210));
        path.reset();
        path.moveTo(hx - 14, hy - 22);
        path.lineTo(hx + 14, hy - 22);
        path.lineTo(hx, hy);
        path.close();
        canvas.drawPath(path, paint);
        path.reset();
        path.moveTo(hx - 14, hy + 22);
        path.lineTo(hx + 14, hy + 22);
        path.lineTo(hx, hy);
        path.close();
        canvas.drawPath(path, paint);
        // Falling sand
        float sandY = hy + ((time * 28f) % 20f);
        paint.setColor(Color.rgb(245, 205, 110));
        canvas.drawLine(hx, hy, hx, hy + 20, paint);
        canvas.drawCircle(hx, sandY, 1.8f, paint);
        canvas.drawRect(hx - 10, hy + 16, hx + 10, hy + 22, paint);

        // Princess silhouette (right side)
        float px = 215f, py = 134f;
        paint.setColor(Color.rgb(225, 175, 130));
        canvas.drawCircle(px, py - 38, 4.5f, paint);
        paint.setColor(Color.rgb(215, 70, 95)); // Royal gown
        path.reset();
        path.moveTo(px - 4, py - 32);
        path.lineTo(px + 4, py - 32);
        path.lineTo(px + 10, py);
        path.lineTo(px - 10, py);
        path.close();
        canvas.drawPath(path, paint);
        paint.setColor(Color.rgb(245, 205, 85)); // Tiara
        canvas.drawRect(px - 4, py - 44, px + 4, py - 42, paint);

        // Caption
        paint.setColor(Color.rgb(245, 210, 115));
        paint.setTextSize(10f);
        paint.setTextAlign(Paint.Align.CENTER);
        canvas.drawText(text, 160, 166, paint);
        paint.setColor(Color.rgb(185, 175, 160));
        paint.setTextSize(8f);
        canvas.drawText("TAP JUMP OR ACTION TO CONTINUE", 160, 184, paint);
        paint.setTextAlign(Paint.Align.LEFT);
    }
}
