package com.ddoong2.direnvloader.gradle

import com.ddoong2.direnvloader.DirenvSettings
import com.intellij.execution.Executor
import com.intellij.execution.configurations.RunProfile
import com.intellij.execution.configurations.RunProfileState
import com.intellij.execution.runners.ExecutionEnvironment
import com.intellij.openapi.util.UserDataHolderBase
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import javax.swing.Icon

class DirenvGradleDelegateEnvironmentProviderTest {
    // 원래 RC를 대신하는 테스트용 RunProfile (RunConfigurationBase처럼 user data를 가진다)
    private class FakeProfile(
        settings: DirenvSettings?,
    ) : UserDataHolderBase(),
        RunProfile {
        init {
            putCopyableUserData(DirenvSettings.KEY, settings)
        }

        override fun getState(
            executor: Executor,
            environment: ExecutionEnvironment,
        ): RunProfileState? = null

        override fun getName() = "fake"

        override fun getIcon(): Icon? = null
    }

    // 원래 RC에서 Direnv가 켜져 있으면 그 설정을 돌려준다
    @Test
    fun enabledSettings_enabled_returnsSettings() {
        assertEquals(
            DirenvSettings(true, true),
            DirenvGradleDelegateEnvironmentProvider.enabledSettings(FakeProfile(DirenvSettings(true, true))),
        )
    }

    // 원래 RC에서 Direnv가 꺼져 있으면 위임 실행에 개입하지 않는다
    @Test
    fun enabledSettings_disabled_returnsNull() {
        assertNull(DirenvGradleDelegateEnvironmentProvider.enabledSettings(FakeProfile(DirenvSettings(false, false))))
    }

    // 자기 자신은 건너뛰고 첫 번째로 적용 가능한 provider를 고른다
    @Test
    fun selectDelegate_skipsSelfAndPicksFirstApplicable() {
        val result = DirenvGradleDelegateEnvironmentProvider.selectDelegate(
            listOf("self", "groovy", "application", "other"),
            isSelf = { it == "self" },
            isApplicable = { it == "application" || it == "other" || it == "self" },
        )

        assertEquals("application", result)
    }

    // 적용 가능한 다른 provider가 없으면 null
    @Test
    fun selectDelegate_noOtherApplicable_returnsNull() {
        assertNull(DirenvGradleDelegateEnvironmentProvider.selectDelegate(listOf("self", "groovy"), { it == "self" }, { it == "self" }))
    }
}
