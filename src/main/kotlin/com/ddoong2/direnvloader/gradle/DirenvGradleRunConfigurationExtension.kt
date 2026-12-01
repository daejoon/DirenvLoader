package com.ddoong2.direnvloader.gradle

import com.ddoong2.direnvloader.DirenvEnvironmentLoader
import com.ddoong2.direnvloader.DirenvRunConfigurationExtension
import com.ddoong2.direnvloader.DirenvSettings
import com.intellij.execution.Executor
import com.intellij.execution.configurations.RunnerSettings
import com.intellij.execution.configurations.SimpleJavaParameters
import com.intellij.openapi.externalSystem.service.execution.ExternalSystemRunConfiguration
import com.intellij.openapi.externalSystem.service.execution.configuration.ExternalSystemRunConfigurationExtension
import com.intellij.openapi.util.UserDataHolderBase
import org.jetbrains.plugins.gradle.service.execution.GradleRunConfiguration

// Gradle 태스크 RC 실행 때 direnv 변수를 계산해 RC user data에 둔다. 탭과 설정 저장은 Java 확장이 브리지를 통해 맡는다.
// updateVMParameters는 ExternalSystemRunnableState.execute가 실행 task를 만들기 직전에 매번 호출하므로,
// 여기서 둔 값이 task → GradleExecutionSettings로 복사돼 DirenvGradleTaskManagerExtension에 전달된다
class DirenvGradleRunConfigurationExtension : ExternalSystemRunConfigurationExtension() {

    override fun isApplicableFor(configuration: ExternalSystemRunConfiguration): Boolean = configuration is GradleRunConfiguration

    override fun updateVMParameters(
        configuration: ExternalSystemRunConfiguration,
        javaParameters: SimpleJavaParameters,
        runnerSettings: RunnerSettings?,
        executor: Executor,
    ) {
        val project = configuration.project
        // ExternalSystemRunConfiguration은 raw 타입으로 상속돼 user data 제네릭이 지워지므로 UserDataHolderBase로 받는다
        val holder: UserDataHolderBase = configuration
        val env = direnvEnvFor(holder.getCopyableUserData(DirenvSettings.KEY), holder.getUserData(DirenvGradleKeys.DIRENV_ENV)) { settings ->
            // 'Gradle project' 경로가 비었거나 없는 디렉토리면 Java RC와 같은 대체 규칙(project basePath)을 쓴다
            val workDir = DirenvRunConfigurationExtension.resolveWorkDir(configuration.settings.externalProjectPath, project.basePath)
            DirenvEnvironmentLoader.load(project, settings, workDir)
        }
        holder.putUserData(DirenvGradleKeys.DIRENV_ENV, env)
    }

    companion object {
        // Direnv가 켜져 있을 때만 direnv를 실행한다. 꺼져 있으면 null을 돌려줘 이전 실행에서 남은 값을 지운다.
        // 설정이 없는 RC(위임 실행용 임시 Gradle RC)는 DirenvGradleDelegateEnvironmentProvider가 둔 값을 유지한다
        @JvmStatic
        internal fun direnvEnvFor(
            settings: DirenvSettings?,
            current: Map<String, String>?,
            load: (DirenvSettings) -> Map<String, String>,
        ): Map<String, String>? = when {
            settings == null -> current
            settings.enabled -> load(settings)
            else -> null
        }
    }
}
