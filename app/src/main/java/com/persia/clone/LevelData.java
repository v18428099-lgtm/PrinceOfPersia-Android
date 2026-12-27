package com.persia.clone;

import java.util.ArrayList;
import java.util.List;

public class LevelData {
    public static final int ROOM_COLS = 10;
    public static final int ROOM_ROWS = 3;
    public static final float TILE_W = 32f;
    public static final float TILE_H = 62f; // 3 * 62 = 186, bottom 14px = HUD

    public static class Room {
        public Tile[][] tiles = new Tile[ROOM_ROWS][ROOM_COLS];
        public int theme; // 0 = dungeon stone, 1 = blue catacombs, 2 = palace gold

        public Room(int theme) {
            this.theme = theme;
            for (int r = 0; r < ROOM_ROWS; r++) {
                for (int c = 0; c < ROOM_COLS; c++) {
                    tiles[r][c] = new Tile(Tile.EMPTY);
                }
            }
        }

        public void set(int r, int c, int type) {
            if (r >= 0 && r < ROOM_ROWS && c >= 0 && c < ROOM_COLS) {
                tiles[r][c] = new Tile(type);
            }
        }

        public void set(int r, int c, int type, int targetId) {
            if (r >= 0 && r < ROOM_ROWS && c >= 0 && c < ROOM_COLS) {
                tiles[r][c] = new Tile(type, targetId);
            }
        }

        public Tile get(int r, int c) {
            if (r < 0 || r >= ROOM_ROWS || c < 0 || c >= ROOM_COLS) {
                return null;
            }
            return tiles[r][c];
        }
    }

    public static class Level {
        public int number;
        public String name;
        public int gridW;
        public int gridH;
        public Room[][] rooms;
        public int startRoomCol;
        public int startRoomRow;
        public float startX;
        public float startY;
        public int startFacing;
        public List<Guard> guards = new ArrayList<>();

        public Level(int number, String name, int gridW, int gridH) {
            this.number = number;
            this.name = name;
            this.gridW = gridW;
            this.gridH = gridH;
            this.rooms = new Room[gridH][gridW];
        }

        public Room getRoom(int col, int row) {
            if (col < 0 || col >= gridW || row < 0 || row >= gridH) return null;
            return rooms[row][col];
        }
    }

    public static final int TOTAL_LEVELS = 12;

    private static final String[] LEVEL_NAMES = {
            "LEVEL 1 - DUNGEON",
            "LEVEL 2 - ISLAND",
            "LEVEL 3 - SKELETON",
            "LEVEL 4 - MIRROR",
            "LEVEL 5 - SHADOW",
            "LEVEL 6 - PLUNGE",
            "LEVEL 7 - WEIGHTLESS",
            "LEVEL 8 - MOUSE",
            "LEVEL 9 - LABYRINTH",
            "LEVEL 10 - GUARDIANS",
            "LEVEL 11 - TOWER",
            "LEVEL 12 - JAFFAR"
    };

    public static Level createLevel(int levelNumber) {
        int n = Math.max(1, Math.min(TOTAL_LEVELS, levelNumber));
        if (n == 1) return createLevel1();
        return createStructuredLevel(n);
    }

