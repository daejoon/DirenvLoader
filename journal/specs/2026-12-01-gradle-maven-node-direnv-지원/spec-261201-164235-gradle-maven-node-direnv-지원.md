# 🔵 Spec · Gradle·Maven·Node Run Configuration direnv 지원

> 관련 문서: [← 요구사항](./clarify-261201-163304-gradle-maven-node-direnv-지원.md) · [구현 Plan →](./plan-261201-164436-gradle-maven-node-direnv-지원.md)

> 날짜: 2026-12-01
> 브랜치: main
> 대상 모듈: `src/main/kotlin/com/ddoong2/direnvloader`, `src/main/resources/META-INF`

## 이 문서를 읽는 법

- 굵게 쓴 키워드(`MUST`·`MUST NOT`·`SHOULD`·`SHOULD NOT`·`MAY`)가 있는 문장은 요구다. 키워드의 뜻은 [문서 작성 규약](../../../docs/guides/document-conventions.md)을 따른다.
- 굵은 키워드가 없는 문장은 설명이다.
- 이 저장소에는 용어 표가 없다. 이 문서는 새 용어를 처음 쓰는 문장에서 정의한다.

## 개요

- 이 문서에서 "direnv 변수"는 `direnv export json`이 돌려준 환경변수 맵을 뜻한다. "RC env"는 사용자가 RC 편집 화면에 직접 적은 환경변수를 뜻한다.
- 플러그인은 RC 계열마다 실제 실행 경로에 있는 확장점에 direnv 변수를 넣는다. Gradle은 `ExternalSystemRunConfigurationExtension`과 `GradleTaskManagerExtension`, Gradle 위임 실행은 `GradleExecutionEnvironmentProvider`, Maven 스크립트 방식은 `MavenExecutionConfiguratorProvider`, Node는 `AbstractNodeRunConfigurationExtension`을 쓴다.
- 플러그인은 direnv 실행·설치 확인·trust·알림·예외 처리를 공통 클래스 `DirenvEnvironmentLoader`로 모은다. 기존 Java 확장과 새 확장은 모두 이 클래스를 호출한다.
- Gradle·Maven RC의 Direnv 탭과 설정 저장은 지금처럼 기존 Java 확장(`DirenvRunConfigurationExtension`)이 Java 플러그인 브리지를 통해 맡는다. 그래서 저장 속성과 탭 개수는 바뀌지 않는다.
- 범위 밖: Shell Script RC, `CommandLineEnvCustomizer`, 원격 target(WSL·Docker·SSH) 실행에 대한 주입, Java RC의 기존 동작 변경이다.
- 기대 결과: Direnv를 켠 Gradle·Maven·Node RC의 실행 프로세스가 `.envrc` 변수를 받는다(clarify `AC-1`~`AC-11`).

## 전제·리스크

- 전제: 구현 단계에서 251 배포본(251.29188.11)을 확인했다. Gradle·Node 확장점은 251에 있지만 `org.jetbrains.idea.maven.runner.executionConfigurator`(`MavenExecutionConfiguratorProvider`)는 251·253에 없고 261에 있다. 사용자는 최소 지원 버전을 261로 올리기로 정했다(clarify 결정 사항). 이 문서의 바이트코드 근거는 IU 2026.1.5(261.27258.169)다.
- 전제: Gradle Tooling API에 넘긴 환경변수를 test·JavaExec·bootRun 하위 프로세스가 기본으로 물려받는다고 본다(clarify 가정 3).
- 리스크: `MavenShCommandLineState.collectParameters`는 `MavenExecutionConfiguratorProvider`를 `forEachExtensionSafe`로 호출해 플러그인 예외를 삼킨다. 그래서 Maven 스크립트 방식은 direnv 실패 시 실행을 멈추지 못한다. 사용자는 이 경로에서 알림 후 direnv 변수 없이 계속하기로 정했다(spec 작성 전 확인).
- 리스크: `MavenShCommandLineState`가 `configureParameters`에 넘기는 env 맵이 수정 가능한 맵인지 확인하지 못했다. 수정 불가 맵이면 변경 4의 주입 방식을 다시 정한다.
- 리스크: `GradleExecutionEnvironmentProvider` 구현체 사이의 순서(`order="first"`)와 위임 호출이 251~263에서 같은 방식으로 동작하는지 확인하지 못했다. 변경 3은 착수 전에 `runIde`로 이 동작을 먼저 확인한다.
- 리스크: Node 확장점 `JavaScript.nodeRunConfigurationExtension`과 `AbstractNodeRunConfigurationExtension`은 `JavaScript` 플러그인에 있다. 그래서 Node 연동 설정 파일은 clarify가 적은 `NodeJS` 외에 `JavaScript` 의존도 함께 선언한다.
- 리스크: Node RC 종류마다 working directory를 얻는 API가 다르다. 변경 5는 `NodeJsRunConfiguration`과 `NpmRunConfiguration`만 RC 고유 경로를 쓰고, 나머지 Node RC는 대체 규칙(project basePath)을 쓴다.

