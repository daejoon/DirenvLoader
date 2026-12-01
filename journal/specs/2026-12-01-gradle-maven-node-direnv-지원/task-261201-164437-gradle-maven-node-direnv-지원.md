# 🟢 Task · Gradle·Maven·Node Run Configuration direnv 지원

> 관련 문서: [← 구현 Plan](./plan-261201-164436-gradle-maven-node-direnv-지원.md)

> 날짜: 2026-12-01
> 브랜치: `feature/gradle-maven-node-direnv`
> 목표: Direnv를 켠 Gradle·Maven·Node Run Configuration의 실행 프로세스가 `.envrc` 환경변수를 받는다.
> 진행: 36 / 38 완료

## 이 문서를 읽는 법

- 굵게 쓴 키워드(`MUST`·`MUST NOT`·`SHOULD`·`SHOULD NOT`·`MAY`)가 있는 문장은 요구다. 키워드의 뜻은 [문서 작성 규약](../../../docs/guides/document-conventions.md)을 따른다.
- 이 문서는 요구를 다시 쓰지 않는다. 요구는 clarify·spec의 문장을 `AC-N`·변경 번호로 가리킨다. 이 문서의 체크 항목은 할 일을 적는 설명이다.
- 이 저장소에는 용어 표가 없다. 이 문서는 spec의 용어("direnv 변수", "RC env")를 그대로 쓴다.

## 작업 기준

- 참조 구현: `src/main/kotlin/com/ddoong2/direnvloader/DirenvRunConfigurationExtension.kt` — 직렬화 속성, `resolveWorkDir`, `mergeEnvironment`, 알림 후 `ExecutionException` 흐름을 따른다.
- 참조 구현: `src/test/kotlin/com/ddoong2/direnvloader/DirenvRunConfigurationExtensionTest.kt` — IDE 없이 도는 JUnit 5 단위 테스트 방식을 따른다.
- 변경 금지: `plugin.xml`의 기존 `notificationGroup`·`runConfigurationExtension` 선언과 기존 depends 3줄 — CLAUDE.md Golden Rules
- 변경 금지: `DirenvSettings.KEY`의 의미 — CLAUDE.md Golden Rules
- 변경 금지: RC XML 속성 `direnv-enabled`·`direnv-trust`와 `SERIALIZATION_ID` — clarify 기존 저장 값 인식 요구

## 동기화: 착수 전 확인

> **선행 조건:** 없음 (첫 Lane 시작 전)

- [x] **S-1** 확인: 작업자는 `MavenShCommandLineState.applyCharset`이 돌려주는 env 맵이 수정 가능한 맵인지 IU 2026.1.5 바이트코드로 확인한다(spec 변경 4 리스크).
  - 결과: 확인 · `getEnv`가 `java.util.HashMap`을 만들고 `applyCharset`가 같은 맵에 `put` 후 반환한다(IU 2026.1.5 `MavenShCommandLineState`). 맵에는 IDE가 `JAVA_HOME`·`MAVEN_OPTS`·`MAVEN_BASEDIR`를 넣는다.
- [x] **S-2** 확인: 작업자는 `org.jetbrains.plugins.gradle.executionEnvironmentProvider` 확장점이 `order="first"` 등록을 따르고, 첫 번째로 `isApplicable`이 `true`인 provider를 쓰는지 바이트코드로 확인한다(spec 변경 3 리스크).
  - 결과: 확인 · `GradleProjectTaskRunner.createExecutionEnvironment`는 `EP_NAME.findFirstSafe`와 `isApplicable` 조건으로 첫 번째 적용 가능 provider를 쓴다(IU 2026.1.5).

## 실행 가이드

```text
[Start]
  ├── Sync S-1, S-2 (착수 전 확인)
  ├── Lane A: 공통 기반
  │     └── A-1 ─ A-2 ─ A-3 ─ A-4
  ├── (A 완료 후 병렬)
  │     ├── Lane B: Gradle   B-1 ─ B-2 ─ B-3 ─ B-4 ─ B-5 ─ B-6
  │     ├── Lane C: Maven    C-1 ─ C-2 ─ C-3 ─ C-4
  │     └── Lane D: Node     D-1 ─ D-2 ─ D-3 ─ D-4 ─ D-5
  ├── Lane E: 에지 케이스 (B·C·D 구현 뒤)
  ├── Lane F: 문서·버전 (B·C·D 완료 후)
  ├── Sync S-3, S-4 (외부 확인)
  └── 최종 검증 V-1 ─ V-2 ─ V-3 ─ V-4
```

