package com.ddoong2.direnvloader.maven

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class DirenvMavenExecutionConfiguratorProviderTest {

    // 로그인 셸에서 물려받은 값은 direnv 값으로 덮어쓴다(셸보다 .envrc가 우선)
    @Test
    fun overrideExceptRc_shellValue_overriddenByDirenv() {
        val env = mutableMapOf("PATH" to "/usr/bin", "FOO" to "from_shell")

        DirenvMavenExecutionConfiguratorProvider.overrideExceptRc(env, mapOf("FOO" to "from_direnv", "BAR" to "from_direnv"), emptyMap())

        assertEquals(mapOf("PATH" to "/usr/bin", "FOO" to "from_direnv", "BAR" to "from_direnv"), env)
    }

    // RC env에 있는 키는 RC 값을 유지한다
    @Test
    fun overrideExceptRc_rcKey_keepsRcValue() {
        val env = mutableMapOf("FOO" to "from_rc")

        DirenvMavenExecutionConfiguratorProvider.overrideExceptRc(env, mapOf("FOO" to "from_direnv"), mapOf("FOO" to "from_rc"))

        assertEquals(mapOf("FOO" to "from_rc"), env)
    }

    // IDE가 Maven 실행을 위해 넣은 키(JDK 선택·디버그 에이전트·프로젝트 경로)는 덮어쓰지 않는다
    @Test
    fun overrideExceptRc_ideManagedKeys_keepIdeValues() {
        val env = mutableMapOf("JAVA_HOME" to "/ide/jdk", "MAVEN_OPTS" to "-agentlib:jdwp", "MAVEN_BASEDIR" to "/project")

        DirenvMavenExecutionConfiguratorProvider.overrideExceptRc(
            env,
            mapOf("JAVA_HOME" to "/envrc/jdk", "MAVEN_OPTS" to "-Xmx1g", "MAVEN_BASEDIR" to "/other"),
            emptyMap(),
        )

        assertEquals(mapOf("JAVA_HOME" to "/ide/jdk", "MAVEN_OPTS" to "-agentlib:jdwp", "MAVEN_BASEDIR" to "/project"), env)
    }
}
