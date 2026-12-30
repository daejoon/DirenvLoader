# Changelog

## Unreleased

## 1.2.1

### Fixed

- Fix the missing error notification when the output of `direnv export json` cannot be parsed; the failure is now handled like any other direnv error

## 1.2.0

### Added

- Apply direnv variables to Gradle task Run Configurations and to Gradle-delegated runs ("Build and run using: Gradle")
- Apply direnv variables to Maven Run Configurations in both script-based and JVM-based execution; if direnv fails, script-based runs show a notification and continue without direnv variables
- Add the Direnv tab to Node.js, npm, and other Node-based Run Configurations and apply direnv variables when they run
- Show a notification instead of applying local direnv variables when a Gradle, Maven, or Node configuration runs on a remote target (WSL, Docker, SSH)

### Changed

- Require IntelliJ IDEA 2026.1 (build 261) or later; supported builds are now 261–263.*

### Fixed

- Fix Gradle task Run Configurations showing the Direnv tab and the "loaded" notification without applying the direnv variables to the Gradle process

## 1.1.1

### Fixed

- Replace `ReadAction.compute`, deprecated since IntelliJ IDEA 2026.1, with `Application.runReadAction` to remove deprecated API usage while keeping support for builds 251–263.*

## 1.1.0

### Changed

- Require IntelliJ IDEA 2025.1 (build 251) or later; supported builds are now 251–263.*

### Fixed

- Fix `.envrc file not found` for subprojects in a Multi-Project Workspace by running direnv in the Run Configuration's working directory, or in the Run Configuration's module content root when the working directory resolves to the project root

## 1.0.6

### Changed

- Extend IntelliJ IDEA compatibility through build 263.*

## 1.0.5

### Changed

- Extend IntelliJ IDEA compatibility through build 262.*

## 1.0.4

### Fixed

- Fix `Synchronous execution under ReadAction` error by adding `isReadAccessAllowed()` check and using `executeOnPooledThread()` instead of `ProgressManager`

## 1.0.3

### Fixed

- Fix `Synchronous execution on EDT` error in `exportJson()`/`allow()` by adding EDT detection to `execute()` method
- Simplify `isDirenvInstalled()` by reusing EDT-safe `execute()` instead of duplicated logic

## 1.0.2

### Fixed

- Fix `Synchronous execution on EDT` error in `isDirenvInstalled()` by running process via `ProgressManager` on background thread

## 1.0.1

### Fixed

- Add compatibility support for IntelliJ IDEA 2026.1 (build 261) by extending `untilBuild` range from 253.* to 261.*
