package com.mlbb.assistant

/** Bounded nearest-rank sample. Access under LiveDiagnostics' monitor. */
internal class LatencyWindow(capacity: Int = 300) {
    private val data = LongArray(capacity)
    private var cursor = 0
    private var size = 0
    var maximum = 0L
        private set

    fun record(ms: Long): LongArray {
        data[cursor] = ms
        cursor = (cursor + 1) % data.size
        size = minOf(size + 1, data.size)
        maximum = maxOf(maximum, ms)
        val sorted = data.copyOf(size).apply { sort() }
        fun rank(p: Int) = sorted[(p * size - 1) / 100]
        return longArrayOf(size.toLong(), rank(50), rank(95), rank(99))
    }
}
