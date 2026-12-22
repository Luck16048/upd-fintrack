# Backend: obraz wieloetapowy (multi-stage).
# Etap 1 instaluje zależności produkcyjne, etap 2 zawiera tylko to, co potrzebne do uruchomienia.
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml ./
COPY src ./src
RUN mvn -DskipTests package

FROM eclipse-temurin:21-jre-alpine
ENV PORT=8080
WORKDIR /app
RUN apk add --no-cache wget \
    && addgroup -S app \
    && adduser -S -G app app
COPY --from=build /app/target/upd-api.jar ./upd-api.jar
USER app
EXPOSE 8080
HEALTHCHECK --interval=30s --timeout=3s CMD wget -qO- http://localhost:8080/health || exit 1
CMD ["java", "-jar", "upd-api.jar"]