---
type: clarify
subject: Gradle·Maven·Node Run Configuration direnv 지원
date: 2026-12-01
ticket: _해당 없음_
branch: main
requester: daejoon
---

# Gradle·Maven·Node Run Configuration direnv 지원 — Clarify

> Clarify · 요구사항 정의

> 관련 문서: [기술 Spec →](./spec-261201-164235-gradle-maven-node-direnv-지원.md)

## 📖 이 문서를 읽는 법

- 굵게 쓴 키워드(`MUST`·`MUST NOT`·`SHOULD`·`SHOULD NOT`·`MAY`)가 있는 문장은 요구다. 키워드의 뜻은 [문서 작성 규약](../../../docs/guides/document-conventions.md)을 따른다.
- 굵은 키워드가 없는 문장은 설명이다.
- 이 저장소에는 용어 표가 없다. 이 문서는 새 용어를 처음 쓰는 문장에서 정의한다.

## 📋 요약

| 항목 | 값 |
|------|----|
| 날짜 | 2026-12-01 |
| 티켓 | `_해당 없음_` |
| 브랜치 | `main` |
| 요청자 | daejoon |
| 성공 기준 | 11건 |
| 에지 케이스 | 7건 |
| 미해소/가정 | 3건 |
| 다음 단계 | Spec |

## 🎯 목표

Direnv Loader 플러그인은 Direnv를 켠 Gradle·Maven·Node Run Configuration에서도 `.envrc` 환경변수를 실행 프로세스에 반영한다. 지금 플러그인은 `RunConfigurationExtension.updateJavaParameters` 하나로만 환경변수를 넣는다. 그래서 Gradle은 탭과 성공 알림이 보이지만 환경변수가 버려지고, Maven은 기본 실행 방식에서 확장이 호출되지 않으며, Node는 탭이 없다. 이번 작업은 각 RC 계열의 실행 경로에 맞는 확장점을 붙여 이 차이를 없앤다.

## 📦 범위

### ✅ 포함

- Gradle 태스크 RC(`ExternalSystemRunConfiguration`)에 direnv 환경변수 주입을 추가한다.
- 'Build and run using: Gradle'로 위임 실행되는 Application·JUnit 등 Java RC에 direnv 환경변수 주입을 추가한다.
- Maven RC의 두 실행 방식(`maven.use.scripts`가 `true`인 스크립트 방식과 `false`인 JVM 방식)에 direnv 환경변수 주입을 추가한다.
- `JavaScript.nodeRunConfigurationExtension`이 적용되는 모든 Node RC(Node.js, npm, 테스트 러너 등)에 Direnv 설정 탭과 환경변수 주입을 추가한다.
- `plugin.xml`에 Gradle·Maven·NodeJS optional depends를 추가하고 `META-INF/direnv-*.xml` 매핑 파일을 함께 추가한다.
- README와 `plugin.xml` 설명의 지원 RC 목록을 실제 동작에 맞게 고치고, Shell Script RC 미지원을 적는다.
- `CHANGELOG.md`에 영어 항목을 추가하고 `pluginVersion`을 1.2.0으로 올린다.
- `docs/guides/document-conventions.md`(요구 키워드 표)를 템플릿에서 만들어 별도 커밋한다.
- `gradle.properties`의 `sinceBuildVersion`을 261로, `platformVersion`을 2026.1.5.2로 올린다.

### ❌ 제외

- Shell Script RC 지원은 이번 범위에서 뺀다. `ShRunConfigurationEditor`는 일반 `SettingsEditor`라 Direnv 탭을 붙일 확장점이 없기 때문이다.
- IDE가 띄우는 모든 프로세스에 적용되는 `CommandLineEnvCustomizer`(Experimental API)는 쓰지 않는다.
- Java RC의 기존 주입 동작과 작업 디렉토리 규칙은 바꾸지 않는다.
- `untilBuildVersion`과 Java toolchain(17)은 바꾸지 않는다.
- 변경 금지: `plugin.xml`의 기존 extension id·depends 관계 — CLAUDE.md Golden Rules가 임의 변경을 막는다.
- 변경 금지: `DirenvSettings.KEY`(CopyableUserData 키)의 의미 — CLAUDE.md Golden Rules가 의미를 깨는 변경을 막는다.

