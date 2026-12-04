package com.woodimension.app.data.orders

import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.woodimension.app.data.model.Order
import com.woodimension.app.data.model.OrderCategory

/**
 * The QR code shown at pickup. It holds the order reference and, once Woodimension has made it, the order's
 * one-time pickup secret (shared PickupCode format), which Studio checks before handing the piece over. No private
 * codes, names or contact details. Drawn on the phone from the saved order, so it works offline.
 */
object CollectionCode {
    /** Exactly what the QR code contains. */
    fun contents(order: Order): String = com.woodimension.shared.PickupCode.format(order.reference, order.pickupSecret)

    /** Only orders that are ready to collect show a code. */
    fun isShown(order: Order): Boolean = order.category == OrderCategory.ReadyForCollection && order.reference.isNotBlank()

    /** The code's squares, row by row (true = dark), with the standard quiet border around it. */
    fun modules(text: String): List<BooleanArray> {
        val hints = mapOf(
            // High error correction: still scans if the screen is scratched or partly glared.
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.H,
            EncodeHintType.MARGIN to 4,
            EncodeHintType.CHARACTER_SET to "UTF-8",
        )
        val matrix = QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, 0, 0, hints)
        return (0 until matrix.height).map { y -> BooleanArray(matrix.width) { x -> matrix[x, y] } }
    }
}