## 참조 구현

- `src/main/kotlin/com/ddoong2/direnvloader/DirenvRunConfigurationExtension.kt` — 설정 직렬화 속성(`direnv-enabled`·`direnv-trust`), 작업 디렉토리 결정(`resolveWorkDir`), 병합(`mergeEnvironment`), 알림 후 `ExecutionException`을 던지는 흐름을 따른다.
- `src/test/kotlin/com/ddoong2/direnvloader/DirenvRunConfigurationExtensionTest.kt` — IDE 없이 도는 JUnit 5 단위 테스트(`@TempDir`, companion의 `internal` 순수 함수 호출) 방식을 따른다.

## 변경 금지 범위

- `plugin.xml`의 기존 `notificationGroup`·`runConfigurationExtension` 선언과 기존 depends 3줄 — CLAUDE.md Golden Rules가 extension id·depends 관계의 임의 변경을 막는다. 새 optional depends는 추가만 한다.
- `DirenvSettings.KEY`의 의미 — CLAUDE.md Golden Rules가 의미를 깨는 변경을 막는다.
- RC XML의 `direnv-enabled`·`direnv-trust` 속성과 `SERIALIZATION_ID`(`com.ddoong2.direnvloader`) — clarify가 기존 저장 값 인식을 요구한다.

## 완료 조건

- 구현은 clarify의 성공 기준 `AC-1`~`AC-11`을 **MUST** 모두 충족한다.
- 구현은 `./gradlew build`를 **MUST** 통과한다.
- 구현은 `./gradlew verifyPlugin`을 **MUST** 통과한다.
- 작업자는 `./gradlew verifyPlugin`(Plugin Verifier) 결과에서 새 확장점 관련 호환성 오류가 0건임을 **MUST** 확인한다.
- 작업자는 `./gradlew runIde`로 Gradle·Maven·Node RC 수동 검증 결과를 **MUST** 기록한다.
- 작업자는 규칙 리뷰(`rules-reviewer`)를 **MUST** 실행한다.
- 작업자는 규칙 리뷰의 차단 지적마다 수정 커밋 또는 미처리 사유를 **MUST** 기록한다.

## 변경 1: 공통 로더 추출과 Java 브리지 호출 무시

### 현재 상태

- 대상: `src/main/kotlin/com/ddoong2/direnvloader/DirenvRunConfigurationExtension.kt`
- 문제점: direnv 설치 확인, trust, export, 알림, 예외 변환이 `updateJavaParameters` 안에만 있다(`DirenvRunConfigurationExtension.kt:55-88`). 새 확장이 이 흐름을 재사용하지 못한다.
- 문제점: Java 플러그인의 `ExternalSystemRunConfigurationJavaExtension.updateVMParameters`는 Gradle RC를 실행할 때 빈 `JavaParameters`로 `updateJavaParameters`를 호출하고 VM 파라미터만 복사한다. 그래서 지금 Gradle RC에서는 direnv가 실행되고 "N개 로드" 알림이 뜨지만 변수는 버려진다.
- 제약: Java RC의 주입 결과와 작업 디렉토리 규칙은 **MUST NOT** 바뀐다.

### 변경 내용

