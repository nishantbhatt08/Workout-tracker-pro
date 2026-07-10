FROM openjdk:17-jdk-slim

WORKDIR /app

COPY . .

RUN javac -cp "lib/*" -d . src/com/workout/*.java src/com/workout/models/*.java

EXPOSE 8080

CMD ["java", "-cp", ".:lib/*", "com.workout.Server"]