package org.koitharu.kotatsu.main.ui.protect

import org.koitharu.kotatsu.parsers.util.md5
import java.security.MessageDigest
import java.security.SecureRandom

object AppPasswordHasher {

	private const val PREFIX = "sha256v1"
	private const val DEFAULT_ITERATIONS = 100_000
	private const val SALT_BYTES = 16
	private val secureRandom = SecureRandom()

	enum class VerifyResult {
		MATCH,
		MATCH_LEGACY_MD5,
		MISMATCH,
	}

	fun hash(password: String): String {
		val salt = ByteArray(SALT_BYTES)
		secureRandom.nextBytes(salt)
		val digest = derive(password.toByteArray(Charsets.UTF_8), salt, DEFAULT_ITERATIONS)
		return "$PREFIX\$$DEFAULT_ITERATIONS\$${salt.toHex()}\$${digest.toHex()}"
	}

	fun verify(password: String, storedHash: String?): VerifyResult {
		if (storedHash.isNullOrEmpty()) {
			return VerifyResult.MISMATCH
		}
		if (storedHash.startsWith("$PREFIX\$")) {
			val parts = storedHash.split('$')
			if (parts.size != 4) return VerifyResult.MISMATCH
			val iterations = parts[1].toIntOrNull()?.takeIf { it > 0 } ?: return VerifyResult.MISMATCH
			val salt = parts[2].fromHexOrNull() ?: return VerifyResult.MISMATCH
			val expected = parts[3].fromHexOrNull() ?: return VerifyResult.MISMATCH
			val actual = derive(password.toByteArray(Charsets.UTF_8), salt, iterations)
			return if (MessageDigest.isEqual(actual, expected)) VerifyResult.MATCH else VerifyResult.MISMATCH
		}
		val legacyActual = password.md5().toByteArray(Charsets.UTF_8)
		val legacyExpected = storedHash.toByteArray(Charsets.UTF_8)
		return if (MessageDigest.isEqual(legacyActual, legacyExpected)) {
			VerifyResult.MATCH_LEGACY_MD5
		} else {
			VerifyResult.MISMATCH
		}
	}

	private fun derive(passwordBytes: ByteArray, salt: ByteArray, iterations: Int): ByteArray {
		val md = MessageDigest.getInstance("SHA-256")
		md.update(salt)
		md.update(passwordBytes)
		var hash = md.digest()
		for (i in 1 until iterations) {
			md.reset()
			md.update(hash)
			md.update(salt)
			hash = md.digest()
		}
		return hash
	}

	private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

	private fun String.fromHexOrNull(): ByteArray? {
		if (length % 2 != 0) return null
		val out = ByteArray(length / 2)
		for (i in out.indices) {
			val hi = Character.digit(this[i * 2], 16)
			val lo = Character.digit(this[i * 2 + 1], 16)
			if (hi < 0 || lo < 0) return null
			out[i] = ((hi shl 4) or lo).toByte()
		}
		return out
	}
}
