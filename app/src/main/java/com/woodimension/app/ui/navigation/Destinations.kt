package com.woodimension.app.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavDestination

enum class TopLevelDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    Home(Routes.HOME, "Home", Icons.Rounded.Home, Icons.Outlined.Home),
    Collection(Routes.COLLECTION, "Collection", Icons.Rounded.CollectionsBookmark, Icons.Outlined.CollectionsBookmark),
    Studio(Routes.STUDIO, "Studio", Icons.Rounded.Palette, Icons.Outlined.Palette),
    Discover(Routes.DISCOVER, "Discover", Icons.Rounded.Explore, Icons.Outlined.Explore),
    /** Every product, made now or on its way, with a filter. Profile opens from the avatar on Home. */
    Shop(Routes.CATALOGUE, "Shop", Icons.Rounded.Storefront, Icons.Outlined.Storefront),
}

object Routes {
    const val HOME = "home"
    const val COLLECTION = "collection"
    const val STUDIO = "studio"
    const val DISCOVER = "discover"
    const val PROFILE = "profile"

    const val ARG_DESIGN_ID = "designId"
    const val ARG_CATEGORY = "category"
    const val STUDIO_PATTERN = "$STUDIO?$ARG_DESIGN_ID={$ARG_DESIGN_ID}&$ARG_CATEGORY={$ARG_CATEGORY}"

    const val REGISTER = "register"

    const val ARG_PRODUCT_ID = "productId"
    const val OWNED_PATTERN = "owned/{$ARG_PRODUCT_ID}"
    /** Give a registered piece to someone (uses [ARG_PRODUCT_ID]). */
    const val GIVE_PATTERN = "give/{$ARG_PRODUCT_ID}"
    const val RECEIVE_GIFT = "receive_gift"
    /** A passport tag was tapped: open the piece with this public serial, if it's in the collection. */
    const val ARG_SERIAL = "serial"
    const val TAG_PATTERN = "tag/{$ARG_SERIAL}"
    const val PRODUCT_PATTERN = "product/{$ARG_PRODUCT_ID}"
    const val CATALOGUE = "catalogue"

    const val ARG_WOOD_ID = "woodId"
    const val WOOD_PATTERN = "wood/{$ARG_WOOD_ID}"
    const val ARG_GUIDE_ID = "guideId"
    const val CARE_PATTERN = "care/{$ARG_GUIDE_ID}"
    const val WOOD_CARE_PATTERN = "woodcare/{$ARG_WOOD_ID}"
    const val LABS = "labs"

    const val ABOUT = "about"
    const val PRIVACY = "privacy"
    const val APPEARANCE = "appearance"
    const val PERFORMANCE = "performance"
    const val UPDATES = "updates"
    const val UPDATE_CHANGES = "update_changes"
    const val DIAGNOSTICS = "diagnostics"
    const val NAVIGATION_BAR = "navigation_bar"
    const val ANIMATIONS = "animations"
    const val WHATS_NEW = "whats_new"
    const val ONBOARDING = "onboarding"
    const val NOTIFICATIONS = "notifications"
    /** Profile › Wear OS watch (pairing Woodimension for Wear OS). */
    const val WATCH = "watch"
    const val SUPPORT = "support"
    /** Help & support, opened straight on the Request a feature form. */
    const val SUPPORT_FEATURE = "support/feature"
    const val EXPERIMENTAL = "experimental"
    const val YOUR_DATA = "your_data"

    const val ORDERS = "orders"
    const val ARG_ORDER_ID = "orderId"
    const val ORDER_PATTERN = "order/{$ARG_ORDER_ID}"
    /** Design review before requesting manufacturing (uses [ARG_DESIGN_ID]). */
    const val REVIEW_PATTERN = "review/{$ARG_DESIGN_ID}"
    /** Saved designs side by side (Studio › My designs › Compare). */
    const val COMPARE_DESIGNS = "compare_designs"
    const val SEE_IN_ROOM = "see_in_room"
    const val ARG_ACHIEVEMENT = "achievement"
    const val ACHIEVEMENT_PATTERN = "achievement/{$ARG_ACHIEVEMENT}"

    fun order(id: Long) = "order/$id"
    fun review(designId: Long) = "review/$designId"
    fun achievement(key: String) = "achievement/$key"

    /** Ready-made designs (DesignIdeas), all or one product's. */
    /** Several designs sent together as one request. */
    const val BASKET = "basket"
    const val IDEAS = "ideas"
    const val IDEAS_PATTERN = "$IDEAS?$ARG_CATEGORY={$ARG_CATEGORY}"
    fun ideas(category: String? = null) = if (category == null) IDEAS else "$IDEAS?$ARG_CATEGORY=$category"

    fun studio(designId: Long? = null, category: String? = null): String = buildString {
        append(STUDIO)
        val params = listOfNotNull(
            designId?.let { "$ARG_DESIGN_ID=$it" },
            category?.let { "$ARG_CATEGORY=$it" },
        )
        if (params.isNotEmpty()) append("?").append(params.joinToString("&"))
    }

    fun owned(id: Long) = "owned/$id"
    fun give(id: Long) = "give/$id"
    fun tag(serial: String) = "tag/$serial"
    fun product(id: String) = "product/$id"
    fun wood(id: String) = "wood/$id"
    fun care(id: String) = "care/$id"
    fun woodCare(woodId: String) = "woodcare/$woodId"
}

/** The route without its query arguments, e.g. "studio" for the Studio pattern. */
val NavDestination.baseRoute: String? get() = route?.substringBefore('?')

fun NavDestination?.isTopLevel(destination: TopLevelDestination): Boolean =
    this?.baseRoute == destination.route

val topLevelRoutes: Set<String> = TopLevelDestination.entries.map { it.route }.toSet()
