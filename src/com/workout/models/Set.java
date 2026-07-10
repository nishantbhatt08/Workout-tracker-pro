package com.workout.models;

public class Set {
    public String id;
    public int reps;
    public double weight;
    public String type;
    public boolean completed;
    public Exercise exercise;
    
    public Set() {
        this.completed = false;
        this.type = "normal";
    }
    
    public Set(String id, int reps, double weight, String type, Exercise exercise) {
        this.id = id;
        this.reps = reps;
        this.weight = weight;
        this.type = type;
        this.exercise = exercise;
        this.completed = false;
    }
}