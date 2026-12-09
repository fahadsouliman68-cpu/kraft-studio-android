package com.kraftstudio.app.media

import android.graphics.ColorMatrix
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Effect
import androidx.media3.effect.RgbMatrix
import com.kraftstudio.app.data.ClipFilter

@UnstableApi
class ColorMatrixEffect(private val matrix: FloatArray) : RgbMatrix {
    override fun getMatrix(presentationTimeUs: Long, outputMatrix: FloatArray) {
        matrix.copyInto(outputMatrix, endIndex = minOf(matrix.size, outputMatrix.size))
    }
}

@UnstableApi
object Filters {

    fun effectsFor(filter: ClipFilter): List<Effect> {
        if (
            filter.brightness == 1f &&
            filter.contrast == 1f &&
            filter.saturation == 1f &&
            filter.sepia == 0f
        ) {
            return emptyList()
        }

        val cm = ColorMatrix()
        cm.setSaturation(filter.saturation)

        val contrast = filter.contrast
        val translate = (1f - contrast) * 255f
        cm.postConcat(
            ColorMatrix(
                floatArrayOf(
                    contrast, 0f, 0f, 0f, translate,
                    0f, contrast, 0f, 0f, translate,
                    0f, 0f, contrast, 0f, translate,
                    0f, 0f, 0f, 1f, 0f,
                )
            )
        )

        val b = filter.brightness
        cm.postConcat(
            ColorMatrix(
                floatArrayOf(
                    b, 0f, 0f, 0f, 0f,
                    0f, b, 0f, 0f, 0f,
                    0f, 0f, b, 0f, 0f,
                    0f, 0f, 0f, 1f, 0f,
                )
            )
        )

        if (filter.sepia > 0f) {
            cm.postConcat(
                ColorMatrix(
                    floatArrayOf(
                        0.393f, 0.769f, 0.189f, 0f, 0f,
                        0.349f, 0.686f, 0.168f, 0f, 0f,
                        0.272f, 0.534f, 0.131f, 0f, 0f,
                        0f, 0f, 0f, 1f, 0f,
                    )
                )
            )
        }

        return listOf(ColorMatrixEffect(cm.array.copyOf()))
    }
}
