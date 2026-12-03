package com.woodimension.app.data.cloud

import android.content.Context
import com.woodimension.app.data.remote.OrderService

/** Demo builds: no online backend and no Firebase code, so nothing real can be reached. */
object CloudBootstrap {
    fun identity(context: Context): CloudIdentity = NotConnectedIdentity

    /** Demo builds keep the built-in sample catalogue. */
    fun productSource(context: Context): com.woodimension.app.data.repository.ProductSource? = null

    /** Demo builds keep their sample orders on the phone. */
    fun orderService(context: Context): OrderService? = null

    /** Demo builds keep the built-in news. */
    fun newsSource(context: Context): com.woodimension.app.data.repository.NewsSource? = null

    /** Demo builds have no staff switches or version notice. */
    fun settingsSource(context: Context): com.woodimension.app.data.repository.RemoteSettingsSource? = null

    /** Demo builds keep the built-in Labs projects. */
    fun labsSource(context: Context): com.woodimension.app.data.repository.NewsSource? = null

    /** Demo builds keep their sample polls. */
    fun pollService(context: Context): com.woodimension.app.data.remote.PollService? = null

    /** Demo builds keep their demonstration codes. */
    fun codeVerifier(context: Context): com.woodimension.app.data.repository.ProductCodeVerifier? = null

    /** Demo builds can't message Woodimension. */
    fun supportService(context: Context): com.woodimension.app.data.remote.SupportService? = null

    fun transferService(context: Context): com.woodimension.app.data.remote.TransferService? = null

    /** Demo builds receive no push messages. */
    fun pushRegistrar(context: Context): com.woodimension.app.data.remote.PushRegistrar? = null
}
