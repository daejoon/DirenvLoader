package com.ddoong2.direnvloader

import java.io.File

// direnv 실행 결과. 실패를 예외가 아닌 값으로 돌려줘 호출 경로마다(실행 중단 / 계속) 처리를 다르게 한다
sealed interface DirenvLoadResult {
    data class Loaded(val env: Map<String, String>) : DirenvLoadResult
    data object NotInstalled : DirenvLoadResult
    data class Blocked(val message: String) : DirenvLoadResult
    data class Failed(val message: String) : DirenvLoadResult
}

// direnv CLI 호출 경계. 단위 테스트가 실제 direnv 없이 분기를 검증하도록 분리한다
internal interface DirenvCli {
    fun isInstalled(): Boolean
    fun allow(workDir: File)
    fun exportJson(workDir: File): Map<String, String>
}

// 모든 RC 계열(Java·Gradle·Maven·Node)이 공유하는 direnv 로드 흐름
object DirenvEnvironmentLoader {

    // 설치 확인 → (Trust면) direnv allow → direnv export json 순서로 실행하고 결과를 값으로 돌려준다
    internal fun run(settings: DirenvSettings, workDir: File, cli: DirenvCli): DirenvLoadResult {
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
}
