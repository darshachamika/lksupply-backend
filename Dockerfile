FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build
COPY pom.xml .
COPY src/main ./src/main
RUN mvn -B -ntp -Dmaven.test.skip=true clean package && cp target/*.jar /app.jar

FROM eclipse-temurin:17-jre
WORKDIR /app
RUN chown 10001:10001 /app
COPY --from=build /app.jar app.jar
USER 10001:10001
ENTRYPOINT ["java","-XX:MaxRAMPercentage=55","-XX:ActiveProcessorCount=2","-jar","app.jar"]
