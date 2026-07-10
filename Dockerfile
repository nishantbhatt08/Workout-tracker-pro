# Use OpenJDK 17 as the base image (like a clean kitchen)
FROM openjdk:17-jdk-slim

# Set the working directory inside the container
WORKDIR /app

# Copy everything from your project into the container
COPY . /app

# Compile all Java files (cook the ingredients)
RUN javac -cp "lib/*" -d . src/com/workout/*.java src/com/workout/models/*.java

# Tell Render which port your app uses
EXPOSE 8080

# Start your app (serve the meal)
CMD ["java", "-cp", ".:lib/*", "com.workout.Server"]