package com.xiaoyouxi.game;

import com.xiaoyouxi.common.GameException;

/** 每种房型独立维护其床位、工位和通道坐标，房号仅供显示。 */
public enum RoomLayout {
    DORM_4(4, 12, 9, 3);

    private final int capacity;
    private final double width;
    private final double depth;
    private final double hall;

    RoomLayout(int capacity, double width, double depth, double hall) {
        this.capacity = capacity;
        this.width = width;
        this.depth = depth;
        this.hall = hall;
    }

    public record Point(double x, double z) {}

    public int capacity() {
        return capacity;
    }

    public Point furniture(int index, int slot, boolean bed) {
        if (slot < 1 || slot > capacity) {
            throw new GameException("床位不存在");
        }
        boolean left = slot % 2 == 1;
        boolean back = slot <= 2;
        double x = left ? 2.25 : 9.75;
        double z = bed ? (back ? 1.67 : 5.86) : (back ? 3.12 : 7.31);
        return new Point(index * width + x, z);
    }

    public Point walkable(Double x, Double z, int roomCount) {
        if (x == null || z == null || !Double.isFinite(x) || !Double.isFinite(z)
                || x < 0 || x > width * roomCount || z < 0 || z > depth + hall) {
            throw new GameException("这里不在宿舍楼里");
        }
        if (z >= depth) {
            return new Point(Math.max(0.5, Math.min(x, width * roomCount - 0.5)),
                    Math.max(depth + 0.45, Math.min(z, depth + hall - 0.5)));
        }
        double start = Math.min((int) (x / width), roomCount - 1) * width;
        // 两侧各两套上床下桌。给床架、椅背和人物碰撞体留出半个身位。
        // 正常移动经中央过道，靠门一侧的横向通道允许靠近两端。
        double margin = z < 8.15 ? 4.5 : 0.75;
        double local = Math.max(margin, Math.min(width - margin, x - start));
        return new Point(start + local, Math.max(0.8, Math.min(z, depth - 0.5)));
    }
}
