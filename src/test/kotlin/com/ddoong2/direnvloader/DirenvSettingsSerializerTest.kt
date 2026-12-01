package com.ddoong2.direnvloader

import org.jdom.Element
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class DirenvSettingsSerializerTest {

    // 1.1.1까지 저장된 속성 이름(direnv-enabled·direnv-trust)을 그대로 읽는다
    @Test
    fun read_existingAttributes_returnsSettings() {
        val element = Element("extension").setAttribute("direnv-enabled", "true").setAttribute("direnv-trust", "false")

        assertEquals(DirenvSettings(enabled = true, trust = false), DirenvSettingsSerializer.read(element))
    }

    // 속성이 없으면 둘 다 꺼진 설정
    @Test
    fun read_missingAttributes_returnsDisabled() {
        assertEquals(DirenvSettings(enabled = false, trust = false), DirenvSettingsSerializer.read(Element("extension")))
    }

    // 쓴 속성 이름은 기존 저장 형식과 같다
    @Test
    fun write_settings_writesAttributes() {
        val element = Element("extension")

        DirenvSettingsSerializer.write(DirenvSettings(enabled = true, trust = true), element)

        assertEquals("true", element.getAttributeValue("direnv-enabled"))
        assertEquals("true", element.getAttributeValue("direnv-trust"))
    }

    // 설정이 없으면 아무 속성도 쓰지 않는다
    @Test
    fun write_nullSettings_writesNothing() {
        val element = Element("extension")

        DirenvSettingsSerializer.write(null, element)

        assertNull(element.getAttributeValue("direnv-enabled"))
    }
}
