package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DeductionMode
import com.example.data.MaterialEstimate
import com.example.data.OpeningDeduction
import com.example.data.ProjectDocument
import com.example.data.ProjectRepository
import com.example.data.RoomMeasurement
import com.example.data.SiteNoteDocument
import com.example.data.SketchLine
import com.example.data.UiState
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ProjectsViewModel(
    private val repository: ProjectRepository,
    private val currentUserId: String
) : ViewModel() {

    private val _selectedProjectId = MutableStateFlow<String?>(null)
    val selectedProjectId: StateFlow<String?> = _selectedProjectId.asStateFlow()

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

    val projectsState: StateFlow<UiState<List<ProjectDocument>>> = repository
        .observeProjects(currentUserId)
        .map<List<ProjectDocument>, UiState<List<ProjectDocument>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing projects", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "تعذر تحميل المشاريع"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    @OptIn(ExperimentalCoroutinesApi::class)
    val selectedProjectNotes: StateFlow<UiState<List<SiteNoteDocument>>> = _selectedProjectId
        .flatMapLatest { projId ->
            if (projId.isNullOrBlank()) {
                flowOf<UiState<List<SiteNoteDocument>>>(UiState.Success(emptyList()))
            } else {
                repository.observeNotes(currentUserId, projId)
                    .map<List<SiteNoteDocument>, UiState<List<SiteNoteDocument>>> { UiState.Success(it) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val rootError = firestoreError ?: error
                        Log.w(TAG, "Error observing notes", rootError)
                        emit(UiState.Error(rootError.localizedMessage ?: "تعذر تحميل الملاحظات"))
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Success(emptyList())
        )

    fun selectProject(projectId: String?) {
        _selectedProjectId.value = projectId
    }

    fun createProject(name: String, currency: String, onCreated: (String) -> Unit = {}) {
        viewModelScope.launch {
            val result = repository.createProject(currentUserId, name, currency)
            result.onSuccess { newId ->
                _toastEvents.tryEmit("تم إنشاء المشروع بنجاح")
                onCreated(newId)
            }.onFailure { err ->
                _toastEvents.tryEmit(err.localizedMessage ?: "فشل إنشاء المشروع")
            }
        }
    }

    fun deleteProject(projectId: String) {
        viewModelScope.launch {
            if (_selectedProjectId.value == projectId) {
                _selectedProjectId.value = null
            }
            repository.deleteProject(currentUserId, projectId)
                .onSuccess { _toastEvents.tryEmit("تم حذف المشروع") }
                .onFailure { _toastEvents.tryEmit(it.localizedMessage ?: "فشل حذف المشروع") }
        }
    }

    fun saveFullHouseToProject(
        projectId: String,
        netArea: Double,
        unitPrice: Double,
        totalCost: Double,
        currency: String,
        deductionMode: DeductionMode,
        rooms: List<RoomMeasurement>,
        openings: List<OpeningDeduction>
    ) {
        viewModelScope.launch {
            repository.saveFullHouseMeasurements(
                userId = currentUserId,
                projectId = projectId,
                netArea = netArea,
                unitPrice = unitPrice,
                totalCost = totalCost,
                currency = currency,
                deductionMode = deductionMode,
                rooms = rooms,
                openings = openings
            ).onSuccess {
                _toastEvents.tryEmit("تم حفظ الذرعة في المشروع بنجاح")
            }.onFailure {
                _toastEvents.tryEmit(it.localizedMessage ?: "تعذر حفظ الذرعة")
            }
        }
    }

    fun saveMaterialToProject(project: ProjectDocument, estimate: MaterialEstimate) {
        viewModelScope.launch {
            repository.saveMaterialEstimate(
                userId = currentUserId,
                projectId = project.id,
                existingMaterials = project.materials,
                estimate = estimate
            ).onSuccess {
                _toastEvents.tryEmit("تم حفظ كمية ${estimate.title} في المشروع")
            }.onFailure {
                _toastEvents.tryEmit(it.localizedMessage ?: "تعذر حفظ المواد")
            }
        }
    }

    fun saveSketchToProject(projectId: String, lines: List<SketchLine>) {
        viewModelScope.launch {
            repository.saveSketchLines(currentUserId, projectId, lines)
                .onSuccess { _toastEvents.tryEmit("تم حفظ المخطط داخل المشروع") }
                .onFailure { _toastEvents.tryEmit(it.localizedMessage ?: "تعذر حفظ المخطط") }
        }
    }

    fun addTextNote(projectId: String, text: String) {
        viewModelScope.launch {
            repository.addTextNote(currentUserId, projectId, text)
                .onFailure { _toastEvents.tryEmit(it.localizedMessage ?: "تعذر إرسال الملاحظة") }
        }
    }

    fun addImageNote(projectId: String, base64Jpeg: String, caption: String = "") {
        viewModelScope.launch {
            repository.addImageNote(currentUserId, projectId, base64Jpeg, caption)
                .onSuccess { _toastEvents.tryEmit("تم حفظ الصورة في سجل المشروع") }
                .onFailure { _toastEvents.tryEmit(it.localizedMessage ?: "تعذر حفظ الصورة") }
        }
    }

    fun deleteNote(projectId: String, noteId: String) {
        viewModelScope.launch {
            repository.deleteNote(currentUserId, projectId, noteId)
                .onSuccess { _toastEvents.tryEmit("تم حذف العنصر") }
                .onFailure { _toastEvents.tryEmit("تعذر الحذف") }
        }
    }

    suspend fun exportBackupJson(): Result<String> {
        val currentProjects = (projectsState.value as? UiState.Success)?.data ?: emptyList()
        return repository.exportAllToJson(currentUserId, currentProjects)
    }

    fun importBackupJson(jsonText: String) {
        viewModelScope.launch {
            repository.importFromJson(currentUserId, jsonText)
                .onSuccess { count -> _toastEvents.tryEmit("تم استرجاع $count مشروع بنجاح") }
                .onFailure { _toastEvents.tryEmit("ملف النسخة الاحتياطية غير صالح") }
        }
    }

    private companion object {
        const val TAG = "ProjectsVM"
    }
}
