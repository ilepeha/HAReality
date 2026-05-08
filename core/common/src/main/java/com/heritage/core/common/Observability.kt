package com.heritage.core.common

import android.util.Log

data class ObservabilityEvent(
    val name: String,
    val attributes: Map<String, String> = emptyMap()
)

interface ObservabilitySink {
    fun record(event: ObservabilityEvent)
}

object NoOpObservabilitySink : ObservabilitySink {
    override fun record(event: ObservabilityEvent) = Unit
}

class LogcatObservabilitySink : ObservabilitySink {
    override fun record(event: ObservabilityEvent) {
        val attrs = event.attributes.entries.joinToString(",") { "${it.key}=${it.value}" }
        Log.i("HeritageObs", "${event.name}|$attrs")
    }
}

object Observability {
    @Volatile
    var sink: ObservabilitySink = NoOpObservabilitySink

    fun record(name: String, attributes: Map<String, String> = emptyMap()) {
        sink.record(ObservabilityEvent(name = name, attributes = attributes))
    }
}
