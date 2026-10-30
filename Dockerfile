# One Dockerfile for every service:  docker build --build-arg MODULE=booking-service -t voyagecraft/booking-service .
# (docker-compose.yml passes MODULE for each service.)
FROM maven:3.9-eclipse-temurin-17 AS build
ARG MODULE
WORKDIR /src
COPY ${MODULE}/pom.xml ${MODULE}/pom.xml
RUN mvn -B -q -f ${MODULE}/pom.xml dependency:go-offline
COPY ${MODULE}/src ${MODULE}/src
RUN mvn -B -q -f ${MODULE}/pom.xml package -DskipTests && cp ${MODULE}/target/${MODULE}-*.jar /app.jar

FROM eclipse-temurin:17-jre
COPY --from=build /app.jar /app.jar
ENTRYPOINT ["java", "-jar", "/app.jar"]
