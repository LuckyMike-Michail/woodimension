package com.woodimension.app.data.repository

import android.database.sqlite.SQLiteConstraintException
import com.woodimension.app.data.content.CertificateRecord
import com.woodimension.app.data.content.DemoCodes
import com.woodimension.app.data.local.RegisteredProductDao
import com.woodimension.app.data.local.RegisteredProductEntity
import com.woodimension.app.data.model.AchievementId
import com.woodimension.app.data.model.ProductCategory
import com.woodimension.app.data.model.RegisteredProduct
import com.woodimension.app.data.model.VerificationSource
import kotlinx.coroutines.delay

/** Certificate code format: WD-XX-XXXX (product prefix + four letters/digits). */
object RegistrationCodeFormat {
    private val pattern = Regex("^WD-[A-Z]{2}-[A-Z0-9]{4}$")

    /** Uppercases and inserts dashes, so "wdbk1234" becomes "WD-BK-1234". */
    fun normalise(raw: String): String {
        val compact = raw.uppercase().filter { it.isLetterOrDigit() }
        return if (compact.length == 8 && compact.startsWith("WD")) {
            "WD-${compact.substring(2, 4)}-${compact.substring(4, 8)}"
        } else {
            raw.trim().uppercase()
        }
    }

    fun isValid(code: String): Boolean = pattern.matches(code)

    /** The product type a code belongs to (the two letters after "WD-"), or null if unknown. */
    fun productTypeOf(code: String): ProductCategory? =
        if (isValid(code)) ProductCategory.fromCodePrefix(code.substring(3, 5)) else null

    /**
     * What's wrong with a typed code, so the screen can say something specific, or null when
     * it's complete and well formed. Checks format only: it can't tell whether a code is genuine.
     */
    fun problem(code: String): CodeProblem? {
        val compact = code.uppercase().filter { it.isLetterOrDigit() }
        return when {
            compact.isEmpty() -> CodeProblem.Empty
            !compact.startsWith("WD".take(compact.length)) -> CodeProblem.NotWoodimension
            compact.length < 8 -> CodeProblem.Incomplete
            compact.substring(2, 4).any { !it.isLetter() } -> CodeProblem.BadProductType
            ProductCategory.fromCodePrefix(compact.substring(2, 4)) == null -> CodeProblem.UnknownProductType
            else -> null
        }
    }

    /** Formats input while typing: letters/digits only, dashes added automatically. */
    fun formatWhileTyping(raw: String): String {
        val compact = raw.uppercase().filter { it in 'A'..'Z' || it in '0'..'9' }.take(8)
        return buildString {
            compact.forEachIndexed { index, c ->
                if (index == 2 || index == 4) append('-')
                append(c)
            }
        }
    }
}

/** Format problems with a typed certificate code (see [RegistrationCodeFormat.problem]). */
enum class CodeProblem(val message: String) {
    Empty("Enter the code from your certificate."),
    NotWoodimension("Woodimension codes start with WD, like WD-BK-1234."),
    Incomplete("Codes have 8 letters and numbers, like WD-BK-1234."),
    BadProductType("The two letters after WD- say what the product is, like BK for a bookmark."),
    UnknownProductType("Those two letters after WD- don't match a Woodimension product. Check them against your certificate."),
}

/** Result of asking an authority whether a certificate code is genuine. */
sealed interface CodeVerification {
    data class Valid(val record: CertificateRecord, val source: VerificationSource) : CodeVerification
    data object Unknown : CodeVerification
    /** The code exists but was already redeemed by someone else (server-side only). */
    data object ClaimedElsewhere : CodeVerification
    data class Unavailable(val reason: String) : CodeVerification
}

/**
 * Verifies certificate codes.
 *
 * Production plan: a RemoteProductCodeVerifier calls a Woodimension HTTPS endpoint that
 * checks the code against server-side records and redeems it atomically, so each code
 * can only be claimed once worldwide. Codes should be random and long enough to resist
 * guessing, and the endpoint should be rate-limited.
 */
