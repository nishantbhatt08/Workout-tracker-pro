package com.workout;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.workout.models.*;
import com.workout.models.User;
import com.google.gson.Gson;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;

public class WorkoutHandler implements HttpHandler {
    private final Gson gson = new Gson();
    private final Storage storage = new Storage();
    private final SessionManager sessionManager = SessionManager.getInstance();
    
    private String hashPassword(String password) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(password.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("Hashing failed", e);
        }
    }
    
    private String getUsernameFromRequest(HttpExchange exchange) {
        String sessionId = exchange.getRequestHeaders().getFirst("X-Session-Id");
        if (sessionId == null) return null;
        return sessionManager.getUsername(sessionId);
    }
    
    private boolean isAuthenticated(HttpExchange exchange) {
        return getUsernameFromRequest(exchange) != null;
    }
    
    @Override
    public void handle(HttpExchange exchange) throws IOException {
        String method = exchange.getRequestMethod();
        String path = exchange.getRequestURI().getPath();
        
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS");
        exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type, X-Session-Id");
        
        if (method.equals("OPTIONS")) {
            exchange.sendResponseHeaders(200, -1);
            return;
        }
        
        try {
            handleRequest(exchange, method, path);
        } catch (Exception e) {
            e.printStackTrace();
            Map<String, Object> error = new HashMap<>();
            error.put("error", e.getMessage());
            sendResponse(exchange, 500, gson.toJson(error));
        }
    }
    
    private void handleRequest(HttpExchange exchange, String method, String path) throws IOException {
        // ===== PUBLIC ROUTES =====
        if (path.equals("/api/register")) {
            if (method.equals("POST")) { register(exchange); }
            return;
        }
        if (path.equals("/api/login")) {
            if (method.equals("POST")) { login(exchange); }
            return;
        }
        if (path.equals("/api/verify-otp")) {
            if (method.equals("POST")) { verifyOtp(exchange); }
            return;
        }
        
        // ===== FORGOT PASSWORD =====
        if (path.equals("/api/forgot-password")) {
            if (method.equals("POST")) {
                forgotPassword(exchange);
            }
            return;
        }
        if (path.equals("/api/verify-reset-otp")) {
            if (method.equals("POST")) {
                verifyResetOtp(exchange);
            }
            return;
        }
        if (path.equals("/api/reset-password")) {
            if (method.equals("POST")) {
                resetPassword(exchange);
            }
            return;
        }
        
        // ===== PROTECTED ROUTES =====
        if (!isAuthenticated(exchange)) {
            Map<String, Object> error = new HashMap<>();
            error.put("error", "Unauthorized - Please login");
            sendResponse(exchange, 401, gson.toJson(error));
            return;
        }
        
        String username = getUsernameFromRequest(exchange);
        if (username == null) {
            Map<String, Object> error = new HashMap<>();
            error.put("error", "Session expired - Please login again");
            sendResponse(exchange, 401, gson.toJson(error));
            return;
        }
        
        // ===== LOGOUT =====
        if (path.equals("/api/logout")) {
            if (method.equals("POST")) { logout(exchange); }
            return;
        }
        
        // ===== CHECK SESSION =====
        if (path.equals("/api/check-session")) {
            if (method.equals("POST")) { checkSession(exchange); }
            return;
        }
        
        // ===== PREVIOUS WEIGHT =====
        if (path.equals("/api/previous-weight")) {
            if (method.equals("GET")) {
                getPreviousWeight(exchange, username);
            }
            return;
        }
        
        // ===== PROGRESS =====
        if (path.startsWith("/api/progress/")) {
            String exerciseId = path.substring("/api/progress/".length());
            if (method.equals("GET")) { getProgress(exchange, username, exerciseId); }
            return;
        }
        
        // ===== ONE REP MAX =====
        if (path.equals("/api/onerepmax")) {
            if (method.equals("GET")) {
                getOneRepMax(exchange, username);
            }
            return;
        }
        
        // ===== CUSTOM EXERCISE FOR WORKOUT =====
        if (path.equals("/api/workouts/custom-exercise")) {
            if (method.equals("POST")) {
                addCustomExerciseToWorkout(exchange, username);
            }
            return;
        }
        
        // ===== CUSTOM EXERCISE FOR ROUTINE =====
        if (path.equals("/api/routines/custom-exercise")) {
            if (method.equals("POST")) {
                addCustomExerciseToRoutine(exchange, username);
            }
            return;
        }
        
        // ===== ROUTINE ROUTES =====
        if (path.equals("/api/routines")) {
            if (method.equals("GET")) {
                getRoutines(exchange, username);
            } else if (method.equals("POST")) {
                createRoutine(exchange, username);
            }
            return;
        }
        
        if (path.matches("/api/routines/[^/]+/reorder/[^/]+/(up|down)")) {
            String[] parts = path.split("/");
            String routineId = parts[3];
            String exerciseId = parts[5];
            String direction = parts[6];
            if (method.equals("POST")) {
                reorderExercise(exchange, username, routineId, exerciseId, direction);
            }
            return;
        }
        
        if (path.startsWith("/api/routines/") && !path.contains("/exercises") && !path.contains("/reorder") && !path.contains("/custom-exercise")) {
            String routineId = path.substring("/api/routines/".length());
            if (method.equals("GET")) {
                getRoutine(exchange, username, routineId);
            } else if (method.equals("PUT")) {
                updateRoutine(exchange, username, routineId);
            } else if (method.equals("DELETE")) {
                deleteRoutine(exchange, username, routineId);
            }
            return;
        }
        
        if (path.startsWith("/api/routines/") && path.contains("/exercises")) {
            String[] parts = path.split("/");
            String routineId = parts[3];
            if (method.equals("POST")) {
                addExerciseToRoutine(exchange, username, routineId);
            } else if (method.equals("DELETE")) {
                String exerciseId = parts[5];
                removeExerciseFromRoutine(exchange, username, routineId, exerciseId);
            }
            return;
        }
        
        if (path.equals("/api/start-routine")) {
            if (method.equals("POST")) { startRoutineWorkout(exchange, username); }
            return;
        }
        
        // ===== WORKOUT ROUTES =====
        if (path.equals("/api/workouts")) {
            if (method.equals("GET")) {
                getAllWorkouts(exchange, username);
            } else if (method.equals("POST")) {
                createWorkout(exchange, username);
            }
            return;
        }
        
        if (path.startsWith("/api/workouts/") && !path.contains("/sets")) {
            String idStr = path.substring("/api/workouts/".length());
            if (method.equals("GET")) {
                getWorkout(exchange, username, idStr);
            } else if (method.equals("PUT") && path.endsWith("/finish")) {
                finishWorkout(exchange, username, idStr.replace("/finish", ""));
            } else if (method.equals("DELETE")) {
                deleteWorkout(exchange, username, idStr);
            }
            return;
        }
        
        if (path.startsWith("/api/workouts/") && path.contains("/sets")) {
            String[] parts = path.split("/");
            String workoutId = parts[3];
            if (method.equals("POST")) {
                addSet(exchange, username, workoutId);
            } else if (method.equals("PUT") && parts.length > 5) {
                String setId = parts[5];
                updateSet(exchange, username, workoutId, setId);
            } else if (method.equals("DELETE") && parts.length > 5) {
                String setId = parts[5];
                deleteSet(exchange, username, workoutId, setId);
            }
            return;
        }
        
        // ===== EXERCISE ROUTES =====
        if (path.equals("/api/exercises")) {
            if (method.equals("GET")) {
                getAllExercises(exchange, username);
            } else if (method.equals("POST")) {
                addExercise(exchange, username);
            }
            return;
        }
        
        // ===== STATS =====
        if (path.equals("/api/stats")) {
            getStats(exchange, username);
            return;
        }
        
        if (path.equals("/api/analytics/volume")) {
            getVolumeData(exchange, username);
            return;
        }
        
        Map<String, Object> error = new HashMap<>();
        error.put("error", "Endpoint not found: " + path);
        sendResponse(exchange, 404, gson.toJson(error));
    }
    
    // ==================== AUTHENTICATION ====================
    
    private void register(HttpExchange exchange) throws IOException {
        String body = readBody(exchange);
        Map<String, Object> request = gson.fromJson(body, Map.class);
        
        String username = ((String) request.get("username")).trim().toLowerCase();
        String password = (String) request.get("password");
        String email = ((String) request.getOrDefault("email", "")).trim();
        String phoneNumber = ((String) request.getOrDefault("phoneNumber", "")).trim();
        
        if (username == null || username.isEmpty() || password == null || password.isEmpty()) {
            Map<String, Object> error = new HashMap<>();
            error.put("error", "Username and password are required");
            sendResponse(exchange, 400, gson.toJson(error));
            return;
        }
        
        if (username.length() < 3) {
            Map<String, Object> error = new HashMap<>();
            error.put("error", "Username must be at least 3 characters");
            sendResponse(exchange, 400, gson.toJson(error));
            return;
        }
        
        if (password.length() < 6) {
            Map<String, Object> error = new HashMap<>();
            error.put("error", "Password must be at least 6 characters");
            sendResponse(exchange, 400, gson.toJson(error));
            return;
        }
        
        if (storage.userExists(username)) {
            Map<String, Object> error = new HashMap<>();
            error.put("error", "Username already exists");
            sendResponse(exchange, 400, gson.toJson(error));
            return;
        }
        
        User user = new User();
        user.username = username;
        user.passwordHash = hashPassword(password);
        user.email = email;
        user.phoneNumber = phoneNumber;
        storage.saveUser(user);
        
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("message", "Account created successfully! Please login.");
        sendResponse(exchange, 201, gson.toJson(response));
    }
    
    private void login(HttpExchange exchange) throws IOException {
        String body = readBody(exchange);
        Map<String, Object> request = gson.fromJson(body, Map.class);
        
        String username = ((String) request.get("username")).trim().toLowerCase();
        String password = (String) request.get("password");
        
        if (username == null || username.isEmpty() || password == null || password.isEmpty()) {
            Map<String, Object> error = new HashMap<>();
            error.put("error", "Username and password required");
            sendResponse(exchange, 400, gson.toJson(error));
            return;
        }
        
        User user = storage.getUser(username);
        if (user == null) {
            Map<String, Object> error = new HashMap<>();
            error.put("error", "Invalid username or password");
            sendResponse(exchange, 401, gson.toJson(error));
            return;
        }
        
        if (!hashPassword(password).equals(user.passwordHash)) {
            Map<String, Object> error = new HashMap<>();
            error.put("error", "Invalid username or password");
            sendResponse(exchange, 401, gson.toJson(error));
            return;
        }
        
        if (!user.isVerified) {
            String code = storage.generateVerificationCode();
            user.verificationCode = hashPassword(code);
            user.codeExpiry = System.currentTimeMillis() + 5 * 60 * 1000;
            storage.saveUser(user);
            
            System.out.println("📧 ========================================");
            System.out.println("📧 OTP for " + username + ": " + code);
            System.out.println("📧 This OTP expires in 5 minutes");
            System.out.println("📧 ========================================");
            
            Map<String, Object> response = new HashMap<>();
            response.put("requiresOtp", true);
            response.put("message", "OTP sent to your email/phone");
            response.put("username", username);
            sendResponse(exchange, 200, gson.toJson(response));
            return;
        }
        
        String sessionId = sessionManager.createSession(username);
        
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("sessionId", sessionId);
        response.put("username", username);
        response.put("message", "Login successful!");
        sendResponse(exchange, 200, gson.toJson(response));
    }
    
    private void verifyOtp(HttpExchange exchange) throws IOException {
        String body = readBody(exchange);
        Map<String, Object> request = gson.fromJson(body, Map.class);
        
        String username = ((String) request.get("username")).trim().toLowerCase();
        String code = (String) request.get("code");
        
        User user = storage.getUser(username);
        if (user == null) {
            Map<String, Object> error = new HashMap<>();
            error.put("error", "User not found");
            sendResponse(exchange, 404, gson.toJson(error));
            return;
        }
        
        if (!hashPassword(code).equals(user.verificationCode) || System.currentTimeMillis() > user.codeExpiry) {
            Map<String, Object> error = new HashMap<>();
            error.put("error", "Invalid or expired OTP");
            sendResponse(exchange, 400, gson.toJson(error));
            return;
        }
        
        user.isVerified = true;
        user.verificationCode = null;
        storage.saveUser(user);
        
        String sessionId = sessionManager.createSession(username);
        
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("sessionId", sessionId);
        response.put("username", username);
        response.put("message", "Account verified! Login successful!");
        sendResponse(exchange, 200, gson.toJson(response));
    }
    
    private void logout(HttpExchange exchange) throws IOException {
        String sessionId = exchange.getRequestHeaders().getFirst("X-Session-Id");
        if (sessionId != null) {
            sessionManager.logout(sessionId);
        }
        
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("message", "Logged out successfully");
        sendResponse(exchange, 200, gson.toJson(response));
    }
    
    private void checkSession(HttpExchange exchange) throws IOException {
        String body = readBody(exchange);
        Map<String, Object> request = gson.fromJson(body, Map.class);
        String sessionId = (String) request.get("sessionId");
        
        Map<String, Object> response = new HashMap<>();
        if (sessionId != null && sessionManager.isValidSession(sessionId)) {
            String username = sessionManager.getUsername(sessionId);
            response.put("valid", true);
            response.put("username", username);
        } else {
            response.put("valid", false);
        }
        sendResponse(exchange, 200, gson.toJson(response));
    }
    
    // ==================== FORGOT PASSWORD ====================
    
    private void forgotPassword(HttpExchange exchange) throws IOException {
        String body = readBody(exchange);
        Map<String, Object> request = gson.fromJson(body, Map.class);
        
        String identifier = ((String) request.get("identifier")).trim().toLowerCase();
        
        if (identifier == null || identifier.isEmpty()) {
            Map<String, Object> error = new HashMap<>();
            error.put("error", "Phone number or email is required");
            sendResponse(exchange, 400, gson.toJson(error));
            return;
        }
        
        // Check if user exists by phone or email
        User foundUser = null;
        String foundUsername = null;
        
        Map<String, Object> allData = storage.loadAllData();
        for (String username : allData.keySet()) {
            Map<String, Object> userData = (Map<String, Object>) allData.get(username);
            if (userData == null) continue;
            
            String email = (String) userData.getOrDefault("email", "");
            String phone = (String) userData.getOrDefault("phoneNumber", "");
            
            if (email.equalsIgnoreCase(identifier) || phone.equals(identifier)) {
                foundUsername = username;
                User user = storage.getUser(username);
                if (user != null) {
                    foundUser = user;
                }
                break;
            }
        }
        
        if (foundUser == null) {
            Map<String, Object> error = new HashMap<>();
            error.put("error", "No account found with this phone number or email");
            sendResponse(exchange, 404, gson.toJson(error));
            return;
        }
        
        // Generate OTP
        String code = storage.generateVerificationCode();
        storage.saveResetCode(foundUsername, code);
        
        // In production, send SMS/email here
        System.out.println("📱 ========================================");
        System.out.println("📱 PASSWORD RESET OTP for " + foundUsername);
        System.out.println("📱 Code: " + code);
        System.out.println("📱 Phone: " + foundUser.phoneNumber);
        System.out.println("📱 Email: " + foundUser.email);
        System.out.println("📱 This OTP expires in 10 minutes");
        System.out.println("📱 ========================================");
        
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("message", "OTP sent to your phone/email");
        response.put("username", foundUsername);
        sendResponse(exchange, 200, gson.toJson(response));
    }
    
    private void verifyResetOtp(HttpExchange exchange) throws IOException {
        String body = readBody(exchange);
        Map<String, Object> request = gson.fromJson(body, Map.class);
        
        String username = ((String) request.get("username")).trim().toLowerCase();
        String code = (String) request.get("code");
        
        if (username == null || username.isEmpty() || code == null || code.isEmpty()) {
            Map<String, Object> error = new HashMap<>();
            error.put("error", "Username and code required");
            sendResponse(exchange, 400, gson.toJson(error));
            return;
        }
        
        boolean isValid = storage.verifyResetCode(username, code);
        
        if (isValid) {
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "OTP verified successfully");
            sendResponse(exchange, 200, gson.toJson(response));
        } else {
            Map<String, Object> error = new HashMap<>();
            error.put("error", "Invalid or expired OTP");
            sendResponse(exchange, 400, gson.toJson(error));
        }
    }
    
    private void resetPassword(HttpExchange exchange) throws IOException {
        String body = readBody(exchange);
        Map<String, Object> request = gson.fromJson(body, Map.class);
        
        String username = ((String) request.get("username")).trim().toLowerCase();
        String newPassword = (String) request.get("newPassword");
        String confirmPassword = (String) request.get("confirmPassword");
        
        if (username == null || username.isEmpty()) {
            Map<String, Object> error = new HashMap<>();
            error.put("error", "Username is required");
            sendResponse(exchange, 400, gson.toJson(error));
            return;
        }
        
        if (newPassword == null || newPassword.length() < 6) {
            Map<String, Object> error = new HashMap<>();
            error.put("error", "Password must be at least 6 characters");
            sendResponse(exchange, 400, gson.toJson(error));
            return;
        }
        
        if (!newPassword.equals(confirmPassword)) {
            Map<String, Object> error = new HashMap<>();
            error.put("error", "Passwords do not match");
            sendResponse(exchange, 400, gson.toJson(error));
            return;
        }
        
        // Check if user exists
        User user = storage.getUser(username);
        if (user == null) {
            Map<String, Object> error = new HashMap<>();
            error.put("error", "User not found");
            sendResponse(exchange, 404, gson.toJson(error));
            return;
        }
        
        // Update password
        String newPasswordHash = hashPassword(newPassword);
        storage.updatePassword(username, newPasswordHash);
        
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("message", "Password reset successfully! Please login.");
        sendResponse(exchange, 200, gson.toJson(response));
    }
    
    // ==================== PREVIOUS WEIGHT ====================
    
    private void getPreviousWeight(HttpExchange exchange, String username) throws IOException {
        String query = exchange.getRequestURI().getQuery();
        String exerciseId = null;
        
        if (query != null && query.startsWith("exerciseId=")) {
            exerciseId = query.substring("exerciseId=".length());
        }
        
        if (exerciseId == null) {
            Map<String, Object> error = new HashMap<>();
            error.put("error", "Exercise ID required");
            sendResponse(exchange, 400, gson.toJson(error));
            return;
        }
        
        List<Workout> workouts = storage.getWorkouts(username);
        Map<String, Object> result = new HashMap<>();
        result.put("exerciseId", exerciseId);
        
        for (Workout w : workouts) {
            if (w.completed) {
                for (com.workout.models.Set s : w.sets) {
                    if (s.exercise.id.equals(exerciseId) && s.completed) {
                        result.put("lastWeight", s.weight);
                        result.put("lastReps", s.reps);
                        result.put("lastDate", w.date);
                        sendResponse(exchange, 200, gson.toJson(result));
                        return;
                    }
                }
            }
        }
        
        result.put("lastWeight", 0);
        result.put("lastReps", 0);
        result.put("lastDate", null);
        sendResponse(exchange, 200, gson.toJson(result));
    }
    
    // ==================== ONE REP MAX ====================
    
    private void getOneRepMax(HttpExchange exchange, String username) throws IOException {
        String query = exchange.getRequestURI().getQuery();
        String exerciseId = null;
        
        if (query != null && query.startsWith("exerciseId=")) {
            exerciseId = query.substring("exerciseId=".length());
        }
        
        if (exerciseId == null) {
            Map<String, Object> error = new HashMap<>();
            error.put("error", "Exercise ID required");
            sendResponse(exchange, 400, gson.toJson(error));
            return;
        }
        
        List<Workout> workouts = storage.getWorkouts(username);
        double best1RM = 0;
        String bestDate = null;
        
        for (Workout w : workouts) {
            if (w.completed) {
                for (com.workout.models.Set s : w.sets) {
                    if (s.exercise.id.equals(exerciseId) && s.completed && s.reps > 0 && s.weight > 0) {
                        double reps = Math.min(s.reps, 36);
                        double oneRM = s.weight * (36.0 / (37.0 - reps));
                        if (oneRM > best1RM) {
                            best1RM = oneRM;
                            bestDate = w.date;
                        }
                    }
                }
            }
        }
        
        Map<String, Object> response = new HashMap<>();
        response.put("exerciseId", exerciseId);
        response.put("oneRepMax", best1RM);
        response.put("date", bestDate);
        sendResponse(exchange, 200, gson.toJson(response));
    }
    
    // ==================== PROGRESS ====================
    
    private void getProgress(HttpExchange exchange, String username, String exerciseId) throws IOException {
        List<Map<String, Object>> progress = storage.getExerciseProgress(username, exerciseId);
        double bestWeight = storage.getBestWeight(username, exerciseId);
        double lastWeight = storage.getLastWeight(username, exerciseId);
        
        Map<String, Object> response = new HashMap<>();
        response.put("history", progress);
        response.put("bestWeight", bestWeight);
        response.put("lastWeight", lastWeight);
        sendResponse(exchange, 200, gson.toJson(response));
    }
    
    // ==================== CUSTOM EXERCISE FOR WORKOUT ====================
    
    private void addCustomExerciseToWorkout(HttpExchange exchange, String username) throws IOException {
        String body = readBody(exchange);
        Map<String, Object> request = gson.fromJson(body, Map.class);
        
        String workoutId = (String) request.get("workoutId");
        String exerciseName = (String) request.get("exerciseName");
        String muscleGroup = (String) request.getOrDefault("muscleGroup", "Other");
        
        Workout workout = storage.getWorkout(username, workoutId);
        if (workout == null) {
            Map<String, Object> error = new HashMap<>();
            error.put("error", "Workout not found");
            sendResponse(exchange, 404, gson.toJson(error));
            return;
        }
        
        storage.addCustomExerciseToWorkout(username, workoutId, exerciseName, muscleGroup);
        
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("message", "Exercise added to workout");
        sendResponse(exchange, 201, gson.toJson(response));
    }
    
    // ==================== CUSTOM EXERCISE FOR ROUTINE ====================
    
    private void addCustomExerciseToRoutine(HttpExchange exchange, String username) throws IOException {
        String body = readBody(exchange);
        Map<String, Object> request = gson.fromJson(body, Map.class);
        
        String routineId = (String) request.get("routineId");
        String exerciseName = (String) request.get("exerciseName");
        String muscleGroup = (String) request.getOrDefault("muscleGroup", "Other");
        
        Routine routine = storage.getRoutine(username, routineId);
        if (routine == null) {
            Map<String, Object> error = new HashMap<>();
            error.put("error", "Routine not found");
            sendResponse(exchange, 404, gson.toJson(error));
            return;
        }
        
        storage.addCustomExerciseToRoutine(username, routineId, exerciseName, muscleGroup);
        
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("message", "Exercise added to routine");
        sendResponse(exchange, 201, gson.toJson(response));
    }
    
    // ==================== ROUTINE ENDPOINTS ====================
    
    private void getRoutines(HttpExchange exchange, String username) throws IOException {
        List<Routine> routines = storage.getRoutines(username);
        sendResponse(exchange, 200, gson.toJson(routines));
    }
    
    private void getRoutine(HttpExchange exchange, String username, String id) throws IOException {
        Routine routine = storage.getRoutine(username, id);
        if (routine != null) {
            sendResponse(exchange, 200, gson.toJson(routine));
        } else {
            Map<String, Object> error = new HashMap<>();
            error.put("error", "Routine not found");
            sendResponse(exchange, 404, gson.toJson(error));
        }
    }
    
    private void createRoutine(HttpExchange exchange, String username) throws IOException {
        String body = readBody(exchange);
        Map<String, Object> request = gson.fromJson(body, Map.class);
        
        Routine routine = new Routine();
        routine.name = (String) request.get("name");
        routine.description = (String) request.getOrDefault("description", "");
        routine.muscleGroup = (String) request.getOrDefault("muscleGroup", "");
        
        storage.saveRoutine(username, routine);
        sendResponse(exchange, 201, gson.toJson(routine));
    }
    
    private void updateRoutine(HttpExchange exchange, String username, String id) throws IOException {
        String body = readBody(exchange);
        Routine updatedRoutine = gson.fromJson(body, Routine.class);
        updatedRoutine.id = id;
        storage.saveRoutine(username, updatedRoutine);
        sendResponse(exchange, 200, gson.toJson(updatedRoutine));
    }
    
    private void deleteRoutine(HttpExchange exchange, String username, String id) throws IOException {
        storage.deleteRoutine(username, id);
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("message", "Routine deleted successfully");
        sendResponse(exchange, 200, gson.toJson(response));
    }
    
    private void addExerciseToRoutine(HttpExchange exchange, String username, String routineId) throws IOException {
        String body = readBody(exchange);
        Map<String, Object> request = gson.fromJson(body, Map.class);
        
        Routine routine = storage.getRoutine(username, routineId);
        if (routine == null) {
            Map<String, Object> error = new HashMap<>();
            error.put("error", "Routine not found");
            sendResponse(exchange, 404, gson.toJson(error));
            return;
        }
        
        RoutineExercise re = new RoutineExercise();
        re.exerciseId = (String) request.get("exerciseId");
        re.exerciseName = (String) request.get("exerciseName");
        re.muscleGroup = (String) request.getOrDefault("muscleGroup", "");
        re.defaultSets = ((Number) request.getOrDefault("defaultSets", 3)).intValue();
        re.defaultReps = ((Number) request.getOrDefault("defaultReps", 10)).intValue();
        re.defaultWeight = ((Number) request.getOrDefault("defaultWeight", 0)).doubleValue();
        re.order = routine.exercises.size();
        re.notes = (String) request.getOrDefault("notes", "");
        
        routine.exercises.add(re);
        storage.saveRoutine(username, routine);
        sendResponse(exchange, 201, gson.toJson(re));
    }
    
    private void removeExerciseFromRoutine(HttpExchange exchange, String username, String routineId, String exerciseId) throws IOException {
        Routine routine = storage.getRoutine(username, routineId);
        if (routine == null) {
            Map<String, Object> error = new HashMap<>();
            error.put("error", "Routine not found");
            sendResponse(exchange, 404, gson.toJson(error));
            return;
        }
        
        routine.exercises.removeIf(e -> e.id.equals(exerciseId));
        for (int i = 0; i < routine.exercises.size(); i++) {
            routine.exercises.get(i).order = i;
        }
        storage.saveRoutine(username, routine);
        
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("message", "Exercise removed from routine successfully");
        sendResponse(exchange, 200, gson.toJson(response));
    }
    
    private void reorderExercise(HttpExchange exchange, String username, String routineId, String exerciseId, String direction) throws IOException {
        storage.reorderRoutineExercise(username, routineId, exerciseId, direction);
        Routine routine = storage.getRoutine(username, routineId);
        sendResponse(exchange, 200, gson.toJson(routine));
    }
    
    private void startRoutineWorkout(HttpExchange exchange, String username) throws IOException {
        String body = readBody(exchange);
        Map<String, Object> request = gson.fromJson(body, Map.class);
        String routineId = (String) request.get("routineId");
        
        Routine routine = storage.getRoutine(username, routineId);
        if (routine == null) {
            Map<String, Object> error = new HashMap<>();
            error.put("error", "Routine not found");
            sendResponse(exchange, 404, gson.toJson(error));
            return;
        }
        
        Workout workout = new Workout();
        workout.id = UUID.randomUUID().toString();
        workout.date = LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME);
        workout.notes = "Routine: " + routine.name;
        workout.sets = new ArrayList<>();
        workout.completed = false;
        
        for (RoutineExercise re : routine.exercises) {
            Exercise exercise = storage.getExercise(username, re.exerciseId);
            if (exercise == null) {
                exercise = new Exercise();
                exercise.id = re.exerciseId;
                exercise.name = re.exerciseName;
                exercise.muscleGroup = re.muscleGroup;
                exercise.youtubeUrl = null;
            }
            
            for (int i = 0; i < 1; i++) {
                com.workout.models.Set set = new com.workout.models.Set();
                set.id = UUID.randomUUID().toString();
                set.reps = 0;
                set.weight = 0;
                set.type = "normal";
                set.completed = false;
                set.exercise = exercise;
                workout.sets.add(set);
            }
        }
        
        storage.saveWorkout(username, workout);
        
        Map<String, Object> response = new HashMap<>();
        response.put("workoutId", workout.id);
        response.put("routineName", routine.name);
        response.put("sets", workout.sets.size());
        sendResponse(exchange, 201, gson.toJson(response));
    }
    
    // ==================== WORKOUT ENDPOINTS ====================
    
    private void getAllWorkouts(HttpExchange exchange, String username) throws IOException {
        List<Workout> workouts = storage.getWorkouts(username);
        sendResponse(exchange, 200, gson.toJson(workouts));
    }
    
    private void getWorkout(HttpExchange exchange, String username, String id) throws IOException {
        Workout workout = storage.getWorkout(username, id);
        if (workout != null) {
            sendResponse(exchange, 200, gson.toJson(workout));
        } else {
            Map<String, Object> error = new HashMap<>();
            error.put("error", "Workout not found");
            sendResponse(exchange, 404, gson.toJson(error));
        }
    }
    
    private void createWorkout(HttpExchange exchange, String username) throws IOException {
        String body = readBody(exchange);
        Map<String, Object> request = gson.fromJson(body, Map.class);
        
        Workout workout = new Workout();
        workout.id = UUID.randomUUID().toString();
        workout.date = LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME);
        workout.notes = (String) request.getOrDefault("notes", "");
        workout.sets = new ArrayList<>();
        workout.completed = false;
        
        storage.saveWorkout(username, workout);
        sendResponse(exchange, 201, gson.toJson(workout));
    }
    
    private void finishWorkout(HttpExchange exchange, String username, String id) throws IOException {
        Workout workout = storage.getWorkout(username, id);
        if (workout != null) {
            workout.completed = true;
            storage.saveWorkout(username, workout);
            sendResponse(exchange, 200, gson.toJson(workout));
        } else {
            Map<String, Object> error = new HashMap<>();
            error.put("error", "Workout not found");
            sendResponse(exchange, 404, gson.toJson(error));
        }
    }
    
    private void deleteWorkout(HttpExchange exchange, String username, String id) throws IOException {
        storage.deleteWorkout(username, id);
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("message", "Workout deleted successfully");
        sendResponse(exchange, 200, gson.toJson(response));
    }
    
    private void addSet(HttpExchange exchange, String username, String workoutId) throws IOException {
        String body = readBody(exchange);
        Map<String, Object> request = gson.fromJson(body, Map.class);
        
        Workout workout = storage.getWorkout(username, workoutId);
        if (workout == null) {
            Map<String, Object> error = new HashMap<>();
            error.put("error", "Workout not found");
            sendResponse(exchange, 404, gson.toJson(error));
            return;
        }
        
        com.workout.models.Set set = new com.workout.models.Set();
        set.id = UUID.randomUUID().toString();
        set.reps = ((Number) request.get("reps")).intValue();
        set.weight = ((Number) request.get("weight")).doubleValue();
        set.type = (String) request.getOrDefault("type", "normal");
        set.completed = false;
        
        Map<String, Object> exerciseMap = (Map<String, Object>) request.get("exercise");
        String exerciseId = (String) exerciseMap.get("id");
        Exercise exercise = storage.getExercise(username, exerciseId);
        if (exercise == null) {
            Map<String, Object> error = new HashMap<>();
            error.put("error", "Exercise not found");
            sendResponse(exchange, 404, gson.toJson(error));
            return;
        }
        set.exercise = exercise;
        
        workout.sets.add(set);
        storage.saveWorkout(username, workout);
        sendResponse(exchange, 201, gson.toJson(set));
    }
    
    private void updateSet(HttpExchange exchange, String username, String workoutId, String setId) throws IOException {
        String body = readBody(exchange);
        com.workout.models.Set updatedSet = gson.fromJson(body, com.workout.models.Set.class);
        
        Workout workout = storage.getWorkout(username, workoutId);
        if (workout == null) {
            Map<String, Object> error = new HashMap<>();
            error.put("error", "Workout not found");
            sendResponse(exchange, 404, gson.toJson(error));
            return;
        }
        
        for (int i = 0; i < workout.sets.size(); i++) {
            if (workout.sets.get(i).id.equals(setId)) {
                workout.sets.set(i, updatedSet);
                storage.saveWorkout(username, workout);
                sendResponse(exchange, 200, gson.toJson(updatedSet));
                return;
            }
        }
        
        Map<String, Object> error = new HashMap<>();
        error.put("error", "Set not found");
        sendResponse(exchange, 404, gson.toJson(error));
    }
    
    private void deleteSet(HttpExchange exchange, String username, String workoutId, String setId) throws IOException {
        Workout workout = storage.getWorkout(username, workoutId);
        if (workout == null) {
            Map<String, Object> error = new HashMap<>();
            error.put("error", "Workout not found");
            sendResponse(exchange, 404, gson.toJson(error));
            return;
        }
        
        boolean removed = workout.sets.removeIf(s -> s.id.equals(setId));
        if (!removed) {
            Map<String, Object> error = new HashMap<>();
            error.put("error", "Set not found");
            sendResponse(exchange, 404, gson.toJson(error));
            return;
        }
        
        storage.saveWorkout(username, workout);
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("message", "Set deleted successfully");
        sendResponse(exchange, 200, gson.toJson(response));
    }
    
    // ==================== EXERCISE ENDPOINTS ====================
    
    private void getAllExercises(HttpExchange exchange, String username) throws IOException {
        List<Exercise> exercises = storage.getExercises(username);
        sendResponse(exchange, 200, gson.toJson(exercises));
    }
    
    private void addExercise(HttpExchange exchange, String username) throws IOException {
        String body = readBody(exchange);
        Exercise exercise = gson.fromJson(body, Exercise.class);
        exercise.id = UUID.randomUUID().toString();
        storage.saveExercise(username, exercise);
        sendResponse(exchange, 201, gson.toJson(exercise));
    }
    
    // ==================== STATS & ANALYTICS ====================
    
    private void getStats(HttpExchange exchange, String username) throws IOException {
        List<Workout> workouts = storage.getWorkouts(username);
        Map<String, Object> stats = new HashMap<>();
        
        int totalWorkouts = 0;
        double totalVolume = 0;
        double bestLift = 0;
        int streak = 0;
        
        for (Workout w : workouts) {
            if (w.completed) {
                totalWorkouts++;
                for (com.workout.models.Set s : w.sets) {
                    if (s.completed) {
                        totalVolume += s.reps * s.weight;
                        if (s.weight > bestLift) bestLift = s.weight;
                    }
                }
            }
        }
        
        if (!workouts.isEmpty()) {
            List<String> dates = workouts.stream()
                .filter(w -> w.completed)
                .map(w -> w.date.substring(0, 10))
                .distinct()
                .sorted(Collections.reverseOrder())
                .collect(Collectors.toList());
            
            if (!dates.isEmpty()) {
                streak = 1;
                for (int i = 1; i < dates.size(); i++) {
                    streak++;
                }
            }
        }
        
        stats.put("totalWorkouts", totalWorkouts);
        stats.put("totalVolume", totalVolume);
        stats.put("bestLift", bestLift);
        stats.put("streak", streak);
        sendResponse(exchange, 200, gson.toJson(stats));
    }
    
    private void getVolumeData(HttpExchange exchange, String username) throws IOException {
        List<Workout> workouts = storage.getWorkouts(username);
        Map<String, Double> volumeByDay = new LinkedHashMap<>();
        
        for (int i = 6; i >= 0; i--) {
            String day = LocalDateTime.now().minusDays(i).format(DateTimeFormatter.ISO_LOCAL_DATE);
            volumeByDay.put(day, 0.0);
        }
        
        for (Workout w : workouts) {
            if (w.completed) {
                String date = w.date.substring(0, 10);
                if (volumeByDay.containsKey(date)) {
                    double volume = w.sets.stream()
                        .filter(s -> s.completed)
                        .mapToDouble(s -> s.reps * s.weight)
                        .sum();
                    volumeByDay.put(date, volumeByDay.get(date) + volume);
                }
            }
        }
        
        sendResponse(exchange, 200, gson.toJson(volumeByDay));
    }
    
    // ==================== UTILITY ====================
    
    private String readBody(HttpExchange exchange) throws IOException {
        InputStreamReader isr = new InputStreamReader(exchange.getRequestBody(), StandardCharsets.UTF_8);
        BufferedReader br = new BufferedReader(isr);
        return br.lines().collect(Collectors.joining());
    }
    
    private void sendResponse(HttpExchange exchange, int status, String response) throws IOException {
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, response.getBytes().length);
        OutputStream os = exchange.getResponseBody();
        os.write(response.getBytes());
        os.close();
    }
}