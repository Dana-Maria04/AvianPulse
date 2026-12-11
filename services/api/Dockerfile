# ==============================================================================
# Stage 1 (Build): Compile Java source and package fat JAR using Maven + JDK 21
# ==============================================================================
FROM maven:3.9-eclipse-temurin-21-alpine AS build

WORKDIR /app

# Copy pom.xml first and download dependencies to leverage Docker layer caching
COPY pom.xml .
RUN mvn dependency:go-offline -B

# Copy source code and build the executable JAR
COPY src ./src
RUN mvn clean package -DskipTests -B

# ==============================================================================
# Stage 2 (Runtime): Lightweight JRE 21 image containing ONLY the compiled JAR
# ==============================================================================
FROM eclipse-temurin:21-jre-alpine

WORKDIR /app

# Copy the packaged JAR from the build stage
COPY --from=build /app/target/*.jar app.jar

EXPOSE 8000

ENTRYPOINT ["java", "-jar", "app.jar"]
