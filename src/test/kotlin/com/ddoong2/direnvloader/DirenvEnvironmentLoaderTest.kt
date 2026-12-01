package com.ddoong2.direnvloader

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.io.File

class DirenvEnvironmentLoaderTest {

    private val workDir = File("/tmp/project")

    // 테스트용 direnv CLI: 설치 여부·export 결과·발생시킬 예외를 지정하고 allow 호출을 기록한다
    private class FakeCli(
        private val installed: Boolean = true,
        private val env: Map<String, String> = emptyMap(),
        private val exportError: DirenvException? = null,
    ) : DirenvCli {
        val allowedDirs = mutableListOf<File>()
        override fun isInstalled() = installed
        override fun allow(workDir: File) {
            allowedDirs += workDir
        }
        override fun exportJson(workDir: File): Map<String, String> {
            exportError?.let { throw it }
            return env
        }
    }

    // direnv가 설치되지 않았으면 NotInstalled
    @Test
    fun run_notInstalled_returnsNotInstalled() {
        val result = DirenvEnvironmentLoader.run(DirenvSettings(true, false), workDir, FakeCli(installed = false))

        assertEquals(DirenvLoadResult.NotInstalled, result)
    }

    // export 성공 시 변수 맵을 Loaded로 돌려준다
    @Test
    fun run_exportSucceeds_returnsLoadedEnv() {
        val result = DirenvEnvironmentLoader.run(DirenvSettings(true, false), workDir, FakeCli(env = mapOf("FOO" to "bar")))

        assertEquals(DirenvLoadResult.Loaded(mapOf("FOO" to "bar")), result)
    }

    // Trust가 켜져 있으면 export 전에 작업 디렉토리에서 direnv allow 실행
    @Test
    fun run_trustEnabled_allowsWorkDir() {
        val cli = FakeCli()

        DirenvEnvironmentLoader.run(DirenvSettings(true, true), workDir, cli)

        assertEquals(listOf(workDir), cli.allowedDirs)
    }

    // Trust가 꺼져 있으면 direnv allow를 실행하지 않는다
    @Test
    fun run_trustDisabled_doesNotAllow() {
        val cli = FakeCli()

        DirenvEnvironmentLoader.run(DirenvSettings(true, false), workDir, cli)

        assertEquals(emptyList<File>(), cli.allowedDirs)
    }

    // .envrc가 blocked면 Blocked
    @Test
    fun run_blocked_returnsBlocked() {
        val cli = FakeCli(exportError = DirenvBlockedException(".envrc is blocked"))

        val result = DirenvEnvironmentLoader.run(DirenvSettings(true, false), workDir, cli)

        assertEquals(DirenvLoadResult.Blocked(".envrc is blocked"), result)
    }

    // 그 밖의 direnv 실패는 Failed
    @Test
    fun run_commandFails_returnsFailed() {
        val cli = FakeCli(exportError = DirenvException("direnv export failed (exit code 1): boom"))

        val result = DirenvEnvironmentLoader.run(DirenvSettings(true, false), workDir, cli)

        assertEquals(DirenvLoadResult.Failed("direnv export failed (exit code 1): boom"), result)
    }
}
