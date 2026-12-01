import org.jetbrains.changelog.Changelog
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("java")
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.intellij.platform)
    alias(libs.plugins.changelog)
    alias(libs.plugins.ktlint)
}

group = providers.gradleProperty("pluginGroup").get()
version = providers.gradleProperty("pluginVersion").get()

repositories {
    mavenCentral()
    intellijPlatform {
        defaultRepositories()
    }
}

dependencies {
    intellijPlatform {
        val type = providers.gradleProperty("platformType")
        val version = providers.gradleProperty("platformVersion")
        create(type, version)

        bundledPlugin("com.intellij.java")
        bundledPlugin("com.intellij.spring.boot")
        bundledPlugin("com.intellij.gradle")
        bundledPlugin("org.jetbrains.idea.maven")
        bundledPlugin("JavaScript")
        bundledPlugin("NodeJS")

        // Plugin Verifier 1.403의 ClosedFileSystemException 회귀를 회피하기 위해 1.402로 고정
        pluginVerifier("1.402")

        testFramework(org.jetbrains.intellij.platform.gradle.TestFrameworkType.Platform)
    }

    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    // IntelliJ Platform SDK 테스트 프레임워크가 junit.framework.TestCase를 참조하므로 런타임에 필요
    testRuntimeOnly(libs.junit4)
    testRuntimeOnly(libs.junit.platform.launcher)
}

intellijPlatform {
    pluginConfiguration {
        name = providers.gradleProperty("pluginName")
        version = providers.gradleProperty("pluginVersion")

        // CHANGELOG.md에서 현재 버전 또는 Unreleased 변경 내역을 HTML로 변환하여 주입
        changeNotes = provider {
            changelog.renderItem(
                changelog.getOrNull(providers.gradleProperty("pluginVersion").get())
                    ?: changelog.getUnreleased(),
                Changelog.OutputType.HTML,
            )
        }

        ideaVersion {
            sinceBuild = providers.gradleProperty("sinceBuildVersion")
            untilBuild = providers.gradleProperty("untilBuildVersion")
        }
    }

    // 플러그인 서명 설정 (환경변수 미설정 시 자동 스킵)
    signing {
        certificateChain = providers.environmentVariable("CERTIFICATE_CHAIN")
        privateKey = providers.environmentVariable("PRIVATE_KEY")
        password = providers.environmentVariable("PRIVATE_KEY_PASSWORD")
    }

    // JetBrains Marketplace 배포 설정
    publishing {
        token = providers.environmentVariable("PUBLISH_TOKEN")
        // 버전에 alpha/beta/rc 포함 시 beta 채널, 아니면 default 채널
        channels = providers.gradleProperty("pluginVersion").map {
            listOf(
                if (it.contains("beta") || it.contains("rc") || it.contains("alpha")) "beta" else "default",
            )
        }
    }

    // Plugin Verifier로 호환성 검증
    pluginVerification {
        ides {
            recommended()
        }
    }
}

// Multi-Project Workspace 환경 재현용 개발 IDE (plugin.xml depends 없이 sandbox에만 설치)
intellijPlatformTesting {
    runIde {
        register("runIdeWithWorkspace") {
            plugins {
                plugin("org.jetbrains.plugins.workspace", "251.26927.53")
            }
        }
    }
}

kotlin {
    jvmToolchain(providers.gradleProperty("javaVersion").get().toInt())

    compilerOptions {
        jvmTarget = JvmTarget.fromTarget(providers.gradleProperty("javaVersion").get())
    }
}

tasks {
    withType<JavaCompile> {
        val javaVersion = providers.gradleProperty("javaVersion").get()
        sourceCompatibility = javaVersion
        targetCompatibility = javaVersion
        options.encoding = "UTF-8"
    }

    test {
        useJUnitPlatform()
    }
}
