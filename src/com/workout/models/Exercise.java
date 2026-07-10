package com.workout.models;

public class Exercise {
    public String id;
    public String name;
    public String muscleGroup;
    public String youtubeUrl;
    public String gifUrl; // NEW - for animated exercise demos
    
    public Exercise() {}
    
    public Exercise(String id, String name, String muscleGroup) {
        this.id = id;
        this.name = name;
        this.muscleGroup = muscleGroup;
        this.youtubeUrl = null;
        this.gifUrl = null;
    }
    
    public Exercise(String id, String name, String muscleGroup, String youtubeUrl) {
        this.id = id;
        this.name = name;
        this.muscleGroup = muscleGroup;
        this.youtubeUrl = youtubeUrl;
        this.gifUrl = null;
    }
}