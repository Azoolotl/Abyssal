# Abyssal

A Fabric mod for Minecraft Java Edition 1.21.11.

## Development requirements

- Java Development Kit (JDK) 21
- Gradle 9.2.1 or compatible
- Minecraft 1.21.11
- Fabric Loader 0.20.1
- Fabric API 0.141.6+1.21.11

## Build

From the repository root:

```bash
gradle build
```

The remapped mod JAR is produced in `build/libs/`.

A GitHub Actions workflow builds the project on pushes to `main`, pull requests, and manual workflow dispatches. The resulting JAR is available as the `abyssal-build` workflow artifact.

## Current status

This repository currently contains the build scaffold and a minimal Fabric entrypoint. Gameplay implementation is added separately.
