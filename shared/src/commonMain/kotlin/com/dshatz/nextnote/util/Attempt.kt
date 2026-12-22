package com.dshatz.nextnote.util

import kotlinx.coroutines.CancellationException

internal suspend inline fun <T> attempt(block: () -> T): Result<T> =
    try {
        Result.success(block())
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (error: Exception) {
        Result.failure(error)
    }

internal fun Throwable.userMessage(): String = message ?: "Something went wrong"
