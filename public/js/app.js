// ==================== STATE ====================
let sessionId = localStorage.getItem('sessionId');
let currentUser = null;
let currentWorkoutId = null;
let volumeChart = null;
let pendingUsername = null;
let currentRoutineId = null;
let workoutTimerInterval = null;
let workoutSeconds = 0;
let allExercises = [];
let currentFilter = 'all';
let resetUsername = null;

// ==================== API HELPERS ====================

async function apiRequest(endpoint, options = {}) {
    const headers = {
        'Content-Type': 'application/json',
    };
    
    if (sessionId) {
        headers['X-Session-Id'] = sessionId;
    }
    
    const response = await fetch(`/api${endpoint}`, {
        headers: headers,
        ...options,
        body: options.body ? JSON.stringify(options.body) : undefined
    });
    
    if (!response.ok) {
        const error = await response.text();
        throw new Error(error || 'API request failed');
    }
    
    return response.json();
}

// ==================== AUTHENTICATION ====================

function showRegister() {
    document.getElementById('loginForm').style.display = 'none';
    document.getElementById('registerForm').style.display = 'block';
    document.getElementById('otpForm').style.display = 'none';
    document.getElementById('forgotPasswordForm').style.display = 'none';
    document.getElementById('resetOtpForm').style.display = 'none';
    document.getElementById('resetPasswordForm').style.display = 'none';
}

function showLogin() {
    document.getElementById('loginForm').style.display = 'block';
    document.getElementById('registerForm').style.display = 'none';
    document.getElementById('otpForm').style.display = 'none';
    document.getElementById('forgotPasswordForm').style.display = 'none';
    document.getElementById('resetOtpForm').style.display = 'none';
    document.getElementById('resetPasswordForm').style.display = 'none';
}

async function handleRegister() {
    const username = document.getElementById('registerUsername').value.trim();
    const email = document.getElementById('registerEmail').value.trim();
    const password = document.getElementById('registerPassword').value;
    const phone = document.getElementById('registerPhone').value.trim();
    
    if (!username || username.length < 3) {
        alert('Username must be at least 3 characters');
        return;
    }
    
    if (!password || password.length < 6) {
        alert('Password must be at least 6 characters');
        return;
    }
    
    try {
        const result = await apiRequest('/register', {
            method: 'POST',
            body: { username, password, email, phoneNumber: phone }
        });
        
        if (result.success) {
            alert('✅ Account created successfully! Please login.');
            showLogin();
            document.getElementById('loginUsername').value = username;
        }
    } catch (error) {
        alert('❌ Registration failed: ' + error.message);
    }
}

async function handleLogin() {
    const username = document.getElementById('loginUsername').value.trim();
    const password = document.getElementById('loginPassword').value;
    
    if (!username || !password) {
        alert('Username and password are required!');
        return;
    }
    
    try {
        const result = await apiRequest('/login', {
            method: 'POST',
            body: { username, password }
        });
        
        if (result.requiresOtp) {
            pendingUsername = username;
            document.getElementById('loginForm').style.display = 'none';
            document.getElementById('otpForm').style.display = 'block';
            alert('📱 OTP sent to your email/phone!\nCheck the console for the code.');
            console.log('📧 OTP sent to:', username);
            return;
        }
        
        if (result.success) {
            sessionId = result.sessionId;
            localStorage.setItem('sessionId', sessionId);
            currentUser = result.username;
            showMainApp();
        }
    } catch (error) {
        alert('❌ Login failed: ' + error.message);
    }
}

async function handleOtpVerification() {
    const code = document.getElementById('otpInput').value.trim();
    
    if (!code || code.length !== 6) {
        alert('Please enter a valid 6-digit OTP');
        return;
    }
    
    try {
        const result = await apiRequest('/verify-otp', {
            method: 'POST',
            body: { username: pendingUsername, code }
        });
        
        if (result.success) {
            sessionId = result.sessionId;
            localStorage.setItem('sessionId', sessionId);
            currentUser = result.username;
            showMainApp();
        }
    } catch (error) {
        alert('❌ OTP verification failed: ' + error.message);
    }
}

function resendOtp() {
    alert('📱 Resending OTP...');
    console.log('📧 Resending OTP for:', pendingUsername);
}

async function handleLogout() {
    if (!confirm('Are you sure you want to logout?')) return;
    
    try {
        await apiRequest('/logout', {
            method: 'POST',
            body: { sessionId }
        });
    } catch (error) {
        console.error('Logout error:', error);
    }
    
    sessionId = null;
    localStorage.removeItem('sessionId');
    currentUser = null;
    showLoginScreen();
    alert('👋 Logged out successfully!');
}

function showMainApp() {
    document.getElementById('loginScreen').style.display = 'none';
    document.getElementById('mainApp').style.display = 'block';
    document.getElementById('usernameDisplay').textContent = currentUser;
    document.getElementById('profileUsername').textContent = currentUser;
    initializeApp();
}

