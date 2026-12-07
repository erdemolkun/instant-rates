# Build the distribution first: ./gradlew :server:installDist
# Then, from the repository root: docker build -t instant-rates-server server
FROM eclipse-temurin:17-jre
COPY build/install/server /app
ENV PORT=8080
EXPOSE 8080
CMD ["/app/bin/server"]