## 🔒 제약조건

| 구분 | 내용 | 수준 |
|------|------|------|
| 기술 | 플러그인은 Gradle·Maven·NodeJS 연동 코드를 optional depends(`com.intellij.gradle`, `org.jetbrains.idea.maven`, `NodeJS`)와 그에 대응하는 `META-INF/direnv-*.xml`로 **MUST** 등록한다. | MUST |
| 기술 | 플러그인은 신규 외부 라이브러리를 **MUST NOT** 추가한다. | MUST NOT |
| 기술 | 플러그인은 `sinceBuildVersion` 261과 `untilBuildVersion` `263.*` 범위의 모든 IDE에서 **MUST** 동작한다. | MUST |
| 기술 | 플러그인은 RC XML에 저장하는 Direnv 설정 속성(`direnv-enabled`, `direnv-trust`)의 이름과 형식을 **MUST** 유지한다. | MUST |
| 기술 | 플러그인은 `GeneralCommandLine`과 IDE API에서 얻은 작업 디렉토리가 null인 경우를 **MUST** 처리한다. | MUST |
| 비즈니스 | 플러그인은 이미 Direnv를 체크해 둔 Gradle·Maven RC의 저장 값을 업데이트 후에도 **MUST** 그대로 인식한다. | MUST |
| 규칙 | 작성자는 `CHANGELOG.md` 항목을 영어로 **MUST** 작성한다. | MUST |
| 규칙 | 작성자는 변경마다 관련 테스트를 1개 이상 **MUST** 추가한다. | MUST |
| 규칙 | 테스트가 불가능한 변경이면 작성자는 그 사유를 **MUST** 기록한다. | MUST |

## ✅ 성공 기준

> **검증 시점**: 각 항목은 관찰 가능한 결과 하나를 요구한다. 구현을 마친 뒤 항목을 한 줄씩 확인한다.

- [ ] **AC-1** Direnv를 켠 Gradle 태스크 RC를 실행하면 Gradle 빌드 스크립트의 `System.getenv`는 `.envrc` 변수 값을 **MUST** 반환한다.
- [ ] **AC-2** Direnv를 켠 Gradle 태스크 RC가 띄운 하위 프로세스(test, JavaExec, bootRun)의 `System.getenv`는 `.envrc` 변수 값을 **MUST** 반환한다.
- [ ] **AC-3** Direnv를 켠 Application·JUnit RC를 'Build and run using: Gradle'로 실행하면 실행된 프로세스의 `System.getenv`는 `.envrc` 변수 값을 **MUST** 반환한다.
- [ ] **AC-4** Direnv를 켠 Maven RC를 `maven.use.scripts=true`로 실행하면 Maven 프로세스와 그 하위 프로세스는 `.envrc` 변수를 **MUST** 받는다.
- [ ] **AC-5** Direnv를 켠 Maven RC를 `maven.use.scripts=false`로 실행하면 Maven 프로세스와 그 하위 프로세스는 `.envrc` 변수를 **MUST** 받는다.
- [ ] **AC-6** Node RC 편집 화면은 Direnv 설정 탭(Enable Direnv, Trust .envrc)을 **MUST** 표시한다.
- [ ] **AC-7** Direnv를 켠 Node RC를 실행하면 Node 프로세스의 `process.env`는 `.envrc` 변수 값을 **MUST** 포함한다.
- [ ] **AC-8** 같은 키가 RC 환경변수와 `.envrc`에 모두 있으면 실행 프로세스는 RC 환경변수 값을 **MUST** 받는다.
- [ ] **AC-9** Gradle RC 편집 화면은 Direnv 설정 탭을 **MUST** 1개만 표시한다.
- [ ] **AC-10** Direnv를 끈 RC를 실행하면 플러그인은 `direnv` 명령을 **MUST NOT** 실행한다.
- [ ] **AC-11** 1.1.1에서 Direnv를 체크해 저장한 Gradle RC는 1.2.0에서 다시 체크하지 않아도 `.envrc` 변수를 실행 프로세스에 **MUST** 반영한다.

