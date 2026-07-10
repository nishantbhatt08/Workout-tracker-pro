package com.workout.models;

import java.util.ArrayList;
import java.util.List;

public class Routine {
    public String id;
    public String name;
    public String description;
    public String muscleGroup;
    public List<RoutineExercise> exercises;
    public long createdAt;
    
    public Routine() {
        this.id = java.util.UUID.randomUUID().toString();
        this.exercises = new ArrayList<>();
        this.createdAt = System.currentTimeMillis();
    }
    
    public Routine(String name, String description, String muscleGroup) {
        this();
        this.name = name;
        this.description = description;
        this.muscleGroup = muscleGroup;
    }
}
