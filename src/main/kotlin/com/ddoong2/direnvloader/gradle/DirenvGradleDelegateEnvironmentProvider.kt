package com.ddoong2.direnvloader.gradle

import com.ddoong2.direnvloader.DirenvEnvironmentLoader
import com.ddoong2.direnvloader.DirenvNotifier
import com.ddoong2.direnvloader.DirenvRunConfigurationExtension
import com.ddoong2.direnvloader.DirenvSettings
import com.intellij.execution.CommonProgramRunConfigurationParameters
import com.intellij.execution.Executor
import com.intellij.execution.configurations.ModuleBasedConfiguration
import com.intellij.execution.configurations.RunConfigurationBase
import com.intellij.execution.configurations.RunProfile
import com.intellij.execution.runners.ExecutionEnvironment
import com.intellij.execution.util.ProgramParametersUtil
import com.intellij.openapi.externalSystem.service.execution.ExternalSystemRunConfiguration
import com.intellij.openapi.project.Project
import com.intellij.openapi.util.UserDataHolderBase
import com.intellij.task.ExecuteRunConfigurationTask
import org.jetbrains.plugins.gradle.execution.build.GradleExecutionEnvironmentProvider
import java.io.File

// 'Build and run using: Gradle' 위임 실행에 direnv 변수를 넣는다.
// 위임 실행은 JavaRunConfigurationExtensionManager를 거치지 않고 임시 Gradle RC를 새로 만들므로,
// order="first"로 먼저 선택된 뒤 실제 환경 생성은 다른 provider에 맡기고 그 임시 RC에 direnv 변수를 둔다.
// 이후 주입은 DirenvGradleTaskManagerExtension이 Gradle 태스크 RC와 같은 경로로 처리한다
class DirenvGradleDelegateEnvironmentProvider : GradleExecutionEnvironmentProvider {
    override fun isApplicable(task: ExecuteRunConfigurationTask): Boolean =
        enabledSettings(task.runProfile) != null && delegateFor(task) != null

    override fun createExecutionEnvironment(
        project: Project,
        task: ExecuteRunConfigurationTask,
        executor: Executor,
    ): ExecutionEnvironment? {
        val environment = delegateFor(task)?.createExecutionEnvironment(project, task, executor) ?: return null
        val settings = enabledSettings(task.runProfile) ?: return environment
        val gradleConfiguration = environment.runnerAndConfigurationSettings?.configuration as? ExternalSystemRunConfiguration
            ?: return environment
        // 원격 target이면 direnv를 실행하지 않고 알림만 띄운다(Gradle 태스크 RC와 같은 규칙)
        val direnvEnv = DirenvGradleRunConfigurationExtension.direnvEnvFor(
            settings,
            current = null,
            remote = DirenvGradleRunConfigurationExtension.isRemoteRun(gradleConfiguration, project),
            notifyRemote = { DirenvNotifier.notifyRemoteTargetUnsupported(project) },
        ) { DirenvEnvironmentLoader.load(project, it, workDir(project, task.runProfile)) }
        val holder: UserDataHolderBase = gradleConfiguration
        holder.putUserData(DirenvGradleKeys.DIRENV_ENV, direnvEnv)
        return environment
    }

    private fun delegateFor(task: ExecuteRunConfigurationTask): GradleExecutionEnvironmentProvider? =
        selectDelegate(
            GradleExecutionEnvironmentProvider.EP_NAME.extensionList,
            isSelf = { it is DirenvGradleDelegateEnvironmentProvider },
            isApplicable = { it.isApplicable(task) },
        )

    // 원래 Java RC와 같은 규칙: RC working directory(매크로 확장) → project basePath → 모듈 content root
    private fun workDir(
        project: Project,
        runProfile: RunProfile,
    ): File {
        val module = (runProfile as? ModuleBasedConfiguration<*, *>)?.configurationModule?.module
        val workingDirectory = (runProfile as? CommonProgramRunConfigurationParameters)
            ?.let { ProgramParametersUtil.getWorkingDir(it, project, module) }
        val contentRoots = (runProfile as? RunConfigurationBase<*>)?.let(DirenvRunConfigurationExtension::moduleContentRoots).orEmpty()
        return DirenvRunConfigurationExtension.resolveWorkDir(workingDirectory, project.basePath, contentRoots)
    }

    companion object {
        // 원래 RC에서 Direnv가 켜져 있을 때만 설정을 돌려준다. 꺼져 있으면 위임 실행에 개입하지 않는다
        @JvmStatic
        internal fun enabledSettings(runProfile: RunProfile?): DirenvSettings? =
            (runProfile as? UserDataHolderBase)?.getCopyableUserData(DirenvSettings.KEY)?.takeIf { it.enabled }

        // GradleProjectTaskRunner와 같은 규칙(첫 번째 적용 가능 provider)으로 고르되 자기 자신은 뺀다
        @JvmStatic
        internal fun <T> selectDelegate(
            providers: List<T>,
            isSelf: (T) -> Boolean,
            isApplicable: (T) -> Boolean,
        ): T? = providers.firstOrNull { !isSelf(it) && isApplicable(it) }
    }
}
