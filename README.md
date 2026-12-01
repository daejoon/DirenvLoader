# <img src="src/main/resources/META-INF/pluginIcon_dark.svg" width="28" height="28" alt="Direnv Loader Icon"> Direnv Loader

<!-- 🔧 Marketplace 퍼블리시 후 PLUGIN_ID를 실제 숫자 ID로 교체하세요 -->
<!-- 🔧 GitHub Actions 워크플로우 추가 후 Build 배지의 워크플로우 이름을 맞춰주세요 -->
![Build](https://github.com/daejoon/DirenvLoader/workflows/Build/badge.svg)
[![Version](https://img.shields.io/jetbrains/plugin/v/30187-direnv-loader.svg)](https://plugins.jetbrains.com/plugin/30187-direnv-loader)
[![Downloads](https://img.shields.io/jetbrains/plugin/d/30187-direnv-loader.svg)](https://plugins.jetbrains.com/plugin/30187-direnv-loader)

[direnv](https://direnv.net/) 환경변수를 IntelliJ 계열 IDE의 Run Configuration에 자동으로 주입하는 플러그인입니다.
[better-direnv](https://github.com/Fapiko/intellij-better-direnv)가 더 이상 유지보수되지 않아 대체 플러그인으로 개발되었습니다.

## Features

- **자동 환경변수 주입** — Run Configuration 실행 시 `direnv export json`을 호출하여 환경변수를 프로세스에 자동 병합합니다.
- **Run Configuration별 개별 제어** — 각 Run Configuration마다 direnv 사용 여부를 체크박스로 독립 설정할 수 있습니다.
- **Trust 관리** — "Trust .envrc" 옵션으로 blocked 상태의 `.envrc`를 자동 허용하여 수동 `direnv allow` 실행이 필요 없습니다.
- **다양한 Run Configuration 지원** — 다음 Run Configuration에서 동작합니다.
  - **Java 계열**: Java Application, JUnit, Spring Boot 등 Java 실행 기반 Run Configuration
  - **Gradle**: Gradle 태스크 Run Configuration, 'Build and run using: Gradle'로 위임 실행하는 Application·JUnit Run Configuration
  - **Maven**: Maven Run Configuration (스크립트 방식과 JVM 방식 모두)
  - **Node**: Node.js, npm 등 Node 기반 Run Configuration
  - Shell Script Run Configuration은 지원하지 않습니다.
- **알림 제공** — 환경변수 로드 성공(변수 수), 경고(direnv 미설치, `.envrc` blocked), 오류(명령 실패, 타임아웃)를 Balloon 알림으로 표시합니다.

## Installation

### JetBrains Marketplace에서 설치 (권장)

1. IDE에서 **Settings/Preferences** → **Plugins** → **Marketplace** 탭을 엽니다.
2. **"Direnv Loader"** 를 검색합니다.
3. **Install** 버튼을 클릭하고 IDE를 재시작합니다.

또는 [JetBrains Marketplace 페이지](https://plugins.jetbrains.com/plugin/30187-direnv-loader)에서 직접 설치할 수 있습니다.

### 디스크에서 수동 설치

1. [Releases](https://github.com/daejoon/DirenvLoader/releases) 페이지에서 최신 `.zip` 파일을 다운로드합니다.
2. IDE에서 **Settings/Preferences** → **Plugins** → ⚙️ → **Install Plugin from Disk...** 를 선택합니다.
3. 다운로드한 `.zip` 파일을 선택하고 IDE를 재시작합니다.

## How It Works

1. Run Configuration을 열고 Direnv 설정 패널에서 **"Enable Direnv"** 를 체크합니다.
2. 필요시 **"Trust .envrc"** 를 체크하여 `.envrc` 파일을 자동 허용합니다.
3. Run Configuration을 실행하면 direnv 환경변수가 자동으로 로드됩니다.

## Environment Variable Priority

Run Configuration 실행 시 환경변수는 다음 순서로 병합되며, **뒤에 오는 값이 앞의 값을 덮어씁니다**.

| 우선순위 | 출처 | 설명 |
|:---:|------|------|
| 1 | `direnv export json` | `.envrc` 파일에서 정의된 환경변수 |
| 2 | **Run Configuration 환경변수** | IDE에서 사용자가 직접 설정한 환경변수 (최우선) |

- **Run Configuration 환경변수가 항상 direnv보다 우선**합니다. 동일한 키가 있으면 사용자가 IDE에서 설정한 값이 적용됩니다.
- direnv가 실행되는 **작업 디렉토리**는 Run Configuration 종류에 따라 정해지며, `.envrc` 파일 탐색은 direnv CLI에 위임됩니다.
  - Java 계열: Run Configuration의 working directory (프로젝트 루트이면 모듈 content root)
  - Gradle: 'Gradle project' 경로
  - Maven: Run Configuration의 working directory
  - Node.js: working directory / npm: `package.json`이 있는 디렉토리
  - 경로가 비어 있거나 존재하지 않으면 프로젝트 루트 경로(`project.getBasePath()`)를 사용합니다.

## Limitations

- **원격 target 미지원** — Gradle·Maven·Node Run Configuration을 원격 target(WSL, Docker, SSH)에서 실행하면 direnv 변수를 주입하지 않고 안내 알림만 표시합니다.
- **direnv 실패 시 동작** — Java 계열·Gradle·Node Run Configuration은 direnv 미설치, `.envrc` blocked, 명령 실패 시 알림 후 실행을 중단합니다. Maven 스크립트 방식(IntelliJ IDEA 2026.1 기본값)은 IDE 구조상 실행을 중단할 수 없어 알림 후 direnv 변수 없이 실행을 계속합니다.
- **Maven IDE 관리 변수** — Maven 스크립트 방식에서 IDE가 JDK 선택·디버그에 쓰는 `JAVA_HOME`, `MAVEN_OPTS`, `MAVEN_BASEDIR`는 `.envrc` 값으로 덮어쓰지 않습니다.

## Requirements

- [direnv](https://direnv.net/)가 시스템 PATH에 설치되어 있어야 합니다.
- 프로젝트 디렉토리에 유효한 `.envrc` 파일이 있어야 합니다.
- IntelliJ IDEA 2026.1 이상 (빌드 261+)

## Tech Stack

- Java 17
- Gradle Kotlin DSL
- IntelliJ Platform Plugin SDK
- JUnit 5

## Build

```bash
# 빌드
./gradlew build

# 테스트
./gradlew test

# 개발 IDE에서 플러그인 실행
./gradlew runIde

# 배포 아카이브 생성
./gradlew buildPlugin
```

## License

이 프로젝트는 [MIT License](LICENSE)로 배포됩니다.

