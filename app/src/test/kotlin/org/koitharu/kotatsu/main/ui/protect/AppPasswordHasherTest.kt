package org.koitharu.kotatsu.main.ui.protect

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import org.koitharu.kotatsu.parsers.util.md5

class AppPasswordHasherTest {

	@Test
	fun hashUsesRandomSaltAndVerifiesCorrectPassword() {
		val h1 = AppPasswordHasher.hash("123456")
		val h2 = AppPasswordHasher.hash("123456")
		assertNotEquals(h1, h2)
		assertEquals(AppPasswordHasher.VerifyResult.MATCH, AppPasswordHasher.verify("123456", h1))
		assertEquals(AppPasswordHasher.VerifyResult.MATCH, AppPasswordHasher.verify("123456", h2))
		assertEquals(AppPasswordHasher.VerifyResult.MISMATCH, AppPasswordHasher.verify("wrong", h1))
	}

	@Test
	fun verifiesLegacyMd5HashForUpgrade() {
		val legacy = "secret-pass".md5()
		assertEquals(AppPasswordHasher.VerifyResult.MATCH_LEGACY_MD5, AppPasswordHasher.verify("secret-pass", legacy))
		assertEquals(AppPasswordHasher.VerifyResult.MISMATCH, AppPasswordHasher.verify("other", legacy))
		assertEquals(AppPasswordHasher.VerifyResult.MISMATCH, AppPasswordHasher.verify("secret-pass", null))
	}
}
