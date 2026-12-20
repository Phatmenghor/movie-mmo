ARG PACKAGE_STAGE=build
# ===== build =====
FROM maven:3.9-eclipse-temurin-25 AS build
WORKDIR /app
COPY pom.xml lombok.config ./
COPY src ./src
RUN --mount=type=cache,target=/root/.m2 mvn clean package -DskipTests -B -q

FROM scratch AS localjar
COPY target/resource-storage.jar /app/target/resource-storage.jar
FROM ${PACKAGE_STAGE} AS packaged
# ===== runtime =====
FROM eclipse-temurin:25-jre
WORKDIR /app
COPY --chmod=0444 --from=packaged /app/target/resource-storage.jar app.jar
USER 1000:1000
EXPOSE 8081
HEALTHCHECK --interval=30s --timeout=5s --start-period=60s --retries=5 \
  CMD bash -c 'exec 3<>/dev/tcp/127.0.0.1/8081 && printf "GET /actuator/health HTTP/1.0\r\nHost: 127.0.0.1\r\n\r\n" >&3 && head -n1 <&3 | grep -q 200' || exit 1
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "app.jar"]
