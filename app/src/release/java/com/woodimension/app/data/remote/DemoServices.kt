package com.woodimension.app.data.remote

import android.content.Context

/**
 * Release builds have no sample services: ordering and voting say they aren't available until
 * Woodimension's real online service is set up (see RemoteConfig and docs/api/API_CONTRACT.md).
 */
object DemoServices {
    fun orderService(context: Context): OrderService? = null
    fun pollService(context: Context): PollService? = null
    fun transferService(context: Context): TransferService? = null
    val sampleGiftCode: String? = null
}
