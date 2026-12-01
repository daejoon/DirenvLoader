package com.ddoong2.direnvloader

import com.intellij.execution.ExecutionException
import com.intellij.openapi.project.Project
import java.io.File

// direnv 실행 결과. 실패를 예외가 아닌 값으로 돌려줘 호출 경로마다(실행 중단 / 계속) 처리를 다르게 한다
sealed interface DirenvLoadResult {
    data class Loaded(
        val env: Map<String, String>,
    ) : DirenvLoadResult

    data object NotInstalled : DirenvLoadResult

    data class Blocked(
        val message: String,
    ) : DirenvLoadResult

    data class Failed(
        val message: String,
    ) : DirenvLoadResult
}

// direnv CLI 호출 경계. 단위 테스트가 실제 direnv 없이 분기를 검증하도록 분리한다
internal interface DirenvCli {
    fun isInstalled(): Boolean

    fun allow(workDir: File)

    fun exportJson(workDir: File): Map<String, String>
}

// 모든 RC 계열(Java·Gradle·Maven·Node)이 공유하는 direnv 로드 흐름
object DirenvEnvironmentLoader {
    // 실제 direnv CLI
    private object CommandLineCli : DirenvCli {
        override fun isInstalled() = DirenvCommandExecutor.isDirenvInstalled()

        override fun allow(workDir: File) = DirenvCommandExecutor.allow(workDir)

        override fun exportJson(workDir: File) = DirenvCommandExecutor.exportJson(workDir)
    }

    // 실패하면 알림 후 ExecutionException을 던져 실행을 중단시킨다 (Java·Gradle·Node 경로)
    @Throws(ExecutionException::class)
    fun load(
        project: Project,
        settings: DirenvSettings,
        workDir: File,
    ): Map<String, String> = load(settings, workDir, CommandLineCli) { notify(project, it) }

    // 실패하면 알림만 하고 빈 맵을 돌려준다. IDE가 확장의 예외를 삼켜 실행을 멈출 수 없는 경로(Maven 스크립트 방식)에서 쓴다
    fun loadOrEmpty(
        project: Project,
        settings: DirenvSettings,
        workDir: File,
    ): Map<String, String> = loadOrEmpty(settings, workDir, CommandLineCli) { notify(project, it) }

    private fun notify(
        project: Project,
        result: DirenvLoadResult,
    ) {
        when (result) {
            is DirenvLoadResult.Loaded -> DirenvNotifier.notifyLoaded(project, result.env.size)
            DirenvLoadResult.NotInstalled -> DirenvNotifier.notifyNotInstalled(project)
            is DirenvLoadResult.Blocked -> DirenvNotifier.notifyBlocked(project)
            is DirenvLoadResult.Failed -> DirenvNotifier.notifyError(project, result.message)
        }
    }

    // 설치 확인 → (Trust면) direnv allow → direnv export json 순서로 실행하고 결과를 값으로 돌려준다
    internal fun run(
        settings: DirenvSettings,
        workDir: File,
        cli: DirenvCli,
    ): DirenvLoadResult {
        if (!cli.isInstalled()) {
            return DirenvLoadResult.NotInstalled
        }
        return try {
            if (settings.trust) {
                cli.allow(workDir)
            }
            DirenvLoadResult.Loaded(cli.exportJson(workDir))
        } catch (e: DirenvBlockedException) {
            DirenvLoadResult.Blocked(e.message ?: "")
        } catch (e: DirenvException) {
            DirenvLoadResult.Failed(e.message ?: "")
        }
    }

    @Throws(ExecutionException::class)
    internal fun load(
        settings: DirenvSettings,
        workDir: File,
        cli: DirenvCli,
        report: (DirenvLoadResult) -> Unit,
    ): Map<String, String> {
        val result = run(settings, workDir, cli)
        report(result)
        return when (result) {
            is DirenvLoadResult.Loaded -> result.env
            DirenvLoadResult.NotInstalled -> throw ExecutionException("direnv is not installed.")
            is DirenvLoadResult.Blocked -> throw ExecutionException(result.message)
            is DirenvLoadResult.Failed -> throw ExecutionException(result.message)
        }
    }

    internal fun loadOrEmpty(
        settings: DirenvSettings,
        workDir: File,
        cli: DirenvCli,
        report: (DirenvLoadResult) -> Unit,
    ): Map<String, String> {
        val result = run(settings, workDir, cli)
        report(result)
        return (result as? DirenvLoadResult.Loaded)?.env ?: emptyMap()
    }
}