function showLoginScreen() {
    document.getElementById('loginScreen').style.display = 'block';
    document.getElementById('mainApp').style.display = 'none';
    document.getElementById('loginForm').style.display = 'block';
    document.getElementById('registerForm').style.display = 'none';
    document.getElementById('otpForm').style.display = 'none';
    document.getElementById('forgotPasswordForm').style.display = 'none';
    document.getElementById('resetOtpForm').style.display = 'none';
    document.getElementById('resetPasswordForm').style.display = 'none';
}

async function checkExistingSession() {
    if (!sessionId) return false;
    
    try {
        const result = await apiRequest('/check-session', {
            method: 'POST',
            body: { sessionId }
        });
        
        if (result.valid) {
            currentUser = result.username;
            showMainApp();
            return true;
        }
    } catch (error) {
        console.error('Session check failed:', error);
    }
    
    sessionId = null;
    localStorage.removeItem('sessionId');
    return false;
}

// ==================== FORGOT PASSWORD ====================

function showForgotPassword() {
    document.getElementById('loginForm').style.display = 'none';
    document.getElementById('registerForm').style.display = 'none';
    document.getElementById('otpForm').style.display = 'none';
    document.getElementById('forgotPasswordForm').style.display = 'block';
    document.getElementById('resetOtpForm').style.display = 'none';
    document.getElementById('resetPasswordForm').style.display = 'none';
}

async function handleForgotPassword() {
    const identifier = document.getElementById('resetIdentifier').value.trim();
    
    if (!identifier) {
        alert('Please enter your phone number or email');
        return;
    }
    
    try {
        const result = await apiRequest('/forgot-password', {
            method: 'POST',
            body: { identifier }
        });
        
        if (result.success) {
            resetUsername = result.username;
            document.getElementById('forgotPasswordForm').style.display = 'none';
            document.getElementById('resetOtpForm').style.display = 'block';
            alert('📱 OTP sent to your phone/email!\nCheck the console for the code.');
            console.log('📱 Reset OTP for:', result.username);
        }
    } catch (error) {
        alert('❌ Failed to send OTP: ' + error.message);
    }
}

async function handleVerifyResetOtp() {
    const code = document.getElementById('resetOtpInput').value.trim();
    
    if (!code || code.length !== 6) {
        alert('Please enter a valid 6-digit OTP');
        return;
    }
    
    try {
        const result = await apiRequest('/verify-reset-otp', {
            method: 'POST',
            body: { username: resetUsername, code }
        });
        
        if (result.success) {
            document.getElementById('resetOtpForm').style.display = 'none';
            document.getElementById('resetPasswordForm').style.display = 'block';
            alert('✅ OTP verified! Set your new password.');
        }
    } catch (error) {
        alert('❌ Invalid or expired OTP: ' + error.message);
    }
}

async function handleResetPassword() {
    const newPassword = document.getElementById('resetNewPassword').value;
    const confirmPassword = document.getElementById('resetConfirmPassword').value;
    
    if (!newPassword || newPassword.length < 6) {
        alert('Password must be at least 6 characters');
        return;
    }
    
    if (newPassword !== confirmPassword) {
        alert('Passwords do not match');
        return;
    }
    
    try {
        const result = await apiRequest('/reset-password', {
            method: 'POST',
            body: { 
                username: resetUsername, 
                newPassword, 
                confirmPassword 
            }
        });
        
        if (result.success) {
            alert('✅ Password reset successfully! Please login.');
            resetUsername = null;
            document.getElementById('resetPasswordForm').style.display = 'none';
            showLogin();
        }
    } catch (error) {
        alert('❌ Failed to reset password: ' + error.message);
    }
}

// ==================== THEME ====================

function toggleTheme() {
    document.body.classList.toggle('dark-theme');
    const btn = document.querySelector('.theme-toggle');
    btn.textContent = document.body.classList.contains('dark-theme') ? '☀️' : '🌙';
    localStorage.setItem('theme', document.body.classList.contains('dark-theme') ? 'dark' : 'light');
}

// ==================== PAGE NAVIGATION ====================

function showPage(page) {
    // Hide all pages
    document.querySelectorAll('.page-content').forEach(p => p.classList.remove('active'));
    // Show selected page
    document.getElementById(`page-${page}`).classList.add('active');
    // Update nav buttons
    document.querySelectorAll('.nav-btn').forEach(b => b.classList.remove('active'));
    document.querySelector(`.nav-btn[data-page="${page}"]`).classList.add('active');
}

// ==================== INITIALIZATION ====================

