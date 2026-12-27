package pk.edu.nfc.staffregistry.sync

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

data class RoomSyncResult(
    val totalFetched: Int,
    val updatedCount: Int,
    val insertedCount: Int,
    val portalLastSync: String
)

/**
 * 1-Way Web -> Room merge helper.
 * Pass your existing Room DAO operations as callbacks so local machine flags
 * (AF4C, CKPG, JYM, rosterTier) stay untouched when updating existing IDs.
 */
suspend fun syncWebStaffIntoRoom(
    client: PortalSyncClient,
    prefs: PortalSyncPrefs,
    applyBatchToRoom: suspend (List<RemoteStaffItem>) -> Pair<Int, Int> // returns (updated, inserted)
): RoomSyncResult {
    val (lastSync, remoteStaff) = client.fetchStaffMaster()
    val (updated, inserted) = applyBatchToRoom(remoteStaff)
    val label = if (lastSync.isNotBlank()) "Synced ($lastSync)" else "Synced ${remoteStaff.size} staff"
    prefs.lastSyncedLabel = label
    return RoomSyncResult(
        totalFetched = remoteStaff.size,
        updatedCount = updated,
        insertedCount = inserted,
        portalLastSync = lastSync
    )
}

@Composable
fun PortalSyncDialog(
    prefs: PortalSyncPrefs,
    onDismiss: () -> Unit,
    onRunSync: suspend () -> RoomSyncResult
) {
    val scope = rememberCoroutineScope()
    var urlInput by remember { mutableStateOf(prefs.baseUrl) }
    var tokenInput by remember { mutableStateOf(prefs.syncToken) }
    var isSyncing by remember { mutableStateOf(false) }
    var statusMsg by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!isSyncing) onDismiss() },
        title = { Text("Sync From Web Portal") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "1-way sync (Web → Phone). Updates names, designations, departments, exit dates, and new 525+ hires while keeping your local AF4C/CKPG/JYM machine notes.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it },
                    label = { Text("Portal URL") },
                    singleLine = true,
                    enabled = !isSyncing,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = tokenInput,
                    onValueChange = { tokenInput = it },
                    label = { Text("Sync API Token (from .env)") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    enabled = !isSyncing,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "Last sync: ${prefs.lastSyncedLabel}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (isSyncing) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }

                statusMsg?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isSyncing && urlInput.isNotBlank() && tokenInput.isNotBlank(),
                onClick = {
                    prefs.baseUrl = urlInput
                    prefs.syncToken = tokenInput
                    isSyncing = true
                    statusMsg = null
                    isError = false
                    scope.launch {
                        try {
                            val res = onRunSync()
                            statusMsg = "Done! ${res.totalFetched} staff fetched (${res.updatedCount} updated, ${res.insertedCount} new)."
                            isError = false
                        } catch (e: Exception) {
                            statusMsg = e.message ?: "Sync failed."
                            isError = true
                        } finally {
                            isSyncing = false
                        }
                    }
                }
            ) {
                Text(if (isSyncing) "Syncing..." else "Sync Now")
            }
        },
        dismissButton = {
            TextButton(enabled = !isSyncing, onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}
