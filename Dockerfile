# ---------- Stage 1: build the JAR with Maven + JDK 17 ----------
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app

# Copy only pom.xml first so Docker can cache the dependency download layer.
COPY pom.xml ./
RUN mvn -B -q dependency:go-offline

# Copy the source code and build the executable JAR.
COPY src ./src
RUN mvn -B -q package -DskipTests

# ---------- Stage 2: slim runtime image (JRE only) ----------
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app

# Run as a non-root user (good practice, works fine on Render).
RUN addgroup -S spring && adduser -S spring -G spring
USER spring

COPY --from=build /app/target/*.jar app.jar

EXPOSE 8080

# Render sets the PORT env var (default 8080) - pass it to Spring Boot.
ENTRYPOINT ["sh", "-c", "java -jar /app/app.jar --server.port=${PORT:-8080}"]
