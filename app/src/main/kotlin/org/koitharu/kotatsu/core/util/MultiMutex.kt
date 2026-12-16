package org.koitharu.kotatsu.core.util

import androidx.annotation.VisibleForTesting
import kotlinx.coroutines.sync.Mutex
import java.util.concurrent.ConcurrentHashMap
import kotlin.contracts.InvocationKind
import kotlin.contracts.contract

open class MultiMutex<T : Any> {

	private class LockEntry(
		val mutex: Mutex = Mutex(),
		var refs: Int = 0,
	)

	private val delegates = ConcurrentHashMap<T, LockEntry>()

	@VisibleForTesting
	val size: Int
		get() = delegates.count { it.value.mutex.isLocked }

	@VisibleForTesting
	internal val internalEntryCount: Int
		get() = delegates.size

	fun isNotEmpty() = delegates.any { it.value.mutex.isLocked }

	fun isEmpty() = delegates.none { it.value.mutex.isLocked }

	suspend fun lock(element: T) {
		val entry = synchronized(delegates) {
			delegates.getOrPut(element) { LockEntry() }.also { it.refs++ }
		}
		try {
			entry.mutex.lock()
		} catch (e: Throwable) {
			synchronized(delegates) {
				entry.refs = (entry.refs - 1).coerceAtLeast(0)
				if (entry.refs == 0 && !entry.mutex.isLocked) {
					delegates.remove(element, entry)
				}
			}
			throw e
		}
	}

	fun unlock(element: T) {
		synchronized(delegates) {
			val entry = delegates[element] ?: return
			if (entry.mutex.isLocked) {
				entry.mutex.unlock()
			}
			entry.refs = (entry.refs - 1).coerceAtLeast(0)
			if (entry.refs == 0 && !entry.mutex.isLocked) {
				delegates.remove(element, entry)
			}
		}
	}

	suspend inline fun <R> withLock(element: T, block: () -> R): R {
		contract {
			callsInPlace(block, InvocationKind.EXACTLY_ONCE)
		}
		lock(element)
		return try {
			block()
		} finally {
			unlock(element)
		}
	}
}
