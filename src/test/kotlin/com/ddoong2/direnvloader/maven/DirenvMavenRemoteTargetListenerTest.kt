package com.ddoong2.direnvloader.maven

import com.ddoong2.direnvloader.DirenvSettings
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DirenvMavenRemoteTargetListenerTest {

    // Direnv를 켠 RC가 스크립트 방식으로 원격 target에서 실행되면 direnv 변수가 빠지므로 알림 대상이다
    @Test
    fun isRemoteScriptRun_enabledScriptsRemote_true() {
        assertTrue(DirenvMavenRemoteTargetListener.isRemoteScriptRun(DirenvSettings(true, false), useScripts = true, localTarget = false))
    }

    // 로컬 실행은 configurator가 direnv 변수를 넣으므로 알림 대상이 아니다
    @Test
    fun isRemoteScriptRun_localTarget_false() {
        assertFalse(DirenvMavenRemoteTargetListener.isRemoteScriptRun(DirenvSettings(true, false), useScripts = true, localTarget = true))
    }

    // 레거시 JVM 방식(maven.use.scripts=false)은 원격 판정 없이 MavenCommandLineState로 실행되므로 알림 대상이 아니다
    @Test
    fun isRemoteScriptRun_legacyMode_false() {
        assertFalse(DirenvMavenRemoteTargetListener.isRemoteScriptRun(DirenvSettings(true, false), useScripts = false, localTarget = false))
    }

    // Direnv를 끈 RC는 원격이어도 알림을 띄우지 않는다
    @Test
    fun isRemoteScriptRun_disabled_false() {
        assertFalse(DirenvMavenRemoteTargetListener.isRemoteScriptRun(DirenvSettings(false, false), useScripts = true, localTarget = false))
        assertFalse(DirenvMavenRemoteTargetListener.isRemoteScriptRun(null, useScripts = true, localTarget = false))
    }
}
