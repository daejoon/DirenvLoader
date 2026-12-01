package com.ddoong2.direnvloader.node

import com.ddoong2.direnvloader.DirenvSettings
import com.intellij.execution.configuration.EnvironmentVariablesData
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.io.File

class DirenvNodeRunConfigurationExtensionTest {

    // Direnv가 꺼진 RC는 세션을 만들지 않아 direnv를 실행하지 않는다
    @Test
    fun sessionFor_disabled_returnsNull() {
        assertNull(DirenvNodeRunConfigurationExtension.sessionFor(DirenvSettings(false, false)) {})
        assertNull(DirenvNodeRunConfigurationExtension.sessionFor(null) {})
    }

    // npm RC는 package.json이 있는 디렉토리에서 direnv를 실행한다
    @Test
    fun packageJsonDir_packageJsonPath_returnsParentDirectory() {
        val path = File("/work/app/package.json").path

        assertEquals(File("/work/app").path, DirenvNodeRunConfigurationExtension.packageJsonDir(path))
    }

    // package.json 경로가 없거나 비어 있으면 후보가 없어 resolveWorkDir가 project basePath로 대체한다
    @Test
    fun packageJsonDir_nullOrBlank_returnsNull() {
        assertNull(DirenvNodeRunConfigurationExtension.packageJsonDir(null))
        assertNull(DirenvNodeRunConfigurationExtension.packageJsonDir(" "))
    }

    // 원격 target(WSL·Docker·SSH)이면 로컬 direnv를 실행하지 않고 env를 그대로 둔 채 미지원 알림을 띄운다
    @Test
    fun envDataFor_remote_keepsEnvAndNotifiesWithoutLoading() {
        val current = EnvironmentVariablesData.create(mapOf("FOO" to "from_rc"), true)
        var notified = 0
        var loaded = 0

        val result = DirenvNodeRunConfigurationExtension.envDataFor(current, remote = true, notifyRemote = { notified++ }) {
            loaded++
            mapOf("BAR" to "from_direnv")
        }

        assertEquals(mapOf("FOO" to "from_rc"), result.envs)
        assertEquals(1, notified)
        assertEquals(0, loaded)
    }

    // 로컬 실행이면 direnv 변수를 병합하고 알림을 띄우지 않는다
    @Test
    fun envDataFor_local_mergesDirenv() {
        val current = EnvironmentVariablesData.create(mapOf("FOO" to "from_rc"), true)
        var notified = 0

        val result = DirenvNodeRunConfigurationExtension.envDataFor(current, remote = false, notifyRemote = { notified++ }) {
            mapOf("BAR" to "from_direnv")
        }

        assertEquals(mapOf("FOO" to "from_rc", "BAR" to "from_direnv"), result.envs)
        assertEquals(0, notified)
    }

    // direnv 변수를 넣되 RC env에 같은 키가 있으면 RC 값을 유지한다
    @Test
    fun withDirenv_rcKeyKeepsRcValueAndAddsDirenv() {
        val current = EnvironmentVariablesData.create(mapOf("FOO" to "from_rc"), true)

        val result = DirenvNodeRunConfigurationExtension.withDirenv(current, mapOf("FOO" to "from_direnv", "BAR" to "from_direnv"))

        assertEquals(mapOf("FOO" to "from_rc", "BAR" to "from_direnv"), result.envs)
    }

    // 부모 env 전달 여부(Include system environment variables)는 RC 설정을 그대로 따른다
    @Test
    fun withDirenv_keepsPassParentEnvs() {
        val current = EnvironmentVariablesData.create(emptyMap(), false)

        val result = DirenvNodeRunConfigurationExtension.withDirenv(current, mapOf("BAR" to "from_direnv"))

        assertFalse(result.isPassParentEnvs)
        assertEquals(mapOf("BAR" to "from_direnv"), result.envs)
    }
}
