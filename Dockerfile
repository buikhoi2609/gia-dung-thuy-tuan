FROM maven:3.9.11-eclipse-temurin-21 AS build
WORKDIR /src
COPY backend/pom.xml ./pom.xml
COPY backend/src ./src
COPY frontend ./src/main/resources/static
RUN sed -i '/<head>/a\    <meta name="app-hosted" content="true">' src/main/resources/static/index.html \
    && mvn -B package

FROM eclipse-temurin:21-jre
WORKDIR /app
ENV SPRING_PROFILES_ACTIVE=hosted
COPY --from=build /src/target/gia-dung-ankhang-1.0.0.jar ./app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
