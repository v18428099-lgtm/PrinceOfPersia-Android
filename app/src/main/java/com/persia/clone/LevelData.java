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

    public static final int TOTAL_LEVELS = 3;

    public static Level createLevel(int levelNumber) {
        switch (levelNumber) {
            case 2:
                return createLevel2();
            case 3:
                return createLevel3();
            case 1:
            default:
                return createLevel1();
        }
    }

    private static Level createLevel1() {
        Level lvl = new Level(1, "LEVEL 1 - DUNGEON", 3, 2);
        lvl.startRoomCol = 0;
        lvl.startRoomRow = 0;
        lvl.startX = 64f;
        lvl.startY = TILE_H * 2; // row 1 floor
        lvl.startFacing = 1;

        // Room (0,0): Starting room with open ledge drop, loose tile and torch
        Room r00 = new Room(0);
        fillFloor(r00, 1, 0, 9);
        r00.set(1, 0, Tile.WALL);
        r00.set(1, 2, Tile.TORCH);
        r00.set(1, 3, Tile.EMPTY); // open ledge to climb down/up to lower floor
        r00.set(1, 5, Tile.PILLAR);
        r00.set(1, 7, Tile.LOOSE);
        r00.set(1, 8, Tile.FLOOR);
        r00.set(1, 9, Tile.FLOOR);
        // Bottom row safety floor with potion
        fillFloor(r00, 2, 0, 9);
        r00.set(2, 0, Tile.WALL);
        r00.set(2, 3, Tile.POTION_HEAL);
        r00.set(2, 7, Tile.FLOOR);
        r00.set(2, 9, Tile.WALL);
        // Top ceiling
        fillCeiling(r00);
        lvl.rooms[0][0] = r00;

        // Room (1,0): Spikes, pressure plate & gate, open ledge to sword pickup below
        Room r10 = new Room(0);
        fillCeiling(r10);
        fillFloor(r10, 1, 0, 9);
        r10.set(1, 1, Tile.TORCH);
        r10.set(1, 2, Tile.EMPTY); // open ledge down to the sword below
        r10.set(1, 3, Tile.SPIKES);
        r10.set(1, 5, Tile.PLATE_OPEN, 1);
        r10.set(1, 8, Tile.GATE, 1);
        r10.set(1, 7, Tile.TORCH);
        // Lower row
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

        // Room (0,1): Basement corridor (under 0,0) - connects to (1,1)
        Room r01 = new Room(0);
        fillFloor(r01, 0, 0, 9);
        fillFloor(r01, 1, 0, 9);
        r01.set(1, 0, Tile.WALL);
        r01.set(1, 4, Tile.TORCH);
        r01.set(1, 6, Tile.SWORD);
        fillFloor(r01, 2, 0, 9);
        r01.set(2, 0, Tile.WALL);
        r01.set(2, 9, Tile.WALL);
        lvl.rooms[1][0] = r01;

        // Room (1,1): Basement treasure room
        Room r11 = new Room(0);
        fillFloor(r11, 0, 0, 9);
        fillFloor(r11, 1, 0, 9);
        r11.set(1, 3, Tile.POTION_LIFE);
        r11.set(1, 5, Tile.TORCH);
        r11.set(1, 9, Tile.WALL);
        fillFloor(r11, 2, 0, 9);
        r11.set(2, 0, Tile.WALL);
        r11.set(2, 9, Tile.WALL);
        lvl.rooms[1][1] = r11;

        // Room (2,1): Unused sealed stone
        Room r21 = new Room(0);
        fillFloor(r21, 0, 0, 9);
        fillFloor(r21, 1, 0, 9);
        r21.set(1, 0, Tile.WALL);
        r21.set(1, 9, Tile.WALL);
        fillFloor(r21, 2, 0, 9);
        lvl.rooms[1][2] = r21;

        // Guard in room (2,0)
        lvl.guards.add(new Guard(2, 0, 175f, TILE_H * 2, 3, 1));
        return lvl;
    }

    private static Level createLevel2() {
        Level lvl = new Level(2, "LEVEL 2 - CATACOMBS", 3, 1);
        lvl.startRoomCol = 0;
        lvl.startRoomRow = 0;
        lvl.startX = 50f;
        lvl.startY = TILE_H * 2;
        lvl.startFacing = 1;

        // Room (0,0): Chomper & Spikes
        Room r00 = new Room(1);
        fillCeiling(r00);
        fillFloor(r00, 1, 0, 9);
        r00.set(1, 0, Tile.WALL);
        r00.set(1, 2, Tile.TORCH);
        r00.set(1, 4, Tile.CHOMPER);
        r00.set(1, 6, Tile.POTION_HEAL);
        r00.set(1, 8, Tile.SPIKES);
        fillFloor(r00, 2, 0, 9);
        r00.set(2, 0, Tile.WALL);
        r00.set(2, 9, Tile.WALL);
        lvl.rooms[0][0] = r00;

        // Room (1,0): Twin loose tiles & Guard
        Room r10 = new Room(1);
        fillCeiling(r10);
        fillFloor(r10, 1, 0, 9);
        r10.set(1, 2, Tile.LOOSE);
        r10.set(1, 5, Tile.TORCH);
        r10.set(1, 7, Tile.LOOSE);
        r10.set(1, 9, Tile.GATE, 1);
        r10.set(1, 6, Tile.PLATE_OPEN, 1);
        fillFloor(r10, 2, 0, 9);
        r10.set(2, 0, Tile.WALL);
        r10.set(2, 4, Tile.POTION_LIFE);
        r10.set(2, 9, Tile.WALL);
        lvl.rooms[0][1] = r10;

        // Room (2,0): Final guard & Exit
        Room r20 = new Room(1);
        fillCeiling(r20);
        fillFloor(r20, 1, 0, 9);
        r20.set(1, 1, Tile.PILLAR);
        r20.set(1, 3, Tile.CHOMPER);
        r20.set(1, 6, Tile.PLATE_OPEN, 2);
        r20.set(1, 8, Tile.EXIT, 2);
        r20.set(1, 9, Tile.WALL);
        fillFloor(r20, 2, 0, 9);
        r20.set(2, 0, Tile.WALL);
        r20.set(2, 9, Tile.WALL);
        lvl.rooms[0][2] = r20;

        lvl.guards.add(new Guard(1, 0, 190f, TILE_H * 2, 4, 2));
        lvl.guards.add(new Guard(2, 0, 210f, TILE_H * 2, 4, 2));
        return lvl;
    }

    private static Level createLevel3() {
        Level lvl = new Level(3, "LEVEL 3 - PALACE", 3, 1);
        lvl.startRoomCol = 0;
        lvl.startRoomRow = 0;
        lvl.startX = 48f;
        lvl.startY = TILE_H * 2;
        lvl.startFacing = 1;

        // Room (0,0): Palace corridor with traps
        Room r00 = new Room(2);
        fillCeiling(r00);
        fillFloor(r00, 1, 0, 9);
        r00.set(1, 0, Tile.WALL);
        r00.set(1, 2, Tile.PILLAR);
        r00.set(1, 3, Tile.CHOMPER);
        r00.set(1, 5, Tile.SPIKES);
        r00.set(1, 7, Tile.POTION_HEAL);
        r00.set(1, 8, Tile.CHOMPER);
        fillFloor(r00, 2, 0, 9);
        r00.set(2, 0, Tile.WALL);
        r00.set(2, 9, Tile.WALL);
        lvl.rooms[0][0] = r00;

        // Room (1,0): Royal Guard
        Room r10 = new Room(2);
        fillCeiling(r10);
        fillFloor(r10, 1, 0, 9);
        r10.set(1, 1, Tile.TORCH);
        r10.set(1, 4, Tile.PILLAR);
        r10.set(1, 7, Tile.PLATE_OPEN, 1);
        r10.set(1, 9, Tile.GATE, 1);
        fillFloor(r10, 2, 0, 9);
        r10.set(2, 0, Tile.WALL);
        r10.set(2, 9, Tile.WALL);
        lvl.rooms[0][1] = r10;

        // Room (2,0): Vizier Chamber & Final Exit
        Room r20 = new Room(2);
        fillCeiling(r20);
        fillFloor(r20, 1, 0, 9);
        r20.set(1, 1, Tile.TORCH);
        r20.set(1, 3, Tile.PILLAR);
        r20.set(1, 6, Tile.PLATE_OPEN, 2);
        r20.set(1, 8, Tile.EXIT, 2);
        r20.set(1, 9, Tile.WALL);
        fillFloor(r20, 2, 0, 9);
        r20.set(2, 0, Tile.WALL);
        r20.set(2, 9, Tile.WALL);
        lvl.rooms[0][2] = r20;

        lvl.guards.add(new Guard(1, 0, 190f, TILE_H * 2, 4, 2));
        lvl.guards.add(new Guard(2, 0, 195f, TILE_H * 2, 6, 3)); // Vizier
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
