package pancawati.sdn.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import pancawati.sdn.model.AbsensiItem
import pancawati.sdn.model.AppModule
import pancawati.sdn.model.AttendanceStatus
import pancawati.sdn.model.BansosItem
import pancawati.sdn.model.BelajarDaringItem
import pancawati.sdn.model.EskulDokumentasiItem
import pancawati.sdn.model.EskulItem
import pancawati.sdn.model.EskulPembinaItem
import pancawati.sdn.model.EskulPesertaItem
import pancawati.sdn.model.ForumPostItem
import pancawati.sdn.model.FriendItem
import pancawati.sdn.model.FriendRequestItem
import pancawati.sdn.model.MadingItem
import pancawati.sdn.model.NilaiItem
import pancawati.sdn.model.PengumumanItem
import pancawati.sdn.model.PerpustakaanItem
import pancawati.sdn.model.RegisteredUser
import pancawati.sdn.model.UlanganUanItem
import pancawati.sdn.model.UserRole
import pancawati.sdn.model.WargaPiketItem

@Composable
fun MainAppScreen(
    currentUser: RegisteredUser,
    registeredUsers: List<RegisteredUser>,
    directoryUsers: List<RegisteredUser>,
    wargaPiketList: List<WargaPiketItem>,
    eskulList: List<EskulItem>,
    eskulPembinaList: List<EskulPembinaItem>,
    eskulPesertaList: List<EskulPesertaItem>,
    eskulDokumentasiList: List<EskulDokumentasiItem>,
    madingList: List<MadingItem>,
    pengumumanList: List<PengumumanItem>,
    belajarDaringList: List<BelajarDaringItem>,
    perpustakaanList: List<PerpustakaanItem>,
    ulanganUanList: List<UlanganUanItem>,
    absensiList: List<AbsensiItem>,
    nilaiList: List<NilaiItem>,
    bansosList: List<BansosItem>,
    forumPosts: List<ForumPostItem>,
    friendsList: List<FriendItem>,
    incomingFriendRequests: List<FriendRequestItem>,
    outgoingFriendRequests: List<FriendRequestItem>,
    appsScriptUrl: String,
    statusMessage: String?,
    onSaveAppsScriptUrl: (String) -> Unit,
    onExportModuleToSheet: (String, List<Pair<String, String>>) -> Unit,
    onRegisterUser: (String, String, String, String, UserRole, String) -> Unit,
    onToggleActive: (RegisteredUser) -> Unit,
    onUpdateSelfProfile: (String, String) -> Unit,
    onSaveWargaPiket: (String?, String, String, String, String, String, String) -> Unit,
    onDeleteWargaPiket: (WargaPiketItem) -> Unit,
    onSyncAbsensiAndPiket: (List<PiketSyncTarget>, AttendanceStatus) -> Unit,
    onSaveEskulPembina: (String?, String, String, String, String, String, String) -> Unit,
    onDeleteEskulPembina: (EskulPembinaItem) -> Unit,
    onSaveEskulPeserta: (String?, String, String, String) -> Unit,
    onDeleteEskulPeserta: (EskulPesertaItem) -> Unit,
    onSaveEskulDokumentasi: (String, String, String, String, String) -> Unit,
    onCreateEskul: (String, String, String, String) -> Unit,
    onCreateMading: (String, String, String, String, String) -> Unit,
    onCreatePengumuman: (String, String) -> Unit,
    onCreateBelajarDaring: (String, String, String, String) -> Unit,
    onCreatePerpustakaan: (String, String, String, String) -> Unit,
    onCreateUlanganUan: (String, String, String, String, String) -> Unit,
    onCreateAbsensi: (String, String, String, String, AttendanceStatus) -> Unit,
    onCreateNilai: (String, String, String, String, String, Double) -> Unit,
    onCreateBansos: (String, String, String, String, String, String) -> Unit,
    onCreateForumPost: (String, String, String) -> Unit,
    onReplyForumPost: (String, String) -> Unit,
    onDeleteForumPost: (String) -> Unit,
    onSendFriendRequest: (RegisteredUser) -> Unit,
    onAcceptFriendRequest: (FriendRequestItem) -> Unit,
    onRejectFriendRequest: (FriendRequestItem) -> Unit,
    onAddFriendByQrPayload: (String) -> Unit,
    onLogout: () -> Unit
) {
    var selectedModule by remember { mutableStateOf(AppModule.BERANDA) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = currentUser.fullName.ifBlank { currentUser.username },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${currentUser.role.label}${if (currentUser.kelas.isNotBlank()) " • ${currentUser.kelas}" else ""}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(onClick = onLogout) {
                    Text("Keluar")
                }
            }
        }

        if (!statusMessage.isNullOrBlank()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Text(
                    text = statusMessage,
                    modifier = Modifier.padding(12.dp),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        when (selectedModule) {
            AppModule.ESKUL -> {
                EskulSection(
                    currentUser = currentUser,
                    pembinaList = eskulPembinaList,
                    pesertaList = eskulPesertaList,
                    dokumentasiList = eskulDokumentasiList,
                    onSavePembina = onSaveEskulPembina,
                    onDeletePembina = onDeleteEskulPembina,
                    onSavePeserta = onSaveEskulPeserta,
                    onDeletePeserta = onDeleteEskulPeserta,
                    onSaveDokumentasi = onSaveEskulDokumentasi
                )
            }

            else -> {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Menu Modul (${selectedModule.title})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        AppModule.entries.forEach { mod ->
                            if (mod != AppModule.PANEL_ADMIN || currentUser.role == UserRole.ADMIN_UTAMA) {
                                OutlinedButton(
                                    onClick = { selectedModule = mod },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(mod.title)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
