package com.ddoong2.direnvloader.gradle

import com.intellij.openapi.util.Key

object DirenvGradleKeys {
    // 실행마다 계산한 direnv 변수를 RC → 실행 task → GradleExecutionSettings로 넘기는 user data 키.
    // 일반 user data라 RC XML에 저장되지 않는다(RC 설정 env에 직접 쓰면 저장돼 버린다)
    @JvmField
    val DIRENV_ENV: Key<Map<String, String>> = Key.create("direnv.loader.gradle.env")
}
