package com.woodimension.wear

import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.wear.watchface.complications.data.ComplicationData
import androidx.wear.watchface.complications.data.ComplicationType
import androidx.wear.watchface.complications.data.LongTextComplicationData
import androidx.wear.watchface.complications.data.PlainComplicationText
import androidx.wear.watchface.complications.data.RangedValueComplicationData
import androidx.wear.watchface.complications.data.ShortTextComplicationData
import androidx.wear.watchface.complications.datasource.ComplicationDataSourceUpdateRequester
import androidx.wear.watchface.complications.datasource.ComplicationRequest
import androidx.wear.watchface.complications.datasource.SuspendingComplicationDataSourceService
import com.woodimension.shared.watch.WatchOrder
import com.woodimension.shared.watch.WatchOrderGroup

/** What the complication shows. Pure, so it's tested on the computer. */
data class ComplicationWords(val short: String, val title: String, val long: String, val longTitle: String, val step: Int, val steps: Int) {
    companion object {
        fun from(state: WatchState): ComplicationWords {
            if (!state.paired) return ComplicationWords("Pair", "Wood", "Pair Woodimension with your phone", "Woodimension", 0, 1)
            val order = state.snapshot?.headline ?: return ComplicationWords("–", "Orders", "Nothing in progress", "Woodimension", 0, 1)
            return of(order)
        }

        fun of(order: WatchOrder): ComplicationWords {
            val word = if (order.group == WatchOrderGroup.Ready) "Ready" else order.status.substringBefore(' ').take(7)
            return ComplicationWords("${order.step}/${order.steps}", word, "${order.name} · ${order.status}", order.group.label, order.step, order.steps.coerceAtLeast(1))
        }
    }
}

/** A watch face complication with your latest order: short ("5/9"), as a progress ring, or as a line of text. */
class OrderComplicationService : SuspendingComplicationDataSourceService() {
    override fun getPreviewData(type: ComplicationType): ComplicationData? =
        data(type, ComplicationWords.of(WatchOrder("WDO-PREV-IEW1", "Keychain", "Laser engraving or cutting", 5, 9, WatchOrderGroup.Active)), null)

    override suspend fun onComplicationRequest(request: ComplicationRequest): ComplicationData? =
        data(request.complicationType, ComplicationWords.from(WatchStore.get(this).state.value), openApp(this))

    private fun data(type: ComplicationType, w: ComplicationWords, tap: PendingIntent?): ComplicationData? {
        fun t(s: String) = PlainComplicationText.Builder(s).build()
        val description = t("${w.longTitle}: ${w.long}")
        return when (type) {
            ComplicationType.SHORT_TEXT -> ShortTextComplicationData.Builder(t(w.short), description).setTitle(t(w.title)).setTapAction(tap).build()
            ComplicationType.RANGED_VALUE -> RangedValueComplicationData.Builder(w.step.toFloat(), 0f, w.steps.toFloat(), description)
                .setText(t(w.short)).setTitle(t(w.title)).setTapAction(tap).build()
            ComplicationType.LONG_TEXT -> LongTextComplicationData.Builder(t(w.long), description).setTitle(t(w.longTitle)).setTapAction(tap).build()
            else -> null
        }
    }

    companion object {
        fun openApp(context: Context): PendingIntent = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        fun refresh(context: Context) {
            runCatching {
                ComplicationDataSourceUpdateRequester.create(context, ComponentName(context, OrderComplicationService::class.java)).requestUpdateAll()
            }
        }
    }
}
