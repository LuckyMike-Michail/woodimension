package com.woodimension.app.data.remote

/**
 * The access rules Woodimension's server must enforce, written as plain functions so they are
 * unit-tested and can be ported to the server unchanged. The app itself never relies on them
 * for security: a modified app could skip any check, so only the server's copy counts.
 *
 * Identity: every request carries a token the server issued. The server works out the caller
 * ([Caller]) from that token; the app never says who it is or what role it has.
 */
object AccessRules {

    enum class Role { Customer, Staff }

    /** Who is calling, as worked out by the server from its own token records. */
    data class Caller(val customerId: String, val role: Role)

    /** Staff-only actions. None of these exist in the customer app. */
    enum class StaffAction {
        ReviewDesign, ApproveRequest, DeclineRequest, RequestChanges, ConfirmPrice,
        UpdateStage, SetCollectionDate, MarkCollected, GenerateRegistrationCodes,
        EditPassport, CreatePoll,
    }

    /** Customers see only their own orders; staff can see every order. */
    fun canViewOrder(caller: Caller, orderOwnerId: String): Boolean =
        caller.role == Role.Staff || caller.customerId == orderOwnerId

    /** A customer may only cancel their own request, and only before it's approved. */
    fun canCustomerCancel(caller: Caller, orderOwnerId: String, approved: Boolean): Boolean =
        caller.customerId == orderOwnerId && !approved

    fun canPerform(caller: Caller, action: StaffAction): Boolean = caller.role == Role.Staff

    /**
     * Order references must not be guessable, so nobody can try "the next number". The server
     * issues them at random (at least 40 bits), and looking one up still checks [canViewOrder].
     */
    fun isUnguessableReference(reference: String): Boolean =
        Regex("^WDO-[A-HJ-NP-Z2-9]{4}-[A-HJ-NP-Z2-9]{4}$").matches(reference)

    /** One vote per customer per poll. */
    fun canVote(alreadyVoted: Boolean, pollOpen: Boolean): Boolean = !alreadyVoted && pollOpen

    /** A registration code can be redeemed once, by one customer. */
    fun canRedeem(alreadyRedeemedBy: String?, caller: Caller): Boolean = alreadyRedeemedBy == null
}
