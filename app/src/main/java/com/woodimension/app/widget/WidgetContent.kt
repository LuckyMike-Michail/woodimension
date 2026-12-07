package com.woodimension.app.widget

import com.woodimension.app.data.care.CareReminderRules
import com.woodimension.app.data.content.WoodCare
import com.woodimension.app.data.model.Order
import com.woodimension.app.data.model.OrderCategory
import com.woodimension.app.data.model.RegisteredProduct
import com.woodimension.app.ui.navigation.Routes
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/** What the home-screen widget shows. Worked out on the phone from saved orders and pieces. */
sealed interface WidgetContent {
    /** The route opened when the widget is tapped (null: just open the app). */
    val route: String?

    data class ActiveOrder(val productName: String, val status: String, val reference: String, override val route: String) : WidgetContent
    data class CareDue(val productName: String, val whenText: String, val task: String, override val route: String) : WidgetContent
    data object Nothing : WidgetContent { override val route: String? = null }

    companion object {
        private val activeCategories = setOf(OrderCategory.AwaitingApproval, OrderCategory.Active, OrderCategory.ReadyForCollection)

        /**
         * The most recently changed order that's still going; otherwise the piece whose care
         * reminder is due soonest; otherwise nothing.
         */
        fun from(orders: List<Order>, products: List<RegisteredProduct>, now: Instant, zone: ZoneId = ZoneId.systemDefault()): WidgetContent {
            orders.filter { it.category in activeCategories }.maxByOrNull { it.updatedAt }?.let { order ->
                val status = order.issue?.label ?: order.stage.label
                return ActiveOrder(order.productName, status, order.reference, Routes.order(order.localId))
            }
            val next = products.mapNotNull { product ->
                val since = product.careReminderSince?.toEpochMilli() ?: return@mapNotNull null
                val plan = WoodCare.planFor(product.category, product.woodType)
                Triple(product, plan, CareReminderRules.dueAt(since, product.careLastDone?.toEpochMilli(), plan.intervalDays))
            }.minByOrNull { it.third } ?: return Nothing
            val (product, plan, due) = next
            return CareDue(product.productName, dueText(due, now, zone), plan.nextTask(product.careDoneCount), Routes.owned(product.id))
        }

        fun dueText(dueMillis: Long, now: Instant, zone: ZoneId): String {
            val days = ChronoUnit.DAYS.between(LocalDate.ofInstant(now, zone), LocalDate.ofInstant(Instant.ofEpochMilli(dueMillis), zone))
            return when {
                days < 0 -> "Care is due now"
                days == 0L -> "Care due today"
                days == 1L -> "Care due tomorrow"
                else -> "Care due in $days days"
            }
        }
    }
}