document.addEventListener('DOMContentLoaded', () => {
    if (localStorage.getItem('theme') === 'dark') {
        document.body.classList.add('dark-theme');
        document.querySelector('.theme-toggle').textContent = '☀️';
    }
    
    if (!checkExistingSession()) {
        showLoginScreen();
    }
    
    document.getElementById('routineForm').addEventListener('submit', createRoutine);
    document.getElementById('customExerciseForm').addEventListener('submit', handleCustomExerciseSubmit);
    document.getElementById('customRoutineExerciseForm').addEventListener('submit', handleCustomRoutineExerciseSubmit);
    document.getElementById('addExerciseToRoutineForm').addEventListener('submit', handleAddExerciseToRoutineSubmit);
});

async function initializeApp() {
    await loadExercises();
    await loadStats();
    await loadVolumeChart();
    await loadWorkoutHistory();
    await loadRoutines();
    await checkActiveWorkout();
    await loadRecentWorkouts();
    updateProfile();
}

// ==================== EXERCISE LIBRARY ====================

async function loadExercises() {
    try {
        allExercises = await apiRequest('/exercises');
        renderExercises(allExercises);
        populateRoutineExerciseSelect(allExercises);
    } catch (error) {
        console.error('Error loading exercises:', error);
    }
}

function renderExercises(exercises) {
    const container = document.getElementById('exercises');
    if (!exercises || exercises.length === 0) {
        container.innerHTML = '<p class="empty-state">No exercises in library</p>';
        return;
    }
    container.innerHTML = exercises.map(ex => `
        <div class="exercise-card" data-name="${ex.name.toLowerCase()}" data-muscle="${ex.muscleGroup.toLowerCase()}">
            <strong>${ex.name}</strong>
            <small>${ex.muscleGroup}</small>
            ${ex.youtubeUrl ? `<button onclick="openYoutubeVideo('${ex.youtubeUrl}', '${ex.name}')" class="video-btn" title="Watch form guide">▶️</button>` : ''}
        </div>
    `).join('');
}

function filterExercises() {
    const search = document.getElementById('exerciseSearch').value.toLowerCase();
    const cards = document.querySelectorAll('.exercise-card');
    cards.forEach(card => {
        const name = card.dataset.name;
        const muscle = card.dataset.muscle;
        const matchesSearch = name.includes(search);
        const matchesFilter = currentFilter === 'all' || muscle === currentFilter;
        card.style.display = (matchesSearch && matchesFilter) ? '' : 'none';
    });
}

function filterByMuscle(muscle) {
    currentFilter = muscle;
    document.querySelectorAll('.filter-btn').forEach(b => b.classList.remove('active'));
    document.querySelector(`.filter-btn[onclick="filterByMuscle('${muscle}')"]`).classList.add('active');
    filterExercises();
}

function populateRoutineExerciseSelect(exercises) {
    const select = document.getElementById('routineExerciseSelect');
    if (!select) return;
    select.innerHTML = exercises.map(ex => 
        `<option value="${ex.id}|${ex.name}|${ex.muscleGroup}">${ex.name} (${ex.muscleGroup})</option>`
    ).join('');
}

// ==================== YOUTUBE VIDEO ====================

function openYoutubeVideo(url, exerciseName) {
    const modal = document.getElementById('youtubeModal');
    const iframe = document.getElementById('youtubeIframe');
    const title = modal.querySelector('h2');
    
    title.textContent = `📹 ${exerciseName} - Form Guide`;
    
    let videoId = url;
    if (url.includes('watch?v=')) {
        videoId = url.split('watch?v=')[1].split('&')[0];
    } else if (url.includes('youtu.be/')) {
        videoId = url.split('youtu.be/')[1].split('?')[0];
    }
    
    iframe.src = `https://www.youtube.com/embed/${videoId}`;
    modal.style.display = 'block';
}

// ==================== WORKOUTS ====================

async function startQuickWorkout() {
    try {
        const workout = await apiRequest('/workouts', {
            method: 'POST',
            body: { notes: 'Quick workout' }
        });
        currentWorkoutId = workout.id;
        startWorkoutTimer();
        await loadCurrentWorkout();
        showPage('workout');
        alert('🏋️ Workout started!');
    } catch (error) {
        alert('Failed to start workout: ' + error.message);
    }
}

function startWorkoutTimer() {
    workoutSeconds = 0;
    if (workoutTimerInterval) clearInterval(workoutTimerInterval);
    workoutTimerInterval = setInterval(() => {
        workoutSeconds++;
        const durationEl = document.getElementById('workoutDuration');
        if (durationEl) {
            durationEl.textContent = formatTime(workoutSeconds);
        }
    }, 1000);
}

function formatTime(seconds) {
    const mins = Math.floor(seconds / 60);
    const secs = seconds % 60;
    return `${mins}m ${secs}s`;
}

async function checkActiveWorkout() {
    try {
        const workouts = await apiRequest('/workouts');
        const active = workouts.find(w => !w.completed);
        if (active) {
            currentWorkoutId = active.id;
            startWorkoutTimer();
            await loadCurrentWorkout();
        }
    } catch (error) {
        console.error('Error checking active workout:', error);
    }
}

