package com.ddoong2.direnvloader.node

import com.ddoong2.direnvloader.DirenvEnvironmentLoader
import com.ddoong2.direnvloader.DirenvNotifier
import com.ddoong2.direnvloader.DirenvRunConfigurationExtension
import com.ddoong2.direnvloader.DirenvSettings
import com.ddoong2.direnvloader.DirenvSettingsEditor
import com.ddoong2.direnvloader.DirenvSettingsSerializer
import com.intellij.execution.configuration.EnvironmentVariablesData
import com.intellij.execution.runners.ExecutionEnvironment
import com.intellij.execution.target.local.LocalTargetEnvironmentRequest
import com.intellij.javascript.nodejs.execution.AbstractNodeTargetRunProfile
import com.intellij.javascript.nodejs.execution.NodeTargetRun
import com.intellij.javascript.nodejs.execution.runConfiguration.AbstractNodeRunConfigurationExtension
import com.intellij.javascript.nodejs.execution.runConfiguration.NodeRunConfigurationLaunchSession
import com.intellij.lang.javascript.buildTools.npm.rc.NpmRunConfiguration
import com.intellij.openapi.options.SettingsEditor
import com.jetbrains.nodejs.run.NodeJsRunConfiguration
import org.jdom.Element
import java.io.File

// Node RC(Node.js·npm 등 AbstractNodeTargetRunProfile)에 Direnv 탭을 붙이고 direnv 변수를 넣는다.
// Node RC는 Java 확장(RunConfigurationExtension)을 거치지 않으므로 JavaScript 플러그인의 확장점을 따로 쓴다
class DirenvNodeRunConfigurationExtension : AbstractNodeRunConfigurationExtension() {
    // Java RC와 같은 ID·속성으로 저장한다(spec 변경 5 제약)
    override fun getSerializationId(): String = DirenvRunConfigurationExtension.SERIALIZATION_ID

    override fun readExternal(
        runConfiguration: AbstractNodeTargetRunProfile,
        element: Element,
    ) {
        runConfiguration.putCopyableUserData(DirenvSettings.KEY, DirenvSettingsSerializer.read(element))
    }

    override fun writeExternal(
        runConfiguration: AbstractNodeTargetRunProfile,
        element: Element,
    ) {
        DirenvSettingsSerializer.write(runConfiguration.getCopyableUserData(DirenvSettings.KEY), element)
    }

    override fun getEditorTitle(): String = "Direnv"

    override fun isApplicableFor(configuration: AbstractNodeTargetRunProfile): Boolean = true

    override fun <P : AbstractNodeTargetRunProfile> createEditor(configuration: P): SettingsEditor<P> = DirenvSettingsEditor()

    // Node.js·npm 실행 상태는 RC env를 envData에 채운 뒤 addNodeOptionsTo를 호출하므로, 그 시점에 direnv 변수를 병합한다
    // (IU 2026.1.5 NodeJsRunProfileState·NpmRunProfileState.startProcess 바이트코드)
    override fun createLaunchSession(
        configuration: AbstractNodeTargetRunProfile,
        environment: ExecutionEnvironment,
    ): NodeRunConfigurationLaunchSession? {
        val settings = configuration.getCopyableUserData(DirenvSettings.KEY)
        return sessionFor(settings) { targetRun ->
            settings ?: return@sessionFor
            val project = configuration.project
            targetRun.envData = envDataFor(
                targetRun.envData,
                remote = targetRun.request !is LocalTargetEnvironmentRequest,
                notifyRemote = { DirenvNotifier.notifyRemoteTargetUnsupported(project) },
                // 실패하면 DirenvEnvironmentLoader가 알림 후 ExecutionException으로 실행을 중단시킨다
                load = { DirenvEnvironmentLoader.load(project, settings, nodeWorkDir(configuration)) },
            )
        }
    }

    // RC 종류별 작업 디렉토리 후보. 후보가 null·빈 값·없는 디렉토리면 resolveWorkDir가 project basePath로 대체한다
    private fun nodeWorkDir(configuration: AbstractNodeTargetRunProfile): File {
        val candidate = when (configuration) {
            is NodeJsRunConfiguration -> configuration.workingDirectory
            is NpmRunConfiguration -> packageJsonDir(configuration.runSettings.packageJsonSystemDependentPath)
            else -> null
        }
        return DirenvRunConfigurationExtension.resolveWorkDir(candidate, configuration.project.basePath)
    }

    companion object {
        // Direnv가 켜진 RC만 세션을 만든다. null이면 IDE가 건너뛴다
        @JvmStatic
        internal fun sessionFor(
            settings: DirenvSettings?,
            apply: (NodeTargetRun) -> Unit,
        ): NodeRunConfigurationLaunchSession? {
            if (settings?.enabled != true) {
                return null
            }
            return object : NodeRunConfigurationLaunchSession() {
                override fun addNodeOptionsTo(targetRun: NodeTargetRun) = apply(targetRun)
            }
        }

        // direnv 변수 위에 RC env를 덮는다(RC 우선). 부모 env 전달 여부와 env 파일 설정은 with(Map)이 그대로 유지한다
        // npm RC의 package.json 경로를 그 상위 디렉토리로 바꾼다. 경로가 없으면 null을 돌려 basePath 대체 규칙에 맡긴다
        @JvmStatic
        internal fun packageJsonDir(packageJsonPath: String?): String? =
            packageJsonPath?.takeIf { it.isNotBlank() }?.let { File(it).parent }

        // 원격 target이면 로컬 .envrc 값을 원격 프로세스에 넣지 않고(로컬 실행에만 적용) 알림만 띄운다
        @JvmStatic
        internal fun envDataFor(
            current: EnvironmentVariablesData,
            remote: Boolean,
            notifyRemote: () -> Unit,
            load: () -> Map<String, String>,
        ): EnvironmentVariablesData {
            if (remote) {
                notifyRemote()
                return current
            }
            return withDirenv(current, load())
        }

        @JvmStatic
        internal fun withDirenv(
            current: EnvironmentVariablesData,
            direnvEnv: Map<String, String>,
        ): EnvironmentVariablesData = current.with(DirenvRunConfigurationExtension.mergeEnvironment(direnvEnv, current.envs))
    }
}
