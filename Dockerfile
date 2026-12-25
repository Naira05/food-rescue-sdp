# Builds and runs the web version. Used by the hosting service.
FROM eclipse-temurin:21-jdk
WORKDIR /app
COPY lib lib
COPY Codes Codes
RUN javac -encoding UTF-8 -cp "lib/*" -d out $(find Codes/src -name "*.java")
EXPOSE 8080
CMD ["sh", "-c", "exec java -Xmx256m -Dport=${PORT:-8080} -Dweb.dir=Codes/web -cp 'out:lib/*' Server"]
