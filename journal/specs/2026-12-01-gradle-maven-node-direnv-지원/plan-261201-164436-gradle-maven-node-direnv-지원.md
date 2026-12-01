# 🟣 Plan · Gradle·Maven·Node Run Configuration direnv 지원

> 관련 문서: [← 기술 Spec](./spec-261201-164235-gradle-maven-node-direnv-지원.md) · [Task →](./task-261201-164437-gradle-maven-node-direnv-지원.md)

> 날짜: 2026-12-01
> 브랜치: `feature/gradle-maven-node-direnv`

## 이 문서를 읽는 법

- 굵게 쓴 키워드(`MUST`·`MUST NOT`·`SHOULD`·`SHOULD NOT`·`MAY`)가 있는 문장은 요구다. 키워드의 뜻은 [문서 작성 규약](../../../docs/guides/document-conventions.md)을 따른다.
- 이 문서는 요구를 다시 쓰지 않는다. 요구는 clarify·spec의 문장을 `AC-N`·변경 번호로 가리킨다. 이 문서의 문장은 모두 설명이다.
- 이 저장소에는 용어 표가 없다. 이 문서는 spec의 용어("direnv 변수", "RC env")를 그대로 쓴다.

## 구현 원칙

- 단계 독립성: Phase 1(공통 기반)이 끝나면 Phase 2(Gradle), Phase 3(Maven), Phase 4(Node)는 서로 의존하지 않는다. 각 Phase는 자기 optional depends와 `META-INF/direnv-*.xml`을 함께 추가하므로 Phase 하나만 반영해도 빌드가 된다.
- 롤백 가능성: Phase 2~4는 각자 새 패키지(`gradle`, `maven`, `node`)와 설정 파일 하나에 갇혀 있다. 문제가 생기면 그 Phase의 depends 한 줄과 설정 파일을 되돌리면 된다. Phase 1은 Java RC 동작을 바꾸지 않는 리팩터링이라 기존 테스트로 회귀를 확인한다.
- 병렬 실행 규칙: Phase 2·3·4는 Phase 1 완료 후 병렬로 진행해도 된다. Phase 5(문서·버전)는 Phase 2~4가 끝난 뒤 진행한다. 지원 범위 문구가 구현 결과에 따라 달라지기 때문이다.
- 검증 방식: 순수 함수(작업 디렉토리 결정, 병합 규칙, 직렬화)는 JUnit 5 단위 테스트로 확인한다. IDE 실행 경로(확장점 호출 순서, 하위 프로세스 env)는 단위 테스트로 재현하지 못하므로 `./gradlew runIde` 수동 확인으로 둔다.

## 전제·리스크

- 전제: spec `전제·리스크`의 전제 2건(251 API 존재, Gradle 하위 프로세스의 env 상속)을 그대로 따른다.
- 리스크: Maven env 맵이 수정 불가 맵이면 Phase 3의 주입 방식이 바뀐다. 이 확인은 Phase 3 착수 전에 바이트코드로 한다(task `S-1`).
- 리스크: 위임 provider의 `order="first"` 동작이 확인되지 않으면 Phase 2의 위임 실행 부분(spec 변경 3)만 보류하고 나머지는 진행한다(task `S-2`).
- 리스크: 251 빌드에는 Maven 스크립트 방식 확장점이 없다. 사용자는 구현 단계에서 `sinceBuildVersion`을 261로 올리기로 정했고, 이 변경은 Phase 2 착수 전에 빌드 설정 단위로 먼저 반영한다(task `F-5`).

## Phase 1: 공통 기반 (spec 변경 1, 변경 5의 직렬화 분리)

> **핵심 변경:** 이 Phase는 direnv 실행 흐름과 설정 직렬화를 공통 클래스로 옮기고, Java 확장이 Gradle 브리지 호출을 무시하게 한다.

### 1-1. 공통 로더 추출

- 파일: `src/main/kotlin/com/ddoong2/direnvloader/DirenvEnvironmentLoader.kt`(신규), `DirenvRunConfigurationExtension.kt`
- 변경: `updateJavaParameters`의 설치 확인·trust·export·알림·예외 흐름을 `DirenvEnvironmentLoader.load`로 옮긴다. 실패를 알림으로만 끝내는 `loadOrEmpty`를 추가한다.
- 효과: 새 확장 4개가 같은 흐름을 재사용한다.

### 1-2. Java 브리지 호출 무시

- 파일: `DirenvRunConfigurationExtension.kt`
- 변경: `configuration`이 `ExternalSystemRunConfiguration`이면 `updateJavaParameters`가 바로 반환한다.
- 효과: Gradle RC에서 direnv가 두 번 실행되거나 결과 없는 성공 알림이 뜨는 일이 없어진다.

### 1-3. 설정 직렬화 분리

- 파일: `src/main/kotlin/com/ddoong2/direnvloader/DirenvSettingsSerializer.kt`(신규), `DirenvRunConfigurationExtension.kt`
- 변경: `readExternal`·`writeExternal`의 속성 처리를 `DirenvSettingsSerializer`로 옮긴다.
- 효과: Node 확장이 Java RC와 같은 속성으로 저장한다.