// ==================== PREVIOUS WEIGHT ====================

async function getPreviousWeight(exerciseId) {
    try {
        const result = await apiRequest(`/previous-weight?exerciseId=${exerciseId}`);
        return result;
    } catch (error) {
        console.error('Error fetching previous weight:', error);
        return null;
    }
}

// ==================== LOAD CURRENT WORKOUT ====================

async function loadCurrentWorkout() {
    if (!currentWorkoutId) {
        document.getElementById('currentWorkout').innerHTML = 
            '<p class="empty-state">No active workout. Start one!</p>';
        document.getElementById('workoutHeader').style.display = 'none';
        return;
    }
    
    try {
        const workout = await apiRequest(`/workouts/${currentWorkoutId}`);
        document.getElementById('workoutHeader').style.display = 'block';
        renderCurrentWorkout(workout);
        updateWorkoutStats(workout);
    } catch (error) {
        console.error('Error loading workout:', error);
    }
}

function updateWorkoutStats(workout) {
    let totalVolume = 0;
    let setCount = 0;
    
    if (workout.sets) {
        workout.sets.forEach(s => {
            if (s.completed) {
                totalVolume += s.reps * s.weight;
                setCount++;
            }
        });
    }
    
    document.getElementById('workoutVolume').textContent = totalVolume.toFixed(1) + ' kg';
    document.getElementById('workoutSetCount').textContent = setCount;
}

// ==================== RENDER CURRENT WORKOUT ====================

async function renderCurrentWorkout(workout) {
    const container = document.getElementById('currentWorkout');
    
    if (!workout.sets || workout.sets.length === 0) {
        container.innerHTML = `
            <div class="empty-state">
                <p>No exercises yet. Add your first exercise!</p>
                <button onclick="openAddExerciseModal()" class="btn-primary" style="margin-top:15px;">+ Add Exercise</button>
            </div>
        `;
        return;
    }
    
    const exerciseMap = {};
    for (const s of workout.sets) {
        const key = s.exercise.id;
        if (!exerciseMap[key]) {
            exerciseMap[key] = {
                exercise: s.exercise,
                sets: []
            };
            const prevData = await getPreviousWeight(s.exercise.id);
            exerciseMap[key].prevWeight = prevData ? prevData.lastWeight : 0;
            exerciseMap[key].prevReps = prevData ? prevData.lastReps : 0;
            exerciseMap[key].prevDate = prevData ? prevData.lastDate : null;
        }
        exerciseMap[key].sets.push(s);
    }
    
    let html = '';
    Object.values(exerciseMap).forEach(group => {
        const ex = group.exercise;
        
        let prevDisplay = '';
        if (group.prevWeight > 0) {
            prevDisplay = `<span class="prev-weight">Previous: ${group.prevWeight}kg × ${group.prevReps} reps</span>`;
        } else {
            prevDisplay = `<span class="prev-weight">No previous data</span>`;
        }
        
        html += `
            <div class="exercise-log-section">
                <div class="exercise-log-title">
                    <h4>${ex.name}</h4>
                    <span>${group.sets.length} sets</span>
                </div>
                ${prevDisplay}
                <div class="set-list">
                    <div class="set-row-header">
                        <span>SET</span>
                        <span>KG</span>
                        <span>REPS</span>
                        <span></span>
                    </div>
                    ${group.sets.map((s, index) => `
                        <div class="set-row ${s.completed ? 'completed' : ''}" data-set-id="${s.id}">
                            <span class="set-number">${index + 1}</span>
                            <input type="number" class="set-weight" value="${s.weight || 0}" step="0.5" min="0" placeholder="kg">
                            <input type="number" class="set-reps" value="${s.reps || 0}" min="0" placeholder="reps">
                            <button onclick="toggleSetComplete('${s.id}')" class="set-check-btn ${s.completed ? 'checked' : ''}">
                                ${s.completed ? '✅' : '⬜'}
                            </button>
                        </div>
                    `).join('')}
                </div>
                <button onclick="addSetToExercise('${ex.id}')" class="btn-secondary add-set-btn">+ Add Set</button>
            </div>
        `;
    });
    
    html += `
        <div class="workout-actions">
            <button onclick="openAddExerciseModal()" class="btn-primary">+ Add Exercise</button>
            <button onclick="finishWorkout()" class="btn-success">✅ Finish Workout</button>
        </div>
    `;
    
    container.innerHTML = html;
    
    document.querySelectorAll('.set-row').forEach(row => {
        const setId = row.dataset.setId;
        const weightInput = row.querySelector('.set-weight');
        const repsInput = row.querySelector('.set-reps');
        
        weightInput.addEventListener('change', () => {
            updateSetData(setId, 'weight', parseFloat(weightInput.value) || 0);
        });
        repsInput.addEventListener('change', () => {
            updateSetData(setId, 'reps', parseInt(repsInput.value) || 0);
        });
    });
}

