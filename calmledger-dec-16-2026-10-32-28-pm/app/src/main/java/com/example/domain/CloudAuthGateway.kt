package com.example.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Abstraction for cloud authentication & synchronization planned for Phase 06.
 * Allows CalmLedger to remain strictly offline-first in Phase 01 without fake login.
 */
sealed interface CloudAuthResult {
  data object NotConfigured : CloudAuthResult
  data class Authenticated(val uid: String, val displayName: String?, val email: String?) :
    CloudAuthResult
  data class Error(val message: String) : CloudAuthResult
}

data class CloudAccountState(
  val isAvailable: Boolean = false,
  val isSignedIn: Boolean = false,
  val uid: String? = null,
  val email: String? = null,
  val statusMessage: String = "Cloud sync is scheduled for a future phase.",
)

interface CloudAuthGateway {
  val accountState: StateFlow<CloudAccountState>

  suspend fun requestGoogleSignIn(): CloudAuthResult

  suspend fun signOut()
}

interface CloudSyncGateway {
  val isSyncAvailable: Flow<Boolean>

  suspend fun syncPendingChanges(): Result<Unit>
}

class LocalOnlyCloudAuthGateway : CloudAuthGateway {
  private val _accountState = MutableStateFlow(CloudAccountState())
  override val accountState: StateFlow<CloudAccountState> = _accountState.asStateFlow()

  override suspend fun requestGoogleSignIn(): CloudAuthResult = CloudAuthResult.NotConfigured

  override suspend fun signOut() {
    _accountState.value = CloudAccountState()
  }
}
