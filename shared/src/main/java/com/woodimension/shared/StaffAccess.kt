package com.woodimension.shared

/**
 * Who counts as staff. The server decides this from a custom claim on the signed-in account's
 * token, set only by the Admin SDK (backend/scripts/set-admin.mjs). The app never grants or
 * trusts a role by itself: this check only decides what Studio *shows*; every action is checked
 * again by the Firestore rules and Cloud Functions.
 */
object StaffAccess {
    const val ADMIN_CLAIM = "admin"

    fun isStaff(claims: Map<String, Any?>): Boolean = claims[ADMIN_CLAIM] == true
}
