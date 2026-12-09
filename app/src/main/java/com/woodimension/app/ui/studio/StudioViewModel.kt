package com.woodimension.app.ui.studio

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.woodimension.app.data.model.DecorativePattern
import com.woodimension.app.data.model.Design
import com.woodimension.app.data.model.DesignShape
import com.woodimension.app.data.model.EngravingDepth
import com.woodimension.app.data.model.EngravingFont
import com.woodimension.app.data.model.ProductCategory
import com.woodimension.app.data.model.TextSize
import com.woodimension.app.data.model.WoodType
import com.woodimension.app.data.preferences.StudioDraftStore
import com.woodimension.app.data.repository.DesignRepository
import com.woodimension.app.ui.navigation.Routes
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** What Studio was asked to open when it was entered from elsewhere in the app. */
sealed interface StudioRequest {
    /** Profile › Edit on a saved design. */
    data class Open(val designId: Long) : StudioRequest
    /** "Design yours" on a catalogue product. */
    data class Start(val category: ProductCategory) : StudioRequest
}

data class StudioUiState(
    val design: Design = Design(),
    val isSaving: Boolean = false,
    val hasUnsavedChanges: Boolean = false,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    /**
     * Set when Studio was opened to show something else while unsaved work existed. The UI
     * asks whether to save it, discard it or keep editing before acting on the request.
     */
    val pendingRequest: StudioRequest? = null,
)

sealed interface StudioEvent {
    data class Saved(val message: String) : StudioEvent
    data class Export(val design: Design) : StudioEvent
    data object DraftRestored : StudioEvent
    /** The design is saved; open its review before requesting manufacturing. */
    data class OpenReview(val designId: Long) : StudioEvent
}

