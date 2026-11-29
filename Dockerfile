FROM eclipse-temurin:17-jdk

WORKDIR /app
COPY . .

# compile the Java code, then start the web server
RUN mkdir -p out && javac -d out -cp "lib/*" src/*.java

CMD ["java", "-cp", "out:lib/*", "Main"]
