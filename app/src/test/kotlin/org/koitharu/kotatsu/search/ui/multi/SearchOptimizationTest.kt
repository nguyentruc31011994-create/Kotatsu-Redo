package org.koitharu.kotatsu.search.ui.multi

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.koitharu.kotatsu.core.model.MangaSourceInfo
import org.koitharu.kotatsu.core.parser.ParserMangaRepository
import org.koitharu.kotatsu.parsers.model.ContentType
import org.koitharu.kotatsu.parsers.model.ParserMangaSource
import java.util.Locale

class SearchOptimizationTest {

	private fun fakeSource(name: String, locale: String): ParserMangaSource =
		object : ParserMangaSource(name, name, locale, ContentType.MANGA, false) {}

	@Test
	fun vietnameseLocaleMatchesViVnDeviceLocaleEvenWhenWrapped() {
		val vnDevice = Locale("vi", "VN")
		val rawVi = fakeSource("TRUYENQQ", "vi")
		val wrappedVi = MangaSourceInfo(rawVi, isEnabled = true, isPinned = false)
		val rawEn = fakeSource("SOME_EN", "en")
		val wrappedMulti = MangaSourceInfo(fakeSource("COMICK_FUN", ""), isEnabled = true, isPinned = false)

		assertEquals(2, SearchViewModel.sourceLocalePriority(rawVi, vnDevice))
		assertEquals(2, SearchViewModel.sourceLocalePriority(wrappedVi, vnDevice))
		assertEquals(0, SearchViewModel.sourceLocalePriority(rawEn, vnDevice))
		assertEquals(0, SearchViewModel.sourceLocalePriority(wrappedMulti, vnDevice))
	}

	@Test
	fun emptySearchResultIsValidWithoutMirrorFallback() {
		assertTrue(ParserMangaRepository.isValidCollectionResult(size = 0, allowEmptyResult = true))
		assertTrue(ParserMangaRepository.isValidCollectionResult(size = 5, allowEmptyResult = true))
		assertFalse(ParserMangaRepository.isValidCollectionResult(size = 0, allowEmptyResult = false))
		assertTrue(ParserMangaRepository.isValidCollectionResult(size = 1, allowEmptyResult = false))
	}
}