@OptIn(FlowPreview::class)
class StudioViewModel(
    savedStateHandle: SavedStateHandle,
    private val designs: DesignRepository,
    private val drafts: StudioDraftStore,
) : ViewModel() {

    private val _state = MutableStateFlow(StudioUiState())
    val state: StateFlow<StudioUiState> = _state.asStateFlow()

    val savedDesigns: StateFlow<List<Design>> =
        designs.designs.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val events = Channel<StudioEvent>(Channel.BUFFERED)
    val eventFlow: Flow<StudioEvent> = events.receiveAsFlow()

    /** Undo and redo; a drag or a run of typing counts as one step. */
    private val history = UndoHistory<Design>()

    init {
        val designId = savedStateHandle.get<Long>(Routes.ARG_DESIGN_ID) ?: -1L
        val category = ProductCategory.fromId(savedStateHandle.get<String>(Routes.ARG_CATEGORY).orEmpty())
            ?.takeIf { it in Design.studioCategories }
        val request: StudioRequest? = when {
            designId > 0 -> StudioRequest.Open(designId)
            category != null -> StudioRequest.Start(category)
            else -> null
        }

        viewModelScope.launch {
            // Pick up unsaved work first, so nothing opened from elsewhere can replace it silently.
            val draft = drafts.load()
            when {
                draft == null -> request?.let { apply(it) }
                // Continuing to edit the same saved design: keep the unsaved changes.
                request == null || (request is StudioRequest.Open && request.designId == draft.id) -> restore(draft)
                else -> {
                    restore(draft)
                    _state.update { it.copy(pendingRequest = request) }
                }
            }

            // Autosave: unsaved work is written to the device shortly after each change.
            _state
                .map { it.design to it.hasUnsavedChanges }
                .distinctUntilChanged()
                .debounce(300)
                .collect { (design, unsaved) -> if (unsaved) drafts.save(design) }
        }

        // If the open design is deleted elsewhere (e.g. from Profile), stop editing it so a
        // later Save can't bring it back.
        viewModelScope.launch {
            designs.designs.collect { list ->
                val current = _state.value
                val id = current.design.id
                if (id > 0 && !current.isSaving && list.none { it.id == id }) {
                    // Undo mustn't bring a deleted design back (a later Save would recreate it).
                    history.clear()
                    _state.value = StudioUiState()
                    if (drafts.load()?.id == id) drafts.clear()
                }
            }
        }

        // Profile › Reset demo data: start over with a fresh design.
        viewModelScope.launch {
            designs.resets.collect {
                history.clear()
                _state.value = StudioUiState()
            }
        }
    }

    private suspend fun restore(draft: Design) {
        _state.value = StudioUiState(design = draft, hasUnsavedChanges = true)
        events.send(StudioEvent.DraftRestored)
    }

    private suspend fun apply(request: StudioRequest) {
        history.clear()
        when (request) {
            is StudioRequest.Open -> designs.get(request.designId)?.let { _state.value = StudioUiState(design = it) }
            // Preselect the product without marking the untouched design as unsaved.
            is StudioRequest.Start -> _state.value = StudioUiState(design = Design().withCategory(request.category))
        }
    }

    /** Pending request: keep the current work and ignore what Studio was asked to open. */
    fun keepEditing() = _state.update { it.copy(pendingRequest = null) }

    /** Pending request: throw away the unsaved work, then open what was asked for. */
    fun discardAndContinue() {
        val request = _state.value.pendingRequest ?: return
        _state.update { it.copy(pendingRequest = null) }
        viewModelScope.launch {
            drafts.clear()
            apply(request)
        }
    }

    /** Pending request: save the current work first, then open what was asked for. */
    fun saveAndContinue() {
        val request = _state.value.pendingRequest ?: return
        _state.update { it.copy(pendingRequest = null) }
        persist(complete = _state.value.design.isComplete, export = false) { apply(request) }
    }

    /**
     * Applies an edit. Only a real change marks the design unsaved: re-picking the option that's
     * already selected (or re-typing the same text) leaves it as it was, so it isn't flagged
     * "unsaved" and no pointless draft is autosaved.
     */
    private fun edit(group: UndoHistory.Group? = null, transform: (Design) -> Design) {
        // Edits arrive on the main thread, so reading and then writing the state is safe here,
        // and the history is changed exactly once per edit.
        val current = _state.value
        val edited = transform(current.design)
        if (edited == current.design) return
        history.record(current.design, group)
        _state.value = current.copy(design = edited, hasUnsavedChanges = true, canUndo = history.canUndo, canRedo = false)
    }

    fun undo() {
        val current = _state.value
        val previous = history.undo(current.design) ?: return
        _state.value = current.copy(design = previous, hasUnsavedChanges = true, canUndo = history.canUndo, canRedo = history.canRedo)
    }

    fun redo() {
        val current = _state.value
        val next = history.redo(current.design) ?: return
        _state.value = current.copy(design = next, hasUnsavedChanges = true, canUndo = history.canUndo, canRedo = history.canRedo)
    }

    /** Starts over on a fresh design of the same product. The screen asks first if work is unsaved. */
    fun resetDesign() {
        val category = _state.value.design.category
        history.clear()
        _state.value = StudioUiState(design = Design().withCategory(category))
        viewModelScope.launch { drafts.clear() }
    }

    private fun Design.withCategory(category: ProductCategory): Design {
        val newShape = if (category in shape.categories) shape else DesignShape.defaultFor(category)
        return copy(category = category, shape = newShape, name = if (isSaved) name else "My ${category.shortName.lowercase()}")
    }

    /** Opens a saved design (the UI has already confirmed discarding any unsaved work). */
    fun load(id: Long) {
        viewModelScope.launch {
            designs.get(id)?.let { design ->
                history.clear()
                _state.value = StudioUiState(design = design)
                drafts.clear()
            }
        }
    }

    fun newDesign() {
        history.clear()
        _state.value = StudioUiState()
        viewModelScope.launch { drafts.clear() }
    }

    fun selectCategory(category: ProductCategory) {
        if (category !in Design.studioCategories || category == _state.value.design.category) return
        edit { it.withCategory(category) }
    }

    fun selectWood(wood: WoodType) {
        if (wood.isAvailable) edit { it.copy(wood = wood) }
    }

    fun selectShape(shape: DesignShape) = edit { it.copy(shape = shape) }
    fun selectSize(size: com.woodimension.app.data.model.KeychainSize) = edit { it.copy(size = size) }
    fun setText(text: String) = edit(UndoHistory.Group.Text) { it.copy(text = text.take(Design.MAX_TEXT_LENGTH)) }
    fun setName(name: String) = edit(UndoHistory.Group.Name) { it.copy(name = name.take(Design.MAX_NAME_LENGTH)) }
    fun selectFont(font: EngravingFont) = edit { it.copy(font = font) }
    /** The back of a keychain (logo side, text or picture, its font and size). */
    fun changeBack(change: Design.() -> Design) = edit { it.change() }
    fun setBackText(text: String) = edit(UndoHistory.Group.Text) { it.copy(backText = text.take(Design.MAX_TEXT_LENGTH)) }
    /** The customer's photo (front): add, change, remove or resize. */
    fun changePhoto(change: Design.() -> Design) = edit { it.change() }

    /** Photo files any saved design, the draft or the open design still uses (the rest can be deleted). */
    suspend fun photosInUse(): Set<String> {
        val all = designs.designs.first() + listOfNotNull(drafts.load(), _state.value.design)
        return all.flatMap { listOf(it.photo, it.backPhoto) }.filter { it.isNotEmpty() }.toSet()
    }
    fun selectPattern(pattern: DecorativePattern) = edit { it.copy(pattern = pattern) }
    fun selectDepth(depth: EngravingDepth) = edit { it.copy(depth = depth) }
    fun selectTextSize(size: TextSize) = edit { it.copy(textSize = size) }

    /** Moves the text by a fraction of the product size, staying inside the engraving area. */
    fun moveText(dx: Float, dy: Float) = edit(UndoHistory.Group.Move) {
        it.copy(
            textOffsetX = (it.textOffsetX + dx).coerceIn(-Design.MAX_OFFSET, Design.MAX_OFFSET),
            textOffsetY = (it.textOffsetY + dy).coerceIn(-Design.MAX_OFFSET, Design.MAX_OFFSET),
        )
    }

    fun centreText() = edit { it.copy(textOffsetX = 0f, textOffsetY = 0f) }

    fun save() = persist(complete = _state.value.design.isComplete, export = false)

    /**
     * Saves (if anything is unsaved) and opens the review. A request is always made from a
     * saved design, so what Woodimension receives matches what's in My designs.
     */
    fun reviewAndRequest() {
        val current = _state.value
        if (current.design.isSaved && !current.hasUnsavedChanges) {
            viewModelScope.launch { events.send(StudioEvent.OpenReview(current.design.id)) }
        } else {
            persist(complete = current.design.isComplete, export = false) {
                events.send(StudioEvent.OpenReview(_state.value.design.id))
            }
        }
    }

    /** Marks the design complete (Designer badge), saves it and asks the UI to export it. */
    fun finishAndExport() = persist(complete = true, export = true)

    private fun persist(complete: Boolean, export: Boolean, then: (suspend () -> Unit)? = null) {
        if (_state.value.isSaving) return
        viewModelScope.launch {
            // A blank name falls back to the default ("My keychain"), so saved designs always have a title.
            _state.update { current ->
                val design = current.design
                val named = if (design.name.isBlank()) design.copy(name = "My ${design.category.shortName.lowercase()}") else design
                current.copy(design = named, isSaving = true)
            }
            val snapshot = _state.value.design.copy(isComplete = complete)
            val saved = designs.save(snapshot)
            _state.update { current ->
                if (current.design.copy(isComplete = complete) == snapshot) {
                    current.copy(design = saved, isSaving = false, hasUnsavedChanges = false)
                } else {
                    // Edits were made while saving: keep them (still unsaved) and adopt the saved id.
                    current.copy(
                        design = current.design.copy(
                            id = saved.id,
                            createdAt = saved.createdAt,
                            updatedAt = saved.updatedAt,
                            isComplete = current.design.isComplete || complete,
                        ),
                        isSaving = false,
                        hasUnsavedChanges = true,
                    )
                }
            }
            // Saved: the draft is no longer needed (unless edits arrived during the save).
            if (!_state.value.hasUnsavedChanges) drafts.clear()
            events.send(StudioEvent.Saved(if (export) "Design finished and saved" else "Design saved"))
            if (export) events.send(StudioEvent.Export(saved))
            then?.invoke()
        }
    }

    fun delete(id: Long) {
        viewModelScope.launch {
            designs.delete(id)
            if (_state.value.design.id == id) newDesign()
            events.send(StudioEvent.Saved("Design deleted"))
        }
    }

    /** Renames a saved design. If it's the one open, its title changes too (no unsaved flag). */
    fun rename(id: Long, name: String) {
        val clean = name.trim().take(Design.MAX_NAME_LENGTH)
        if (clean.isEmpty()) return
        viewModelScope.launch {
            if (!designs.rename(id, clean)) return@launch
            _state.update { current ->
                if (current.design.id == id) current.copy(design = current.design.copy(name = clean)) else current
            }
            events.send(StudioEvent.Saved("Renamed to \"$clean\""))
        }
    }

    /** Saves a copy of a saved design (with its own reference). The open design is unchanged. */
    fun duplicate(id: Long) {
        viewModelScope.launch {
            val copy = designs.duplicate(id) ?: return@launch
            events.send(StudioEvent.Saved("Saved a copy: \"${copy.name}\""))
        }
    }
}
