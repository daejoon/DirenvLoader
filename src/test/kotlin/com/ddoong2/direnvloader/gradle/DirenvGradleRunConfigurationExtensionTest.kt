package com.ddoong2.direnvloader.gradle

import com.ddoong2.direnvloader.DirenvSettings
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class DirenvGradleRunConfigurationExtensionTest {

    // Direnv가 켜져 있으면 로드한 변수를 user data 값으로 쓴다
    @Test
    fun direnvEnvFor_enabled_returnsLoadedEnv() {
        val result = DirenvGradleRunConfigurationExtension.direnvEnvFor(DirenvSettings(true, false)) { mapOf("FOO" to "bar") }

        assertEquals(mapOf("FOO" to "bar"), result)
    }

    // Direnv가 꺼져 있으면 direnv를 실행하지 않고 이전 실행 값을 지운다(null)
    @Test
    fun direnvEnvFor_disabled_returnsNullWithoutLoading() {
        var loaded = false

        val result = DirenvGradleRunConfigurationExtension.direnvEnvFor(DirenvSettings(false, false)) { loaded = true; emptyMap() }

        assertNull(result)
        assertEquals(false, loaded)
    }

    // 설정이 없으면(한 번도 저장 안 된 RC) direnv를 실행하지 않는다
    @Test
    fun direnvEnvFor_noSettings_returnsNull() {
        assertNull(DirenvGradleRunConfigurationExtension.direnvEnvFor(null) { mapOf("FOO" to "bar") })
    }
}
