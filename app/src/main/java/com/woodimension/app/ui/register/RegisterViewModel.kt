package com.woodimension.app.ui.register

import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.delete
import androidx.compose.foundation.text.input.insert
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.drop
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.woodimension.app.data.content.DemoCodes
import com.woodimension.app.data.model.RegisteredProduct
import com.woodimension.app.data.repository.CodeProblem
import com.woodimension.app.data.repository.RegistrationCodeFormat
import com.woodimension.app.data.repository.RegistrationRepository
import com.woodimension.app.data.repository.RegistrationResult
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface RegisterUiState {
    data object Idle : RegisterUiState
    data object Verifying : RegisterUiState
    data class Failure(val message: String) : RegisterUiState
    data class Success(val product: RegisteredProduct) : RegisterUiState
}

/**
 * Keeps only letters and digits (upper-cased), at most 8. Edits the typed characters in place,
 * so the cursor stays where it was.
 */
object CodeInputTransformation : InputTransformation {
    override fun TextFieldBuffer.transformInput() {
        for (i in length - 1 downTo 0) {
            val c = charAt(i)
            when {
                c in 'A'..'Z' || c in '0'..'9' -> Unit
                c in 'a'..'z' -> replace(i, i + 1, c.uppercaseChar().toString())
                else -> delete(i, i + 1)
            }
        }
        if (length > 8) delete(8, length)
    }
}

/** Shows the dashes (WD-BK-1234) without storing them, so typing never fights the formatting. */
object CodeOutputTransformation : OutputTransformation {
    override fun TextFieldBuffer.transformOutput() {
        if (length > 4) insert(4, "-")
        if (length > 2) insert(2, "-")
    }
}

class RegisterViewModel(private val registration: RegistrationRepository) : ViewModel() {

    /**
     * The code as typed: letters and digits only (see [CodeInputTransformation]); the dashes
     * are display-only. Replaces reformatting the text on every keystroke, which dropped
     * characters when they arrived quickly (fast typing, hardware keyboards).
     */
    val codeState = TextFieldState()

    /** The code with dashes, as it's checked and registered: "WD-BK-1234". */
    val code: String get() = RegistrationCodeFormat.formatWhileTyping(codeState.text.toString())

    /**
     * A format problem with the code as typed, shown under the field. Only once the code is
     * complete (8 characters) or clearly wrong, so it doesn't nag while you're still typing.
     * After a submit attempt, incomplete codes are reported too.
     */
    val problem: CodeProblem?
        get() = RegistrationCodeFormat.problem(code)?.takeUnless {
            (it == CodeProblem.Empty || it == CodeProblem.Incomplete) && !showIncomplete
        }

    private var showIncomplete by mutableStateOf(false)

    /** Seconds until another attempt is allowed after several codes weren't found (0 = now). */
    var waitSeconds by mutableIntStateOf(0)
        private set

    private val _state = MutableStateFlow<RegisterUiState>(RegisterUiState.Idle)
    val state: StateFlow<RegisterUiState> = _state.asStateFlow()

    /** Sample codes (debug/demo builds only), including one that acts as already redeemed elsewhere. */
    val demoCodes: List<String> = DemoCodes.codes + DemoCodes.claimedElsewhere

    /** Codes not found in a row. A few slips are normal; many in a row look like guessing. */
    private var misses = 0

    val canSubmit: Boolean
        get() = RegistrationCodeFormat.isValid(code) && problem == null &&
            _state.value !is RegisterUiState.Verifying && waitSeconds == 0

    init {
        // Editing the code clears the last error.
        viewModelScope.launch {
            snapshotFlow { codeState.text.toString() }.drop(1).collect {
                showIncomplete = false
                if (_state.value is RegisterUiState.Failure) _state.value = RegisterUiState.Idle
            }
        }
    }

    fun useDemoCode(demo: String) {
        codeState.setTextAndPlaceCursorAtEnd(demo.filter { it.isLetterOrDigit() })
    }

    fun submit() {
        if (_state.value is RegisterUiState.Verifying || waitSeconds > 0) return
        if (RegistrationCodeFormat.problem(code) != null) {
            showIncomplete = true
            return
        }
        val submitted = code
        viewModelScope.launch {
            _state.value = RegisterUiState.Verifying
            val result = registration.register(submitted)
            misses = if (result == RegistrationResult.UnknownCode) misses + 1 else 0
            _state.value = when (result) {
                is RegistrationResult.Success -> RegisterUiState.Success(result.product)
                RegistrationResult.InvalidFormat ->
                    RegisterUiState.Failure("Codes look like WD-BK-1234. Check the certificate and try again.")
                RegistrationResult.UnknownProductType -> RegisterUiState.Failure(CodeProblem.UnknownProductType.message)
                RegistrationResult.UnknownCode ->
                    RegisterUiState.Failure("We couldn't find that code. Check each character: 0 (zero) and O, or 1 and I, can look alike.")
                RegistrationResult.AlreadyRegistered ->
                    RegisterUiState.Failure("This product is already in your collection, so there's nothing more to do.")
                RegistrationResult.ClaimedElsewhere ->
                    RegisterUiState.Failure("This code has already been registered. Contact Woodimension if this is your product.")
                is RegistrationResult.Failed -> RegisterUiState.Failure(result.message)
            }
            if (misses >= MAX_MISSES) startCooldown()
        }
    }

    /** After several codes in a row weren't found, wait a little before trying again. */
    private fun startCooldown() {
        misses = 0
        viewModelScope.launch {
            val until = SystemClock.elapsedRealtime() + COOLDOWN_MILLIS
            while (true) {
                val left = until - SystemClock.elapsedRealtime()
                if (left <= 0) break
                waitSeconds = ((left + 999) / 1000).toInt()
                delay(250)
            }
            waitSeconds = 0
        }
    }

    fun reset() {
        codeState.clearText()
        showIncomplete = false
        _state.value = RegisterUiState.Idle
    }

    private companion object {
        const val MAX_MISSES = 5
        const val COOLDOWN_MILLIS = 30_000L
    }
}