    private static Level createLevel1() {
        Level lvl = new Level(1, LEVEL_NAMES[0], 3, 2);
        lvl.startRoomCol = 0;
        lvl.startRoomRow = 0;
        lvl.startX = 64f;
        lvl.startY = TILE_H * 2;
        lvl.startFacing = 1;

        // Room (0,0): Starting room with open ledge drop, loose tile and torch
        Room r00 = new Room(0);
        fillCeiling(r00);
        fillFloor(r00, 1, 0, 9);
        r00.set(1, 0, Tile.WALL);
        r00.set(1, 1, Tile.TORCH);
        r00.set(1, 4, Tile.EMPTY); // open ledge to climb down/up (away from torch)
        r00.set(1, 6, Tile.PILLAR);
        r00.set(1, 8, Tile.LOOSE);
        fillFloor(r00, 2, 0, 9);
        r00.set(2, 0, Tile.WALL);
        r00.set(2, 4, Tile.POTION_HEAL);
        r00.set(2, 9, Tile.WALL);
        lvl.rooms[0][0] = r00;

        // Room (1,0): Spikes, pressure plate & gate, open ledge to sword below
        Room r10 = new Room(0);
        fillCeiling(r10);
        fillFloor(r10, 1, 0, 9);
        r10.set(1, 0, Tile.TORCH);
        r10.set(1, 2, Tile.EMPTY); // climb down to get the sword
        r10.set(1, 4, Tile.SPIKES);
        r10.set(1, 6, Tile.PLATE_OPEN, 1);
        r10.set(1, 8, Tile.GATE, 1);
        r10.set(1, 7, Tile.TORCH);
        fillFloor(r10, 2, 0, 9);
        r10.set(2, 0, Tile.WALL);
        r10.set(2, 4, Tile.SWORD);
        r10.set(2, 6, Tile.TORCH);
        r10.set(2, 9, Tile.WALL);
        lvl.rooms[0][1] = r10;

        // Room (2,0): Guard battle & Exit Gate
        Room r20 = new Room(0);
        fillCeiling(r20);
        fillFloor(r20, 1, 0, 9);
        r20.set(1, 2, Tile.PILLAR);
        r20.set(1, 4, Tile.TORCH);
        r20.set(1, 6, Tile.PLATE_OPEN, 2);
        r20.set(1, 8, Tile.EXIT, 2);
        r20.set(1, 9, Tile.WALL);
        fillFloor(r20, 2, 0, 9);
        r20.set(2, 0, Tile.WALL);
        r20.set(2, 9, Tile.WALL);
        lvl.rooms[0][2] = r20;

        // Basement rooms under (0,0), (1,0), (2,0)
        Room r01 = new Room(0);
        fillFloor(r01, 0, 0, 9);
        fillFloor(r01, 1, 0, 9);
        r01.set(1, 0, Tile.WALL);
        r01.set(1, 4, Tile.TORCH);
        r01.set(1, 6, Tile.POTION_HEAL);
        fillFloor(r01, 2, 0, 9);
        lvl.rooms[1][0] = r01;

        Room r11 = new Room(0);
        fillFloor(r11, 0, 0, 9);
        fillFloor(r11, 1, 0, 9);
        r11.set(1, 3, Tile.POTION_LIFE);
        r11.set(1, 5, Tile.TORCH);
        r11.set(1, 9, Tile.WALL);
        fillFloor(r11, 2, 0, 9);
        lvl.rooms[1][1] = r11;

        Room r21 = new Room(0);
        fillFloor(r21, 0, 0, 9);
        fillFloor(r21, 1, 0, 9);
        r21.set(1, 0, Tile.WALL);
        r21.set(1, 9, Tile.WALL);
        fillFloor(r21, 2, 0, 9);
        lvl.rooms[1][2] = r21;

        lvl.guards.add(new Guard(2, 0, 175f, TILE_H * 2, 3, 1));
        return lvl;
    }

