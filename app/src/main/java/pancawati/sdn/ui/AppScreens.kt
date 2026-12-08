package pancawati.sdn.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import pancawati.sdn.model.AbsensiItem
import pancawati.sdn.model.AppModule
import pancawati.sdn.model.AttendanceStatus
import pancawati.sdn.model.BansosItem
import pancawati.sdn.model.BelajarDaringItem
import pancawati.sdn.model.ESKUL_CLASSES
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

data class PiketSyncTarget(
    val id: String = "",
    val namaPetugas: String = "",
    val kelas: String = "",
    val targetUid: String = ""
)

private val SchoolLightColors = lightColorScheme(
    primary = Color(0xFF0D5C9E),
    onPrimary = Color.White,
    secondary = Color(0xFF1B7A43),
    onSecondary = Color.White,
    background = Color(0xFFF4F7FA),
    onBackground = Color(0xFF181C20),
    surface = Color.White,
    onSurface = Color(0xFF181C20)
)

@Composable
fun PancawatiTheme(
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = SchoolLightColors,
        content = content
    )
}

@Composable
fun LoginScreen(
    isLoading: Boolean,
    errorMessage: String?,
    infoMessage: String?,
    onLoginSubmit: (String, String) -> Unit,
    onGoogleLoginClick: () -> Unit,
    onSendEmailLinkClick: (String) -> Unit,
    onStudentRegisterSubmit: (String, String, String, String, String) -> Unit
) {
    var isRegisterMode by remember { mutableStateOf(false) }
    var identifier by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var emailLinkInput by remember { mutableStateOf("") }

    var regName by remember { mutableStateOf("") }
    var regUsername by remember { mutableStateOf("") }
    var regEmail by remember { mutableStateOf("") }
    var regPassword by remember { mutableStateOf("") }
    var regKelas by remember { mutableStateOf(ESKUL_CLASSES.first()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "SDN Pancawati",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = "Portal Akademik & Komunitas Warga Sekolah",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (!errorMessage.isNullOrBlank()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
            ) {
                Text(
                    text = errorMessage,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(12.dp),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        if (!infoMessage.isNullOrBlank()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
            ) {
                Text(
                    text = infoMessage,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(12.dp),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!isRegisterMode) {
                    Text(
                        text = "Masuk Akun",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = identifier,
                        onValueChange = { identifier = it },
                        label = { Text("Username atau Email") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Password") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Button(
                        onClick = { onLoginSubmit(identifier, password) },
                        enabled = !isLoading,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (isLoading) "Memproses..." else "Masuk")
                    }
                    OutlinedButton(
                        onClick = onGoogleLoginClick,
                        enabled = !isLoading,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Masuk dengan Google")
                    }

                    Text(
                        text = "Atau masuk tanpa password dengan Email Link",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = emailLinkInput,
                        onValueChange = { emailLinkInput = it },
                        label = { Text("Email Terdaftar") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedButton(
                        onClick = { onSendEmailLinkClick(emailLinkInput) },
                        enabled = !isLoading,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Kirim Tautan Masuk Email")
                    }

                    TextButton(
                        onClick = { isRegisterMode = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Belum punya akun siswa? Daftar Siswa")
                    }
                } else {
                    Text(
                        text = "Pendaftaran Akun Siswa",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = regName,
                        onValueChange = { regName = it },
                        label = { Text("Nama Lengkap Siswa") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = regUsername,
                        onValueChange = { regUsername = it },
                        label = { Text("Username") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = regEmail,
                        onValueChange = { regEmail = it },
                        label = { Text("Email") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = regPassword,
                        onValueChange = { regPassword = it },
                        label = { Text("Password (minimal 6 karakter)") },
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = regKelas,
                        onValueChange = { regKelas = it },
                        label = { Text("Kelas (contoh: Kelas 1)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Button(
                        onClick = {
                            onStudentRegisterSubmit(regName, regUsername, regEmail, regPassword, regKelas)
                        },
                        enabled = !isLoading,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (isLoading) "Mendaftarkan..." else "Daftar Siswa")
                    }
                    TextButton(
                        onClick = { isRegisterMode = false },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Kembali ke Halaman Masuk")
                    }
                }
            }
        }
    }
}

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
    onSaveMading: (String?, String, String, String, String, String, String, String) -> Unit,
    onDeleteMading: (MadingItem) -> Unit,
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
    var selectedModule by remember { mutableStateOf(AppModule.MADING) }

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

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Pilih Modul (${selectedModule.title})",
                    style = MaterialTheme.typography.titleSmall,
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

        when (selectedModule) {
            AppModule.MADING -> {
                MadingSection(
                    currentUser = currentUser,
                    madingList = madingList,
                    onSaveMading = onSaveMading,
                    onDeleteMading = onDeleteMading
                )
            }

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
                    Text(
                        text = "Modul ${selectedModule.title} aktif.",
                        modifier = Modifier.padding(14.dp),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
    }
}
