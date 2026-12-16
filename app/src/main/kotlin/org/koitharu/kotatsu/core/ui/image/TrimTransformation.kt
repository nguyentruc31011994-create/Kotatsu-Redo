package org.koitharu.kotatsu.core.ui.image

import android.graphics.Bitmap
import android.os.Build
import coil3.size.Size
import coil3.transform.Transformation
import org.koitharu.kotatsu.reader.domain.EdgeDetector.Companion.isColorTheSame

class TrimTransformation(
	private val tolerance: Int = 20,
) : Transformation() {

	override val cacheKey: String = "${javaClass.name}-$tolerance"

	override suspend fun transform(input: Bitmap, size: Size): Bitmap {
		val width = input.width
		val height = input.height
		if (width <= 0 || height <= 0) {
			return input
		}
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && input.config == Bitmap.Config.HARDWARE) {
			return input
		}
		if (width.toLong() * height.toLong() > MAX_PIXELS_FOR_BULK_READ) {
			return input
		}

		val pixels = IntArray(width * height)
		input.getPixels(pixels, 0, width, 0, 0, width, height)

		var left = 0
		var top = 0
		var right = 0
		var bottom = 0

		// Left
		for (x in 0 until width) {
			var isColBlank = true
			val prevColor = pixels[x]
			var idx = x + width
			for (y in 1 until height) {
				if (!isColorTheSame(pixels[idx], prevColor, tolerance)) {
					isColBlank = false
					break
				}
				idx += width
			}
			if (isColBlank) {
				left++
			} else {
				break
			}
		}
		if (left == width) {
			return input
		}
		// Right
		for (x in (width - 1) downTo left) {
			var isColBlank = true
			val prevColor = pixels[x]
			var idx = x + width
			for (y in 1 until height) {
				if (!isColorTheSame(pixels[idx], prevColor, tolerance)) {
					isColBlank = false
					break
				}
				idx += width
			}
			if (isColBlank) {
				right++
			} else {
				break
			}
		}
		// Top
		for (y in 0 until height) {
			var isRowBlank = true
			val rowStart = y * width
			val prevColor = pixels[rowStart]
			for (x in 1 until width) {
				if (!isColorTheSame(pixels[rowStart + x], prevColor, tolerance)) {
					isRowBlank = false
					break
				}
			}
			if (isRowBlank) {
				top++
			} else {
				break
			}
		}
		// Bottom
		for (y in (height - 1) downTo top) {
			var isRowBlank = true
			val rowStart = y * width
			val prevColor = pixels[rowStart]
			for (x in 1 until width) {
				if (!isColorTheSame(pixels[rowStart + x], prevColor, tolerance)) {
					isRowBlank = false
					break
				}
			}
			if (isRowBlank) {
				bottom++
			} else {
				break
			}
		}

		val newWidth = width - left - right
		val newHeight = height - top - bottom
		return if ((left != 0 || right != 0 || top != 0 || bottom != 0) && newWidth > 0 && newHeight > 0) {
			Bitmap.createBitmap(input, left, top, newWidth, newHeight)
		} else {
			input
		}
	}

	private companion object {
		const val MAX_PIXELS_FOR_BULK_READ = 16_000_000L
	}
}
