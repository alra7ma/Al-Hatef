package com.example.util

import kotlinx.coroutines.CancellationException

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
