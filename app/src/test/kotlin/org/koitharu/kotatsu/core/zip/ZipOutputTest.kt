package org.koitharu.kotatsu.core.zip

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.util.zip.ZipFile

class ZipOutputTest {

	@get:Rule
	val tmp = TemporaryFolder()

	@Test
	fun detectsPrecompressedEntriesAndWritesReadableArchive() {
		assertTrue(ZipOutput.isPrecompressedEntry("001.jpg"))
		assertTrue(ZipOutput.isPrecompressedEntry("chapter/page.WEBP"))
		assertTrue(ZipOutput.isPrecompressedEntry("page.avif"))
		assertFalse(ZipOutput.isPrecompressedEntry("index.json"))
		assertFalse(ZipOutput.isPrecompressedEntry("chapter1.html"))

		val imgFile = tmp.newFile("page1.jpg")
		val imgBytes = ByteArray(1024) { (it * 31).toByte() }
		imgFile.writeBytes(imgBytes)

		val archive = tmp.newFile("out.cbz")
		ZipOutput(archive).use { out ->
			out.put("001.jpg", imgFile)
			out.put("index.json", "{\"title\":\"Test\"}")
			out.finish()
		}

		ZipFile(archive).use { zip ->
			val imgEntry = zip.getEntry("001.jpg")
			val jsonEntry = zip.getEntry("index.json")
			assertArrayEquals(imgBytes, zip.getInputStream(imgEntry).use { it.readBytes() })
			assertEquals("{\"title\":\"Test\"}", zip.getInputStream(jsonEntry).use { it.readBytes().toString(Charsets.UTF_8) })
		}
	}
}
