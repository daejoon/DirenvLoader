package com.ddoong2.direnvloader.gradle

import com.intellij.openapi.externalSystem.model.ProjectSystemId
import com.intellij.openapi.externalSystem.model.task.ExternalSystemTaskId
import com.intellij.openapi.externalSystem.model.task.ExternalSystemTaskType
import org.jetbrains.plugins.gradle.settings.GradleExecutionSettings
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class DirenvGradleTaskManagerExtensionTest {

    private val taskId = ExternalSystemTaskId.create(ProjectSystemId("GRADLE"), ExternalSystemTaskType.EXECUTE_TASK, "project")

    // RC user data로 받은 direnv 변수를 실행 설정 env에 넣고, RC env 값은 유지한다
    @Test
    fun configureTasks_direnvEnvInUserData_mergesIntoEnvKeepingRcValues() {
        val settings = GradleExecutionSettings()
        settings.withEnvironmentVariables(mapOf("FOO" to "from_rc"))
        settings.putUserData(DirenvGradleKeys.DIRENV_ENV, mapOf("FOO" to "from_direnv", "BAR" to "from_direnv"))

        DirenvGradleTaskManagerExtension().configureTasks("/project", taskId, settings, null)

        assertEquals(mapOf("FOO" to "from_rc", "BAR" to "from_direnv"), settings.env)
    }

    // 원격 target(WSL·Docker·SSH)이면 로컬 direnv 변수를 넣지 않고 미지원 알림을 띄운다
    @Test
    fun apply_remoteTarget_keepsEnvAndNotifies() {
        val settings = GradleExecutionSettings()
        settings.withEnvironmentVariables(mapOf("FOO" to "from_rc"))
        settings.putUserData(DirenvGradleKeys.DIRENV_ENV, mapOf("BAR" to "from_direnv"))
        var notified = 0

        DirenvGradleTaskManagerExtension().apply(settings, remote = true) { notified++ }

        assertEquals(mapOf("FOO" to "from_rc"), settings.env)
        assertEquals(1, notified)
    }

    // user data가 없으면(Direnv 꺼짐) env를 바꾸지 않는다
    @Test
    fun configureTasks_noUserData_keepsEnv() {
        val settings = GradleExecutionSettings()
        settings.withEnvironmentVariables(mapOf("FOO" to "from_rc"))

        DirenvGradleTaskManagerExtension().configureTasks("/project", taskId, settings, null)

        assertEquals(mapOf("FOO" to "from_rc"), settings.env)
    }

    // RC env에 같은 키가 있으면 RC 값이 우선하므로 direnv 값을 넣지 않는다
    @Test
    fun mergeAbsent_keyInRcEnv_excluded() {
        val result = DirenvGradleTaskManagerExtension.mergeAbsent(
            mapOf("FOO" to "from_direnv", "BAR" to "from_direnv"),
            mapOf("FOO" to "from_rc"),
        )

        assertEquals(mapOf("BAR" to "from_direnv"), result)
    }

    // RC env가 비어 있으면 direnv 변수를 모두 넣는다
    @Test
    fun mergeAbsent_emptyRcEnv_returnsAllDirenv() {
        val result = DirenvGradleTaskManagerExtension.mergeAbsent(mapOf("FOO" to "bar"), emptyMap())

        assertEquals(mapOf("FOO" to "bar"), result)
    }
}
