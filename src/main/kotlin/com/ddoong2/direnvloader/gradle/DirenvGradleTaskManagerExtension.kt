package com.ddoong2.direnvloader.gradle

import com.ddoong2.direnvloader.DirenvNotifier
import com.intellij.openapi.externalSystem.model.settings.ExternalSystemExecutionSettings
import com.intellij.openapi.externalSystem.model.task.ExternalSystemTaskId
import com.intellij.openapi.externalSystem.service.execution.ExternalSystemExecutionAware
import org.gradle.util.GradleVersion
import org.jetbrains.plugins.gradle.service.task.GradleTaskManagerExtension
import org.jetbrains.plugins.gradle.settings.GradleExecutionSettings

// Gradle 실행 직전(GradleTaskManager.configureTasks)에 RC user data로 전달된 direnv 변수를 실행 설정 env에 병합한다
class DirenvGradleTaskManagerExtension : GradleTaskManagerExtension {
    override fun configureTasks(
        projectPath: String,
        id: ExternalSystemTaskId,
        settings: GradleExecutionSettings,
        gradleVersion: GradleVersion?,
    ) {
        // 원격 target이면 로컬 경로 기준의 direnv 변수를 넣지 않는다
        val remote = with(ExternalSystemExecutionAware) { settings.hasTargetEnvironmentConfiguration() }
        apply(settings, remote) { id.findProject()?.let(DirenvNotifier::notifyRemoteTargetUnsupported) }
    }

    internal fun apply(
        settings: ExternalSystemExecutionSettings,
        remote: Boolean,
        notifyRemote: () -> Unit,
    ) {
        val direnvEnv = settings.getUserData(DirenvGradleKeys.DIRENV_ENV) ?: return
        if (remote) {
            notifyRemote()
            return
        }
        // 이 시점의 settings.env는 RC env만 담고 있다(ExternalSystemExecuteTaskTask.doExecute의 withEnvironmentVariables)
        mergeAbsent(direnvEnv, settings.env).forEach(settings::addEnvironmentVariable)
    }

    companion object {
        // RC env가 direnv 변수보다 우선하므로 RC env에 없는 키만 골라낸다
        @JvmStatic
        internal fun mergeAbsent(
            direnvEnv: Map<String, String>,
            rcEnv: Map<String, String>,
        ): Map<String, String> = direnvEnv.filterKeys { it !in rcEnv }
    }
}
