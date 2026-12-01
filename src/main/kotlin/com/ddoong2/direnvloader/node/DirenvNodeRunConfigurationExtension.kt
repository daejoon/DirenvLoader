package com.ddoong2.direnvloader.node

import com.ddoong2.direnvloader.DirenvRunConfigurationExtension
import com.ddoong2.direnvloader.DirenvSettings
import com.ddoong2.direnvloader.DirenvSettingsEditor
import com.ddoong2.direnvloader.DirenvSettingsSerializer
import com.intellij.javascript.nodejs.execution.AbstractNodeTargetRunProfile
import com.intellij.javascript.nodejs.execution.runConfiguration.AbstractNodeRunConfigurationExtension
import com.intellij.openapi.options.SettingsEditor
import org.jdom.Element

// Node RC(Node.js·npm 등 AbstractNodeTargetRunProfile)에 Direnv 탭을 붙이고 direnv 변수를 넣는다.
// Node RC는 Java 확장(RunConfigurationExtension)을 거치지 않으므로 JavaScript 플러그인의 확장점을 따로 쓴다
class DirenvNodeRunConfigurationExtension : AbstractNodeRunConfigurationExtension() {

    // Java RC와 같은 ID·속성으로 저장한다(spec 변경 5 제약)
    override fun getSerializationId(): String = DirenvRunConfigurationExtension.SERIALIZATION_ID

    override fun readExternal(runConfiguration: AbstractNodeTargetRunProfile, element: Element) {
        runConfiguration.putCopyableUserData(DirenvSettings.KEY, DirenvSettingsSerializer.read(element))
    }

    override fun writeExternal(runConfiguration: AbstractNodeTargetRunProfile, element: Element) {
        DirenvSettingsSerializer.write(runConfiguration.getCopyableUserData(DirenvSettings.KEY), element)
    }

    override fun getEditorTitle(): String = "Direnv"

    override fun isApplicableFor(configuration: AbstractNodeTargetRunProfile): Boolean = true

    override fun <P : AbstractNodeTargetRunProfile> createEditor(configuration: P): SettingsEditor<P> = DirenvSettingsEditor()
}
