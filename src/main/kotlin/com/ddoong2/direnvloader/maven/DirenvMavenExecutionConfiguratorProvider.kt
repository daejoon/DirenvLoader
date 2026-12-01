package com.ddoong2.direnvloader.maven

// Maven 스크립트 방식(maven.use.scripts=true, 2026.1 기본값) 실행 env에 direnv 변수를 넣는다
class DirenvMavenExecutionConfiguratorProvider {

    companion object {
        // MavenShCommandLineState가 env 맵에 직접 넣는 키. JDK 선택·디버그 에이전트·프로젝트 경로가 바뀌지 않도록 덮어쓰지 않는다
        private val IDE_MANAGED_KEYS = setOf("JAVA_HOME", "MAVEN_OPTS", "MAVEN_BASEDIR")

        // env 맵에는 로그인 셸 env + RC env + IDE 관리 키가 섞여 있다.
        // RC env와 IDE 관리 키를 뺀 나머지(셸 값)만 direnv 값으로 덮어쓴다
        @JvmStatic
        internal fun overrideExceptRc(env: MutableMap<String, String>, direnvEnv: Map<String, String>, rcEnv: Map<String, String>) {
            direnvEnv
                .filterKeys { it !in rcEnv && it !in IDE_MANAGED_KEYS }
                .forEach { (key, value) -> env[key] = value }
        }
    }
}
