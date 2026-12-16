package org.koitharu.kotatsu.core.parser

import android.util.Log
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.koitharu.kotatsu.BuildConfig
import org.koitharu.kotatsu.core.network.MangaHttpClient
import org.koitharu.kotatsu.core.prefs.AppSettings
import org.koitharu.kotatsu.parsers.model.ParserMangaSource
import org.koitharu.kotatsu.parsers.util.await
import org.koitharu.kotatsu.parsers.util.runCatchingCancellable
import javax.inject.Inject

class MirrorSwitcher @Inject constructor(
	private val settings: AppSettings,
	@MangaHttpClient private val okHttpClient: OkHttpClient,
) {

	private val blacklist = java.util.Collections.synchronizedSet(HashSet<ParserMangaSource>())
	private val mutexes = HashMap<String, Mutex>()

	private fun mutexFor(source: ParserMangaSource): Mutex = synchronized(mutexes) {
		mutexes.getOrPut(source.name) { Mutex() }
	}

	val isEnabled: Boolean
		get() = settings.isMirrorSwitchingEnabled

	suspend fun <T : Any> trySwitchMirror(
		repository: ParserMangaRepository,
		allowEmptyResult: Boolean = false,
		loader: suspend () -> T?,
	): T? {
		val source = repository.source
		if (!isEnabled || source in blacklist) {
			return null
		}
		val availableMirrors = repository.domains
		val currentHost = repository.domain
		if (availableMirrors.size <= 1 || currentHost !in availableMirrors) {
			return null
		}
		mutexFor(source).withLock {
			if (source in blacklist) {
				return null
			}
			logd { "Looking for mirrors for ${source}..." }
			runCatchingCancellable {
				withTimeoutOrNull(REDIRECT_TIMEOUT_MS) {
					findRedirect(repository)
				}
			}.getOrNull()?.let { mirror ->
				repository.domain = mirror
				runCatchingCancellable {
					loader()?.takeIfValid(allowEmptyResult)
				}.getOrNull()?.let {
					logd { "Found redirect for $source: $mirror" }
					return it
				}
			}
			for (mirror in availableMirrors) {
				if (mirror == currentHost) {
					continue
				}
				repository.domain = mirror
				runCatchingCancellable {
					loader()?.takeIfValid(allowEmptyResult)
				}.getOrNull()?.let {
					logd { "Found mirror for $source: $mirror" }
					return it
				}
			}
			repository.domain = currentHost // rollback
			blacklist.add(source)
			logd { "$source blacklisted" }
			return null
		}
	}

	suspend fun findRedirect(repository: ParserMangaRepository): String? {
		if (!isEnabled) {
			return null
		}
		val currentHost = repository.domain
		val newHost = okHttpClient.newCall(
			Request.Builder()
				.url("https://$currentHost")
				.head()
				.build(),
		).await().use {
			if (it.isSuccessful) {
				it.request.url.host
			} else {
				null
			}
		}
		return if (newHost != currentHost) {
			newHost
		} else {
			null
		}
	}

	private fun <T : Any> T.takeIfValid(allowEmptyResult: Boolean = false) = takeIf {
		when (it) {
			is Collection<*> -> allowEmptyResult || it.isNotEmpty()
			else -> true
		}
	}

	private companion object {

		const val TAG = "MirrorSwitcher"
		const val REDIRECT_TIMEOUT_MS = 5_000L

		inline fun logd(message: () -> String) {
			if (BuildConfig.DEBUG) {
				Log.d(TAG, message())
			}
		}
	}
}
