package com.kraftstudio.app.media

import android.graphics.ColorMatrix
import androidx.media3.common.Effect
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.RgbMatrix
import com.kraftstudio.app.data.ClipFilter

@UnstableApi
class ColorMatrixEffect(private val matrix: FloatArray) : RgbMatrix {
    override fun getMatrix(presentationTimeUs: Long, useHdr: Boolean): FloatArray = matrix
}

@UnstableApi
object Filters {

    private val SEPIA = floatArrayOf(
        0.393f, 0.769f, 0.189f, 0f, 0f,
        0.349f, 0.686f, 0.168f, 0f, 0f,
        0.272f, 0.534f, 0.131f, 0f, 0f,
        0f, 0f, 0f, 1f, 0f,
    )

    fun effectsFor(filter: ClipFilter): List<Effect> {
        if (
            filter.brightness == 1f &&
            filter.contrast == 1f &&
            filter.saturation == 1f &&
            filter.sepia == 0f
        ) {
            return emptyList()
        }

        val matrix = ColorMatrix()
        matrix.setSaturation(filter.saturation)

        val scale = filter.brightness * filter.contrast
        matrix.postConcat(
            ColorMatrix(
                floatArrayOf(
                    scale, 0f, 0f, 0f, 0f,
                    0f, scale, 0f, 0f, 0f,
                    0f, 0f, scale, 0f, 0f,
                    0f, 0f, 0f, 1f, 0f,
                )
            )
        )

        if (filter.sepia > 0f) {
            val mix = filter.sepia.coerceIn(0f, 1f)
            val current = matrix.array.copyOf()
            for (index in current.indices) {
                matrix.array[index] = current[index] * (1f - mix) + SEPIA[index] * mix
            }
        }

        // media3 expects a 4x4 matrix without offsets.
        val source = matrix.array
        val out = FloatArray(16)
        for (row in 0 until 4) {
            for (col in 0 until 4) {
                out[row * 4 + col] = source[row * 5 + col]
            }
        }
        return listOf(ColorMatrixEffect(out))
    }
}
