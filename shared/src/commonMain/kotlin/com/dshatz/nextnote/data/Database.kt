package com.dshatz.nextnote.data

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

internal val DatabaseDispatcher: CoroutineDispatcher = Dispatchers.Default

internal suspend fun <T> database(block: () -> T): T = withContext(DatabaseDispatcher) { block() }

internal suspend fun <T> durable(block: () -> T): T = withContext(NonCancellable + DatabaseDispatcher) { block() }