- 변경 후 구조: 새 `object DirenvEnvironmentLoader`는 `load(project, settings, workDir): Map<String, String>`를 제공한다. 이 함수는 기존 55~88행의 설치 확인·trust·export·성공 알림·실패 알림 후 `ExecutionException` 흐름을 그대로 옮긴 것이다.
- 변경 후 구조: `DirenvEnvironmentLoader`는 실패를 예외 대신 알림만으로 처리하는 `loadOrEmpty(project, settings, workDir): Map<String, String>`도 제공한다. 변경 4(Maven 스크립트 방식)가 이 함수를 쓴다.
- 변경 후 구조: `DirenvRunConfigurationExtension.updateJavaParameters`는 `configuration`이 `ExternalSystemRunConfiguration`이면 바로 반환한다. Gradle의 실제 주입은 변경 2가 맡는다.
- 변경 후 구조: `isApplicableFor`, `readExternal`, `writeExternal`, `createEditor`는 그대로 둔다. 그래서 Gradle·Maven RC의 Direnv 탭은 지금처럼 1개이고 저장 속성도 같다.
- 변경 후 구조: `DirenvEnvironmentLoader`는 원격 target 판정 함수 `isLocalTarget(...)`을 두지 않는다. 원격 판정은 RC 계열마다 다른 API를 쓰므로 각 확장이 한다.
- 영향 범위: `DirenvRunConfigurationExtension.updateJavaParameters`, `DirenvNotifier`(호출 위치만 바뀜), `DirenvCommandExecutor`(호출 위치만 바뀜)

**Before**

```kotlin
override fun <T : RunConfigurationBase<*>> updateJavaParameters(configuration: T, params: JavaParameters, runnerSettings: RunnerSettings?) {
    val settings = configuration.getCopyableUserData(DirenvSettings.KEY)
    if (settings == null || !settings.enabled) return
    // 설치 확인, trust, export, 알림, 예외 변환이 모두 여기에 있다
}
```

**After**

```kotlin
override fun <T : RunConfigurationBase<*>> updateJavaParameters(configuration: T, params: JavaParameters, runnerSettings: RunnerSettings?) {
    // Java 플러그인 브리지가 Gradle RC에 빈 JavaParameters로 호출한다. Gradle 주입은 DirenvGradleRunConfigurationExtension이 맡는다
    if (configuration is ExternalSystemRunConfiguration) return
    val settings = configuration.getCopyableUserData(DirenvSettings.KEY)?.takeIf { it.enabled } ?: return
    val workDir = resolveWorkDir(params.workingDirectory, configuration.project.basePath, moduleContentRoots(configuration))
    val direnvEnv = DirenvEnvironmentLoader.load(configuration.project, settings, workDir)
    params.env = mergeEnvironment(direnvEnv, params.env)
}
```

### 검증 기준

- 성공 조건: Gradle RC를 실행할 때 `DirenvRunConfigurationExtension.updateJavaParameters`는 `direnv` 명령을 **MUST NOT** 실행한다.
- 성공 조건: Application·JUnit RC의 주입 결과는 변경 전과 **MUST** 같다.
- 테스트 방법: `./gradlew test` (기존 `DirenvRunConfigurationExtensionTest` 유지, `DirenvEnvironmentLoader`의 실패 분기 단위 테스트 추가)
- 회귀 확인 대상: Application RC, JUnit RC, Spring Boot RC, Maven 레거시 JVM 방식(`MavenCommandLineState`가 `updateJavaParameters`를 호출함)

## 변경 2: Gradle 태스크 RC 주입

### 현재 상태

- 대상: 새 파일 `src/main/kotlin/com/ddoong2/direnvloader/gradle/DirenvGradleRunConfigurationExtension.kt`, `src/main/kotlin/com/ddoong2/direnvloader/gradle/DirenvGradleTaskManagerExtension.kt`
- 문제점: `ExternalSystemRunnableState.execute`는 RC의 `ExternalSystemTaskExecutionSettings`를 복제하지 않고 그대로 task에 넘긴다(`ExternalSystemRunConfiguration.getState`). 그래서 RC의 settings env를 직접 고치면 direnv 변수가 RC XML에 저장된다.
- 제약: 플러그인은 direnv 변수를 RC의 저장 설정(`ExternalSystemTaskExecutionSettings.env`)에 **MUST NOT** 쓴다.

### 변경 내용

- 변경 후 구조: 실행 흐름은 아래 순서다. 각 단계의 근거는 IU 2026.1.5 바이트코드다.

