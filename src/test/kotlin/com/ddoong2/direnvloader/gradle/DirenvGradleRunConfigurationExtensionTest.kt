package com.ddoong2.direnvloader.gradle

import com.ddoong2.direnvloader.DirenvSettings
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class DirenvGradleRunConfigurationExtensionTest {
    // Direnv가 켜져 있으면 로드한 변수를 user data 값으로 쓴다
    @Test
    fun direnvEnvFor_enabled_returnsLoadedEnv() {
        val result = DirenvGradleRunConfigurationExtension.direnvEnvFor(DirenvSettings(true, false), null) { mapOf("FOO" to "bar") }

        assertEquals(mapOf("FOO" to "bar"), result)
    }

    // Direnv가 꺼져 있으면 direnv를 실행하지 않고 이전 실행 값을 지운다(null)
    @Test
    fun direnvEnvFor_disabled_returnsNullWithoutLoading() {
        var loaded = false

        val result = DirenvGradleRunConfigurationExtension.direnvEnvFor(DirenvSettings(false, false), mapOf("OLD" to "value")) {
            loaded = true
            emptyMap()
        }

        assertNull(result)
        assertEquals(false, loaded)
    }

    // 원격 target(WSL·Docker·SSH) 실행이면 direnv를 실행하지 않고 미지원 알림만 띄운다(값은 null)
    @Test
    fun direnvEnvFor_enabledRemote_notifiesWithoutLoading() {
        var loaded = false
        var notified = 0

        val result = DirenvGradleRunConfigurationExtension.direnvEnvFor(
            DirenvSettings(true, false),
            mapOf("OLD" to "value"),
            remote = true,
            notifyRemote = { notified++ },
        ) {
            loaded = true
            mapOf("FOO" to "bar")
        }

        assertNull(result)
        assertEquals(false, loaded)
        assertEquals(1, notified)
    }

    // 설정이 없는 RC(위임 실행의 임시 Gradle RC 등)는 direnv를 실행하지 않고 이미 둔 값을 유지한다
    @Test
    fun direnvEnvFor_noSettings_keepsCurrentValue() {
        val current = mapOf("FROM" to "delegate")

        val result = DirenvGradleRunConfigurationExtension.direnvEnvFor(null, current) { mapOf("FOO" to "bar") }

        assertEquals(current, result)
    }
}
