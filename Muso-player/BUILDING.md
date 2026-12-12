# Building Muso Player

## GitHub Actions

The project currently does not include the Gradle Wrapper launcher files (`gradlew`, `gradlew.bat`, and `gradle/wrapper/gradle-wrapper.jar`). The GitHub Actions workflow therefore installs Gradle 8.9 directly and runs `gradle assembleDebug` / `gradle assembleRelease`.

## Local Android Studio build

Open this folder (the folder containing `settings.gradle.kts`) in Android Studio. Android Studio can sync the project using its configured Gradle installation. To add a standard Gradle Wrapper later, run `gradle wrapper --gradle-version 8.9` from this project root on a computer with Gradle installed, then commit the generated wrapper files.