## Lane A: 공통 기반

> **경로 접두사:** `src/main/kotlin/com/ddoong2/direnvloader` · **목적:** 이 Lane은 direnv 실행 흐름과 설정 직렬화를 새 확장이 재사용하게 만든다(spec 변경 1).

- [x] **A-1** `DirenvEnvironmentLoader.load`는 설치 확인·trust·export·성공 알림·실패 알림 후 `ExecutionException` 흐름을 실행하고 direnv 변수 맵을 돌려준다.
  - 파일: `DirenvEnvironmentLoader.kt`(신규), `DirenvRunConfigurationExtension.kt`
  - 변경: `updateJavaParameters` 55~88행의 흐름을 옮기고, `updateJavaParameters`는 `load`를 호출한다.
  - 검증: 기존 `DirenvRunConfigurationExtensionTest` 통과, Java RC 회귀 없음(spec 변경 1 성공 조건 2)
- [x] **A-2** `DirenvEnvironmentLoader.loadOrEmpty`는 실패하면 `load`와 같은 알림을 띄우고 빈 맵을 돌려준다.
  - 파일: `DirenvEnvironmentLoader.kt`
  - 검증: 실패 분기 단위 테스트(spec 변경 4 성공 조건 3)
- [x] **A-3** `DirenvRunConfigurationExtension.updateJavaParameters`는 `ExternalSystemRunConfiguration`에서 호출되면 direnv를 실행하지 않고 반환한다.
  - 파일: `DirenvRunConfigurationExtension.kt`
  - 검증: spec 변경 1 성공 조건 1, clarify 에지 "Java 브리지 빈 호출"
- [x] **A-4** `DirenvSettingsSerializer`는 `direnv-enabled`·`direnv-trust` 속성을 읽고 쓰며, `DirenvRunConfigurationExtension`은 이 객체를 호출한다.
  - 파일: `DirenvSettingsSerializer.kt`(신규), `DirenvRunConfigurationExtension.kt`
  - 검증: 직렬화 왕복 단위 테스트, `AC-11`의 저장 형식 유지

## Lane B: Gradle

> **경로 접두사:** `src/main/kotlin/com/ddoong2/direnvloader/gradle` · **목적:** 이 Lane은 Gradle 태스크 RC와 위임 실행에 direnv 변수를 넣는다(spec 변경 2·3).

- [x] **B-1** 플러그인은 `com.intellij.gradle` optional depends와 `direnv-gradle.xml`로 Gradle 확장을 등록한다.
  - 파일: `build.gradle.kts`(`bundledPlugin("com.intellij.gradle")`), `src/main/resources/META-INF/plugin.xml`, `src/main/resources/META-INF/direnv-gradle.xml`(신규)
  - 검증: `./gradlew verifyPlugin`
  - 결과: 충족 · `./gradlew verifyPlugin`(커밋 `d7a0ca5` 빌드) 종료 0, IU-261.27258.169·IU-262.12573.58·IU-263.8311.100 모두 Compatible이다. Gradle 원격 판정의 `ExternalSystemExecutionAware` 사용이 Experimental API 4건으로, IU 263의 `GradleTaskManagerExtension.configureTasks(…, GradleExecutionSettings, GradleVersion)` override가 deprecated 1건으로 보고됐다.
- [x] **B-2** `mergeAbsent(direnvEnv, rcEnv)`는 RC env에 없는 키만 골라 돌려준다.
  - 파일: `DirenvGradleTaskManagerExtension.kt`(신규, companion의 `internal` 함수)
  - 검증: 단위 테스트, `AC-8`
- [x] **B-3** `DirenvGradleRunConfigurationExtension.updateVMParameters`는 Direnv가 켜져 있으면 direnv 변수를 `DIRENV_ENV_KEY`에 두고, 꺼져 있으면 그 값을 지운다.
  - 파일: `DirenvGradleRunConfigurationExtension.kt`(신규)
  - 변경: 작업 디렉토리는 `resolveWorkDir(settings.externalProjectPath, basePath, moduleContentRoots)`로 정한다.
  - 검증: `AC-1`, `AC-10`, `AC-11`, spec 변경 2 성공 조건 6(RC XML에 direnv 변수 없음)
  - 결과: 구현 · 작업 디렉토리는 `resolveWorkDir(externalProjectPath, basePath)`로 정하고 `moduleContentRoots`는 넘기지 않는다. `moduleContentRoots`는 `ModuleBasedConfiguration`일 때만 값을 돌려주는데 Gradle RC(`ExternalSystemRunConfiguration`)는 이 타입이 아니어서 넘겨도 항상 빈 목록이다(규칙 리뷰 권고 1 처리).
