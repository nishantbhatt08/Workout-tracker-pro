package com.workout.models;

public class RoutineExercise {
    public String id;
    public String exerciseId;
    public String exerciseName;
    public String muscleGroup;
    public int defaultSets;
    public int defaultReps;
    public double defaultWeight;
    public int order;
    public String notes;
    public boolean isCustom;
    
    public RoutineExercise() {
        this.id = java.util.UUID.randomUUID().toString();
        this.defaultSets = 3;
        this.defaultReps = 10;
        this.defaultWeight = 0;
        this.order = 0;
        this.isCustom = false;
    }
    
    public RoutineExercise(String exerciseId, String exerciseName, String muscleGroup) {
        this();
        this.exerciseId = exerciseId;
        this.exerciseName = exerciseName;
        this.muscleGroup = muscleGroup;
        this.isCustom = false;
    }
}