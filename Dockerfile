# Stage 1: build and test with Gradle (JDK 17 matches the toolchain in build.gradle)
FROM gradle:8.14-jdk17 AS build
WORKDIR /app

# Copy only the build definition first so the dependency layer stays cached
# until build files change (not on every source edit).
COPY gradlew settings.gradle gradle.properties ./
COPY gradle gradle
COPY app/build.gradle app/build.gradle
RUN chmod +x gradlew && ./gradlew --no-daemon :app:dependencies

# Now the source. `build` compiles, runs the tests and assembles the jar,
# so a failing test fails the image build.
COPY app/src app/src
RUN ./gradlew build --no-daemon

# Stage 2: minimal runtime (JRE only, no compiler or build tools)
FROM eclipse-temurin:17-jre
WORKDIR /app

# Run as a non-root user.
RUN useradd --system --uid 1001 --no-create-home appuser

COPY --from=build /app/app/build/libs/app.jar app.jar
USER appuser

ENTRYPOINT ["java", "-jar", "app.jar"]
