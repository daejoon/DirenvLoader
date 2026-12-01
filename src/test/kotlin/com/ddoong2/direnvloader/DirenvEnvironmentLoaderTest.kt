package com.ddoong2.direnvloader

import com.intellij.execution.ExecutionException
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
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

    // load: 성공하면 변수 맵을 돌려주고 결과를 알림으로 보고한다
    @Test
    fun load_loaded_returnsEnvAndReports() {
        val reported = mutableListOf<DirenvLoadResult>()

        val env = DirenvEnvironmentLoader.load(
            DirenvSettings(true, false),
            workDir,
            FakeCli(env = mapOf("FOO" to "bar")),
        ) { reported += it }

        assertEquals(mapOf("FOO" to "bar"), env)
        assertEquals(listOf<DirenvLoadResult>(DirenvLoadResult.Loaded(mapOf("FOO" to "bar"))), reported)
    }

    // load: 미설치면 알림 후 ExecutionException으로 실행을 중단시킨다
    @Test
    fun load_notInstalled_reportsAndThrows() {
        val reported = mutableListOf<DirenvLoadResult>()

        assertThrows(ExecutionException::class.java) {
            DirenvEnvironmentLoader.load(DirenvSettings(true, false), workDir, FakeCli(installed = false)) { reported += it }
        }
        assertEquals(listOf<DirenvLoadResult>(DirenvLoadResult.NotInstalled), reported)
    }

    // load: blocked면 알림 후 ExecutionException으로 실행을 중단시킨다
    @Test
    fun load_blocked_reportsAndThrows() {
        val reported = mutableListOf<DirenvLoadResult>()
        val cli = FakeCli(exportError = DirenvBlockedException(".envrc is blocked"))

        val error = assertThrows(ExecutionException::class.java) {
            DirenvEnvironmentLoader.load(DirenvSettings(true, false), workDir, cli) { reported += it }
        }
        assertEquals(".envrc is blocked", error.message)
        assertEquals(listOf<DirenvLoadResult>(DirenvLoadResult.Blocked(".envrc is blocked")), reported)
    }

    // load: 명령 실패면 알림 후 ExecutionException으로 실행을 중단시킨다
    @Test
    fun load_failed_reportsAndThrows() {
        val cli = FakeCli(exportError = DirenvException("boom"))

        val error = assertThrows(ExecutionException::class.java) {
            DirenvEnvironmentLoader.load(DirenvSettings(true, false), workDir, cli) {}
        }
        assertEquals("boom", error.message)
    }

    // loadOrEmpty: 실패해도 예외 없이 알림만 하고 빈 맵을 돌려준다 (Maven 스크립트 방식)
    @Test
    fun loadOrEmpty_blocked_reportsAndReturnsEmpty() {
        val reported = mutableListOf<DirenvLoadResult>()
        val cli = FakeCli(exportError = DirenvBlockedException(".envrc is blocked"))

        val env = DirenvEnvironmentLoader.loadOrEmpty(DirenvSettings(true, false), workDir, cli) { reported += it }

        assertEquals(emptyMap<String, String>(), env)
        assertEquals(listOf<DirenvLoadResult>(DirenvLoadResult.Blocked(".envrc is blocked")), reported)
    }

    // loadOrEmpty: direnv 미설치여도 예외 없이 알림만 하고 빈 맵을 돌려준다 (Maven 스크립트 방식은 실행을 계속한다)
    @Test
    fun loadOrEmpty_notInstalled_reportsAndReturnsEmpty() {
        val reported = mutableListOf<DirenvLoadResult>()

        val env = DirenvEnvironmentLoader.loadOrEmpty(DirenvSettings(true, false), workDir, FakeCli(installed = false)) { reported += it }

        assertEquals(emptyMap<String, String>(), env)
        assertEquals(listOf<DirenvLoadResult>(DirenvLoadResult.NotInstalled), reported)
    }

    // loadOrEmpty: 성공하면 변수 맵을 돌려준다
    @Test
    fun loadOrEmpty_loaded_returnsEnv() {
        val env = DirenvEnvironmentLoader.loadOrEmpty(DirenvSettings(true, false), workDir, FakeCli(env = mapOf("FOO" to "bar"))) {}

        assertEquals(mapOf("FOO" to "bar"), env)
    }
}
