# Build the distribution first: ./gradlew :server:installDist
# Then, from the repository root: docker build -t instant-rates-server server
# CI does both and deploys the image to Cloud Run (.github/workflows/server-deploy.yml).
FROM eclipse-temurin:17-jre-alpine
COPY build/install/server /app
# A small heap for a small container, and the serial collector, which starts fastest.
ENV JAVA_OPTS="-XX:MaxRAMPercentage=75 -XX:+UseSerialGC"
ENV PORT=8080
EXPOSE 8080
CMD ["/app/bin/server"]
