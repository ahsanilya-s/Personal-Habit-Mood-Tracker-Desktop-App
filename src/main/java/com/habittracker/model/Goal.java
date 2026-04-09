package com.habittracker.model;

public class Goal {
    private int id;
    private String name;
    private int sortOrder;

    public Goal(int id, String name, int sortOrder) {
        this.id = id;
        this.name = name;
        this.sortOrder = sortOrder;
    }

    public int getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public int getSortOrder() { return sortOrder; }

    @Override
    public String toString() { return name; }
}