- [x] **B-4** `DirenvGradleTaskManagerExtension.configureTasks`는 `DIRENV_ENV_KEY` 값 중 `mergeAbsent` 결과를 `settings.addEnvironmentVariable`로 넣는다.
  - 파일: `DirenvGradleTaskManagerExtension.kt`
  - 검증: `AC-1`, `AC-2`, `AC-8`, `AC-9`(Gradle 탭 1개 — Java 확장 탭만 남음)
- [x] **B-5** `DirenvGradleDelegateEnvironmentProvider`는 Direnv를 켠 Java RC의 위임 실행에서 다른 provider가 만든 임시 Gradle RC에 `DIRENV_ENV_KEY`를 둔다.
  - 파일: `DirenvGradleDelegateEnvironmentProvider.kt`(신규), `direnv-gradle.xml`(`order="first"`)
  - 검증: `AC-3`, spec 변경 3 성공 조건 3(Direnv를 끈 RC는 `isApplicable`이 `false`)
- [x] **B-6** `DirenvGradleTaskManagerExtension.configureTasks`는 원격 target이면 env를 넣지 않고 정보 알림을 한 번 띄운다.
  - 파일: `DirenvGradleTaskManagerExtension.kt`, `DirenvNotifier.kt`(원격 미지원 알림 함수 추가)
  - 검증: spec 변경 2의 원격 target 규칙
  - 결과: 보완 · 규칙 리뷰 차단 1에 따라 원격 판정을 direnv 실행 앞으로 옮겼다. `DirenvGradleRunConfigurationExtension.updateVMParameters`와 `DirenvGradleDelegateEnvironmentProvider`는 IDE와 같은 `ExternalSystemExecutionAware.isRemoteRun` 판정으로 원격이면 direnv를 실행하지 않고 알림만 띄운다(`direnvEnvFor_enabledRemote_notifiesWithoutLoading`). `configureTasks`의 원격 분기는 안전망으로 남겼다.

## Lane C: Maven

> **경로 접두사:** `src/main/kotlin/com/ddoong2/direnvloader/maven` · **목적:** 이 Lane은 Maven 스크립트 방식에 direnv 변수를 넣고 레거시 방식의 회귀를 확인한다(spec 변경 4).

- [x] **C-1** 플러그인은 `org.jetbrains.idea.maven` optional depends와 `direnv-maven.xml`로 Maven 확장을 등록한다.
  - 파일: `build.gradle.kts`(`bundledPlugin("org.jetbrains.idea.maven")`), `plugin.xml`, `src/main/resources/META-INF/direnv-maven.xml`(신규)
  - 검증: `./gradlew verifyPlugin`
  - 결과: 충족 · `./gradlew verifyPlugin`(커밋 `d7a0ca5` 빌드) 종료 0, IU-261.27258.169·IU-262.12573.58·IU-263.8311.100 모두 Compatible이다. Gradle 원격 판정의 `ExternalSystemExecutionAware` 사용이 Experimental API 4건으로, IU 263의 `GradleTaskManagerExtension.configureTasks(…, GradleExecutionSettings, GradleVersion)` override가 deprecated 1건으로 보고됐다.
- [x] **C-2** `overrideExceptRc(env, direnvEnv, rcEnv)`는 RC env에 없는 direnv 키를 env 맵에 덮어쓴다.
  - 파일: `DirenvMavenExecutionConfiguratorProvider.kt`(신규, companion의 `internal` 함수)
  - 검증: 단위 테스트(셸 env 덮어쓰기, RC env 유지), `AC-8`, spec 변경 4 성공 조건 4
- [x] **C-3** `DirenvMavenExecutionConfiguratorProvider.createConfigurator`는 Direnv가 켜져 있으면 `loadOrEmpty` 결과로 `overrideExceptRc`를 호출하는 configurator를 돌려준다.
  - 파일: `DirenvMavenExecutionConfiguratorProvider.kt`
  - 변경: 작업 디렉토리는 `resolveWorkDir(runnerParameters.workingDirPath, basePath, emptyList())`로 정한다.
  - 검증: `AC-4`, `AC-5`(레거시 방식은 A-1 이후 기존 Java 확장으로 동작), `AC-10`
