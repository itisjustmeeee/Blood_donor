
FROM eclipse-temurin:17-jdk AS build

WORKDIR /app

COPY pom.xml .
COPY src ./src

RUN apt-get update \
    && apt-get install -y maven \
    && mvn -q package -DskipTests \
    && rm -rf /var/lib/apt/lists/*

FROM eclipse-temurin:17-jre

WORKDIR /app

COPY --from=build /app/target/bloodcenter-1.0-SNAPSHOT.jar app.jar

RUN apt-get update \
    && apt-get install -y curl \
    && rm -rf /var/lib/apt/lists/*

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