// ==================== CUSTOM EXERCISE TO WORKOUT ====================

function openAddExerciseModal() {
    if (!currentWorkoutId) {
        alert('Please start a workout first!');
        return;
    }
    document.getElementById('customExerciseModal').style.display = 'block';
    document.getElementById('customExerciseName').focus();
}

async function handleCustomExerciseSubmit(e) {
    e.preventDefault();
    
    const exerciseName = document.getElementById('customExerciseName').value.trim();
    const muscleGroup = document.getElementById('customMuscleGroup').value;
    
    if (!exerciseName) {
        alert('Please enter an exercise name');
        return;
    }
    
    try {
        await apiRequest('/workouts/custom-exercise', {
            method: 'POST',
            body: { 
                workoutId: currentWorkoutId, 
                exerciseName, 
                muscleGroup 
            }
        });
        
        closeModal('customExerciseModal');
        document.getElementById('customExerciseForm').reset();
        await loadCurrentWorkout();
    } catch (error) {
        alert('Failed to add exercise: ' + error.message);
    }
}

// ==================== CUSTOM EXERCISE TO ROUTINE ====================

function openAddCustomRoutineExercise(routineId) {
    currentRoutineId = routineId;
    document.getElementById('customRoutineExerciseModal').style.display = 'block';
    document.getElementById('customRoutineExerciseName').focus();
}

async function handleCustomRoutineExerciseSubmit(e) {
    e.preventDefault();
    
    if (!currentRoutineId) {
        alert('No routine selected');
        return;
    }
    
    const exerciseName = document.getElementById('customRoutineExerciseName').value.trim();
    const muscleGroup = document.getElementById('customRoutineMuscleGroup').value;
    
    if (!exerciseName) {
        alert('Please enter an exercise name');
        return;
    }
    
    try {
        await apiRequest('/routines/custom-exercise', {
            method: 'POST',
            body: { 
                routineId: currentRoutineId, 
                exerciseName, 
                muscleGroup 
            }
        });
        
        closeModal('customRoutineExerciseModal');
        document.getElementById('customRoutineExerciseForm').reset();
        await viewRoutine(currentRoutineId);
        await loadRoutines();
        alert('✅ Exercise added to routine successfully!');
    } catch (error) {
        alert('Failed to add exercise: ' + error.message);
    }
}

// ==================== SET MANAGEMENT ====================

async function addSetToExercise(exerciseId) {
    if (!currentWorkoutId) return;
    
    try {
        const workout = await apiRequest(`/workouts/${currentWorkoutId}`);
        const set = workout.sets.find(s => s.exercise.id === exerciseId);
        if (!set) return;
        
        const setData = {
            reps: 0,
            weight: 0,
            type: 'normal',
            exercise: { id: set.exercise.id }
        };
        
        await apiRequest(`/workouts/${currentWorkoutId}/sets`, {
            method: 'POST',
            body: setData
        });
        
        await loadCurrentWorkout();
    } catch (error) {
        alert('Failed to add set: ' + error.message);
    }
}

async function updateSetData(setId, field, value) {
    if (!currentWorkoutId) return;
    
    try {
        const workout = await apiRequest(`/workouts/${currentWorkoutId}`);
        const set = workout.sets.find(s => s.id === setId);
        if (!set) return;
        
        set[field] = value;
        
        await apiRequest(`/workouts/${currentWorkoutId}/sets/${setId}`, {
            method: 'PUT',
            body: set
        });
        
        updateWorkoutStats(workout);
    } catch (error) {
        console.error('Failed to update set:', error);
    }
}

async function toggleSetComplete(setId) {
    if (!currentWorkoutId) return;
    
    try {
        const workout = await apiRequest(`/workouts/${currentWorkoutId}`);
        const set = workout.sets.find(s => s.id === setId);
        if (!set) return;
        
        set.completed = !set.completed;
        
        await apiRequest(`/workouts/${currentWorkoutId}/sets/${setId}`, {
            method: 'PUT',
            body: set
        });
        
        await loadCurrentWorkout();
    } catch (error) {
        alert('Failed to update set: ' + error.message);
    }
}

// ==================== FINISH WORKOUT ====================

async function finishWorkout() {
    if (!currentWorkoutId) return;
    if (!confirm('Finish this workout?')) return;
    
    try {
        if (workoutTimerInterval) {
            clearInterval(workoutTimerInterval);
            workoutTimerInterval = null;
        }
        
        await apiRequest(`/workouts/${currentWorkoutId}/finish`, {
            method: 'PUT'
        });
        currentWorkoutId = null;
        document.getElementById('workoutHeader').style.display = 'none';
        await loadCurrentWorkout();
        await loadStats();
        await loadVolumeChart();
        await loadWorkoutHistory();
        await loadRecentWorkouts();
        updateProfile();
        alert('🎉 Workout finished! Great job!');
    } catch (error) {
        alert('Failed to finish workout: ' + error.message);
    }
}