- [x] **C-4** configurator는 원격 target이면 env를 넣지 않고 정보 알림을 한 번 띄운다.
  - 파일: `DirenvMavenExecutionConfiguratorProvider.kt`, `DirenvMavenRemoteTargetListener.kt`(신규), `direnv-maven.xml`
  - 검증: spec 변경 4의 원격 target 규칙
  - 결과: 충족 · 원격 target이면 `MavenRunConfiguration.getState`가 `MavenTargetShCommandLineState`를 쓰고 이 상태는 configurator 확장점을 호출하지 않아 direnv 변수가 들어가지 않는다(IU 2026.1.5 바이트코드). 알림은 `ExecutionListener.processStarting`에서 `getState`와 같은 조건(`maven.use.scripts`·`LocalTargetEnvironmentRequest`)으로 원격 스크립트 실행을 가려 한 번 띄운다. 판정 함수는 `DirenvMavenRemoteTargetListenerTest`가 확인한다.

## Lane D: Node

> **경로 접두사:** `src/main/kotlin/com/ddoong2/direnvloader/node` · **목적:** 이 Lane은 Node RC에 Direnv 탭과 direnv 변수 주입을 추가한다(spec 변경 5).

- [x] **D-1** 플러그인은 `NodeJS` optional depends와 `direnv-nodejs.xml`(안에서 `JavaScript` 의존 선언)로 Node 확장을 등록한다.
  - 파일: `build.gradle.kts`(`bundledPlugin("JavaScript")`, `bundledPlugin("NodeJS")`), `plugin.xml`, `src/main/resources/META-INF/direnv-nodejs.xml`(신규)
  - 검증: `./gradlew verifyPlugin`
  - 결과: 충족 · `./gradlew verifyPlugin`(커밋 `9da669f` 빌드) 종료 0, IU-261.27258.169·IU-262.12573.58·IU-263.8311.100 모두 Compatible이다. Node 연동으로 새로 생긴 경고는 없다.
- [x] **D-2** `DirenvNodeRunConfigurationExtension`은 모든 Node RC에 `DirenvSettingsEditor` 탭을 제공하고 `DirenvSettingsSerializer`로 저장한다.
  - 파일: `DirenvNodeRunConfigurationExtension.kt`(신규)
  - 검증: `AC-6`
  - 결과: 구현 · 탭 표시는 IDE 편집 화면 동작이라 단위 테스트로 확인할 수 없다. 저장 형식은 `DirenvSettingsSerializer`와 Java RC와 같은 `SERIALIZATION_ID`를 써서 `DirenvSettingsSerializerTest`가 확인한다. 탭 표시는 S-4에서 확인한다.
- [x] **D-3** `createLaunchSession`의 세션은 `addNodeOptionsTo`에서 direnv 변수 위에 기존 `envData.envs`를 덮은 맵으로 `envData`를 바꾸고 `isPassParentEnvs`를 유지한다.
  - 파일: `DirenvNodeRunConfigurationExtension.kt`
  - 검증: `AC-7`, `AC-8`, `AC-10`
- [x] **D-4** `nodeWorkDir`는 `NodeJsRunConfiguration`의 working directory, `NpmRunConfiguration`의 `package.json` 상위 디렉토리, 그 외 Node RC의 project basePath를 `resolveWorkDir`에 넘긴다.
  - 파일: `DirenvNodeRunConfigurationExtension.kt`
  - 검증: 경로 선택 단위 테스트(RC 종류별 입력 문자열 기준)
- [x] **D-5** 세션은 원격 target이면 `envData`를 바꾸지 않고 정보 알림을 한 번 띄운다.
  - 파일: `DirenvNodeRunConfigurationExtension.kt`
  - 검증: spec 변경 5의 원격 target 규칙

## Lane E: 에지 케이스

> **경로 접두사:** `src/main/kotlin/com/ddoong2/direnvloader` · **목적:** 이 Lane은 clarify 에지 케이스 7건을 새 RC 계열에서 확인하고 빠진 처리를 보완한다.

