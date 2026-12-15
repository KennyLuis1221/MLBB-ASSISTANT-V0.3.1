package com.mlbb.assistant

/** A late OCR result may only classify a static screen, never supply a player or a number. */
internal object StableLabel {
    val accepted = setOf(ScreenEvidence.POST_MATCH,ScreenEvidence.LOADING,ScreenEvidence.DRAFT,
        ScreenEvidence.SHOP,ScreenEvidence.INVENTORY,ScreenEvidence.SCOREBOARD)

    // Compare edges, ignoring small global background brightness changes.
    fun matches(previous:ByteArray, current:ByteArray, width:Int, left:Int, top:Int, right:Int, bottom:Int):Boolean {
        if (width < 2 || previous.size != current.size || left<0 || top<0 ||
            right>width || bottom>previous.size/width || right-left<6 || bottom-top<4) return false
        val offsets=intArrayOf(1,width)
        var edges=0
        var changed=0
        for (y in top+1 until bottom) for(x in left+1 until right) {
            val p=y*width+x
            for(offset in offsets){
                val a=(previous[p].toInt() and 255)-(previous[p-offset].toInt() and 255)
                val b=(current[p].toInt() and 255)-(current[p-offset].toInt() and 255)
                if(kotlin.math.abs(a)<36 && kotlin.math.abs(b)<36)continue
                edges++
                if(kotlin.math.abs(a-b)>26)changed++
            }
        }
        return edges>=24 && changed*20<=edges
    }
}