## Phase 2: Gradle (spec 변경 2·3)

> **핵심 변경:** 이 Phase는 Gradle 태스크 RC와 위임 실행의 direnv 변수를 RC user data → `GradleExecutionSettings` 경로로 넣는다.

### 2-1. 빌드·등록 설정

- 파일: `build.gradle.kts`, `src/main/resources/META-INF/plugin.xml`, `src/main/resources/META-INF/direnv-gradle.xml`(신규)
- 변경: `bundledPlugin("com.intellij.gradle")`와 optional depends를 추가하고 확장 3개를 등록한다.

### 2-2. 태스크 RC 주입

- 파일: `src/main/kotlin/com/ddoong2/direnvloader/gradle/DirenvGradleRunConfigurationExtension.kt`, `DirenvGradleTaskManagerExtension.kt`(신규)
- 변경: `updateVMParameters`에서 `DIRENV_ENV_KEY`를 설정하고, `configureTasks`에서 RC env에 없는 키만 병합한다. 원격 target이면 정보 알림만 띄운다.
- 효과: `AC-1`, `AC-2`, `AC-8`, `AC-9`, `AC-11`

### 2-3. 위임 실행 주입

- 파일: `src/main/kotlin/com/ddoong2/direnvloader/gradle/DirenvGradleDelegateEnvironmentProvider.kt`(신규)
- 변경: 다른 provider에 실행 환경 생성을 맡기고 결과 임시 RC에 `DIRENV_ENV_KEY`를 둔다.
- 효과: `AC-3`

## Phase 3: Maven (spec 변경 4)

> **핵심 변경:** 이 Phase는 Maven 스크립트 방식의 env 맵에 direnv 변수를 넣는다. 레거시 JVM 방식은 Phase 1의 Java 확장으로 이미 동작한다.

### 3-1. 빌드·등록 설정

- 파일: `build.gradle.kts`, `plugin.xml`, `src/main/resources/META-INF/direnv-maven.xml`(신규)
- 변경: `bundledPlugin("org.jetbrains.idea.maven")`와 optional depends를 추가하고 `runner.executionConfigurator`를 등록한다.

### 3-2. 스크립트 방식 주입

- 파일: `src/main/kotlin/com/ddoong2/direnvloader/maven/DirenvMavenExecutionConfiguratorProvider.kt`(신규)
- 변경: RC env에 없는 키를 env 맵에 덮어쓴다. 실패는 `loadOrEmpty`로 알림 후 계속한다. 원격 target이면 정보 알림만 띄운다.
- 효과: `AC-4`, `AC-5`(레거시 경로 회귀 확인), `AC-8`

## Phase 4: Node (spec 변경 5)

> **핵심 변경:** 이 Phase는 Node RC에 Direnv 탭을 추가하고 `NodeTargetRun.envData`에 direnv 변수를 병합한다.

### 4-1. 빌드·등록 설정

- 파일: `build.gradle.kts`, `plugin.xml`, `src/main/resources/META-INF/direnv-nodejs.xml`(신규)
- 변경: `bundledPlugin("JavaScript")`, `bundledPlugin("NodeJS")`, optional depends(`NodeJS`, 설정 파일 안에서 `JavaScript`)를 추가하고 확장을 등록한다.

### 4-2. 탭·저장

- 파일: `src/main/kotlin/com/ddoong2/direnvloader/node/DirenvNodeRunConfigurationExtension.kt`(신규)
- 변경: `DirenvSettingsEditor`와 `DirenvSettingsSerializer`로 탭과 저장을 제공한다.
- 효과: `AC-6`

### 4-3. 실행 주입

- 파일: `DirenvNodeRunConfigurationExtension.kt`
- 변경: `createLaunchSession`의 세션이 `addNodeOptionsTo`에서 `envData`를 병합한다. 작업 디렉토리는 RC 종류별 규칙으로 정한다. 원격 target이면 정보 알림만 띄운다.
- 효과: `AC-7`, `AC-8`

## Phase 5: 문서·버전 (spec 변경 6의 문서 부분)

> **핵심 변경:** 이 Phase는 README·플러그인 설명·CHANGELOG·버전을 실제 지원 범위에 맞춘다.

### 5-1. 설명 문서

- 파일: `README.md`, `src/main/resources/META-INF/plugin.xml`(description)
- 변경: 지원 RC, Shell 미지원, 원격 target 미지원, Maven 스크립트 방식의 실패 시 계속 동작을 적는다.

### 5-2. 릴리스 정보

- 파일: `CHANGELOG.md`, `gradle.properties`
- 변경: `## 1.2.0` 영어 항목을 추가하고 `pluginVersion`을 1.2.0으로 바꾼다.

## 후속 Task 분할

- Phase 1 → Lane A
- Phase 2 → Lane B, Phase 3 → Lane C, Phase 4 → Lane D (Lane A 완료 후 병렬)
- 에지 케이스(clarify 에지 7건) → Lane E (각 Lane 구현 뒤)
- Phase 5 → Lane F (Lane B·C·D 완료 후)
