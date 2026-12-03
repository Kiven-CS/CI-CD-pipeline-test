# Java CI/CD Pipeline: Gradle, Docker and GitHub Actions

[![Java CI with Gradle](https://github.com/Kiven-CS/CI-CD-pipeline-test/actions/workflows/gradle.yml/badge.svg)](https://github.com/Kiven-CS/CI-CD-pipeline-test/actions/workflows/gradle.yml)

A CI/CD pipeline that builds, tests, containerises, smoke-tests and publishes a Java application every time code is pushed. The application is a Java Swing Snake game. The game is only the subject: **the pipeline around it is the project.**

> **Credit:** The Snake game source is an existing open-source Java game: **[ADD ORIGINAL AUTHOR / REPOSITORY LINK HERE]**. The Gradle build, unit tests, Dockerfile and GitHub Actions pipeline in this repository were added around it.

## How the pipeline works

```mermaid
flowchart TD
    A["Push or pull request to main"] --> B["build job (Ubuntu, Windows, macOS)<br/>Gradle build + 4 unit tests"]
    A --> C["dependency-submission job (pushes only)<br/>sends the dependency graph to Dependabot"]
    B --> D["docker job<br/>build the image (multi-stage Dockerfile)"]
    D --> E["Smoke test<br/>run the container"]
    E --> F{"Push to main?"}
    F -- Yes --> G["Push the tested image to Docker Hub<br/>tags: latest + commit SHA"]
    F -- No --> H["Stop: nothing is published"]
```

| Job | Runs on | What it does |
|---|---|---|
| `build` | Ubuntu, Windows and macOS (matrix) | Installs JDK 17, then runs `./gradlew build`, which compiles the code, runs the unit tests and packages the JAR. |
| `dependency-submission` | Ubuntu (pushes only) | Resolves the full dependency tree with Gradle and submits it to GitHub so Dependabot can raise vulnerability alerts. |
| `docker` | Ubuntu (after every `build` leg passes) | Builds the image, runs it as a smoke test, and pushes it to Docker Hub only on a push to `main`. |

## Design decisions

- **Gradle wrapper (`gradlew`).** The project pins its own Gradle version (8.14), so a laptop, the CI runners and the Docker build all use the same one and nothing has to be installed first.
- **Three-OS build matrix.** The game is a desktop (Swing) application, so the build is verified on Linux, Windows and macOS. The Docker image is the Linux packaging.
- **Multi-stage Dockerfile.** Stage one (`gradle:8.14-jdk17`) builds and tests the app. Stage two (`eclipse-temurin:17-jre`) receives only the finished JAR, so build tools and source code never ship. The runtime image runs as a non-root user, and build files are copied before source code so the dependency layer stays cached.
- **Build once, test it, ship that image.** The image that passes the smoke test is the exact image that gets pushed.
- **Publish only from `main`.** Pull requests are built and tested but never push an image, so unreviewed code cannot publish or touch the Docker Hub credentials.
- **Secrets stay out of the code.** Docker Hub credentials are stored as GitHub Actions secrets (`DOCKER_USERNAME`, `DOCKER_PASSWORD`).
- **Pinned third-party actions.** The Gradle and Docker actions are pinned to full commit SHAs instead of mutable tags, and each job declares its own minimal `permissions`.

## Problems hit along the way

1. **The first run failed because the project had no Gradle setup.** The game was originally built in JGrasp. I moved the code into Gradle's standard folder layout, ran `gradle init` to generate the wrapper and build files, and removed the sample files that clashed with the game.
2. **The wrapper would not run on Linux runners.** Windows does not record the executable permission, so `gradlew` arrived non-executable. Fixed with `git update-index --chmod=+x gradlew`, plus a `.gitattributes` rule so the script keeps Linux line endings.
3. **The dependency submission step failed.** GitHub rejects the graph unless the dependency graph is enabled in the repository settings. Enabling it fixed the step.
4. **A green build still shipped an image that could not start.** An audit found three packaging bugs that the build and unit tests could not see: the JAR manifest had no `Main-Class`, the configured main class was wrong, and the code was compiled for Java 21 while the runtime image was Java 17. I fixed all three and added a **smoke test that runs the built image**, so this class of failure now fails the pipeline.

## Run it yourself

```bash
./gradlew build            # compile, run the 4 tests, build app/build/libs/app.jar  (Windows: gradlew.bat build)
./gradlew run              # open the game window (needs a desktop display)

docker build -t snake-demo .
docker run --rm snake-demo
```

`docker run` prints `Snake needs a display to run. Headless environment detected, exiting.` and exits with code 0. That is the expected result: a container has no screen, so the app detects that and exits cleanly. The pipeline's smoke test checks for exactly this output.

## Tests

`SnakeGameTest` has four unit tests that run headless on every OS: the snake starts stationary, an arrow key changes direction, the snake cannot reverse onto itself, and hitting a wall ends the game.

## Tech stack

Java 17 (Temurin) · Gradle 8.14 (wrapper) · JUnit 5 · Docker (multi-stage) · GitHub Actions · Docker Hub

## Known limitations and next steps

- The container cannot display the game. The smoke test proves the image starts and exits cleanly, not that the game plays correctly.
- Test coverage is small (4 tests on the game's core rules).
- There is no vulnerability scan of the image yet. A scan before publishing (for example Trivy) is the next addition.
- Branch protection on `main` is not enabled yet, and the Docker Hub login should use a scoped access token rather than an account password.

## Repository layout

```
.github/workflows/gradle.yml     the pipeline
Dockerfile                       multi-stage image build
.dockerignore
app/build.gradle                 build configuration (Java 17, main class, JAR manifest)
app/src/main/java/org/example/   App.java (entry point), SnakeGame.java (game logic)
app/src/test/java/org/example/   SnakeGameTest.java
gradle/                          version catalog and wrapper files
gradlew, gradlew.bat             Gradle wrapper scripts
```