interface ProductCodeVerifier {
    suspend fun verify(code: String): CodeVerification
}

/** DEMONSTRATION ONLY: checks codes against the list bundled in [DemoCodes]. */
class DemoProductCodeVerifier : ProductCodeVerifier {
    override suspend fun verify(code: String): CodeVerification {
        delay(900) // Simulates a network round trip so loading states can be seen.
        if (code in DemoCodes.claimedElsewhere) return CodeVerification.ClaimedElsewhere
        val record = DemoCodes.records[code] ?: return CodeVerification.Unknown
        return CodeVerification.Valid(record, VerificationSource.DemoLocal)
    }
}

/**
 * Used by release builds until online verification exists: release builds carry no demo
 * codes, so every code would otherwise be reported as "not found".
 */
class UnavailableProductCodeVerifier : ProductCodeVerifier {
    override suspend fun verify(code: String): CodeVerification = CodeVerification.Unavailable(
        "Product registration isn't available in this version yet. It will open when secure online verification launches.",
    )
}

sealed interface RegistrationResult {
    data class Success(val product: RegisteredProduct) : RegistrationResult
    data object InvalidFormat : RegistrationResult
    data object UnknownProductType : RegistrationResult
    data object UnknownCode : RegistrationResult
    data object AlreadyRegistered : RegistrationResult
    data object ClaimedElsewhere : RegistrationResult
    data class Failed(val message: String) : RegistrationResult
}

interface RegistrationRepository {
    suspend fun register(rawCode: String): RegistrationResult
}

class DefaultRegistrationRepository(
    private val verifier: ProductCodeVerifier,
    private val dao: RegisteredProductDao,
    private val achievements: AchievementRepository,
    /** Runs after a successful registration (re-checks ownership badges, sends a notification). */
    private val onRegistered: suspend () -> Unit = {},
) : RegistrationRepository {

    override suspend fun register(rawCode: String): RegistrationResult {
        val code = RegistrationCodeFormat.normalise(rawCode)
        if (!RegistrationCodeFormat.isValid(code)) return RegistrationResult.InvalidFormat
        if (RegistrationCodeFormat.productTypeOf(code) == null) return RegistrationResult.UnknownProductType
        // Checked on this device before asking the verifier, so re-entering a code you already
        // registered never counts as a failed attempt or reaches a server.
        if (dao.exists(code)) return RegistrationResult.AlreadyRegistered

        return when (val verification = verifier.verify(code)) {
            CodeVerification.Unknown -> RegistrationResult.UnknownCode
            CodeVerification.ClaimedElsewhere -> RegistrationResult.ClaimedElsewhere
            is CodeVerification.Unavailable -> RegistrationResult.Failed(verification.reason)
            is CodeVerification.Valid -> {
                val record = verification.record
                val entity = RegisteredProductEntity(
                    registrationCode = code,
                    productName = record.productName,
                    categoryId = record.category.id,
                    modelNumber = record.modelNumber,
                    woodTypeId = record.woodType.id,
                    manufacturedEpochDay = record.manufacturingDate?.toEpochDay(),
                    registeredAt = System.currentTimeMillis(),
                    personalisation = record.personalisation,
                    shelfId = null,
                    isFavourite = false,
                    verificationSource = verification.source.id,
                    serialNumber = record.serialNumber,
                )
                val id = try {
                    dao.insert(entity)
                } catch (e: SQLiteConstraintException) {
                    return RegistrationResult.AlreadyRegistered
                }
                achievements.unlock(AchievementId.FirstCreation)
                // Ownership badges (Material Explorer, Personal Touch, Collection Complete) are
                // worked out from everything registered, so registering again never repeats them.
                onRegistered()
                RegistrationResult.Success(entity.copy(id = id).toDomain())
            }
        }
    }
}
