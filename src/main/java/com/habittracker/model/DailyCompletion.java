package com.habittracker.model;

public class DailyCompletion {
    private int goalId;
    private int year;
    private int month;
    private int day;
    private boolean completed;

    public DailyCompletion(int goalId, int year, int month, int day, boolean completed) {
        this.goalId = goalId;
        this.year = year;
        this.month = month;
        this.day = day;
        this.completed = completed;
    }

    public int getGoalId() { return goalId; }
    public int getYear() { return year; }
    public int getMonth() { return month; }
    public int getDay() { return day; }
    public boolean isCompleted() { return completed; }
    public void setCompleted(boolean completed) { this.completed = completed; }
}
