package com.monetra.app.data.remote

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Transaction
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.cancellation.CancellationException

/**
 * Single entry point for every network operation.
 *
 *  - Refuses to start when there is no internet (clear message, nothing is queued).
 *  - Writes go through Firestore *transactions*: unlike plain set()/update(), a transaction is never queued in the
 *    SDK while offline - it either commits on the server or fails. This guarantees "no deferred sync".
 *  - Every call has a timeout and every failure is mapped to a readable [AppException].
 */
@Singleton
class RemoteExecutor @Inject constructor(val db: FirebaseFirestore, private val connectivity: ConnectivityMonitor) {

    suspend fun <T> online(timeoutMs: Long = 20_000, block: suspend () -> T): T {
        if (!connectivity.isOnlineNow()) throw AppException(NO_CONNECTION_MESSAGE)
        return try {
            withTimeout(timeoutMs) { block() }
        } catch (e: TimeoutCancellationException) {
            throw AppException("Server tidak merespons. Periksa koneksi internet lalu coba lagi.", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: AppException) {
            throw e
        } catch (e: Exception) {
            throw AppException(e.toUserMessage(), e)
        }
    }

    /** Runs [block] (reads first, then writes) as one atomic Firestore transaction. */
    suspend fun <T> write(block: (Transaction) -> T): T =
        online { db.runTransaction(Transaction.Function { t -> block(t) }).await() }
}
