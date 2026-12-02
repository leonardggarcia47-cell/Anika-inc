package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.AnikaPartnershipTemplates
import com.example.data.model.AnikaSeedData
import com.example.data.model.PartnershipAgreement
import com.example.data.model.TradingSkill
import com.example.data.repository.CloudSyncRepository
import com.example.wallet.CoinbaseInfrastructureSnapshot
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface CloudCollectionState<out T> {
    data object Loading : CloudCollectionState<Nothing>
    data class Ready<T>(val items: List<T>) : CloudCollectionState<T>
    data class Error(val message: String) : CloudCollectionState<Nothing>
}

class Gen5CloudViewModel(
    private val repository: CloudSyncRepository,
    private val currentUserId: String,
    private val auth: FirebaseAuth? = runCatching { Firebase.auth }.getOrNull(),
) : ViewModel() {

    val agreementsState: StateFlow<CloudCollectionState<PartnershipAgreement>> =
        repository.observePartnershipAgreements(currentUserId)
            .map<List<PartnershipAgreement>, CloudCollectionState<PartnershipAgreement>> {
                CloudCollectionState.Ready(it)
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Error observing partnership agreements", root)
                emit(CloudCollectionState.Error(root.message ?: "Failed to sync partnership agreements"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = CloudCollectionState.Loading,
            )

    val tradingSkillsState: StateFlow<CloudCollectionState<TradingSkill>> =
        repository.observeTradingSkills(currentUserId)
            .map<List<TradingSkill>, CloudCollectionState<TradingSkill>> {
                CloudCollectionState.Ready(it)
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Error observing trading skills", root)
                emit(CloudCollectionState.Error(root.message ?: "Failed to sync trading skills"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = CloudCollectionState.Loading,
            )

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    init {
        viewModelScope.launch {
            auth?.currentUser?.takeIf { it.uid == currentUserId }?.let { user ->
                repository.ensureUserProfile(user)
            }
        }
    }

    fun seedPartnerDrafts() {
        viewModelScope.launch {
            _isBusy.value = true
            var failures = 0
            AnikaPartnershipTemplates.defaultDrafts(currentUserId).forEach { draft ->
                if (repository.upsertPartnershipAgreement(currentUserId, draft).isFailure) {
                    failures++
                }
            }
            _isBusy.value = false
            _statusMessage.value = if (failures == 0) {
                "Synced Google, Meta, Claude & Gemini royalty proposals to Firestore."
            } else {
                "Synced templates with $failures write warning(s)."
            }
        }
    }

    fun saveAgreement(agreement: PartnershipAgreement, onComplete: (String) -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.upsertPartnershipAgreement(
                userId = currentUserId,
                agreement = agreement.copy(userId = currentUserId),
            )
            _isBusy.value = false
            result.fold(
                onSuccess = { onComplete("Saved ${agreement.partnerName} draft to Firestore cloud.") },
                onFailure = { onComplete(it.localizedMessage ?: "Failed to save agreement draft.") },
            )
        }
    }

    fun deleteAgreement(agreementId: String, onComplete: (String) -> Unit) {
        viewModelScope.launch {
            val result = repository.deletePartnershipAgreement(currentUserId, agreementId)
            result.fold(
                onSuccess = { onComplete("Removed partnership draft.") },
                onFailure = { onComplete(it.localizedMessage ?: "Failed to delete agreement.") },
            )
        }
    }

    fun saveTradingSkill(skill: TradingSkill, onComplete: (String) -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.upsertTradingSkill(
                userId = currentUserId,
                skill = skill.copy(userId = currentUserId),
            )
            _isBusy.value = false
            result.fold(
                onSuccess = { onComplete("Saved & synced Gen-5 skill '${skill.title}' to cloud.") },
                onFailure = { onComplete(it.localizedMessage ?: "Failed to save trading skill.") },
            )
        }
    }

    fun setSkillConveyed(skillId: String, conveyed: Boolean, onComplete: (String) -> Unit) {
        viewModelScope.launch {
            val result = repository.setSkillConveyedToPhone(currentUserId, skillId, conveyed)
            result.fold(
                onSuccess = {
                    val verb = if (conveyed) "Conveyed to phone" else "Paused conveyance"
                    onComplete(verb)
                },
                onFailure = { onComplete(it.localizedMessage ?: "Failed to update skill status.") },
            )
        }
    }

    fun deleteSkill(skillId: String, onComplete: (String) -> Unit) {
        viewModelScope.launch {
            val result = repository.deleteTradingSkill(currentUserId, skillId)
            result.fold(
                onSuccess = { onComplete("Removed trading skill.") },
                onFailure = { onComplete(it.localizedMessage ?: "Failed to delete trading skill.") },
            )
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    companion object {
        private const val TAG = "Gen5CloudViewModel"
        private const val STOP_TIMEOUT_MILLIS = 5_000L

        fun factory(
            repository: CloudSyncRepository,
            currentUserId: String,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return Gen5CloudViewModel(
                    repository = repository,
                    currentUserId = currentUserId,
                ) as T
            }
        }
    }
}
