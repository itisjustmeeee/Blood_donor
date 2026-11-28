FROM eclipse-temurin:17-jdk AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN apt-get update && apt-get install -y maven >/dev/null 2>&1 && mvn -q package -DskipTests
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/target/blood-backend-1.0.0.jar app.jar
RUN apt-get update && apt-get install -y curl >/dev/null 2>&1 && rm -rf /var/lib/apt/lists/*
EXPOSE 8080
ENTRYPOINT ["java","-jar","/app/app.jar"]
