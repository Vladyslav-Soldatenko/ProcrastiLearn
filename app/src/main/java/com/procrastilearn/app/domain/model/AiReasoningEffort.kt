package com.procrastilearn.app.domain.model

enum class AiReasoningEffort(
    val apiValue: String?,
) {
    NOT_SENT(null),
    NONE("none"),
    LOW("low"),
    MEDIUM("medium"),
    HIGH("high"),
    XHIGH("xhigh"),
    MAX("max"),
    ;

    companion object {
        val DEFAULT = LOW
    }
}
