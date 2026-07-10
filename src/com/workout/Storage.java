package com.workout;

import com.workout.models.*;
import com.workout.models.User;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.lang.reflect.Type;

public class Storage {
    private final Gson gson = new Gson();
    private final String dataDir = "data";
    private final String workoutFile;
    
    public Storage() {
        try {
            Files.createDirectories(Paths.get(dataDir));
        } catch (IOException e) {
            e.printStackTrace();
        }
        workoutFile = dataDir + "/workouts.json";
        initializeData();
    }
    
    private void initializeData() {
        File file = new File(workoutFile);
        if (!file.exists()) {
            Map<String, Object> defaultData = new HashMap<>();
            saveToFile(defaultData);
        }
    }
    
    private void saveToFile(Map<String, Object> data) {
        try {
            String json = gson.toJson(data);
            Files.write(Paths.get(workoutFile), json.getBytes());
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
    
    // FIXED: Changed from private to public
    public Map<String, Object> loadAllData() {
        try {
            String content = new String(Files.readAllBytes(Paths.get(workoutFile)));
            Type type = new TypeToken<Map<String, Object>>(){}.getType();
            return gson.fromJson(content, type);
        } catch (IOException e) {
            return new HashMap<>();
        }
    }
    
    private Map<String, Object> getUserDataMap(String username) {
        Map<String, Object> allData = loadAllData();
        return (Map<String, Object>) allData.getOrDefault(username, new HashMap<>());
    }
    
    // ==================== USER MANAGEMENT ====================
    
    public User getUser(String username) {
        Map<String, Object> allData = loadAllData();
        Map<String, Object> userData = (Map<String, Object>) allData.get(username);
        if (userData == null) return null;
        
        User user = new User();
        user.username = username;
        user.passwordHash = (String) userData.getOrDefault("passwordHash", "");
        user.email = (String) userData.getOrDefault("email", "");
        user.phoneNumber = (String) userData.getOrDefault("phoneNumber", "");
        user.isVerified = (boolean) userData.getOrDefault("isVerified", false);
        user.verificationCode = (String) userData.get("verificationCode");
        user.codeExpiry = ((Number) userData.getOrDefault("codeExpiry", 0)).longValue();
        user.createdAt = ((Number) userData.getOrDefault("createdAt", System.currentTimeMillis())).longValue();
        
        return user;
    }
    
    public void saveUser(User user) {
        Map<String, Object> allData = loadAllData();
        Map<String, Object> userData = new HashMap<>();
        
        userData.put("passwordHash", user.passwordHash);
        userData.put("email", user.email);
        userData.put("phoneNumber", user.phoneNumber);
        userData.put("isVerified", user.isVerified);
        userData.put("verificationCode", user.verificationCode);
        userData.put("codeExpiry", user.codeExpiry);
        userData.put("createdAt", user.createdAt);
        
        Map<String, Object> existingData = (Map<String, Object>) allData.get(user.username);
        if (existingData != null) {
            userData.put("workouts", existingData.getOrDefault("workouts", new ArrayList<>()));
            userData.put("exercises", existingData.getOrDefault("exercises", new ArrayList<>()));
            userData.put("routines", existingData.getOrDefault("routines", new ArrayList<>()));
        } else {
            userData.put("workouts", new ArrayList<>());
            userData.put("exercises", new ArrayList<>());
            userData.put("routines", new ArrayList<>());
            addSampleExercises(user.username);
        }
        
        allData.put(user.username, userData);
        saveToFile(allData);
    }
    
    public boolean userExists(String username) {
        return getUser(username) != null;
    }
    
    public String generateVerificationCode() {
        return String.format("%06d", new Random().nextInt(999999));
    }
    
    private void addSampleExercises(String username) {
        String[][] samples = {
            // ============ CHEST ============
            {"Bench Press", "Chest", "https://www.youtube.com/watch?v=gRVjAtPip0Y"},
            {"Incline Bench Press", "Chest", "https://www.youtube.com/watch?v=8iPEnn-ltC8"},
            {"Decline Bench Press", "Chest", "https://www.youtube.com/watch?v=or6r9fP4nOQ"},
            {"Dumbbell Press", "Chest", "https://www.youtube.com/watch?v=VmB1G1K7v94"},
            {"Dumbbell Fly", "Chest", "https://www.youtube.com/watch?v=eozdVDAmK6w"},
            {"Cable Fly", "Chest", "https://www.youtube.com/watch?v=Iwe6AmXv9WQ"},
            {"Push-ups", "Chest", "https://www.youtube.com/watch?v=IODxDxX7oi4"},
            {"Chest Dip", "Chest", "https://www.youtube.com/watch?v=2z8J3r2PwW0"},
            {"Pec Deck Fly", "Chest", "https://www.youtube.com/watch?v=4LLV0eBgR8c"},
            
            // ============ BACK ============
            {"Deadlift", "Back", "https://www.youtube.com/watch?v=ultWZbUMPL8"},
            {"Pull-ups", "Back", "https://www.youtube.com/watch?v=eGo4IYlbE5g"},
            {"Lat Pulldown", "Back", "https://www.youtube.com/watch?v=CAwf7n6Luuc"},
            {"Seated Cable Row", "Back", "https://www.youtube.com/watch?v=GZbfZhnCvJU"},
            {"Bent Over Row", "Back", "https://www.youtube.com/watch?v=FWJR5Ve8bnQ"},
            {"T-Bar Row", "Back", "https://www.youtube.com/watch?v=j3Igk5nyZE4"},
            {"Face Pull", "Back", "https://www.youtube.com/watch?v=HSoHeSjvIdY"},
            {"Reverse Fly", "Back", "https://www.youtube.com/watch?v=zWjVnUSVm1k"},
            {"Hyperextension", "Back", "https://www.youtube.com/watch?v=ph3pddpKzzw"},
            
            // ============ LEGS ============
            {"Squat", "Legs", "https://www.youtube.com/watch?v=ultWZbUMPL8"},
            {"Front Squat", "Legs", "https://www.youtube.com/watch?v=m4ytaCJZfl0"},
            {"Leg Press", "Legs", "https://www.youtube.com/watch?v=IWZB1k1iINM"},
            {"Leg Extension", "Legs", "https://www.youtube.com/watch?v=YyvSfVjQeL0"},
            {"Leg Curl", "Legs", "https://www.youtube.com/watch?v=h3r-u_4EoRQ"},
            {"Romanian Deadlift", "Legs", "https://www.youtube.com/watch?v=JCXUYuzwNrM"},
            {"Lunges", "Legs", "https://www.youtube.com/watch?v=QOVaHwm-Q6U"},
            {"Bulgarian Split Squat", "Legs", "https://www.youtube.com/watch?v=2C-uNgOwYLE"},
            {"Calf Raise", "Legs", "https://www.youtube.com/watch?v=HpM3IzB6DqQ"},
            {"Hip Thrust", "Legs", "https://www.youtube.com/watch?v=Zk26TeIXWCE"},
            
            // ============ SHOULDERS ============
            {"Overhead Press", "Shoulders", "https://www.youtube.com/watch?v=2yjwXTZQDDI"},
            {"Dumbbell Shoulder Press", "Shoulders", "https://www.youtube.com/watch?v=qEwKCR5JCog"},
            {"Arnold Press", "Shoulders", "https://www.youtube.com/watch?v=6Z15_WdXbwQ"},
            {"Lateral Raise", "Shoulders", "https://www.youtube.com/watch?v=3VcKaXpzq1s"},
            {"Front Raise", "Shoulders", "https://www.youtube.com/watch?v=wD7bv2u2kT8"},
            {"Rear Delt Fly", "Shoulders", "https://www.youtube.com/watch?v=zWjVnUSVm1k"},
            {"Upright Row", "Shoulders", "https://www.youtube.com/watch?v=p0Z7QgQe9HI"},
            {"Shrugs", "Shoulders", "https://www.youtube.com/watch?v=cJRVVxmytaI"},
            
            // ============ ARMS ============
            {"Bicep Curl", "Arms", "https://www.youtube.com/watch?v=ykJmrZ5v0Oo"},
            {"Hammer Curl", "Arms", "https://www.youtube.com/watch?v=zC3nLlEvin4"},
            {"Concentration Curl", "Arms", "https://www.youtube.com/watch?v=0AUGkR3kTGI"},
            {"Cable Curl", "Arms", "https://www.youtube.com/watch?v=H4D5p6n4JH0"},
            {"Tricep Pushdown", "Arms", "https://www.youtube.com/watch?v=6v4kzJwJoRY"},
            {"Overhead Tricep Extension", "Arms", "https://www.youtube.com/watch?v=0Tl2w6A6bC0"},
            {"Skull Crushers", "Arms", "https://www.youtube.com/watch?v=d_KZxkY_0cM"},
            {"Dips", "Arms", "https://www.youtube.com/watch?v=2z8J3r2PwW0"},
            
            // ============ CORE ============
            {"Plank", "Core", "https://www.youtube.com/watch?v=pSHjTRCQxIw"},
            {"Cable Crunch", "Core", "https://www.youtube.com/watch?v=YwxrM6TcrU0"},
            {"Leg Raise", "Core", "https://www.youtube.com/watch?v=l4kQd9eWclE"},
            {"Russian Twist", "Core", "https://www.youtube.com/watch?v=wkD8rjkodUI"},
            {"Ab Wheel Rollout", "Core", "https://www.youtube.com/watch?v=3T2X15nIlVQ"},
            {"Hanging Leg Raise", "Core", "https://www.youtube.com/watch?v=Z0RFs7k4WjY"},
            {"Side Plank", "Core", "https://www.youtube.com/watch?v=K2VljzCC16g"},
            
            // ============ FULL BODY ============
            {"Clean and Press", "Full Body", "https://www.youtube.com/watch?v=z9B5T6lQGbE"},
            {"Snatch", "Full Body", "https://www.youtube.com/watch?v=3A9LNM5fV3M"},
            {"Kettlebell Swing", "Full Body", "https://www.youtube.com/watch?v=wycQXUf4L8A"},
            {"Burpees", "Full Body", "https://www.youtube.com/watch?v=TU8QYVW0gDU"},
            {"Mountain Climbers", "Full Body", "https://www.youtube.com/watch?v=nmwgirgXLYM"},
            {"Battle Ropes", "Full Body", "https://www.youtube.com/watch?v=cb6kBkEnRw4"},
            {"Farmer's Walk", "Full Body", "https://www.youtube.com/watch?v=qVWQOAVQ4QY"},
            {"Sled Push", "Full Body", "https://www.youtube.com/watch?v=KbP9vJwMl6A"},
            
            // ============ CARDIO ============
            {"Treadmill Run", "Cardio", "https://www.youtube.com/watch?v=kVg8_3HfO3I"},
            {"Stationary Bike", "Cardio", "https://www.youtube.com/watch?v=Z8KbXWf6NqM"},
            {"Rowing Machine", "Cardio", "https://www.youtube.com/watch?v=42UXZQ4RkZ8"},
            {"Jump Rope", "Cardio", "https://www.youtube.com/watch?v=6uN8kOoMHyI"},
            {"Box Jumps", "Cardio", "https://www.youtube.com/watch?v=52r_Ul5k03g"},
        };
        
        for (String[] sample : samples) {
            Exercise ex = new Exercise();
            ex.id = UUID.randomUUID().toString();
            ex.name = sample[0];
            ex.muscleGroup = sample[1];
            ex.youtubeUrl = sample[2];
            saveExercise(username, ex);
        }
    }
    
    // ==================== EXERCISE MANAGEMENT ====================
    
    public List<Exercise> getExercises(String username) {
        Map<String, Object> userData = getUserDataMap(username);
        List<Map<String, String>> exerciseMaps = (List<Map<String, String>>) userData.getOrDefault("exercises", new ArrayList<>());
        List<Exercise> exercises = new ArrayList<>();
        
        for (Map<String, String> map : exerciseMaps) {
            Exercise ex = new Exercise();
            ex.id = map.get("id");
            ex.name = map.get("name");
            ex.muscleGroup = map.get("muscleGroup");
            ex.youtubeUrl = map.get("youtubeUrl");
            exercises.add(ex);
        }
        return exercises;
    }
    
    public Exercise getExercise(String username, String id) {
        return getExercises(username).stream()
            .filter(e -> e.id.equals(id))
            .findFirst()
            .orElse(null);
    }
    
    public void saveExercise(String username, Exercise exercise) {
        Map<String, Object> allData = loadAllData();
        Map<String, Object> userData = (Map<String, Object>) allData.getOrDefault(username, new HashMap<>());
        List<Map<String, String>> exerciseMaps = (List<Map<String, String>>) userData.getOrDefault("exercises", new ArrayList<>());
        
        exerciseMaps.removeIf(e -> e.get("id").equals(exercise.id));
        
        Map<String, String> exMap = new HashMap<>();
        exMap.put("id", exercise.id);
        exMap.put("name", exercise.name);
        exMap.put("muscleGroup", exercise.muscleGroup);
        exMap.put("youtubeUrl", exercise.youtubeUrl != null ? exercise.youtubeUrl : "");
        exerciseMaps.add(exMap);
        
        userData.put("exercises", exerciseMaps);
        allData.put(username, userData);
        saveToFile(allData);
    }
    
    // ==================== WORKOUT MANAGEMENT ====================
    
    public List<Workout> getWorkouts(String username) {
        Map<String, Object> userData = getUserDataMap(username);
        List<Map<String, Object>> workoutMaps = (List<Map<String, Object>>) userData.getOrDefault("workouts", new ArrayList<>());
        List<Workout> workouts = new ArrayList<>();
        
        for (Map<String, Object> map : workoutMaps) {
            Workout w = new Workout();
            w.id = (String) map.get("id");
            w.date = (String) map.get("date");
            w.notes = (String) map.getOrDefault("notes", "");
            w.completed = (boolean) map.getOrDefault("completed", false);
            w.duration = ((Number) map.getOrDefault("duration", 0)).intValue();
            w.sets = new ArrayList<>();
            
            List<Map<String, Object>> setMaps = (List<Map<String, Object>>) map.getOrDefault("sets", new ArrayList<>());
            for (Map<String, Object> setMap : setMaps) {
                com.workout.models.Set s = new com.workout.models.Set();
                s.id = (String) setMap.get("id");
                s.reps = ((Number) setMap.get("reps")).intValue();
                s.weight = ((Number) setMap.get("weight")).doubleValue();
                s.type = (String) setMap.getOrDefault("type", "normal");
                s.completed = (boolean) setMap.getOrDefault("completed", false);
                
                Map<String, Object> exMap = (Map<String, Object>) setMap.get("exercise");
                if (exMap != null) {
                    Exercise ex = new Exercise();
                    ex.id = (String) exMap.get("id");
                    ex.name = (String) exMap.get("name");
                    ex.muscleGroup = (String) exMap.get("muscleGroup");
                    ex.youtubeUrl = (String) exMap.get("youtubeUrl");
                    s.exercise = ex;
                }
                w.sets.add(s);
            }
            workouts.add(w);
        }
        return workouts;
    }
    
    public Workout getWorkout(String username, String id) {
        return getWorkouts(username).stream()
            .filter(w -> w.id.equals(id))
            .findFirst()
            .orElse(null);
    }
    
    public void saveWorkout(String username, Workout workout) {
        Map<String, Object> allData = loadAllData();
        Map<String, Object> userData = (Map<String, Object>) allData.getOrDefault(username, new HashMap<>());
        List<Map<String, Object>> workoutMaps = (List<Map<String, Object>>) userData.getOrDefault("workouts", new ArrayList<>());
        
        workoutMaps.removeIf(w -> w.get("id").equals(workout.id));
        
        Map<String, Object> wMap = new HashMap<>();
        wMap.put("id", workout.id);
        wMap.put("date", workout.date);
        wMap.put("notes", workout.notes);
        wMap.put("completed", workout.completed);
        wMap.put("duration", workout.duration);
        
        List<Map<String, Object>> setList = new ArrayList<>();
        for (com.workout.models.Set s : workout.sets) {
            Map<String, Object> sMap = new HashMap<>();
            sMap.put("id", s.id);
            sMap.put("reps", s.reps);
            sMap.put("weight", s.weight);
            sMap.put("type", s.type);
            sMap.put("completed", s.completed);
            
            Map<String, Object> exMap = new HashMap<>();
            exMap.put("id", s.exercise.id);
            exMap.put("name", s.exercise.name);
            exMap.put("muscleGroup", s.exercise.muscleGroup);
            exMap.put("youtubeUrl", s.exercise.youtubeUrl != null ? s.exercise.youtubeUrl : "");
            sMap.put("exercise", exMap);
            
            setList.add(sMap);
        }
        wMap.put("sets", setList);
        
        workoutMaps.add(wMap);
        userData.put("workouts", workoutMaps);
        allData.put(username, userData);
        saveToFile(allData);
    }
    
    public void deleteWorkout(String username, String id) {
        Map<String, Object> allData = loadAllData();
        Map<String, Object> userData = (Map<String, Object>) allData.getOrDefault(username, new HashMap<>());
        List<Map<String, Object>> workoutMaps = (List<Map<String, Object>>) userData.getOrDefault("workouts", new ArrayList<>());
        workoutMaps.removeIf(w -> w.get("id").equals(id));
        userData.put("workouts", workoutMaps);
        allData.put(username, userData);
        saveToFile(allData);
    }
    
    // ==================== PROGRESS TRACKING ====================
    
    public List<Map<String, Object>> getExerciseProgress(String username, String exerciseId) {
        List<Workout> workouts = getWorkouts(username);
        List<Map<String, Object>> progress = new ArrayList<>();
        
        for (Workout w : workouts) {
            if (w.completed) {
                for (com.workout.models.Set s : w.sets) {
                    if (s.exercise.id.equals(exerciseId) && s.completed) {
                        Map<String, Object> entry = new HashMap<>();
                        entry.put("date", w.date);
                        entry.put("reps", s.reps);
                        entry.put("weight", s.weight);
                        entry.put("volume", s.reps * s.weight);
                        progress.add(entry);
                    }
                }
            }
        }
        
        progress.sort((a, b) -> ((String) b.get("date")).compareTo((String) a.get("date")));
        return progress;
    }
    
    public double getBestWeight(String username, String exerciseId) {
        List<Map<String, Object>> progress = getExerciseProgress(username, exerciseId);
        return progress.stream()
            .mapToDouble(p -> (double) p.get("weight"))
            .max()
            .orElse(0);
    }
    
    public double getLastWeight(String username, String exerciseId) {
        List<Map<String, Object>> progress = getExerciseProgress(username, exerciseId);
        if (progress.isEmpty()) return 0;
        return (double) progress.get(0).get("weight");
    }
    
    // ==================== ONE REP MAX ====================
    
    public double calculateOneRepMax(String username, String exerciseId) {
        List<Workout> workouts = getWorkouts(username);
        double best1RM = 0;
        
        for (Workout w : workouts) {
            if (w.completed) {
                for (com.workout.models.Set s : w.sets) {
                    if (s.exercise.id.equals(exerciseId) && s.completed && s.reps > 0 && s.weight > 0) {
                        double reps = Math.min(s.reps, 36);
                        double oneRM = s.weight * (36.0 / (37.0 - reps));
                        if (oneRM > best1RM) {
                            best1RM = oneRM;
                        }
                    }
                }
            }
        }
        return best1RM;
    }
    
    // ==================== ROUTINE MANAGEMENT ====================
    
    public List<Routine> getRoutines(String username) {
        Map<String, Object> userData = getUserDataMap(username);
        List<Map<String, Object>> routineMaps = (List<Map<String, Object>>) userData.getOrDefault("routines", new ArrayList<>());
        List<Routine> routines = new ArrayList<>();
        
        for (Map<String, Object> map : routineMaps) {
            Routine r = new Routine();
            r.id = (String) map.get("id");
            r.name = (String) map.get("name");
            r.description = (String) map.getOrDefault("description", "");
            r.muscleGroup = (String) map.getOrDefault("muscleGroup", "");
            r.createdAt = ((Number) map.getOrDefault("createdAt", System.currentTimeMillis())).longValue();
            r.exercises = new ArrayList<>();
            
            List<Map<String, Object>> exMaps = (List<Map<String, Object>>) map.getOrDefault("exercises", new ArrayList<>());
            for (Map<String, Object> exMap : exMaps) {
                RoutineExercise re = new RoutineExercise();
                re.id = (String) exMap.get("id");
                re.exerciseId = (String) exMap.get("exerciseId");
                re.exerciseName = (String) exMap.get("exerciseName");
                re.muscleGroup = (String) exMap.get("muscleGroup");
                re.defaultSets = ((Number) exMap.getOrDefault("defaultSets", 3)).intValue();
                re.defaultReps = ((Number) exMap.getOrDefault("defaultReps", 10)).intValue();
                re.defaultWeight = ((Number) exMap.getOrDefault("defaultWeight", 0)).doubleValue();
                re.order = ((Number) exMap.getOrDefault("order", 0)).intValue();
                re.notes = (String) exMap.getOrDefault("notes", "");
                re.isCustom = (boolean) exMap.getOrDefault("isCustom", false);
                r.exercises.add(re);
            }
            
            r.exercises.sort((a, b) -> Integer.compare(a.order, b.order));
            routines.add(r);
        }
        return routines;
    }
    
    public Routine getRoutine(String username, String routineId) {
        return getRoutines(username).stream()
            .filter(r -> r.id.equals(routineId))
            .findFirst()
            .orElse(null);
    }
    
    public void saveRoutine(String username, Routine routine) {
        Map<String, Object> allData = loadAllData();
        Map<String, Object> userData = (Map<String, Object>) allData.getOrDefault(username, new HashMap<>());
        List<Map<String, Object>> routineMaps = (List<Map<String, Object>>) userData.getOrDefault("routines", new ArrayList<>());
        
        routineMaps.removeIf(r -> r.get("id").equals(routine.id));
        
        Map<String, Object> rMap = new HashMap<>();
        rMap.put("id", routine.id);
        rMap.put("name", routine.name);
        rMap.put("description", routine.description);
        rMap.put("muscleGroup", routine.muscleGroup);
        rMap.put("createdAt", routine.createdAt);
        
        List<Map<String, Object>> exList = new ArrayList<>();
        for (RoutineExercise re : routine.exercises) {
            Map<String, Object> exMap = new HashMap<>();
            exMap.put("id", re.id);
            exMap.put("exerciseId", re.exerciseId);
            exMap.put("exerciseName", re.exerciseName);
            exMap.put("muscleGroup", re.muscleGroup);
            exMap.put("defaultSets", re.defaultSets);
            exMap.put("defaultReps", re.defaultReps);
            exMap.put("defaultWeight", re.defaultWeight);
            exMap.put("order", re.order);
            exMap.put("notes", re.notes);
            exMap.put("isCustom", re.isCustom);
            exList.add(exMap);
        }
        rMap.put("exercises", exList);
        
        routineMaps.add(rMap);
        userData.put("routines", routineMaps);
        allData.put(username, userData);
        saveToFile(allData);
    }
    
    public void deleteRoutine(String username, String routineId) {
        Map<String, Object> allData = loadAllData();
        Map<String, Object> userData = (Map<String, Object>) allData.getOrDefault(username, new HashMap<>());
        List<Map<String, Object>> routineMaps = (List<Map<String, Object>>) userData.getOrDefault("routines", new ArrayList<>());
        routineMaps.removeIf(r -> r.get("id").equals(routineId));
        userData.put("routines", routineMaps);
        allData.put(username, userData);
        saveToFile(allData);
    }
    
    public void reorderRoutineExercise(String username, String routineId, String exerciseId, String direction) {
        Routine routine = getRoutine(username, routineId);
        if (routine == null) return;
        
        RoutineExercise exercise = routine.exercises.stream()
            .filter(e -> e.id.equals(exerciseId))
            .findFirst()
            .orElse(null);
        if (exercise == null) return;
        
        int currentIndex = routine.exercises.indexOf(exercise);
        int newIndex = direction.equals("up") ? currentIndex - 1 : currentIndex + 1;
        
        if (newIndex < 0 || newIndex >= routine.exercises.size()) return;
        
        RoutineExercise other = routine.exercises.get(newIndex);
        int tempOrder = exercise.order;
        exercise.order = other.order;
        other.order = tempOrder;
        
        routine.exercises.sort((a, b) -> Integer.compare(a.order, b.order));
        for (int i = 0; i < routine.exercises.size(); i++) {
            routine.exercises.get(i).order = i;
        }
        
        saveRoutine(username, routine);
    }
    
    // ==================== CUSTOM EXERCISE FOR WORKOUT ====================
    
    public void addCustomExerciseToWorkout(String username, String workoutId, String exerciseName, String muscleGroup) {
        Workout workout = getWorkout(username, workoutId);
        if (workout == null) return;
        
        Exercise exercise = null;
        for (Exercise ex : getExercises(username)) {
            if (ex.name.equalsIgnoreCase(exerciseName)) {
                exercise = ex;
                break;
            }
        }
        
        if (exercise == null) {
            exercise = new Exercise();
            exercise.id = UUID.randomUUID().toString();
            exercise.name = exerciseName;
            exercise.muscleGroup = muscleGroup != null ? muscleGroup : "Other";
            exercise.youtubeUrl = null;
            saveExercise(username, exercise);
        }
        
        com.workout.models.Set set = new com.workout.models.Set();
        set.id = UUID.randomUUID().toString();
        set.reps = 0;
        set.weight = 0;
        set.type = "normal";
        set.completed = false;
        set.exercise = exercise;
        
        workout.sets.add(set);
        saveWorkout(username, workout);
    }
    
    // ==================== ADD CUSTOM EXERCISE TO ROUTINE ====================
    
    public void addCustomExerciseToRoutine(String username, String routineId, String exerciseName, String muscleGroup) {
        Routine routine = getRoutine(username, routineId);
        if (routine == null) return;
        
        Exercise existingExercise = null;
        for (Exercise ex : getExercises(username)) {
            if (ex.name.equalsIgnoreCase(exerciseName)) {
                existingExercise = ex;
                break;
            }
        }
        
        String exerciseId;
        String finalMuscleGroup = muscleGroup != null && !muscleGroup.isEmpty() ? muscleGroup : "Other";
        
        if (existingExercise != null) {
            exerciseId = existingExercise.id;
        } else {
            Exercise newExercise = new Exercise();
            newExercise.id = UUID.randomUUID().toString();
            newExercise.name = exerciseName;
            newExercise.muscleGroup = finalMuscleGroup;
            newExercise.youtubeUrl = null;
            saveExercise(username, newExercise);
            exerciseId = newExercise.id;
        }
        
        RoutineExercise re = new RoutineExercise();
        re.exerciseId = exerciseId;
        re.exerciseName = exerciseName;
        re.muscleGroup = finalMuscleGroup;
        re.defaultSets = 3;
        re.defaultReps = 10;
        re.defaultWeight = 0;
        re.order = routine.exercises.size();
        re.notes = "";
        re.isCustom = true;
        
        routine.exercises.add(re);
        saveRoutine(username, routine);
    }
    
    // ==================== PASSWORD RESET ====================
    
    public void saveResetCode(String username, String code) {
        Map<String, Object> allData = loadAllData();
        Map<String, Object> userData = (Map<String, Object>) allData.get(username);
        if (userData == null) return;
        
        userData.put("resetCode", code);
        userData.put("resetCodeExpiry", System.currentTimeMillis() + 10 * 60 * 1000);
        
        allData.put(username, userData);
        saveToFile(allData);
    }
    
    public boolean verifyResetCode(String username, String code) {
        Map<String, Object> allData = loadAllData();
        Map<String, Object> userData = (Map<String, Object>) allData.get(username);
        if (userData == null) return false;
        
        String storedCode = (String) userData.get("resetCode");
        long expiry = ((Number) userData.getOrDefault("resetCodeExpiry", 0)).longValue();
        
        return storedCode != null && storedCode.equals(code) && System.currentTimeMillis() < expiry;
    }
    
    public void updatePassword(String username, String newPasswordHash) {
        Map<String, Object> allData = loadAllData();
        Map<String, Object> userData = (Map<String, Object>) allData.get(username);
        if (userData == null) return;
        
        userData.put("passwordHash", newPasswordHash);
        userData.remove("resetCode");
        userData.remove("resetCodeExpiry");
        
        allData.put(username, userData);
        saveToFile(allData);
    }
}
//javac -cp "lib\*" -d . src\com\workout\*.java src\com\workout\models\*.java
//java -cp ".;lib\*" com.workout.Server