```text
ExternalSystemRunnableState.execute
  → getJvmAgentsSetup → ExternalSystemRunConfigurationExtensionManager.updateVMParameters   (매 실행 호출)
      → DirenvGradleRunConfigurationExtension.updateVMParameters: direnv 변수를 RC user data(DIRENV_ENV_KEY)에 둔다
  → new ExternalSystemExecuteTaskTask(...): RC.copyUserDataTo(task)
  → ExternalSystemExecuteTaskTask.doExecute: withEnvironmentVariables(RC env) → task.putUserDataTo(GradleExecutionSettings)
  → GradleTaskManager.prepareSettingsForExecution → configureTasks
      → DirenvGradleTaskManagerExtension.configureTasks: DIRENV_ENV_KEY 값을 settings env에 병합한다
  → GradleExecutionHelper.prepareForExecution: Tooling API에 env 전달
```

- 변경 후 구조: `DirenvGradleRunConfigurationExtension`은 `ExternalSystemRunConfigurationExtension`을 상속한다. `isApplicableFor`는 `GradleRunConfiguration`일 때만 `true`다. 이 확장은 편집기와 직렬화를 제공하지 않는다(탭과 저장은 변경 1의 Java 확장이 맡는다).
- 변경 후 구조: `updateVMParameters`는 `configuration.getCopyableUserData(DirenvSettings.KEY)`가 꺼져 있으면 `DIRENV_ENV_KEY`를 `null`로 지운다. 켜져 있으면 `DirenvEnvironmentLoader.load` 결과를 `DIRENV_ENV_KEY`에 둔다. `DIRENV_ENV_KEY`는 `Key.create`로 만든 일반 user data 키라 RC XML에 저장되지 않는다.
- 변경 후 구조: 작업 디렉토리는 `resolveWorkDir(configuration.settings.externalProjectPath, project.basePath, moduleContentRoots)`로 정한다.
- 변경 후 구조: `DirenvGradleTaskManagerExtension.configureTasks`는 `settings.getUserData(DIRENV_ENV_KEY)`의 각 항목 중 `settings.env`에 없는 키만 `addEnvironmentVariable`로 넣는다. `settings.env`는 이 시점에 RC env만 담고 있다(`ExternalSystemExecuteTaskTask.doExecute`의 `withEnvironmentVariables`). 그래서 RC env가 우선한다.
- 변경 후 구조: 원격 target이면(`ExternalSystemExecutionAware.hasTargetEnvironmentConfiguration(settings)`가 `true`) `configureTasks`는 env를 넣지 않고 정보 알림을 한 번 띄운다.
- 영향 범위: 새 클래스 2개, `META-INF/direnv-gradle.xml`, `plugin.xml` optional depends

**Before**

```kotlin
// Gradle RC: Java 브리지가 빈 JavaParameters로 updateJavaParameters를 부르고 env를 버린다
```

**After**

```kotlin
class DirenvGradleRunConfigurationExtension : ExternalSystemRunConfigurationExtension() {
    override fun isApplicableFor(configuration: ExternalSystemRunConfiguration) = configuration is GradleRunConfiguration
    override fun updateVMParameters(configuration: ExternalSystemRunConfiguration, javaParameters: SimpleJavaParameters, runnerSettings: RunnerSettings?, executor: Executor) {
        val settings = configuration.getCopyableUserData(DirenvSettings.KEY)?.takeIf { it.enabled }
        configuration.putUserData(DIRENV_ENV_KEY, settings?.let { DirenvEnvironmentLoader.load(configuration.project, it, gradleWorkDir(configuration)) })
    }
}

class DirenvGradleTaskManagerExtension : GradleTaskManagerExtension {
    override fun configureTasks(projectPath: String, id: ExternalSystemTaskId, settings: GradleExecutionSettings, gradleVersion: GradleVersion?) {
        val direnvEnv = settings.getUserData(DIRENV_ENV_KEY) ?: return
        direnvEnv.filterKeys { it !in settings.env }.forEach(settings::addEnvironmentVariable)
    }
}
```

### 검증 기준

