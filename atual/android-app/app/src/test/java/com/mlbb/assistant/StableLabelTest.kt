package com.mlbb.assistant

import org.junit.Assert.*
import org.junit.Test

class StableLabelTest {
    @Test fun sameEdgesAllowBrightnessButRejectDisplacementAndBlankContent() {
        fun sample(low:Int,shift:Int) = ByteArray(32*16) {
            if((it%32+shift)%6 < 3) 0 else low.toByte()
        }
        val a=sample(170,0)
        fun match(b:ByteArray)=StableLabel.matches(a,b,32,0,0,32,16)
        assertTrue(match(sample(187,0)))
        assertFalse(match(sample(170,1)))
        assertFalse(match(ByteArray(a.size)))
        assertFalse(StableLabel.matches(a,a,32,0,0,33,16))
        assertFalse(ScreenEvidence.MATCH in StableLabel.accepted)
        assertFalse(ScreenEvidence.DEATH in StableLabel.accepted)
    }
}
