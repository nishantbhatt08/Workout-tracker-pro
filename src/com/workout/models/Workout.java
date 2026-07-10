package com.workout.models;

import java.util.List;
import java.util.ArrayList;

public class Workout {
    public String id;
    public String date;
    public String notes;
    public List<Set> sets;
    public boolean completed;
    public int duration;
    
    public Workout() {
        this.sets = new ArrayList<>();
        this.completed = false;
        this.duration = 0;
    }
}