## ⚠️ 에지 케이스

| 상황 | 처리 방식 | 수준 |
|------|----------|------|
| Gradle RC의 'Gradle project' 경로가 null이거나 빈 문자열이거나 존재하지 않는 디렉토리다. | 플러그인은 Java RC와 같은 대체 규칙(project basePath, 그다음 모듈 content root 규칙)으로 direnv 작업 디렉토리를 **MUST** 정한다. | MUST |
| Maven RC 또는 Node RC의 working directory가 null이거나 빈 문자열이거나 존재하지 않는 디렉토리다. | 플러그인은 Java RC와 같은 대체 규칙으로 direnv 작업 디렉토리를 **MUST** 정한다. | MUST |
| 새 지원 RC에서 `direnv`가 설치되지 않았다. | 플러그인은 Java RC와 같은 경고 알림을 띄우고 실행을 **MUST** 중단한다. | MUST |
| 새 지원 RC에서 `.envrc`가 blocked 상태이고 Trust 옵션이 꺼져 있다. | 플러그인은 Java RC와 같은 blocked 알림을 띄우고 실행을 **MUST** 중단한다. | MUST |
| 새 지원 RC에서 `direnv export json` 출력이 null이거나 공백뿐이다. | 플러그인은 0개의 변수로 처리하고 예외 없이 실행을 **MUST** 계속한다. | MUST |
| Java 브리지(`ExternalSystemRunConfigurationJavaExtension.updateVMParameters`)가 빈 `JavaParameters`로 `updateJavaParameters`를 호출한다. | 플러그인은 이 호출에서 `direnv` 명령을 **MUST NOT** 실행한다. | MUST NOT |
| NodeJS·Gradle·Maven 플러그인이 없는 IDE(예: IntelliJ IDEA Community의 NodeJS)에서 플러그인을 로드한다. | 플러그인은 해당 연동만 비활성화하고 나머지 RC 지원을 **MUST** 유지한다. | MUST |

## 📝 합의된 결정 사항

> 이 섹션은 AskUserQuestion 라운드에서 사용자가 고른 답을 기록한다. `(개발 판단)` 표기 항목은 사용자가 고른 답이 아니라 코드 관례로 정한 결정이다. spec·plan은 이 기록을 읽고 같은 질문을 다시 하지 않는다.

- **Shell Script RC 지원 방식** → Shell은 이번 범위에서 제외하고 README와 `plugin.xml` 설명에 미지원으로 적는다.
- **Gradle 지원 범위** → Gradle 태스크 RC와 'Build and run using: Gradle' 위임 실행을 모두 지원한다.
- **Node 지원 범위** → `JavaScript.nodeRunConfigurationExtension`이 적용되는 모든 Node RC를 지원한다.
- **함께 갱신할 문서·배포 항목** → README·`plugin.xml` 설명, `CHANGELOG.md`와 버전 상향, `docs/guides/document-conventions.md` 생성을 모두 포함한다.
- **Gradle 완료 판정 기준** → Gradle 빌드 프로세스와 하위 프로세스(test, JavaExec, bootRun)에서 `.envrc` 값이 보이면 완료로 본다.
- **direnv 작업 디렉토리** → Gradle은 RC의 'Gradle project' 경로, Maven과 Node는 RC의 working directory를 쓰고, 값이 없으면 Java RC의 대체 규칙을 쓴다.
- **기존 저장 설정** → 기존 `direnv-enabled`·`direnv-trust` 속성을 그대로 인식한다.
- **플러그인 버전** → 1.2.0으로 올린다.
- **실패 처리 (개발 판단)** → direnv 미설치·blocked·명령 실패는 Java RC와 같이 알림 후 `ExecutionException`으로 실행을 중단한다 — 근거: `DirenvRunConfigurationExtension.kt:64-88`.
- **환경변수 병합 우선순위 (개발 판단)** → RC 환경변수가 direnv 값보다 우선한다 — 근거: `DirenvRunConfigurationExtension.kt:105-110`과 `plugin.xml` 설명의 Environment Variable Priority 표.
- **Gradle 탭 중복 방지 (개발 판단)** → Gradle 전용 확장을 추가하면 Java 브리지 탭과 탭이 2개가 되므로, 한쪽만 탭을 제공한다. 어느 쪽에 둘지는 저장 형식 유지 조건 안에서 spec 단계에서 정한다 — 근거: `ExternalSystemRunConfigurationJavaExtension.appendEditors`·`createFragments`(IU 2026.1.5 바이트코드).
- **참조 구현 (개발 판단)** → `src/main/kotlin/com/ddoong2/direnvloader/DirenvRunConfigurationExtension.kt` — 설정 직렬화 속성, 작업 디렉토리 결정(`resolveWorkDir`), 병합(`mergeEnvironment`), 알림·예외 처리 흐름을 공통으로 재사용한다.
- **Maven 스크립트 방식의 direnv 실패 처리 (spec 단계)** → `MavenExecutionConfiguratorProvider`는 IDE가 예외를 삼키므로, 이 경로만 알림 후 direnv 변수 없이 실행을 계속한다.
- **원격 target 실행 (spec 단계)** → WSL·Docker·SSH 같은 원격 target에서는 direnv를 실행하지 않고 정보 알림만 띄운다.
- **최소 지원 버전 (구현 단계)** → Maven 스크립트 방식 API(`MavenExecutionConfiguratorProvider`)가 251·253에 없어 `sinceBuildVersion`을 261로 올린다. 251~253 사용자는 1.1.1에 머문다.