- [x] **E-1** Gradle 작업 디렉토리 결정은 'Gradle project' 경로가 null·빈 문자열·없는 디렉토리이면 Java RC와 같은 대체 규칙을 쓴다.
  - 파일: `gradle/DirenvGradleRunConfigurationExtension.kt`
  - 검증: `resolveWorkDir` 입력 조합 단위 테스트(clarify 에지 1)
  - 결과: 충족 · Gradle은 `externalProjectPath`를 그대로 `resolveWorkDir`에 넘기고, null·공백·없는 경로·파일 경로 입력은 `DirenvRunConfigurationExtensionTest`의 `resolveWorkDir_*` 테스트가 확인한다.
- [x] **E-2** Maven·Node 작업 디렉토리 결정은 working directory가 null·빈 문자열·없는 디렉토리이면 Java RC와 같은 대체 규칙을 쓴다.
  - 파일: `maven/DirenvMavenExecutionConfiguratorProvider.kt`, `node/DirenvNodeRunConfigurationExtension.kt`
  - 검증: 단위 테스트(clarify 에지 2)
  - 결과: Maven 부분 충족 · Maven은 `workingDirPath`를 그대로 `resolveWorkDir`에 넘기고, null·공백·없는 경로·파일 경로 입력은 `DirenvRunConfigurationExtensionTest`의 `resolveWorkDir_*` 테스트가 확인한다. Node는 `nodeWorkDir`가 RC 종류별 후보를 같은 `resolveWorkDir`에 넘기고, npm의 빈 `package.json` 경로는 `packageJsonDir_nullOrBlank_returnsNull`이 확인한다.
- [x] **E-3** Gradle·Node 경로는 direnv 미설치이면 경고 알림 후 실행을 중단하고, Maven 스크립트 방식은 경고 알림 후 direnv 변수 없이 계속한다.
  - 파일: `gradle/*`, `node/*`, `maven/*`
  - 검증: clarify 에지 3, spec 변경 4 성공 조건 3
  - 결과: Gradle·Maven 부분 충족 · Gradle은 `load_notInstalled_reportsAndThrows`, Maven은 `loadOrEmpty_notInstalled_reportsAndReturnsEmpty`가 확인한다(`DirenvEnvironmentLoaderTest`). Node는 Gradle과 같은 `DirenvEnvironmentLoader.load`를 호출한다.
- [x] **E-4** Gradle·Node 경로는 `.envrc`가 blocked이고 Trust가 꺼져 있으면 blocked 알림 후 실행을 중단하고, Maven 스크립트 방식은 blocked 알림 후 계속한다.
  - 파일: `gradle/*`, `node/*`, `maven/*`
  - 검증: clarify 에지 4, spec 변경 4 성공 조건 3
  - 결과: Gradle·Maven 부분 충족 · Gradle은 `load_blocked_reportsAndThrows`, Maven은 `loadOrEmpty_blocked_reportsAndReturnsEmpty`가 확인한다(`DirenvEnvironmentLoaderTest`). Node는 Gradle과 같은 `DirenvEnvironmentLoader.load`를 호출한다.
- [x] **E-5** 새 경로는 `direnv export json` 출력이 null이거나 공백뿐이면 변수 0개로 실행을 계속한다.
  - 파일: `DirenvEnvironmentLoader.kt`
  - 검증: 단위 테스트(clarify 에지 5, 기존 `parseExportJson` 동작 재사용)
  - 결과: 충족 · 새 경로는 모두 `DirenvEnvironmentLoader` → `DirenvCommandExecutor.exportJson` → `parseExportJson`을 거치고, null·빈 출력은 `parseExportJson_nullOrEmpty_returnsEmptyMap`이 확인한다.
- [x] **E-6** 플러그인은 NodeJS·Gradle·Maven 플러그인이 없는 IDE에서 해당 연동만 비활성화한 채 로드된다.
  - 파일: `plugin.xml`, `META-INF/direnv-*.xml`
  - 검증: `./gradlew verifyPlugin` 결과와 optional depends 구조(clarify 에지 7)
  - 결과: 충족 · Gradle·Maven·Node 연동은 각각 optional depends와 `direnv-gradle.xml`·`direnv-maven.xml`·`direnv-nodejs.xml`로만 등록되고, 공통 패키지(`com.ddoong2.direnvloader`)는 세 플러그인의 클래스를 import하지 않는다(`grep` 확인). `verifyPlugin`은 종료 0이다. 플러그인이 빠진 IDE 실행은 S-4 범위 밖이다.

## Lane F: 문서·버전

