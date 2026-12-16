package org.koitharu.kotatsu.core.network

import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Test
import org.koitharu.kotatsu.core.exceptions.CloudFlareProtectedException

class CloudFlareInterceptorTest {

	@Test
	fun preservesHeadersAddedByDownstreamInterceptorsOnCaptchaChallenge() {
		val client = OkHttpClient.Builder()
			.addInterceptor(CloudFlareInterceptor())
			.addInterceptor(
				Interceptor { chain ->
					val enriched = chain.request().newBuilder()
						.header("User-Agent", "Custom-Test-UA/1.0")
						.header("Referer", "https://example.com/")
						.build()
					Response.Builder()
						.request(enriched)
						.protocol(Protocol.HTTP_1_1)
						.code(403)
						.message("Forbidden")
						.header("Server", "cloudflare")
						.header("cf-mitigated", "challenge")
						.body("<html><body><div id=\"challenge-error-title\">Just a moment...</div></body></html>".toResponseBody("text/html".toMediaType()))
						.build()
				},
			)
			.build()

		val request = Request.Builder()
			.url("https://example.com/manga")
			.build()

		try {
			client.newCall(request).execute()
			fail("Expected CloudFlareProtectedException")
		} catch (e: CloudFlareProtectedException) {
			assertEquals("Custom-Test-UA/1.0", e.headers["User-Agent"])
			assertEquals("https://example.com/", e.headers["Referer"])
		}
	}
}
