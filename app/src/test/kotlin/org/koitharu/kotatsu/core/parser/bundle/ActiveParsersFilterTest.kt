package org.koitharu.kotatsu.core.parser.bundle

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.koitharu.kotatsu.parsers.model.ContentType
import org.koitharu.kotatsu.parsers.model.ParserMangaSource

class ActiveParsersFilterTest {

	private fun fakeSource(
		name: String,
		locale: String,
		type: ContentType = ContentType.MANGA,
		isBroken: Boolean = false,
	): ParserMangaSource = object : ParserMangaSource(name, name, locale, type, isBroken) {}

	@Test
	fun allowsWorkingVietnameseMangaSources() {
		assertTrue(ActiveParsers.isSourceAllowed(fakeSource("TRUYENQQ", "vi")))
		assertTrue(ActiveParsers.isSourceAllowed(fakeSource("CUUTRUYEN", "vi")))
		assertTrue(ActiveParsers.isSourceAllowed(fakeSource("VIVICOMIC", "vi")))
	}

	@Test
	fun allowsExplicitMultiLanguageSourcesWithVietnamese() {
		assertTrue(ActiveParsers.isSourceAllowed(fakeSource("COMICK_FUN", "")))
		assertTrue(ActiveParsers.isSourceAllowed(fakeSource("XBATCAT", "")))
	}

	@Test
	fun rejectsBrokenHentaiAndNonVietnameseSources() {
		assertFalse(ActiveParsers.isSourceAllowed(fakeSource("CMANGA", "vi", isBroken = true)))
		assertFalse(ActiveParsers.isSourceAllowed(fakeSource("LXMANGA", "vi", type = ContentType.HENTAI)))
		assertFalse(ActiveParsers.isSourceAllowed(fakeSource("COMICK_FUN", "", isBroken = true)))
		assertFalse(ActiveParsers.isSourceAllowed(fakeSource("MANGADEX", "")))
		assertFalse(ActiveParsers.isSourceAllowed(fakeSource("NHENTAI", "", type = ContentType.HENTAI)))
		assertFalse(ActiveParsers.isSourceAllowed(fakeSource("MANGAPLUS_EN", "en")))
		assertFalse(ActiveParsers.isSourceAllowed(fakeSource("SCAN_FR", "fr")))
		assertFalse(ActiveParsers.isSourceAllowed(fakeSource("KOMIK_ID", "id")))
		assertFalse(ActiveParsers.isSourceAllowed(fakeSource("RAW_JA", "ja")))
	}
}
