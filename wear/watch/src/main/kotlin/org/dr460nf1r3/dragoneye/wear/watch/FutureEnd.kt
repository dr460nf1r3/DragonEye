package org.dr460nf1r3.dragoneye.wear.watch

import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.concurrent.CancellationException
import java.util.concurrent.ExecutionException
import kotlin.coroutines.resume

/** Waits for the end. The library reports each failure as an exception of any type. */
internal suspend fun ListenableFuture<*>.isSuccessful(): Boolean =
    suspendCancellableCoroutine { waiting ->
        addListener({ waiting.resume(hasValue()) }, Runnable::run)
        waiting.invokeOnCancellation { cancel(false) }
    }

private fun ListenableFuture<*>.hasValue(): Boolean =
    try {
        val _ = get()
        true
    } catch (_: ExecutionException) {
        false
    } catch (_: CancellationException) {
        false
    }
