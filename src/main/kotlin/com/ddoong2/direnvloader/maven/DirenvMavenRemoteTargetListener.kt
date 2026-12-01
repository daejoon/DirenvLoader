package com.ddoong2.direnvloader.maven

import com.ddoong2.direnvloader.DirenvNotifier
import com.ddoong2.direnvloader.DirenvSettings
import com.intellij.execution.ExecutionListener
import com.intellij.execution.runners.ExecutionEnvironment
import com.intellij.execution.target.local.LocalTargetEnvironmentRequest
import com.intellij.openapi.util.UserDataHolderBase
import com.intellij.openapi.util.registry.Registry
import org.jetbrains.idea.maven.execution.MavenRunConfiguration

// Maven 스크립트 방식이 원격 target(WSL·Docker·SSH)에서 실행되면 IDE가 MavenTargetShCommandLineState를 쓰고
// configurator 확장점을 호출하지 않아 direnv 변수가 빠진다. 그 실행을 MavenRunConfiguration.getState와 같은 조건으로 가려 알린다
class DirenvMavenRemoteTargetListener : ExecutionListener {
    override fun processStarting(
        executorId: String,
        env: ExecutionEnvironment,
    ) {
        val configuration = env.runProfile as? MavenRunConfiguration ?: return
        // MavenRunConfiguration은 raw 타입으로 상속돼 user data 제네릭이 지워지므로 UserDataHolderBase로 받는다
        val holder: UserDataHolderBase = configuration
        val remote = isRemoteScriptRun(
            holder.getCopyableUserData(DirenvSettings.KEY),
            useScripts = Registry.`is`(USE_SCRIPTS_KEY),
            localTarget = env.targetEnvironmentRequest is LocalTargetEnvironmentRequest,
        )
        if (remote) {
            DirenvNotifier.notifyRemoteTargetUnsupported(env.project)
        }
    }

    companion object {
        // MavenRunConfiguration.getState가 실행 방식을 고를 때 보는 registry 키
        private const val USE_SCRIPTS_KEY = "maven.use.scripts"

        // 레거시 JVM 방식은 원격 판정 없이 MavenCommandLineState로 실행되므로 스크립트 방식의 원격 실행만 고른다
        @JvmStatic
        internal fun isRemoteScriptRun(
            settings: DirenvSettings?,
            useScripts: Boolean,
            localTarget: Boolean,
        ): Boolean = settings?.enabled == true && useScripts && !localTarget
    }
}
