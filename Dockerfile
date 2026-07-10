FROM openjdk:17-jdk-slim

WORKDIR /app

# Copy everything from your project to the container
COPY . .

# Show files (for debugging)
RUN echo "=== Checking files ===" && ls -la

# Compile your Java code
RUN echo "=== Compiling Java files ===" && javac -cp "lib/*" -d . src/com/workout/*.java src/com/workout/models/*.java

# Show compiled files
RUN echo "=== Compiled files ===" && ls -la

# Expose the port your app uses
EXPOSE 8080

# Run your app
CMD ["java", "-cp", ".:lib/*", "com.workout.Server"]