// ==================== STATS ====================

async function loadStats() {
    try {
        const stats = await apiRequest('/stats');
        document.getElementById('totalWorkouts').textContent = stats.totalWorkouts || 0;
        document.getElementById('totalVolume').textContent = (stats.totalVolume || 0).toFixed(1) + ' kg';
        document.getElementById('bestLift').textContent = (stats.bestLift || 0).toFixed(1) + ' kg';
        document.getElementById('streak').textContent = (stats.streak || 0) + ' days';
    } catch (error) {
        console.error('Error loading stats:', error);
    }
}

// ==================== CHARTS ====================

async function loadVolumeChart() {
    try {
        const data = await apiRequest('/analytics/volume');
        const ctx = document.getElementById('volumeChart').getContext('2d');
        
        if (volumeChart) volumeChart.destroy();
        
        const labels = Object.keys(data);
        const values = Object.values(data);
        
        volumeChart = new Chart(ctx, {
            type: 'bar',
            data: {
                labels: labels.map(d => new Date(d).toLocaleDateString('en', { weekday: 'short' })),
                datasets: [{
                    label: 'Volume (kg)',
                    data: values,
                    backgroundColor: 'rgba(108, 92, 231, 0.6)',
                    borderColor: 'rgba(108, 92, 231, 1)',
                    borderWidth: 2
                }]
            },
            options: {
                responsive: true,
                plugins: {
                    legend: { display: false }
                },
                scales: {
                    y: { beginAtZero: true }
                }
            }
        });
    } catch (error) {
        console.error('Error loading chart:', error);
    }
}

// ==================== RECENT WORKOUTS (HOME PAGE) ====================

async function loadRecentWorkouts() {
    try {
        const workouts = await apiRequest('/workouts');
        renderRecentWorkouts(workouts);
    } catch (error) {
        console.error('Error loading recent workouts:', error);
    }
}

function renderRecentWorkouts(workouts) {
    const container = document.getElementById('recentWorkouts');
    
    if (!workouts || workouts.length === 0) {
        container.innerHTML = '<p class="empty-state">No workouts recorded yet.</p>';
        return;
    }
    
    const recent = workouts.filter(w => w.completed).slice(-5).reverse();
    
    container.innerHTML = recent.map(w => {
        const totalSets = w.sets ? w.sets.length : 0;
        const totalVolume = w.sets ? 
            w.sets.reduce((sum, s) => sum + (s.reps * s.weight), 0) : 0;
        const exercises = w.sets ? 
            [...new Set(w.sets.map(s => s.exercise.name))].join(', ') : '';
        
        return `
            <div class="history-item" onclick="viewWorkoutDetail('${w.id}')">
                <div class="history-header">
                    <strong>📅 ${new Date(w.date).toLocaleDateString()} ${new Date(w.date).toLocaleTimeString()}</strong>
                    <span class="history-badge">${totalSets} sets</span>
                </div>
                <div class="history-details">
                    <span>⏱️ ${w.duration || 0} min</span>
                    <span>📊 ${totalVolume.toFixed(1)} kg</span>
                </div>
                <div class="history-exercises">${exercises}</div>
            </div>
        `;
    }).join('');
}

// ==================== WORKOUT HISTORY (PROFILE PAGE) ====================

async function loadWorkoutHistory() {
    try {
        const workouts = await apiRequest('/workouts');
        renderHistory(workouts);
    } catch (error) {
        console.error('Error loading history:', error);
    }
}

function renderHistory(workouts) {
    const container = document.getElementById('workoutHistory');
    
    if (!workouts || workouts.length === 0) {
        container.innerHTML = '<p class="empty-state">No workouts recorded yet.</p>';
        return;
    }
    
    const sorted = workouts.filter(w => w.completed).reverse();
    
    container.innerHTML = sorted.map(w => {
        const totalSets = w.sets ? w.sets.length : 0;
        const totalVolume = w.sets ? 
            w.sets.reduce((sum, s) => sum + (s.reps * s.weight), 0) : 0;
        const exercises = w.sets ? 
            [...new Set(w.sets.map(s => s.exercise.name))].join(', ') : '';
        
        return `
            <div class="history-item" onclick="viewWorkoutDetail('${w.id}')">
                <div class="history-header">
                    <strong>📅 ${new Date(w.date).toLocaleDateString()} ${new Date(w.date).toLocaleTimeString()}</strong>
                    <span class="history-badge">${totalSets} sets</span>
                </div>
                <div class="history-details">
                    <span>⏱️ ${w.duration || 0} min</span>
                    <span>📊 ${totalVolume.toFixed(1)} kg</span>
                </div>
                <div class="history-exercises">${exercises}</div>
            </div>
        `;
    }).join('');
}

// ==================== WORKOUT DETAIL MODAL ====================

