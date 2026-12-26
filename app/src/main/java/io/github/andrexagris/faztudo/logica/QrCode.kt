package io.github.andrexagris.faztudo.logica

import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.google.zxing.qrcode.encoder.Encoder

/** Quadradinhos de um QR Code, sem a margem. */
class QrCode private constructor(val lado: Int, private val escuros: BooleanArray) {
    fun escuro(x: Int, y: Int) = escuros[y * lado + x]

    companion object {
        /** Margem branca obrigatória em volta, em quadradinhos. */
        const val MARGEM = 4

        fun gerar(texto: String): QrCode {
            val m = Encoder.encode(texto, ErrorCorrectionLevel.M, mapOf(EncodeHintType.CHARACTER_SET to "UTF-8")).matrix
            return QrCode(m.width, BooleanArray(m.width * m.height) { m.get(it % m.width, it / m.width).toInt() == 1 })
        }
    }
}
