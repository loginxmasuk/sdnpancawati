package pancawati.sdn.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.Alignment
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
import pancawati.sdn.model.ESKUL_DAYS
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

private val JAM_PIKET_OPTIONS = listOf(
    "06:30 - 07:15 WIB",
    "07:15 - 08:00 WIB",
    "09:30 - 10:00 WIB",
    "12:30 - 13:15 WIB"
)

private val AREA_PIKET_OPTIONS = listOf(
    "Ruang Kelas",
    "Halaman",
    "Perpustakaan",
    "Toilet Kantor Sekolah"
)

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
    onSaveWargaPiket: (String?, String, String, String, String, String, String, String, String) -> Unit,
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
    var selectedModule by remember { mutableStateOf(AppModule.BERANDA) }
    var isMenuOpen by remember { mutableStateOf(false) }

    val sortedModules = remember(currentUser.role) {
        AppModule.entries
            .filter { mod -> mod != AppModule.PANEL_ADMIN || currentUser.role == UserRole.ADMIN_UTAMA }
            .sortedBy { it.title.lowercase() }
    }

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
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = { isMenuOpen = !isMenuOpen }
                ) {
                    Icon(
                        imageVector = if (isMenuOpen) Icons.Default.Close else Icons.Default.Menu,
                        contentDescription = null
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("MENU")
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 10.dp)
                ) {
                    Text(
                        text = selectedModule.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${currentUser.fullName.ifBlank { currentUser.username }} • ${currentUser.role.label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                OutlinedButton(onClick = onLogout) {
                    Text("Keluar")
                }
            }
        }

        if (isMenuOpen) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "MENU (A–Z)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    sortedModules.forEach { mod ->
                        val isSelected = mod == selectedModule
                        if (isSelected) {
                            Button(
                                onClick = {
                                    selectedModule = mod
                                    isMenuOpen = false
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(mod.title)
                            }
                        } else {
                            OutlinedButton(
                                onClick = {
                                    selectedModule = mod
                                    isMenuOpen = false
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(mod.title)
                            }
                        }
                    }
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
            AppModule.BERANDA -> {
                BerandaContent(
                    currentUser = currentUser,
                    pengumumanCount = pengumumanList.size,
                    forumCount = forumPosts.size,
                    piketCount = wargaPiketList.size,
                    onOpenModule = { mod ->
                        selectedModule = mod
                        isMenuOpen = false
                    }
                )
            }

            AppModule.WARGA_PIKET -> {
                WargaPiketContent(
                    currentUser = currentUser,
                    wargaPiketList = wargaPiketList,
                    onSaveWargaPiket = onSaveWargaPiket,
                    onDeleteWargaPiket = onDeleteWargaPiket,
                    onSyncAbsensiAndPiket = onSyncAbsensiAndPiket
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

            AppModule.MADING -> {
                MadingSection(
                    currentUser = currentUser,
                    madingList = madingList,
                    onSaveMading = onSaveMading,
                    onDeleteMading = onDeleteMading
                )
            }

            AppModule.PENGUMUMAN -> {
                PengumumanContent(
                    currentUser = currentUser,
                    pengumumanList = pengumumanList,
                    onCreatePengumuman = onCreatePengumuman
                )
            }

            AppModule.BELAJAR_DARING -> {
                BelajarDaringContent(
                    currentUser = currentUser,
                    items = belajarDaringList,
                    onCreate = onCreateBelajarDaring
                )
            }

            AppModule.PERPUSTAKAAN -> {
                PerpustakaanContent(
                    currentUser = currentUser,
                    items = perpustakaanList,
                    onCreate = onCreatePerpustakaan
                )
            }

            AppModule.ULANGAN_UAN -> {
                UlanganUanContent(
                    currentUser = currentUser,
                    items = ulanganUanList,
                    onCreate = onCreateUlanganUan
                )
            }

            AppModule.ABSENSI -> {
                AbsensiContent(
                    currentUser = currentUser,
                    absensiList = absensiList,
                    onCreateAbsensi = onCreateAbsensi
                )
            }

            AppModule.NILAI -> {
                NilaiContent(
                    currentUser = currentUser,
                    nilaiList = nilaiList,
                    onCreateNilai = onCreateNilai
                )
            }

            AppModule.KIP_MBG_BANSOS -> {
                BansosContent(
                    currentUser = currentUser,
                    bansosList = bansosList,
                    onCreateBansos = onCreateBansos
                )
            }

            AppModule.FORUM -> {
                ForumContent(
                    currentUser = currentUser,
                    forumPosts = forumPosts,
                    onCreateForumPost = onCreateForumPost,
                    onReplyForumPost = onReplyForumPost,
                    onDeleteForumPost = onDeleteForumPost
                )
            }

            AppModule.PERTEMANAN -> {
                PertemananContent(
                    currentUser = currentUser,
                    directoryUsers = directoryUsers,
                    friendsList = friendsList,
                    incomingFriendRequests = incomingFriendRequests,
                    outgoingFriendRequests = outgoingFriendRequests,
                    onSendFriendRequest = onSendFriendRequest,
                    onAcceptFriendRequest = onAcceptFriendRequest,
                    onRejectFriendRequest = onRejectFriendRequest,
                    onAddFriendByQrPayload = onAddFriendByQrPayload
                )
            }

            AppModule.AKUN_SAYA -> {
                AkunSayaContent(
                    currentUser = currentUser,
                    appsScriptUrl = appsScriptUrl,
                    onSaveAppsScriptUrl = onSaveAppsScriptUrl,
                    onUpdateSelfProfile = onUpdateSelfProfile
                )
            }

            AppModule.PANEL_ADMIN -> {
                PanelAdminContent(
                    currentUser = currentUser,
                    registeredUsers = registeredUsers,
                    onRegisterUser = onRegisterUser,
                    onToggleActive = onToggleActive
                )
            }
        }
    }
}

@Composable
private fun BerandaContent(
    currentUser: RegisteredUser,
    pengumumanCount: Int,
    forumCount: Int,
    piketCount: Int,
    onOpenModule: (AppModule) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Selamat Datang, ${currentUser.fullName.ifBlank { currentUser.username }}",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Peran: ${currentUser.role.label}${if (currentUser.kelas.isNotBlank()) " • ${currentUser.kelas}" else ""}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Ringkasan Data: $piketCount Jadwal Piket • $pengumumanCount Pengumuman • $forumCount Topik Forum",
                style = MaterialTheme.typography.bodySmall
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { onOpenModule(AppModule.WARGA_PIKET) }) {
                    Text("Warga & Piket")
                }
                OutlinedButton(onClick = { onOpenModule(AppModule.FORUM) }) {
                    Text("Forum")
                }
            }
        }
    }
}