> **경로 접두사:** 저장소 루트 · **목적:** 이 Lane은 문서와 버전을 실제 지원 범위에 맞춘다(spec 변경 6).

- [x] **F-1** `README.md`는 지원 RC, Shell Script 미지원, 원격 target 미지원, Maven 스크립트 방식의 실패 시 계속 동작을 적는다.
  - 파일: `README.md`
- [x] **F-2** `plugin.xml`의 description은 F-1과 같은 지원 범위를 영어로 적는다.
  - 파일: `src/main/resources/META-INF/plugin.xml`
- [x] **F-3** `CHANGELOG.md`는 `## 1.2.0`에 영어 Added·Fixed 항목을 적는다.
  - 파일: `CHANGELOG.md`
- [x] **F-4** `gradle.properties`의 `pluginVersion`은 1.2.0이다.
  - 파일: `gradle.properties`
- [x] **F-5** `gradle.properties`의 `sinceBuildVersion`은 261이고 `platformVersion`은 2026.1.5.2다(구현 단계 결정, Lane B 착수 전에 반영).
  - 파일: `gradle.properties`
  - 검증: `./gradlew test`, `./gradlew verifyPluginStructure`

## 동기화: 외부 확인 1

> **선행 조건:** Lane B·C·D·E 완료

- [x] **S-3** 검증: 작업자는 `./gradlew verifyPlugin`으로 새 확장점 관련 호환성 오류가 0건인지 확인한다(clarify 가정 1, 최소 지원 261).
  - 결과: 충족 · `./gradlew verifyPlugin`(커밋 `9da669f` 빌드) 종료 0, IU-261.27258.169·IU-262.12573.58·IU-263.8311.100 모두 Compatible이다. 호환성 오류는 0건이고, Experimental API 4건(`ExternalSystemExecutionAware`)과 IU 263 deprecated 1건(`GradleTaskManagerExtension.configureTasks` override)이 보고됐다.
- [ ] **S-4** 검증: 사용자는 `./gradlew runIde`에서 Gradle 태스크 RC(빌드 스크립트·test·bootRun), Gradle 위임 실행, Maven 두 실행 방식, Node.js·npm RC의 env 반영과 RC env 우선을 확인한다(clarify 가정 3, `AC-1`~`AC-11`).

## 최종 검증

- [x] **V-1** 작업자는 `./gradlew build`(테스트 포함)를 실행하고 통과를 확인한다.
  - 결과: 충족 · `./gradlew build --rerun-tasks`(HEAD `648ed70`, 작업 트리 변경 없음) 종료 0, 프로젝트 전체 테스트 76건 실패 0건이다.
- [x] **V-2** 작업자는 `./gradlew verifyPlugin`을 실행하고 통과를 확인한다.
  - 결과: 충족 · HEAD `648ed70`에서 종료 0, 1.2.0이 IU-261.27258.169·IU-262.12573.58·IU-263.8311.100 모두 Compatible이다. Experimental API 9건(`ExternalSystemExecutionAware`의 원격 판정)과 IU 263 deprecated 1건(`GradleTaskManagerExtension.configureTasks` override)이 보고됐다.
- [ ] **V-3** 작업자는 clarify 성공 기준(`AC-1`~`AC-11`)을 모두 충족했는지 확인한다.
  - 결과: 대기 · `AC-8`(RC env 우선), `AC-10`(Direnv 끔 → direnv 미실행), `AC-11`(1.1.1과 같은 저장 속성)은 단위 테스트로 로직을 확인했다. `AC-1`~`AC-7`, `AC-9`는 실제 프로세스 env·편집 화면을 관찰해야 하므로 S-4(`runIde` 수동 확인) 뒤에 확인한다.
- [x] **V-4** 작업자는 규칙 리뷰(`rules-reviewer`)를 실행하고, 차단 지적마다 수정 또는 미처리 사유를 기록했는지 확인한다.
  - 결과: 충족 · 브랜치 전체 diff(merge-base `b0accdf`..`7249dd6`) 리뷰에서 차단 1건·권고 1건·확인 1건이 나왔다. 차단 1(Gradle 원격 실행에서도 direnv 실행)은 `648ed70`에서 고쳤고 B-6에 기록했다. 권고 1(Gradle 작업 디렉토리의 content root)은 의도된 생략으로 B-3에 사유를 기록했다. 확인 1(Gradle 연결부의 실제 반영)은 S-4에서 확인한다.