    /**
     * Generates levels 2 through 12, each guaranteed to be completable:
     * - Reachable PLATE_OPEN before every GATE and EXIT
     * - Distinct themes (Dungeon / Catacombs / Palace)
     * - Extra potions (poison, slow fall, invert screen)
     * - Skeleton in Level 3, Shadow Prince in Levels 6 & 12, Jaffar boss in Level 12
     */
    private static Level createStructuredLevel(int n) {
        int theme = (n <= 4) ? 0 : (n <= 8 ? 1 : 2);
        Level lvl = new Level(n, LEVEL_NAMES[n - 1], 3, 1);
        lvl.startRoomCol = 0;
        lvl.startRoomRow = 0;
        lvl.startX = 48f;
        lvl.startY = TILE_H * 2;
        lvl.startFacing = 1;

        // Room 0: Traps + Potion variety + open ledge drop to lower floor
        Room r0 = new Room(theme);
        fillCeiling(r0);
        fillFloor(r0, 1, 0, 9);
        r0.set(1, 0, Tile.WALL);
        r0.set(1, 2, Tile.EMPTY); // open ledge to climb down/up to row 2
        r0.set(1, 4, n % 2 == 0 ? Tile.CHOMPER : Tile.SPIKES);
        if (n == 2 || n == 8) {
            r0.set(1, 6, Tile.POTION_POISON);
        } else if (n == 4 || n == 7) {
            r0.set(1, 6, Tile.POTION_SLOW_FALL);
        } else if (n == 5 || n == 9) {
            r0.set(1, 6, Tile.POTION_INVERT);
        } else {
            r0.set(1, 6, Tile.POTION_HEAL);
        }
        r0.set(1, 8, n >= 6 ? Tile.CHOMPER : Tile.SPIKES);
        fillFloor(r0, 2, 0, 9);
        r0.set(2, 0, Tile.WALL);
        r0.set(2, 4, Tile.POTION_LIFE);
        r0.set(2, 6, Tile.TORCH);
        r0.set(2, 9, Tile.WALL);
        lvl.rooms[0][0] = r0;

        // Room 1: Plate opens Gate at col 8 (always reachable on same floor!)
        Room r1 = new Room(theme);
        fillCeiling(r1);
        fillFloor(r1, 1, 0, 9);
        r1.set(1, 1, Tile.PILLAR);
        r1.set(1, 3, n >= 5 ? Tile.LOOSE : Tile.TORCH);
        r1.set(1, 5, Tile.TORCH);
        r1.set(1, 6, Tile.PLATE_OPEN, 1);
        r1.set(1, 8, Tile.GATE, 1);
        fillFloor(r1, 2, 0, 9);
        r1.set(2, 0, Tile.WALL);
        r1.set(2, 9, Tile.WALL);
        lvl.rooms[0][1] = r1;

        // Room 2: Boss/Guard + Exit Plate & Exit Gate (always reachable!)
        Room r2 = new Room(theme);
        fillCeiling(r2);
        fillFloor(r2, 1, 0, 9);
        r2.set(1, 1, Tile.TORCH);
        r2.set(1, 3, Tile.PILLAR);
        r2.set(1, 6, Tile.PLATE_OPEN, 2);
        r2.set(1, 8, Tile.EXIT, 2);
        r2.set(1, 9, Tile.WALL);
        fillFloor(r2, 2, 0, 9);
        r2.set(2, 0, Tile.WALL);
        r2.set(2, 9, Tile.WALL);
        lvl.rooms[0][2] = r2;

        // Enemy placement per level
        int midTier = n <= 4 ? 1 : 2;
        lvl.guards.add(new Guard(1, 0, 145f, TILE_H * 2, Math.min(6, 2 + n / 3), midTier));

        if (n == 3) {
            lvl.guards.add(new Guard(2, 0, 180f, TILE_H * 2, 4, 4)); // Immortal Skeleton
        } else if (n == 6) {
            lvl.guards.add(new Guard(2, 0, 180f, TILE_H * 2, 5, 5)); // Shadow Prince
        } else if (n == 12) {
            lvl.guards.add(new Guard(2, 0, 175f, TILE_H * 2, 7, 3)); // Jaffar final boss
            lvl.guards.add(new Guard(1, 0, 185f, TILE_H * 2, 5, 5)); // Shadow Prince
        } else {
            int bossTier = n >= 9 ? 3 : 2;
            lvl.guards.add(new Guard(2, 0, 180f, TILE_H * 2, Math.min(7, 3 + n / 3), bossTier));
        }

        return lvl;
    }

    private static void fillFloor(Room room, int row, int startCol, int endCol) {
        for (int c = startCol; c <= endCol; c++) {
            room.set(row, c, Tile.FLOOR);
        }
    }

    private static void fillCeiling(Room room) {
        for (int c = 0; c < ROOM_COLS; c++) {
            room.set(0, c, Tile.FLOOR);
        }
    }
}