@Composable
private fun WargaPiketContent(
    currentUser: RegisteredUser,
    wargaPiketList: List<WargaPiketItem>,
    onSaveWargaPiket: (String?, String, String, String, String, String, String, String, String) -> Unit,
    onDeleteWargaPiket: (WargaPiketItem) -> Unit,
    onSyncAbsensiAndPiket: (List<PiketSyncTarget>, AttendanceStatus) -> Unit
) {
    val canManageAll = currentUser.role in listOf(UserRole.ADMIN_UTAMA, UserRole.KEPALA_SEKOLAH)
    val isWaliKelas = currentUser.role == UserRole.WALI_KELAS
    val canEditForm = canManageAll || isWaliKelas

    var editingId by remember { mutableStateOf<String?>(null) }
    var hari by remember { mutableStateOf(ESKUL_DAYS.first()) }
    var namaPetugas by remember { mutableStateOf("") }
    var kategoriJabatan by remember { mutableStateOf("Siswa") }
    var kelas by remember {
        mutableStateOf(
            if (isWaliKelas) currentUser.kelas.ifBlank { ESKUL_CLASSES.first() }
            else ESKUL_CLASSES.first()
        )
    }
    var jabatan by remember { mutableStateOf("") }
    var jamPiket by remember { mutableStateOf(JAM_PIKET_OPTIONS.first()) }
    var areaPiket by remember { mutableStateOf(AREA_PIKET_OPTIONS.first()) }
    var tugasPiket by remember { mutableStateOf("") }
    var syncStatus by remember { mutableStateOf(AttendanceStatus.HADIR) }

    var filterHari by remember { mutableStateOf("Semua") }
    var searchQuery by remember { mutableStateOf("") }

    val filteredPiketList = remember(wargaPiketList, filterHari, searchQuery) {
        val q = searchQuery.trim().lowercase()
        wargaPiketList.filter { item ->
            val matchHari = filterHari == "Semua" || item.hari.equals(filterHari, ignoreCase = true)
            val matchQuery = q.isBlank() ||
                item.namaPetugas.lowercase().contains(q) ||
                item.kelas.lowercase().contains(q) ||
                item.jabatan.lowercase().contains(q) ||
                item.jamPiket.lowercase().contains(q) ||
                item.areaPiket.lowercase().contains(q) ||
                item.tugasPiket.lowercase().contains(q)
            matchHari && matchQuery
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "Hak Akses: ${currentUser.role.label}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = when {
                    canManageAll -> "Anda dapat mengelola seluruh jadwal Warga & Piket serta menyinkronkannya ke absensi."
                    isWaliKelas -> "Anda dapat mengelola jadwal piket untuk kelas ${currentUser.kelas.ifBlank { "anda" }}."
                    else -> "Tampilan jadwal Warga & Piket (baca-saja)."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    if (canEditForm) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (editingId == null) "Tambah Jadwal Warga & Piket" else "Edit Jadwal Warga & Piket",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                Text("Hari", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ESKUL_DAYS.take(4).forEach { h ->
                        FilterChip(
                            selected = hari == h,
                            onClick = { hari = h },
                            label = { Text(h) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ESKUL_DAYS.drop(4).forEach { h ->
                        FilterChip(
                            selected = hari == h,
                            onClick = { hari = h },
                            label = { Text(h) }
                        )
                    }
                }

                OutlinedTextField(
                    value = namaPetugas,
                    onValueChange = { namaPetugas = it },
                    label = { Text("Nama Petugas / Warga Sekolah") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Siswa", "Guru / Staf").forEach { kat ->
                        FilterChip(
                            selected = kategoriJabatan == kat,
                            onClick = { kategoriJabatan = kat },
                            label = { Text(kat) }
                        )
                    }
                }

                if (!isWaliKelas) {
                    Text("Pilihan Kelas Cepat", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ESKUL_CLASSES.take(3).forEach { kls ->
                            FilterChip(
                                selected = kelas == kls,
                                onClick = { kelas = kls },
                                label = { Text(kls) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ESKUL_CLASSES.drop(3).forEach { kls ->
                            FilterChip(
                                selected = kelas == kls,
                                onClick = { kelas = kls },
                                label = { Text(kls) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = if (isWaliKelas) currentUser.kelas.ifBlank { kelas } else kelas,
                    onValueChange = { if (!isWaliKelas) kelas = it },
                    enabled = !isWaliKelas,
                    label = { Text("Kelas / Unit") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = jabatan,
                    onValueChange = { jabatan = it },
                    label = { Text("Jabatan / Peran") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Text("Pilihan Cepat Jam Piket", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    JAM_PIKET_OPTIONS.take(2).forEach { jamOpt ->
                        FilterChip(
                            selected = jamPiket.equals(jamOpt, ignoreCase = true),
                            onClick = { jamPiket = jamOpt },
                            label = { Text(jamOpt) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    JAM_PIKET_OPTIONS.drop(2).forEach { jamOpt ->
                        FilterChip(
                            selected = jamPiket.equals(jamOpt, ignoreCase = true),
                            onClick = { jamPiket = jamOpt },
                            label = { Text(jamOpt) }
                        )
                    }
                }

                OutlinedTextField(
                    value = jamPiket,
                    onValueChange = { jamPiket = it },
                    label = { Text("Jam Piket (contoh: 06:30 - 07:15 WIB)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Text("Pilihan Cepat Area Piket", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AREA_PIKET_OPTIONS.take(2).forEach { areaOpt ->
                        FilterChip(
                            selected = areaPiket.equals(areaOpt, ignoreCase = true),
                            onClick = { areaPiket = areaOpt },
                            label = { Text(areaOpt) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AREA_PIKET_OPTIONS.drop(2).forEach { areaOpt ->
                        FilterChip(
                            selected = areaPiket.equals(areaOpt, ignoreCase = true),
                            onClick = { areaPiket = areaOpt },
                            label = { Text(areaOpt) }
                        )
                    }
                }

                OutlinedTextField(
                    value = areaPiket,
                    onValueChange = { areaPiket = it },
                    label = { Text("Area Piket") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = tugasPiket,
                    onValueChange = { tugasPiket = it },
                    label = { Text("Tugas Piket") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            val finalKelas = if (isWaliKelas) {
                                currentUser.kelas.ifBlank { kelas }
                            } else {
                                kelas
                            }
                            onSaveWargaPiket(
                                editingId,
                                hari,
                                namaPetugas,
                                kategoriJabatan,
                                finalKelas,
                                jabatan,
                                jamPiket,
                                areaPiket,
                                tugasPiket
                            )
                            editingId = null
                            namaPetugas = ""
                            jabatan = ""
                            jamPiket = JAM_PIKET_OPTIONS.first()
                            areaPiket = AREA_PIKET_OPTIONS.first()
                            tugasPiket = ""
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (editingId == null) "Simpan Jadwal Piket" else "Perbarui Jadwal")
                    }
                    if (editingId != null) {
                        OutlinedButton(
                            onClick = {
                                editingId = null
                                namaPetugas = ""
                                jabatan = ""
                                jamPiket = JAM_PIKET_OPTIONS.first()
                                areaPiket = AREA_PIKET_OPTIONS.first()
                                tugasPiket = ""
                            }
                        ) {
                            Text("Batal")
                        }
                    }
                }
            }
        }
    }

    if (canEditForm && filteredPiketList.isNotEmpty()) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Sinkronisasi Petugas Piket ke Absensi",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(AttendanceStatus.HADIR, AttendanceStatus.IZIN, AttendanceStatus.SAKIT).forEach { st ->
                        FilterChip(
                            selected = syncStatus == st,
                            onClick = { syncStatus = st },
                            label = { Text(st.label) }
                        )
                    }
                }
                Button(
                    onClick = {
                        val targets = filteredPiketList.map { item ->
                            PiketSyncTarget(
                                id = item.id,
                                namaPetugas = item.namaPetugas,
                                kelas = item.kelas,
                                targetUid = item.targetUid
                            )
                        }
                        onSyncAbsensiAndPiket(targets, syncStatus)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Sinkronkan (${filteredPiketList.size} data) ke Absensi (${syncStatus.label})")
                }
            }
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Daftar Warga & Piket (${filteredPiketList.size}/${wargaPiketList.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Cari nama, jam, area, atau tugas piket") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Semua", "Senin", "Selasa", "Rabu").forEach { fh ->
                    FilterChip(
                        selected = filterHari == fh,
                        onClick = { filterHari = fh },
                        label = { Text(fh) }
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Kamis", "Jumat", "Sabtu", "Minggu").forEach { fh ->
                    FilterChip(
                        selected = filterHari == fh,
                        onClick = { filterHari = fh },
                        label = { Text(fh) }
                    )
                }
            }

            if (filterHari != "Semua" || searchQuery.isNotBlank()) {
                OutlinedButton(
                    onClick = {
                        filterHari = "Semua"
                        searchQuery = ""
                    }
                ) {
                    Text("Reset Filter")
                }
            }

            if (filteredPiketList.isEmpty()) {
                Text(
                    text = "Tidak ada data warga & piket yang sesuai.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                filteredPiketList.forEach { item ->
                    val canManageItem = canManageAll || (
                        isWaliKelas && item.kelas.equals(currentUser.kelas, ignoreCase = true)
                        )
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${item.hari} • ${item.namaPetugas}",
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Text(
                                    text = "${item.kelas.ifBlank { "-" }} • ${item.jabatan.ifBlank { item.kategoriJabatan }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (item.jamPiket.isNotBlank()) {
                                    Text(
                                        text = "Jam Piket: ${item.jamPiket}",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                if (item.areaPiket.isNotBlank()) {
                                    Text(
                                        text = "Area Piket: ${item.areaPiket}",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                if (item.tugasPiket.isNotBlank()) {
                                    Text(
                                        text = "Tugas: ${item.tugasPiket}",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                            if (canManageItem) {
                                Row {
                                    IconButton(
                                        onClick = {
                                            editingId = item.id
                                            hari = item.hari
                                            namaPetugas = item.namaPetugas
                                            kategoriJabatan = item.kategoriJabatan
                                            kelas = item.kelas
                                            jabatan = item.jabatan
                                            jamPiket = item.jamPiket
                                            areaPiket = item.areaPiket
                                            tugasPiket = item.tugasPiket
                                        }
                                    ) {
                                        Icon(Icons.Default.Edit, contentDescription = "Edit Piket")
                                    }
                                    IconButton(onClick = { onDeleteWargaPiket(item) }) {
                                        Icon(
                                            Icons.Default.Delete,
                                            contentDescription = "Hapus Piket",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ForumContent(
    currentUser: RegisteredUser,
    forumPosts: List<ForumPostItem>,
    onCreateForumPost: (String, String, String) -> Unit,
    onReplyForumPost: (String, String) -> Unit,
    onDeleteForumPost: (String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Umum") }
    var content by remember { mutableStateOf("") }
    val replyDrafts = remember { mutableMapOf<String, String>() }
    var draftTick by remember { mutableStateOf(0) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Buat Topik Forum Diskusi",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Umum", "Pembelajaran", "Kegiatan").forEach { kat ->
                    FilterChip(
                        selected = category == kat,
                        onClick = { category = kat },
                        label = { Text(kat) }
                    )
                }
            }
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Judul Topik") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            OutlinedTextField(
                value = content,
                onValueChange = { content = it },
                label = { Text("Isi Diskusi") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2
            )
            Button(
                onClick = {
                    onCreateForumPost(title, category, content)
                    title = ""
                    content = ""
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Kirim ke Forum")
            }
        }
    }

    forumPosts.forEach { post ->
        val canDelete = currentUser.role in listOf(UserRole.ADMIN_UTAMA, UserRole.KEPALA_SEKOLAH) ||
            post.authorUid == currentUser.uid
        val currentReplyText = replyDrafts[post.id].orEmpty()

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = post.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${post.authorName} (${post.authorRole}) • ${post.category}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (canDelete) {
                        IconButton(onClick = { onDeleteForumPost(post.id) }) {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = "Hapus Topik",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }

                Text(post.content, style = MaterialTheme.typography.bodyMedium)

                post.replies.forEach { reply ->
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        )
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Text(
                                text = "${reply.authorName} (${reply.authorRole})",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(reply.content, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                val keyObserver = draftTick
                if (keyObserver >= 0) {
                    OutlinedTextField(
                        value = currentReplyText,
                        onValueChange = { text ->
                            replyDrafts[post.id] = text
                            draftTick++
                        },
                        label = { Text("Balas diskusi...") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedButton(
                        onClick = {
                            onReplyForumPost(post.id, currentReplyText)
                            replyDrafts[post.id] = ""
                            draftTick++
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Kirim Balasan")
                    }
                }
            }
        }
    }
}

@Composable
private fun PengumumanContent(
    currentUser: RegisteredUser,
    pengumumanList: List<PengumumanItem>,
    onCreatePengumuman: (String, String) -> Unit
) {
    val canPost = currentUser.role != UserRole.SISWA
    var judul by remember { mutableStateOf("") }
    var isi by remember { mutableStateOf("") }

    if (canPost) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Buat Pengumuman", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = judul,
                    onValueChange = { judul = it },
                    label = { Text("Judul Pengumuman") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = isi,
                    onValueChange = { isi = it },
                    label = { Text("Isi Pengumuman") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2
                )
                Button(
                    onClick = {
                        onCreatePengumuman(judul, isi)
                        judul = ""
                        isi = ""
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Publikasikan Pengumuman")
                }
            }
        }
    }

    pengumumanList.forEach { item ->
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(item.judul, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(item.isi, style = MaterialTheme.typography.bodyMedium)
                Text(
                    text = "Oleh: ${item.authorName} (${item.authorRole})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun BelajarDaringContent(
    currentUser: RegisteredUser,
    items: List<BelajarDaringItem>,
    onCreate: (String, String, String, String) -> Unit
) {
    val canPost = currentUser.role in listOf(
        UserRole.ADMIN_UTAMA, UserRole.KEPALA_SEKOLAH, UserRole.WALI_KELAS, UserRole.GURU
    )
    var kelas by remember { mutableStateOf(ESKUL_CLASSES.first()) }
    var mapel by remember { mutableStateOf("") }
    var judul by remember { mutableStateOf("") }
    var tautan by remember { mutableStateOf("") }

    if (canPost) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Tambah Materi Belajar Daring", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                OutlinedTextField(value = kelas, onValueChange = { kelas = it }, label = { Text("Kelas") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(value = mapel, onValueChange = { mapel = it }, label = { Text("Mata Pelajaran") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(value = judul, onValueChange = { judul = it }, label = { Text("Judul Materi") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(value = tautan, onValueChange = { tautan = it }, label = { Text("Tautan / Tugas") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Button(
                    onClick = {
                        onCreate(kelas, mapel, judul, tautan)
                        mapel = ""
                        judul = ""
                        tautan = ""
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Simpan Materi")
                }
            }
        }
    }

    items.forEach { item ->
        Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(item.judulMateri, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("${item.kelas} • ${item.mapel}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (item.tautanAtauTugas.isNotBlank()) Text(item.tautanAtauTugas, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun PerpustakaanContent(
    currentUser: RegisteredUser,
    items: List<PerpustakaanItem>,
    onCreate: (String, String, String, String) -> Unit
) {
    val canPost = currentUser.role != UserRole.SISWA
    var kode by remember { mutableStateOf("") }
    var judul by remember { mutableStateOf("") }
    var penulis by remember { mutableStateOf("") }
    var kategori by remember { mutableStateOf("Umum") }

    if (canPost) {
        Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Tambah Koleksi Perpustakaan", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                OutlinedTextField(value = kode, onValueChange = { kode = it }, label = { Text("Kode Buku") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(value = judul, onValueChange = { judul = it }, label = { Text("Judul Buku") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(value = penulis, onValueChange = { penulis = it }, label = { Text("Penulis") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(value = kategori, onValueChange = { kategori = it }, label = { Text("Kategori") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Button(
                    onClick = {
                        onCreate(kode, judul, penulis, kategori)
                        kode = ""
                        judul = ""
                        penulis = ""
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Simpan Buku")
                }
            }
        }
    }

    items.forEach { item ->
        Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(item.judulBuku, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("Kode: ${item.kodeBuku} • Penulis: ${item.penulis.ifBlank { "-" }} • ${item.statusTersedia}", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun UlanganUanContent(
    currentUser: RegisteredUser,
    items: List<UlanganUanItem>,
    onCreate: (String, String, String, String, String) -> Unit
) {
    val canPost = currentUser.role in listOf(
        UserRole.ADMIN_UTAMA, UserRole.KEPALA_SEKOLAH, UserRole.WALI_KELAS, UserRole.GURU
    )
    var kelas by remember { mutableStateOf(ESKUL_CLASSES.first()) }
    var mapel by remember { mutableStateOf("") }
    var jenis by remember { mutableStateOf("Ulangan Harian") }
    var waktu by remember { mutableStateOf("") }
    var ruang by remember { mutableStateOf("") }

    if (canPost) {
        Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Jadwal Ulangan / Ujian", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                OutlinedTextField(value = kelas, onValueChange = { kelas = it }, label = { Text("Kelas") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(value = mapel, onValueChange = { mapel = it }, label = { Text("Mata Pelajaran") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(value = jenis, onValueChange = { jenis = it }, label = { Text("Jenis Ujian") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(value = waktu, onValueChange = { waktu = it }, label = { Text("Tanggal & Waktu") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(value = ruang, onValueChange = { ruang = it }, label = { Text("Ruang / Tautan") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Button(
                    onClick = {
                        onCreate(kelas, mapel, jenis, waktu, ruang)
                        mapel = ""
                        waktu = ""
                        ruang = ""
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Simpan Jadwal Ujian")
                }
            }
        }
    }

    items.forEach { item ->
        Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("${item.jenisUjian} • ${item.mapel}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("${item.kelas} • ${item.tanggalWaktu} • ${item.tautanAtauRuang}", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun AbsensiContent(
    currentUser: RegisteredUser,
    absensiList: List<AbsensiItem>,
    onCreateAbsensi: (String, String, String, String, AttendanceStatus) -> Unit
) {
    val isSiswa = currentUser.role == UserRole.SISWA
    var siswaNama by remember { mutableStateOf(if (isSiswa) currentUser.fullName else "") }
    var kelas by remember { mutableStateOf(currentUser.kelas.ifBlank { ESKUL_CLASSES.first() }) }
    var status by remember { mutableStateOf(AttendanceStatus.HADIR) }

    Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Catat Absensi Harian", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            OutlinedTextField(
                value = if (isSiswa) currentUser.fullName else siswaNama,
                onValueChange = { if (!isSiswa) siswaNama = it },
                enabled = !isSiswa,
                label = { Text("Nama") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            OutlinedTextField(
                value = kelas,
                onValueChange = { kelas = it },
                label = { Text("Kelas / Unit") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                AttendanceStatus.entries.forEach { st ->
                    FilterChip(
                        selected = status == st,
                        onClick = { status = st },
                        label = { Text(st.label) }
                    )
                }
            }
            Button(
                onClick = {
                    val finalNama = if (isSiswa) currentUser.fullName else siswaNama
                    onCreateAbsensi(kelas, if (isSiswa) currentUser.uid else "", finalNama, "", status)
                    if (!isSiswa) siswaNama = ""
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Simpan Absensi")
            }
        }
    }

    Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Rekap Absensi (${absensiList.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            absensiList.forEach { item ->
                Text(
                    text = "${item.tanggal} ${item.jamMasuk} • ${item.siswaNama} (${item.kelas}) — ${item.status.label}",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
private fun NilaiContent(
    currentUser: RegisteredUser,
    nilaiList: List<NilaiItem>,
    onCreateNilai: (String, String, String, String, String, Double) -> Unit
) {
    val canPost = currentUser.role in listOf(
        UserRole.ADMIN_UTAMA, UserRole.KEPALA_SEKOLAH, UserRole.WALI_KELAS, UserRole.GURU
    )
    var kelas by remember { mutableStateOf(ESKUL_CLASSES.first()) }
    var mapel by remember { mutableStateOf("") }
    var siswaNama by remember { mutableStateOf("") }
    var jenis by remember { mutableStateOf("Tugas") }
    var skorText by remember { mutableStateOf("85") }

    if (canPost) {
        Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Input Nilai Siswa", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                OutlinedTextField(value = kelas, onValueChange = { kelas = it }, label = { Text("Kelas") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(value = mapel, onValueChange = { mapel = it }, label = { Text("Mata Pelajaran") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(value = siswaNama, onValueChange = { siswaNama = it }, label = { Text("Nama Siswa") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(value = jenis, onValueChange = { jenis = it }, label = { Text("Jenis Penilaian") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(value = skorText, onValueChange = { skorText = it }, label = { Text("Skor / Nilai") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Button(
                    onClick = {
                        val skor = skorText.toDoubleOrNull() ?: 0.0
                        onCreateNilai(kelas, mapel, "", siswaNama, jenis, skor)
                        siswaNama = ""
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Simpan Nilai")
                }
            }
        }
    }

    nilaiList.forEach { item ->
        Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Text(
                text = "${item.siswaNama} (${item.kelas}) • ${item.mapel} [${item.jenisPenilaian}]: ${item.skor}",
                modifier = Modifier.padding(12.dp),
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
private fun BansosContent(
    currentUser: RegisteredUser,
    bansosList: List<BansosItem>,
    onCreateBansos: (String, String, String, String, String, String) -> Unit
) {
    val canPost = currentUser.role in listOf(
        UserRole.ADMIN_UTAMA, UserRole.KEPALA_SEKOLAH, UserRole.WALI_KELAS, UserRole.STAF
    )
    var program by remember { mutableStateOf("MBG") }
    var siswaNama by remember { mutableStateOf("") }
    var kelas by remember { mutableStateOf(ESKUL_CLASSES.first()) }
    var statusPenyaluran by remember { mutableStateOf("Tersalurkan") }
    var catatan by remember { mutableStateOf("") }

    if (canPost) {
        Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Data KIP, MBG & Bansos", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                OutlinedTextField(value = program, onValueChange = { program = it }, label = { Text("Program (KIP / MBG / Bansos)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(value = siswaNama, onValueChange = { siswaNama = it }, label = { Text("Nama Penerima") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(value = kelas, onValueChange = { kelas = it }, label = { Text("Kelas") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(value = statusPenyaluran, onValueChange = { statusPenyaluran = it }, label = { Text("Status Penyaluran") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(value = catatan, onValueChange = { catatan = it }, label = { Text("Catatan") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Button(
                    onClick = {
                        onCreateBansos(program, "", siswaNama, kelas, statusPenyaluran, catatan)
                        siswaNama = ""
                        catatan = ""
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Simpan Data Program")
                }
            }
        }
    }

    bansosList.forEach { item ->
        Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Text(
                text = "[${item.program}] ${item.siswaNama} (${item.kelas}) — ${item.statusPenyaluran}",
                modifier = Modifier.padding(12.dp),
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
private fun PertemananContent(
    currentUser: RegisteredUser,
    directoryUsers: List<RegisteredUser>,
    friendsList: List<FriendItem>,
    incomingFriendRequests: List<FriendRequestItem>,
    outgoingFriendRequests: List<FriendRequestItem>,
    onSendFriendRequest: (RegisteredUser) -> Unit,
    onAcceptFriendRequest: (FriendRequestItem) -> Unit,
    onRejectFriendRequest: (FriendRequestItem) -> Unit,
    onAddFriendByQrPayload: (String) -> Unit
) {
    var qrInput by remember { mutableStateOf("") }

    Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("QR ID Saya", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(currentUser.qrPayload(), style = MaterialTheme.typography.bodySmall)
            OutlinedTextField(
                value = qrInput,
                onValueChange = { qrInput = it },
                label = { Text("Tempel / Masukkan Kode QR Teman") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            Button(
                onClick = {
                    onAddFriendByQrPayload(qrInput)
                    qrInput = ""
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Tambah Teman dari QR")
            }
        }
    }

    if (incomingFriendRequests.isNotEmpty()) {
        Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Permintaan Pertemanan Masuk (${incomingFriendRequests.size})", fontWeight = FontWeight.Bold)
                incomingFriendRequests.forEach { req ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("${req.fromName} (${req.fromRole.label})", modifier = Modifier.weight(1f))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Button(onClick = { onAcceptFriendRequest(req) }) { Text("Terima") }
                            OutlinedButton(onClick = { onRejectFriendRequest(req) }) { Text("Tolak") }
                        }
                    }
                }
            }
        }
    }

    Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Daftar Teman (${friendsList.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            friendsList.forEach { f ->
                Text("${f.fullName} (@${f.username}) • ${f.role.label}", style = MaterialTheme.typography.bodySmall)
            }
            Text("Direktori Warga Sekolah", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            directoryUsers.filter { it.uid != currentUser.uid }.take(15).forEach { u ->
                val alreadyFriend = friendsList.any { it.uid == u.uid }
                val pendingOut = outgoingFriendRequests.any { it.toUid == u.uid }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${u.fullName} (${u.role.label})", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                    OutlinedButton(
                        onClick = { onSendFriendRequest(u) },
                        enabled = !alreadyFriend && !pendingOut
                    ) {
                        Text(
                            when {
                                alreadyFriend -> "Berteman"
                                pendingOut -> "Dikirim"
                                else -> "Tambah"
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AkunSayaContent(
    currentUser: RegisteredUser,
    appsScriptUrl: String,
    onSaveAppsScriptUrl: (String) -> Unit,
    onUpdateSelfProfile: (String, String) -> Unit
) {
    var nama by remember { mutableStateOf(currentUser.fullName) }
    var kelas by remember { mutableStateOf(currentUser.kelas) }
    var scriptUrl by remember { mutableStateOf(appsScriptUrl) }

    Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Profil Akun Saya", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("Peran: ${currentUser.role.label} • Email: ${currentUser.email}", style = MaterialTheme.typography.bodySmall)
            OutlinedTextField(value = nama, onValueChange = { nama = it }, label = { Text("Nama Lengkap") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(value = kelas, onValueChange = { kelas = it }, label = { Text("Kelas") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            Button(onClick = { onUpdateSelfProfile(nama, kelas) }, modifier = Modifier.fillMaxWidth()) {
                Text("Simpan Profil")
            }

            OutlinedTextField(
                value = scriptUrl,
                onValueChange = { scriptUrl = it },
                label = { Text("URL Google Apps Script Rekap") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            OutlinedButton(onClick = { onSaveAppsScriptUrl(scriptUrl) }, modifier = Modifier.fillMaxWidth()) {
                Text("Simpan URL Spreadsheet")
            }
        }
    }
}

@Composable
private fun PanelAdminContent(
    currentUser: RegisteredUser,
    registeredUsers: List<RegisteredUser>,
    onRegisterUser: (String, String, String, String, UserRole, String) -> Unit,
    onToggleActive: (RegisteredUser) -> Unit
) {
    if (currentUser.role != UserRole.ADMIN_UTAMA) return

    var fullName by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var role by remember { mutableStateOf(UserRole.GURU) }
    var kelas by remember { mutableStateOf("") }

    Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Daftarkan Akun Warga Sekolah", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Nama Lengkap") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(value = username, onValueChange = { username = it }, label = { Text("Username") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(value = password, onValueChange = { password = it }, label = { Text("Password") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(value = kelas, onValueChange = { kelas = it }, label = { Text("Kelas (jika Siswa/Wali Kelas)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                UserRole.entries.take(3).forEach { r ->
                    FilterChip(selected = role == r, onClick = { role = r }, label = { Text(r.label) })
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                UserRole.entries.drop(3).forEach { r ->
                    FilterChip(selected = role == r, onClick = { role = r }, label = { Text(r.label) })
                }
            }
            Button(
                onClick = {
                    onRegisterUser(fullName, username, email, password, role, kelas)
                    fullName = ""
                    username = ""
                    email = ""
                    password = ""
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Buat Akun")
            }
        }
    }

    Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Daftar Pengguna (${registeredUsers.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            registeredUsers.forEach { u ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${u.fullName} • ${u.role.label}", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                    OutlinedButton(onClick = { onToggleActive(u) }) {
                        Text(if (u.isActive) "Nonaktifkan" else "Aktifkan")
                    }
                }
            }
        }
    }
}
