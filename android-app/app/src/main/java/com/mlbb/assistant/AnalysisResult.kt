package com.mlbb.assistant

data class ObservedPlayer(
    val hero:String,val team:String,val items:List<String>,
    val gold:String?=null,val kda:String?=null,
    val portrait:android.graphics.Bitmap?=null,
    val itemImages:Map<String,android.graphics.Bitmap> = emptyMap(),val level:Int?=null,
    val visualSlots: List<Evidence14.Slot> = emptyList(),
    val heroDistance: Double? = null, val heroMargin: Double? = null,
    val side: Int? = null, val row: Int? = null,
    val playerId: String? = null, val slots: List<SlotObservation> = emptyList(),
    val rowSeenAt: Long = 0, val heroConfirmedAt: Long? = null, val heroSeenAt: Long? = null,
    val goldSeenAt: Long? = null, val kdaSeenAt: Long? = null, val levelSeenAt: Long? = null
)

data class AnalysisResult(
    val status: String,
    val item: String?,
    val reason: String,
    val detections: Int,
    val source: String,
    val hero: String?,
    val enemies: Int,
    val items: Int,
    val visionStatus: String,
    val players: List<ObservedPlayer> = emptyList(),
    val draftPicks: List<String> = emptyList(),
    val alternatives: List<String> = emptyList(),
    val threatSummary: String = "",
    val matchTime: String? = null,
    val observedAt: Long = 0L,
    val frameCount: Int = 0,
    val buildPlan: List<String> = emptyList(),
    val purchaseDetail: String = "",
    val currentBoard: Boolean = false,
    val ocrSummary: String = "",
    val localError: String? = null,
    val matchId: String? = null, val stateVersion: Long = 0, val ownPlayerId: String? = null,
    val clockEstimated: Boolean = false, val inventoryComplete: Boolean = false,
    val frameValid: Boolean = true, val recommendation: StrategicEngine.Recommendation? = null,
    val stages:Map<String,Long> = emptyMap(), val scoreTrace:String = "",
    val memorySource:String = "", val events:List<String> = emptyList(),
    val coverage:String="", val boardComplete:Boolean=false, val identified:Int=0,
    val futureAlternatives: List<String> = emptyList()
)
