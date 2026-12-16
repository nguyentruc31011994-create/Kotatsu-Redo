package org.koitharu.kotatsu.core.prefs

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.koitharu.kotatsu.search.ui.multi.SearchViewModel
import org.w3c.dom.Element
import org.w3c.dom.Node
import java.io.File
import java.util.EnumSet
import javax.xml.parsers.DocumentBuilderFactory

class UiWave1DefaultsTest {

	private val resDir = listOf("src/main/res", "app/src/main/res").map(::File).first { it.isDirectory }
	private val formatRegex = Regex("""%(?:\d+\$)?[-#+ 0,(]*\d*(?:\.\d+)?[a-zA-Z%]""")

	@Test
	fun defaultBottomNavHasFourCoreTabsWithoutStats() {
		assertEquals(
			listOf(NavItem.HISTORY, NavItem.FAVORITES, NavItem.EXPLORE, NavItem.FEED),
			AppSettings.DEFAULT_NAV_ITEMS,
		)
		assertFalse(NavItem.STATS in AppSettings.DEFAULT_NAV_ITEMS)
	}

	@Test
	fun defaultReaderControlsReplaceCommentsWithPagesSheet() {
		assertEquals(
			EnumSet.of(
				ReaderControl.PREV_CHAPTER,
				ReaderControl.NEXT_CHAPTER,
				ReaderControl.SLIDER,
				ReaderControl.PAGES_SHEET,
			),
			ReaderControl.DEFAULT,
		)
		assertFalse(ReaderControl.COMMENTS in ReaderControl.DEFAULT)
	}

	@Test
	fun searchHidesEmptySourcesByDefault() {
		assertTrue(SearchViewModel.DEFAULT_HIDE_EMPTY)
	}

	@Test
	fun vietnameseLocalizationCoversAllTranslatableStringsAndPluralsWithMatchingPlaceholders() {
		val enStrings = readStrings(File(resDir, "values/strings.xml"), onlyTranslatable = true)
		val viStrings = readStrings(File(resDir, "values-vi/strings.xml"), onlyTranslatable = false)

		val missingStrings = enStrings.keys - viStrings.keys
		assertEquals("Missing Vietnamese strings", emptySet<String>(), missingStrings)

		val enPlurals = readPlurals(File(resDir, "values/plurals.xml")) +
			readPlurals(File(resDir, "values/strings.xml"))
		val viPlurals = readPlurals(File(resDir, "values-vi/plurals.xml")) +
			readPlurals(File(resDir, "values-vi/strings.xml"))

		val missingPlurals = enPlurals.keys - viPlurals.keys
		assertEquals("Missing Vietnamese plurals", emptySet<String>(), missingPlurals)

		val mismatches = mutableListOf<String>()
		for ((name, enValue) in enStrings) {
			val viValue = viStrings[name] ?: continue
			val enFmt = extractFormats(enValue)
			val viFmt = extractFormats(viValue)
			if (enFmt != viFmt) {
				mismatches += "string/$name: EN=$enFmt vs VI=$viFmt"
			}
		}
		for ((name, enValue) in enPlurals) {
			val viValue = viPlurals[name] ?: continue
			val enFmt = extractFormats(enValue)
			val viFmt = extractFormats(viValue)
			if (enFmt != viFmt) {
				mismatches += "plurals/$name: EN=$enFmt vs VI=$viFmt"
			}
		}
		assertEquals("Format placeholder mismatches", emptyList<String>(), mismatches)
	}

	private fun extractFormats(value: String): List<String> =
		formatRegex.findAll(value).map { it.value }.sorted().toList()

	private fun readStrings(file: File, onlyTranslatable: Boolean): Map<String, String> {
		val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
		val children = doc.documentElement.childNodes
		val result = LinkedHashMap<String, String>()
		for (i in 0 until children.length) {
			val node = children.item(i)
			if (node.nodeType == Node.ELEMENT_NODE && node.nodeName == "string") {
				val el = node as Element
				if (onlyTranslatable && el.getAttribute("translatable") == "false") {
					continue
				}
				result[el.getAttribute("name")] = el.textContent.orEmpty()
			}
		}
		return result
	}

	private fun readPlurals(file: File): Map<String, String> {
		val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
		val children = doc.documentElement.childNodes
		val result = LinkedHashMap<String, String>()
		for (i in 0 until children.length) {
			val node = children.item(i)
			if (node.nodeType == Node.ELEMENT_NODE && node.nodeName == "plurals") {
				val el = node as Element
				val items = el.getElementsByTagName("item")
				var otherText = ""
				for (j in 0 until items.length) {
					val itemEl = items.item(j) as Element
					if (itemEl.getAttribute("quantity") == "other") {
						otherText = itemEl.textContent.orEmpty()
						break
					}
				}
				result[el.getAttribute("name")] = otherText
			}
		}
		return result
	}
}