async function viewWorkoutDetail(workoutId) {
    try {
        const workout = await apiRequest(`/workouts/${workoutId}`);
        
        const container = document.getElementById('workoutDetailContent');
        
        let exercisesHtml = '';
        const exerciseMap = {};
        workout.sets.forEach(s => {
            if (!exerciseMap[s.exercise.id]) {
                exerciseMap[s.exercise.id] = {
                    name: s.exercise.name,
                    sets: []
                };
            }
            exerciseMap[s.exercise.id].sets.push(s);
        });
        
        Object.values(exerciseMap).forEach(ex => {
            exercisesHtml += `
                <div class="workout-detail-exercise">
                    <h4>🏋️ ${ex.name}</h4>
                    ${ex.sets.map((s, i) => `
                        <div class="detail-set">
                            <span>Set ${i + 1}</span>
                            <span><strong>${s.weight} kg</strong> × <strong>${s.reps}</strong> reps</span>
                            ${s.completed ? '✅' : '⬜'}
                        </div>
                    `).join('')}
                </div>
            `;
        });
        
        const totalVolume = workout.sets ? 
            workout.sets.reduce((sum, s) => sum + (s.reps * s.weight), 0) : 0;
        
        container.innerHTML = `
            <div class="workout-detail-header">
                <h3>${new Date(workout.date).toLocaleDateString()} ${new Date(workout.date).toLocaleTimeString()}</h3>
                <p>⏱️ ${workout.duration || 0} min · 📊 ${totalVolume.toFixed(1)} kg · 📝 ${workout.sets ? workout.sets.length : 0} sets</p>
            </div>
            ${exercisesHtml}
        `;
        
        document.getElementById('workoutDetailModal').style.display = 'block';
    } catch (error) {
        alert('Failed to load workout detail: ' + error.message);
    }
}

// ==================== PROFILE ====================

function updateProfile() {
    document.getElementById('profileUsername').textContent = currentUser || 'User';
    document.getElementById('profileMemberSince').textContent = `Member since: ${new Date().getFullYear()}`;
    
    apiRequest('/stats').then(stats => {
        if (stats) {
            document.getElementById('profileWorkouts').textContent = stats.totalWorkouts || 0;
            document.getElementById('profileVolume').textContent = (stats.totalVolume || 0).toFixed(1);
        }
    }).catch(() => {});
}

// ==================== ROUTINES ====================

async function loadRoutines() {
    try {
        const routines = await apiRequest('/routines');
        renderRoutines(routines);
    } catch (error) {
        console.error('Error loading routines:', error);
    }
}

function renderRoutines(routines) {
    const container = document.getElementById('routinesList');
    
    if (!routines || routines.length === 0) {
        container.innerHTML = `
            <div class="empty-state" style="padding: 30px 0;">
                <p>No routines yet. Create your first routine!</p>
            </div>
        `;
        return;
    }
    
    container.innerHTML = routines.map(r => {
        const exerciseNames = r.exercises.map(e => e.exerciseName).join(', ');
        return `
            <div class="routine-card">
                <div class="routine-card-header">
                    <h3>${r.name}</h3>
                    <span class="routine-muscle-tag">${r.muscleGroup || 'General'}</span>
                </div>
                <p class="routine-exercises-preview">${exerciseNames || 'No exercises yet'}</p>
                <div class="routine-card-actions">
                    <button onclick="startRoutine('${r.id}')" class="btn-start">▶ Start</button>
                    <button onclick="viewRoutine('${r.id}')" class="btn-edit">👁️ View</button>
                    <button onclick="openAddCustomRoutineExercise('${r.id}')" class="btn-add-exercise">+ Exercise</button>
                    <button onclick="deleteRoutine('${r.id}')" class="btn-delete">🗑️</button>
                </div>
            </div>
        `;
    }).join('');
}

function showCreateRoutine() {
    document.getElementById('routineModal').style.display = 'block';
}

async function createRoutine(e) {
    e.preventDefault();
    
    const name = document.getElementById('routineName').value;
    const muscleGroup = document.getElementById('routineMuscleGroup').value;
    const description = document.getElementById('routineDescription').value;
    
    try {
        await apiRequest('/routines', {
            method: 'POST',
            body: { name, description, muscleGroup }
        });
        closeModal('routineModal');
        document.getElementById('routineForm').reset();
        await loadRoutines();
        alert('✅ Routine created successfully!');
    } catch (error) {
        alert('Failed to create routine: ' + error.message);
    }
}