- 성공 조건: Direnv를 켠 Gradle 태스크 RC를 실행하면 빌드 스크립트의 `System.getenv`는 `.envrc` 변수 값을 **MUST** 반환한다(`AC-1`).
- 성공 조건: Direnv를 켠 Gradle 태스크 RC의 test·JavaExec·bootRun 하위 프로세스는 `.envrc` 변수 값을 **MUST** 받는다(`AC-2`).
- 성공 조건: RC env와 같은 키가 있으면 Gradle 프로세스는 RC env 값을 **MUST** 받는다(`AC-8`).
- 성공 조건: Gradle RC 편집 화면은 Direnv 탭을 **MUST** 1개만 표시한다(`AC-9`).
- 성공 조건: 1.1.1에서 Direnv를 체크해 저장한 Gradle RC는 다시 체크하지 않아도 `.envrc` 변수를 **MUST** 반영한다(`AC-11`).
- 성공 조건: 실행 후 RC XML(`.idea/workspace.xml` 또는 `.run/*.xml`)의 Gradle env 항목에는 direnv 변수가 **MUST NOT** 추가된다.
- 테스트 방법: `./gradlew test` (RC env 우선 병합 함수 단위 테스트), `./gradlew runIde` 수동 검증
- 회귀 확인 대상: Gradle 디버그 실행(`updateVMParameters`가 디버그 에이전트 설정과 같은 경로에서 호출됨)

## 변경 3: Gradle 위임 실행 주입

### 현재 상태

- 대상: 새 파일 `src/main/kotlin/com/ddoong2/direnvloader/gradle/DirenvGradleDelegateEnvironmentProvider.kt`
- 문제점: 'Build and run using: Gradle'이면 `GradleBaseApplicationEnvironmentProvider`가 `JavaParametersUtil.configureConfiguration`으로 `JavaParameters`를 직접 만들고 `JavaRunConfigurationExtensionManager`를 호출하지 않는다. 그다음 임시 `GradleRunConfiguration`을 새로 만든다. 이 임시 RC에는 원래 RC의 `DirenvSettings`가 없다.
- 제약: 위임 실행에서도 RC env가 direnv 변수보다 **MUST** 우선한다.

### 변경 내용

- 변경 후 구조: `DirenvGradleDelegateEnvironmentProvider`는 `GradleExecutionEnvironmentProvider`를 구현하고 `order="first"`로 등록한다.
- 변경 후 구조: `isApplicable(task)`는 task의 원래 RC에서 Direnv가 켜져 있고, 이 클래스를 뺀 다른 provider 중 `isApplicable`이 `true`인 것이 있을 때만 `true`다.
- 변경 후 구조: `createExecutionEnvironment`는 그 다른 provider에게 실행 환경 생성을 맡긴다. 그다음 결과 `ExecutionEnvironment`의 임시 `ExternalSystemRunConfiguration`에 `DIRENV_ENV_KEY`를 둔다. 이후 주입은 변경 2의 `DirenvGradleTaskManagerExtension`이 그대로 처리한다.
- 변경 후 구조: 작업 디렉토리는 원래 RC의 working directory와 모듈 content root로 기존 `resolveWorkDir`를 호출해 정한다.
- 영향 범위: 새 클래스 1개, `META-INF/direnv-gradle.xml`

**Before**

```kotlin
// 위임 실행: GradleApplicationEnvironmentProvider가 RC env만 임시 Gradle RC에 옮긴다
```

**After**

```kotlin
class DirenvGradleDelegateEnvironmentProvider : GradleExecutionEnvironmentProvider {
    override fun isApplicable(task: ExecuteRunConfigurationTask) = direnvSettings(task) != null && delegate(task) != null
    override fun createExecutionEnvironment(project: Project, task: ExecuteRunConfigurationTask, executor: Executor?): ExecutionEnvironment? {
        val environment = delegate(task)?.createExecutionEnvironment(project, task, executor) ?: return null
        val gradleRc = environment.runnerAndConfigurationSettings?.configuration as? ExternalSystemRunConfiguration ?: return environment
        gradleRc.putUserData(DIRENV_ENV_KEY, DirenvEnvironmentLoader.load(project, direnvSettings(task)!!, delegateWorkDir(task)))
        return environment
    }
}
```

### 검증 기준

- 성공 조건: Direnv를 켠 Application RC를 'Build and run using: Gradle'로 실행하면 실행된 프로세스의 `System.getenv`는 `.envrc` 변수 값을 **MUST** 반환한다(`AC-3`).
- 성공 조건: Direnv를 켠 JUnit RC를 'Build and run using: Gradle'로 실행하면 테스트 프로세스의 `System.getenv`는 `.envrc` 변수 값을 **MUST** 반환한다(`AC-3`).
- 성공 조건: Direnv를 끈 RC의 위임 실행에서 이 provider는 `isApplicable`에 **MUST** `false`를 반환한다(`AC-10`).
- 테스트 방법: `./gradlew runIde` 수동 검증(위임 provider 순서는 단위 테스트로 재현하지 못한다)
- 회귀 확인 대상: Direnv를 끈 RC의 위임 실행, Groovy 스크립트 위임 실행(`GroovyGradleApplicationEnvironmentProvider`)

