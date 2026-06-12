package com.studyroom.app.data;

/** 单个座位：id、状态（available/occupied/unavailable）及网格坐标。 */
public class Seat {
    public final int id;
    public final String status;
    public final int row;
    public final int col;

    public Seat(int id, String status, int row, int col) {
        this.id = id;
        this.status = status;
        this.row = row;
        this.col = col;
    }
}
