package com.ddoong2.direnvloader.maven

import com.ddoong2.direnvloader.DirenvEnvironmentLoader
import com.ddoong2.direnvloader.DirenvRunConfigurationExtension
import com.ddoong2.direnvloader.DirenvSettings
import com.intellij.execution.configurations.ParametersList
import com.intellij.execution.runners.ExecutionEnvironment
import com.intellij.openapi.util.UserDataHolderBase
import org.jetbrains.idea.maven.execution.MavenRunConfiguration
import org.jetbrains.idea.maven.execution.MavenRunner
import org.jetbrains.idea.maven.execution.run.MavenExecutionConfigurator
import org.jetbrains.idea.maven.execution.run.MavenExecutionConfiguratorProvider

// Maven 스크립트 방식(maven.use.scripts=true, 2026.1 기본값) 실행 env에 direnv 변수를 넣는다.
// JVM 방식(maven.use.scripts=false)은 MavenCommandLineState가 updateJavaParameters를 호출하므로 기존 Java 확장이 처리한다.
// 원격 target이면 IDE가 MavenTargetShCommandLineState를 쓰고 이 확장점을 호출하지 않으므로 direnv 변수가 들어가지 않는다.
// 그 실행의 미지원 알림은 DirenvMavenRemoteTargetListener가 띄운다
class DirenvMavenExecutionConfiguratorProvider : MavenExecutionConfiguratorProvider {
    override fun createConfigurator(
        environment: ExecutionEnvironment,
        myConfiguration: MavenRunConfiguration,
    ): MavenExecutionConfigurator? {
        val configuration = myConfiguration
        val project = configuration.project
        // MavenRunConfiguration은 raw 타입으로 상속돼 user data 제네릭이 지워지므로 UserDataHolderBase로 받는다
        val holder: UserDataHolderBase = configuration
        val settings = holder.getCopyableUserData(DirenvSettings.KEY)
        return configuratorFor(settings) { env ->
            settings ?: return@configuratorFor
            val workDir = DirenvRunConfigurationExtension.resolveWorkDir(configuration.runnerParameters.workingDirPath, project.basePath)
            // IDE가 이 확장의 예외를 삼켜 실행을 멈출 수 없으므로 실패는 알림만 하고 direnv 변수 없이 계속한다
            val direnvEnv = DirenvEnvironmentLoader.loadOrEmpty(project, settings, workDir)
            val rcEnv = (configuration.runnerSettings ?: MavenRunner.getInstance(project).settings).environmentProperties
            overrideExceptRc(env, direnvEnv, rcEnv)
        }
    }

    companion object {
        // MavenShCommandLineState가 env 맵에 직접 넣는 키. JDK 선택·디버그 에이전트·프로젝트 경로가 바뀌지 않도록 덮어쓰지 않는다
        private val IDE_MANAGED_KEYS = setOf("JAVA_HOME", "MAVEN_OPTS", "MAVEN_BASEDIR")

        // Direnv가 켜진 RC만 configurator를 만든다. null이면 IDE가 건너뛴다
        @JvmStatic
        internal fun configuratorFor(
            settings: DirenvSettings?,
            apply: (MutableMap<String, String>) -> Unit,
        ): MavenExecutionConfigurator? {
            if (settings?.enabled != true) {
                return null
            }
            return object : MavenExecutionConfigurator {
                override fun configureParameters(
                    env: MutableMap<String, String>,
                    parametersList: ParametersList,
                ) = apply(env)
            }
        }

        // env 맵에는 로그인 셸 env + RC env + IDE 관리 키가 섞여 있다.
        // RC env와 IDE 관리 키를 뺀 나머지(셸 값)만 direnv 값으로 덮어쓴다
        @JvmStatic
        internal fun overrideExceptRc(
            env: MutableMap<String, String>,
            direnvEnv: Map<String, String>,
            rcEnv: Map<String, String>,
        ) {
            direnvEnv
                .filterKeys { it !in rcEnv && it !in IDE_MANAGED_KEYS }
                .forEach { (key, value) -> env[key] = value }
        }
    }
}