## 변경 4: Maven 주입

### 현재 상태

- 대상: 새 파일 `src/main/kotlin/com/ddoong2/direnvloader/maven/DirenvMavenExecutionConfiguratorProvider.kt`
- 문제점: `MavenRunConfiguration.getState`는 registry `maven.use.scripts`(기본값 `true`)이면 `MavenShCommandLineState`를 쓴다. 이 경로는 `JavaRunConfigurationExtensionManager`를 호출하지 않는다. 대신 `collectParameters`에서 `org.jetbrains.idea.maven.runner.executionConfigurator` 확장을 호출해 env 맵과 파라미터를 넘긴다.
- 문제점: 레거시 JVM 방식(`MavenCommandLineState`, `maven.use.scripts=false`)은 이미 `updateJavaParameters`를 호출한다. 이 경로는 변경 1 이후에도 기존 Java 확장으로 동작한다.
- 제약: 스크립트 방식의 env 맵에는 로그인 셸 env가 이미 섞여 있다. 그래서 플러그인은 "맵에 없는 키만 넣기"가 아니라 "RC env에 없는 키는 덮어쓰기" 규칙을 **MUST** 쓴다.

### 변경 내용

- 변경 후 구조: `DirenvMavenExecutionConfiguratorProvider.createConfigurator(environment, configuration)`는 Direnv가 꺼져 있으면 아무것도 하지 않는 configurator를 돌려준다.
- 변경 후 구조: Direnv가 켜져 있으면 configurator의 `configureParameters(env, params)`는 `DirenvEnvironmentLoader.loadOrEmpty` 결과 중 RC env(`configuration.runnerSettings.environmentProperties`)에 없는 키를 `env`에 넣는다.
- 변경 후 구조: 작업 디렉토리는 `resolveWorkDir(configuration.runnerParameters.workingDirPath, project.basePath, emptyList())`로 정한다.
- 변경 후 구조: 원격 target이면(`environment.targetEnvironmentRequest`가 `LocalTargetEnvironmentRequest`가 아님) configurator는 env를 넣지 않고 정보 알림을 한 번 띄운다. 원격 target은 `MavenTargetShCommandLineState`가 처리하며 이 경로는 범위 밖이다.
- 영향 범위: 새 클래스 1개, `META-INF/direnv-maven.xml`, `plugin.xml` optional depends

**Before**

```kotlin
// maven.use.scripts=true: env = 로그인 셸 env + RC env. direnv 변수 없음
```

**After**

```kotlin
class DirenvMavenExecutionConfiguratorProvider : MavenExecutionConfiguratorProvider {
    override fun createConfigurator(environment: ExecutionEnvironment, configuration: MavenRunConfiguration): MavenExecutionConfigurator {
        val settings = configuration.getCopyableUserData(DirenvSettings.KEY)?.takeIf { it.enabled } ?: return NO_OP
        return MavenExecutionConfigurator { env, _ ->
            val rcEnv = configuration.runnerSettings?.environmentProperties.orEmpty()
            DirenvEnvironmentLoader.loadOrEmpty(configuration.project, settings, mavenWorkDir(configuration))
                .filterKeys { it !in rcEnv }
                .forEach { (key, value) -> env[key] = value }
        }
    }
}
```

### 검증 기준

- 성공 조건: Direnv를 켠 Maven RC를 `maven.use.scripts=true`로 실행하면 Maven 프로세스와 하위 프로세스는 `.envrc` 변수를 **MUST** 받는다(`AC-4`).
- 성공 조건: Direnv를 켠 Maven RC를 `maven.use.scripts=false`로 실행하면 Maven 프로세스와 하위 프로세스는 `.envrc` 변수를 **MUST** 받는다(`AC-5`).
- 성공 조건: 스크립트 방식에서 direnv가 설치되지 않았거나 `.envrc`가 blocked이면 플러그인은 경고 알림을 띄우고 Maven 실행을 direnv 변수 없이 **MUST** 계속한다.
- 성공 조건: 셸 env와 `.envrc`에 같은 키가 있고 RC env에는 없으면 Maven 프로세스는 `.envrc` 값을 **MUST** 받는다.
- 테스트 방법: `./gradlew test` (RC env 제외 덮어쓰기 함수 단위 테스트), `./gradlew runIde` 수동 검증(registry 값 두 가지)
- 회귀 확인 대상: Direnv를 끈 Maven RC, Maven 디버그 실행