## ❓ 미해소 항목 / 가정

> 이 섹션은 질문으로 확정하지 못해 가정으로 진행하는 항목을 기록한다. 후속 단계(spec/plan/task/code-writer)는 착수 전에 이 항목을 확인한다.

| 항목 | 상태 / 검증 |
|------|------------|
| 새 확장점 API의 최소 버전 존재 여부를 251 배포본(251.29188.11)으로 확인했다. Gradle·Node API는 251에 있고, `MavenExecutionConfiguratorProvider`는 251·253에 없고 261에 있다. | 해소 — 최소 지원 버전을 261로 올리기로 결정 |
| Maven 스크립트 방식(`MavenShCommandLineState`)과 Gradle 위임 실행(`GradleBaseApplicationEnvironmentProvider`)에 공개 확장 지점이 있다고 가정한다. 이 두 경로는 `JavaRunConfigurationExtensionManager.updateJavaParameters`를 호출하지 않는다. | 미확인 — spec 단계에서 주입 지점을 조사하고, 공개 API가 없으면 범위를 다시 확인 |
| Gradle Tooling API로 넣은 환경변수를 test·JavaExec·bootRun 하위 프로세스가 기본으로 물려받는다고 가정한다. | 미확인 — `runIde` 수동 검증으로 확인 |

## 🔗 다음 단계

주입 지점이 RC 계열마다 다르고 두 경로(Maven 스크립트 방식, Gradle 위임 실행)는 조사가 필요하므로 spec에서 확장점과 클래스 구조를 먼저 정한다.

<!--
원칙:
- 5개 영역(목표·범위·제약·성공기준·에지) 구조 고정. 내용이 없는 항목은 _해당 없음_ 표기.
- 문장 규칙은 ~/.claude/skills/_shared/writing-style.md. 성공 기준·제약·에지 처리 방식은 요구(굵은 키워드 1개), 나머지는 설명.
- 수준 열은 빌더가 그 행 문장의 키워드로 채움(키워드가 없으면 —).
- 성공 기준 체크박스는 `[ ]` 정적 상태. 실제 진행도 체크는 task 문서에서.
- 결정 사항 섹션은 AskUserQuestion 답변을 누적해 spec/plan/task로 컨텍스트 이어주기 위한 기록.
- 미해소 항목/가정 섹션은 확답 불가해 `가정`으로 진행한 항목을 가시화해 후속 단계에서 검증받기 위한 기록. 비면 _해당 없음_.
- frontmatter는 docs-writer가 메타데이터 추출에 사용.
-->
