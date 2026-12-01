package com.ddoong2.direnvloader

import org.jdom.Element

// RC XML의 Direnv 설정 속성 읽기·쓰기. Java·Node 확장이 같은 속성 이름을 쓰도록 한 곳에 둔다
// (1.1.1까지 저장된 RC를 업데이트 후에도 그대로 읽기 위해 속성 이름을 바꾸지 않는다)
object DirenvSettingsSerializer {
    private const val ATTR_ENABLED = "direnv-enabled"
    private const val ATTR_TRUST = "direnv-trust"

    fun read(element: Element): DirenvSettings =
        DirenvSettings(
            enabled = element.getAttributeValue(ATTR_ENABLED, "false").toBoolean(),
            trust = element.getAttributeValue(ATTR_TRUST, "false").toBoolean(),
        )

    fun write(
        settings: DirenvSettings?,
        element: Element,
    ) {
        settings ?: return
        element.setAttribute(ATTR_ENABLED, settings.enabled.toString())
        element.setAttribute(ATTR_TRUST, settings.trust.toString())
    }
}
