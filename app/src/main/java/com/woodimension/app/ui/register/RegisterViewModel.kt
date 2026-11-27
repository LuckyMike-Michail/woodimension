package com.woodimension.app.ui.register

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.woodimension.app.data.content.DemoCodes
import com.woodimension.app.data.model.RegisteredProduct
import com.woodimension.app.data.repository.RegistrationCodeFormat
import com.woodimension.app.data.repository.RegistrationRepository
import com.woodimension.app.data.repository.RegistrationResult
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

class RegisterViewModel(private val registration: RegistrationRepository) : ViewModel() {

    var code by mutableStateOf(TextFieldValue(""))
        private set

    private val _state = MutableStateFlow<RegisterUiState>(RegisterUiState.Idle)
    val state: StateFlow<RegisterUiState> = _state.asStateFlow()

    val demoCodes: List<String> = DemoCodes.codes

    val canSubmit: Boolean get() = RegistrationCodeFormat.isValid(code.text) && _state.value !is RegisterUiState.Verifying

    fun onCodeChange(value: TextFieldValue) {
        val formatted = RegistrationCodeFormat.formatWhileTyping(value.text)
        // Keep the cursor after the same code character it was after, so fixing a character
        // in the middle doesn't jump the cursor to the end.
        val charsBeforeCursor = value.text
            .take(value.selection.end.coerceIn(0, value.text.length))
            .count { it.uppercaseChar() in 'A'..'Z' || it in '0'..'9' }
        var cursor = 0
        var seen = 0
        while (cursor < formatted.length && seen < charsBeforeCursor) {
            if (formatted[cursor] != '-') seen++
            cursor++
        }
        code = TextFieldValue(formatted, TextRange(cursor))
        if (_state.value is RegisterUiState.Failure) _state.value = RegisterUiState.Idle
    }

    fun useDemoCode(demo: String) = onCodeChange(TextFieldValue(demo, TextRange(demo.length)))

    fun submit() {
        if (_state.value is RegisterUiState.Verifying) return
        viewModelScope.launch {
            _state.value = RegisterUiState.Verifying
            _state.value = when (val result = registration.register(code.text)) {
                is RegistrationResult.Success -> RegisterUiState.Success(result.product)
                RegistrationResult.InvalidFormat ->
                    RegisterUiState.Failure("Codes look like WD-BK-1234. Check the certificate and try again.")
                RegistrationResult.UnknownCode ->
                    RegisterUiState.Failure("We couldn't find that code. Check each character; 0 (zero) and O can look alike.")
                RegistrationResult.AlreadyRegistered ->
                    RegisterUiState.Failure("This product is already in your collection.")
                RegistrationResult.ClaimedElsewhere ->
                    RegisterUiState.Failure("This code has already been registered. Contact Woodimension if this is your product.")
                is RegistrationResult.Failed -> RegisterUiState.Failure(result.message)
            }
        }
    }

    fun reset() {
        code = TextFieldValue("")
        _state.value = RegisterUiState.Idle
    }
}
