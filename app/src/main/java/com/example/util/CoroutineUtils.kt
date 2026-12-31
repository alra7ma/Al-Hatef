package com.example.util

import android.content.BroadcastReceiver
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Runs [block] while always rethrowing [CancellationException] so structured coroutine
 * cancellation is never swallowed.
 */
inline fun <T> suspendRunCatching(block: () -> T): Result<T> = try {
    Result.success(block())
} catch (e: CancellationException) {
    throw e
} catch (t: Throwable) {
    Result.failure(t)
}

/**
 * Runs a short asynchronous [BroadcastReceiver] task off the main thread on a supervised IO scope
 * bounded by [timeoutMs], always finishing the [BroadcastReceiver.PendingResult] and cancelling
 * the temporary scope in `finally`.
 */
fun BroadcastReceiver.goAsyncBounded(
    timeoutMs: Long = 8_500L,
    block: suspend () -> Unit,
) {
    val pending = goAsync()
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    scope.launch {
        try {
            withTimeoutOrNull(timeoutMs) {
                block()
            }
        } finally {
            scope.cancel()
            pending.finish()
        }
    }
}