## 변경 5: Node 주입

### 현재 상태

- 대상: 새 파일 `src/main/kotlin/com/ddoong2/direnvloader/node/DirenvNodeRunConfigurationExtension.kt`
- 문제점: Node RC(`AbstractNodeTargetRunProfile`)는 Java 확장을 쓰지 않아 Direnv 탭이 없다. `AbstractNodeRunConfigurationExtension.patchCommandLine`은 `final`이고 "Node.js uses Targets API, not GeneralCommandLine" 오류 로그만 남긴다.
- 제약: Node RC의 저장 속성은 Java RC와 같은 `direnv-enabled`·`direnv-trust`를 **MUST** 쓴다.

### 변경 내용

- 변경 후 구조: `DirenvNodeRunConfigurationExtension`은 `AbstractNodeRunConfigurationExtension`을 상속한다. `isApplicableFor`는 모든 `AbstractNodeTargetRunProfile`에 `true`다.
- 변경 후 구조: `getSerializationId`·`readExternal`·`writeExternal`은 `DirenvRunConfigurationExtension`과 같은 ID와 속성을 쓴다. 공통 코드는 `DirenvSettingsSerializer`(새 object)로 옮겨 두 확장이 함께 호출한다.
- 변경 후 구조: `createEditor`는 기존 `DirenvSettingsEditor`를 돌려준다. `getEditorTitle`은 `"Direnv"`다.
- 변경 후 구조: `createLaunchSession(configuration, environment)`은 Direnv가 켜져 있으면 `addNodeOptionsTo(targetRun)`을 재정의한 세션을 돌려준다. 이 세션은 `targetRun.envData`를 direnv 변수 위에 기존 `envData.envs`를 덮은 맵으로 바꾸고, `isPassParentEnvs` 값은 유지한다.
- 변경 후 구조: 작업 디렉토리는 `NodeJsRunConfiguration`이면 그 working directory, `NpmRunConfiguration`이면 `package.json`의 상위 디렉토리, 그 외 Node RC는 project basePath를 `resolveWorkDir`에 넘겨 정한다.
- 변경 후 구조: 원격 target이면(`targetRun.request`가 `LocalTargetEnvironmentRequest`가 아님) 세션은 env를 바꾸지 않고 정보 알림을 한 번 띄운다.
- 영향 범위: 새 클래스 2개(`DirenvNodeRunConfigurationExtension`, `DirenvSettingsSerializer`), `DirenvRunConfigurationExtension`의 직렬화 코드 위치, `META-INF/direnv-nodejs.xml`, `plugin.xml` optional depends

**Before**

```kotlin
// Node RC: Direnv 탭 없음, direnv 변수 없음
```

**After**

```kotlin
class DirenvNodeRunConfigurationExtension : AbstractNodeRunConfigurationExtension() {
    override fun isApplicableFor(configuration: AbstractNodeTargetRunProfile) = true
    override fun createLaunchSession(configuration: AbstractNodeTargetRunProfile, environment: ExecutionEnvironment): NodeRunConfigurationLaunchSession? {
        val settings = configuration.getCopyableUserData(DirenvSettings.KEY)?.takeIf { it.enabled } ?: return null
        return object : NodeRunConfigurationLaunchSession() {
            override fun addNodeOptionsTo(targetRun: NodeTargetRun) {
                val direnvEnv = DirenvEnvironmentLoader.load(configuration.project, settings, nodeWorkDir(configuration))
                val current = targetRun.envData
                targetRun.envData = current.with(mergeEnvironment(direnvEnv, current.envs))
            }
        }
    }
}
```

### 검증 기준

- 성공 조건: Node.js·npm RC 편집 화면은 Direnv 탭(Enable Direnv, Trust .envrc)을 **MUST** 표시한다(`AC-6`).
- 성공 조건: Direnv를 켠 Node RC를 실행하면 `process.env`는 `.envrc` 변수 값을 **MUST** 포함한다(`AC-7`).
- 성공 조건: RC env와 같은 키가 있으면 Node 프로세스는 RC env 값을 **MUST** 받는다(`AC-8`).
- 성공 조건: NodeJS 플러그인이 없는 IDE에서 플러그인은 Node 연동만 비활성화하고 나머지 RC 지원을 **MUST** 유지한다.
- 테스트 방법: `./gradlew test` (`DirenvSettingsSerializer` 직렬화 왕복 테스트), `./gradlew runIde` 수동 검증
- 회귀 확인 대상: Java RC의 설정 저장·읽기(직렬화 코드 이동)

