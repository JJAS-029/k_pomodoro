package com.jjas.labpomodoro.ui.settings

import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.jjas.labpomodoro.R
import com.jjas.labpomodoro.data.backup.BackupInfo
import com.jjas.labpomodoro.data.backup.BackupRepository
import com.jjas.labpomodoro.data.backup.BackupStatus
import com.jjas.labpomodoro.data.remote.AccountRepository
import com.jjas.labpomodoro.data.remote.AuthRepository
import com.jjas.labpomodoro.data.repository.SettingsRepository
import com.jjas.labpomodoro.ui.main.formattedDate
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CloudBackupViewModel @Inject constructor(
    private val backup: BackupRepository,
    private val auth: AuthRepository,
    private val account: AccountRepository,
    private val settings: SettingsRepository,
) : ViewModel() {

    /** Borrado de la cuenta: null sin hacer, o en curso / terminado / con error. */
    private val _deletion = MutableStateFlow<Deletion?>(null)
    val deletion: StateFlow<Deletion?> = _deletion

    val signedIn: StateFlow<Boolean?> = auth.currentUser.map { it != null }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val info: StateFlow<BackupInfo?> = backup.info
    val status: StateFlow<BackupStatus> = backup.status
    val autoBackup: StateFlow<Boolean> = settings.settings.map { it.autoBackup }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    fun setAutoBackup(enabled: Boolean) {
        viewModelScope.launch { settings.setAutoBackup(enabled) }
    }

    init {
        viewModelScope.launch {
            backup.clearStatus()
            backup.refreshInfo()
        }
    }

    fun signIn(activityContext: Context) {
        viewModelScope.launch {
            runCatching { auth.signInWithGoogle(activityContext) }
                .onSuccess { if (backup.refreshInfo() == null) backup.backup() }
        }
    }

    fun backupNow() {
        viewModelScope.launch { backup.backup() }
    }

    fun restore() {
        viewModelScope.launch { backup.restore() }
    }

    fun deleteAccount(activityContext: Context) {
        _deletion.value = Deletion.Working
        viewModelScope.launch {
            _deletion.value = runCatching { account.deleteAccount(activityContext) }
                // Cancelar el selector de cuenta no es un error: no se borró nada
                .fold(onSuccess = { Deletion.Done }, onFailure = { if (it is GetCredentialCancellationException) null else Deletion.Failed })
        }
    }
}

enum class Deletion { Working, Done, Failed }

/** Respaldo del progreso en la nube: gratis, con la cuenta de Google. */
@Composable
fun CloudBackupSection(viewModel: CloudBackupViewModel = hiltViewModel()) {
    val signedIn by viewModel.signedIn.collectAsStateWithLifecycle()
    val info by viewModel.info.collectAsStateWithLifecycle()
    val status by viewModel.status.collectAsStateWithLifecycle()
    val autoBackup by viewModel.autoBackup.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val deletion by viewModel.deletion.collectAsStateWithLifecycle()
    var confirmRestore by rememberSaveable { mutableStateOf(false) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        when (signedIn) {
            null -> Unit
            false -> {
                Text(
                    stringResource(R.string.set_backup_signed_out_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FilledTonalButton(onClick = { viewModel.signIn(context) }) { Text(stringResource(R.string.set_sign_in_google)) }
                if (deletion == Deletion.Done) {
                    Text(stringResource(R.string.set_delete_account_done), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                }
            }
            true -> {
                Text(
                    text = info?.let {
                        stringResource(
                            R.string.set_backup_last,
                            it.formattedDate(),
                            pluralStringResource(R.plurals.set_backup_elements, it.elements, it.elements),
                            pluralStringResource(R.plurals.set_backup_sessions, it.sessions, it.sessions),
                        )
                    } ?: stringResource(R.string.set_backup_none),
                    style = MaterialTheme.typography.bodyMedium,
                )
                SwitchRow(
                    label = stringResource(R.string.set_backup_auto_switch),
                    checked = autoBackup,
                    onCheckedChange = viewModel::setAutoBackup,
                )
                val working = status is BackupStatus.Working
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), itemVerticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(onClick = viewModel::backupNow, enabled = !working) { Text(stringResource(R.string.set_backup_now)) }
                    if (info != null) {
                        TextButton(onClick = { confirmRestore = true }, enabled = !working) { Text(stringResource(R.string.set_restore)) }
                    }
                    if (working) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                }
                when (val s = status) {
                    is BackupStatus.Done -> Text(stringResource(s.messageRes), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                    is BackupStatus.Failed -> Text(stringResource(s.messageRes), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                    else -> Unit
                }
                // Lo exige Google Play: borrar la cuenta y lo que hay en la nube
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { confirmDelete = true }, enabled = deletion != Deletion.Working) {
                        Text(stringResource(R.string.set_delete_account), color = MaterialTheme.colorScheme.error)
                    }
                    if (deletion == Deletion.Working) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                }
                if (deletion == Deletion.Failed) {
                    Text(stringResource(R.string.set_delete_account_failed), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                }
            }
        }
        Spacer(Modifier.height(4.dp))
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            confirmButton = {
                Button(
                    onClick = {
                        confirmDelete = false
                        viewModel.deleteAccount(context)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) { Text(stringResource(R.string.set_delete_account_confirm)) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.set_cancel)) } },
            title = { Text(stringResource(R.string.set_delete_account_title)) },
            text = { Text(stringResource(R.string.set_delete_account_text)) },
        )
    }

    if (confirmRestore) {
        AlertDialog(
            onDismissRequest = { confirmRestore = false },
            confirmButton = {
                Button(onClick = {
                    confirmRestore = false
                    viewModel.restore()
                }) { Text(stringResource(R.string.set_restore)) }
            },
            dismissButton = { TextButton(onClick = { confirmRestore = false }) { Text(stringResource(R.string.set_cancel)) } },
            title = { Text(stringResource(R.string.set_restore_confirm_title)) },
            text = { Text(stringResource(R.string.set_restore_confirm_text)) },
        )
    }
}
