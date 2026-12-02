# ---- build: compile the Java code ----
FROM eclipse-temurin:17-jdk AS build
WORKDIR /app
COPY lib ./lib
COPY src ./src
RUN javac -d out -cp "lib/*" src/*.java

# ---- run: small image with only the JRE ----
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/out ./out
COPY lib ./lib
COPY web ./web
# Render sets PORT; DB_URL, DB_USER, DB_PASSWORD, APP_BASE_URL come from the Render dashboard
ENV PORT=8081
EXPOSE 8081
CMD ["java", "-cp", "out:lib/*", "Main"]