async function viewRoutine(routineId) {
    try {
        const routine = await apiRequest(`/routines/${routineId}`);
        currentRoutineId = routineId;
        
        const container = document.getElementById('routineViewContent');
        container.innerHTML = `
            <div class="routine-name">${routine.name}</div>
            <div class="routine-meta">
                <span>${routine.muscleGroup || 'General'}</span>
                ${routine.description ? ` · ${routine.description}` : ''}
                <span style="float:right;">${routine.exercises.length} exercises</span>
            </div>
            <h4 style="margin: 15px 0 10px;">Exercises</h4>
            ${routine.exercises.map((ex, index) => `
                <div class="routine-exercise-item">
                    <div class="routine-exercise-info">
                        <h4>${index + 1}. ${ex.exerciseName}</h4>
                        <small>${ex.defaultSets} sets × ${ex.defaultReps} reps @ ${ex.defaultWeight}kg</small>
                        ${ex.notes ? `<br><small style="color: rgba(255,255,255,0.4);">${ex.notes}</small>` : ''}
                    </div>
                    <div class="routine-exercise-actions">
                        <button onclick="reorderExercise('${routine.id}', '${ex.id}', 'up')" class="btn-reorder" title="Move up">↑</button>
                        <button onclick="reorderExercise('${routine.id}', '${ex.id}', 'down')" class="btn-reorder" title="Move down">↓</button>
                        <button onclick="removeExerciseFromRoutine('${routine.id}', '${ex.id}')" class="btn-remove-exercise" title="Remove">✕</button>
                    </div>
                </div>
            `).join('')}
            <div style="margin-top: 15px; display: flex; gap: 10px; flex-wrap: wrap;">
                <button onclick="openAddCustomRoutineExercise('${routine.id}')" class="btn-primary">+ Add Exercise</button>
                <button onclick="startRoutine('${routine.id}')" class="btn-success">▶ Start Routine</button>
            </div>
        `;
        
        document.getElementById('viewRoutineModal').style.display = 'block';
    } catch (error) {
        alert('Failed to load routine: ' + error.message);
    }
}

async function deleteRoutine(routineId) {
    if (!confirm('Delete this routine?')) return;
    
    try {
        await apiRequest(`/routines/${routineId}`, {
            method: 'DELETE'
        });
        await loadRoutines();
        alert('✅ Routine deleted successfully!');
    } catch (error) {
        alert('Failed to delete routine: ' + error.message);
    }
}

async function removeExerciseFromRoutine(routineId, exerciseId) {
    if (!confirm('Remove this exercise from the routine?')) return;
    
    try {
        await apiRequest(`/routines/${routineId}/exercises/${exerciseId}`, {
            method: 'DELETE'
        });
        await viewRoutine(routineId);
        await loadRoutines();
        alert('✅ Exercise removed from routine successfully!');
    } catch (error) {
        alert('Failed to remove exercise: ' + error.message);
    }
}

async function reorderExercise(routineId, exerciseId, direction) {
    try {
        await apiRequest(`/routines/${routineId}/reorder/${exerciseId}/${direction}`, {
            method: 'POST'
        });
        await viewRoutine(routineId);
        await loadRoutines();
    } catch (error) {
        alert('Failed to reorder: ' + error.message);
    }
}

async function startRoutine(routineId) {
    try {
        const result = await apiRequest('/start-routine', {
            method: 'POST',
            body: { routineId }
        });
        
        currentWorkoutId = result.workoutId;
        startWorkoutTimer();
        await loadCurrentWorkout();
        showPage('workout');
        
        alert(`🏋️ Started "${result.routineName}" routine with ${result.sets} sets!`);
    } catch (error) {
        alert('Failed to start routine: ' + error.message);
    }
}

// ==================== EXPORT ====================

async function exportData() {
    try {
        const workouts = await apiRequest('/workouts');
        const dataStr = JSON.stringify(workouts, null, 2);
        downloadFile(dataStr, 'workout_data.json', 'application/json');
    } catch (error) {
        alert('Export failed: ' + error.message);
    }
}

function downloadFile(content, filename, mimeType) {
    const blob = new Blob([content], { type: mimeType });
    const link = document.createElement('a');
    link.href = URL.createObjectURL(blob);
    link.download = filename;
    link.click();
    URL.revokeObjectURL(link.href);
}

// ==================== UTILITY ====================

function closeModal(modalId) {
    document.getElementById(modalId).style.display = 'none';
    if (modalId === 'youtubeModal') {
        document.getElementById('youtubeIframe').src = '';
    }
}

window.onclick = function(event) {
    if (event.target.classList.contains('modal')) {
        event.target.style.display = 'none';
        if (event.target.id === 'youtubeModal') {
            document.getElementById('youtubeIframe').src = '';
        }
    }
};

document.addEventListener('keydown', function(e) {
    if (e.ctrlKey && e.key === 'n') {
        e.preventDefault();
        startQuickWorkout();
    }
    if (e.key === 'Escape') {
        document.querySelectorAll('.modal').forEach(m => {
            m.style.display = 'none';
        });
        document.getElementById('youtubeIframe').src = '';
    }
});

setInterval(() => {
    if (currentWorkoutId) {
        loadCurrentWorkout();
    }
    loadStats();
    loadWorkoutHistory();
}, 30000);