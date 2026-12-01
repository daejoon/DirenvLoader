package com.ddoong2.direnvloader.gradle

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class DirenvGradleTaskManagerExtensionTest {

    // RC env에 같은 키가 있으면 RC 값이 우선하므로 direnv 값을 넣지 않는다
    @Test
    fun mergeAbsent_keyInRcEnv_excluded() {
        val result = DirenvGradleTaskManagerExtension.mergeAbsent(
            mapOf("FOO" to "from_direnv", "BAR" to "from_direnv"),
            mapOf("FOO" to "from_rc"),
        )

        assertEquals(mapOf("BAR" to "from_direnv"), result)
    }

    // RC env가 비어 있으면 direnv 변수를 모두 넣는다
    @Test
    fun mergeAbsent_emptyRcEnv_returnsAllDirenv() {
        val result = DirenvGradleTaskManagerExtension.mergeAbsent(mapOf("FOO" to "bar"), emptyMap())

        assertEquals(mapOf("FOO" to "bar"), result)
    }
}
