FROM eclipse-temurin:21-jdk AS build

WORKDIR /app
COPY . .

RUN chmod +x ./gradlew \
    && ./gradlew clean bootJar -x test --no-daemon \
    && find build/libs -maxdepth 1 -type f -name '*-SNAPSHOT.jar' \
       ! -name '*-plain.jar' -print -quit \
       | xargs -r cp -t build

FROM eclipse-temurin:21-jre

WORKDIR /app
COPY --from=build /app/build/*-SNAPSHOT.jar /app/app.jar

EXPOSE 8080

ENTRYPOINT ["sh", "-c", "exec java ${JAVA_OPTS:-} -jar /app/app.jar"]