## 변경 6: 플러그인 설정·문서·버전

### 현재 상태

- 대상: `src/main/resources/META-INF/plugin.xml`, 새 파일 `src/main/resources/META-INF/direnv-gradle.xml`·`direnv-maven.xml`·`direnv-nodejs.xml`, `README.md`, `CHANGELOG.md`, `gradle.properties`, `build.gradle.kts`
- 문제점: `plugin.xml:21-22`와 `README.md:17`은 Gradle task를 지원한다고 적지만 실제로는 주입되지 않는다.
- 제약: 새 depends는 `optional="true"`와 `config-file`을 **MUST** 함께 쓴다.

### 변경 내용

- 변경 후 구조: `plugin.xml`에 `com.intellij.gradle`(`direnv-gradle.xml`), `org.jetbrains.idea.maven`(`direnv-maven.xml`), `NodeJS`(`direnv-nodejs.xml`) optional depends 3줄을 추가한다. `direnv-nodejs.xml`은 안에서 `JavaScript` 의존을 선언한다.
- 변경 후 구조: `direnv-gradle.xml`은 `com.intellij.externalSystem.runConfigurationEx`, `org.jetbrains.plugins.gradle.taskManager`, `org.jetbrains.plugins.gradle.executionEnvironmentProvider`(`order="first"`)를 등록한다.
- 변경 후 구조: `direnv-maven.xml`은 `org.jetbrains.idea.maven.runner.executionConfigurator`를 등록한다.
- 변경 후 구조: `direnv-nodejs.xml`은 `JavaScript.nodeRunConfigurationExtension`을 등록한다.
- 변경 후 구조: `build.gradle.kts`는 `bundledPlugin`으로 `com.intellij.gradle`, `org.jetbrains.idea.maven`, `JavaScript`, `NodeJS`를 컴파일 대상에 추가한다.
- 변경 후 구조: `README.md`와 `plugin.xml` 설명은 지원 RC(Java 계열, Gradle 태스크·위임 실행, Maven, Node)와 미지원 RC(Shell Script), 원격 target 미지원, Maven 스크립트 방식의 실패 시 계속 동작을 적는다.
- 변경 후 구조: `CHANGELOG.md`의 `## 1.2.0`에 영어 Added·Fixed·Changed(최소 지원 2026.1) 항목을 적고, `gradle.properties`의 `pluginVersion`을 1.2.0으로 바꾼다.
- 변경 후 구조: `gradle.properties`의 `sinceBuildVersion`은 261, `platformVersion`은 2026.1.5.2로 바꾼다.
- 영향 범위: 플러그인 설명(Marketplace), 빌드 의존성(번들 플러그인, 새 외부 라이브러리 아님)

**Before**

```xml
<depends>com.intellij.modules.platform</depends>
<depends>com.intellij.modules.java</depends>
<depends optional="true" config-file="direnv-spring-boot.xml">com.intellij.spring.boot</depends>
```

**After**

```xml
<depends>com.intellij.modules.platform</depends>
<depends>com.intellij.modules.java</depends>
<depends optional="true" config-file="direnv-spring-boot.xml">com.intellij.spring.boot</depends>
<depends optional="true" config-file="direnv-gradle.xml">com.intellij.gradle</depends>
<depends optional="true" config-file="direnv-maven.xml">org.jetbrains.idea.maven</depends>
<depends optional="true" config-file="direnv-nodejs.xml">NodeJS</depends>
```

### 검증 기준

- 성공 조건: `./gradlew verifyPlugin`은 새 `config-file` 3개를 오류 없이 **MUST** 통과한다.
- 성공 조건: `CHANGELOG.md`의 1.2.0 항목은 영어로 **MUST** 작성된다.
- 테스트 방법: `./gradlew verifyPluginStructure`, `./gradlew verifyPlugin`, `./gradlew buildPlugin`
- 회귀 확인 대상: Spring Boot optional depends(`direnv-spring-boot.xml`), IntelliJ IDEA Community에서의 플러그인 로드
