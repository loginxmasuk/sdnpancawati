package pancawati.sdn.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import pancawati.sdn.model.*

@Composable
fun LoginScreen(
    isLoading: Boolean,
    errorMessage: String?,
    infoMessage: String? = null,
    onLoginSubmit: (identifier: String, password: String) -> Unit,
    onGoogleLoginClick: () -> Unit,
    onSendEmailLinkClick: (email: String) -> Unit,
    onStudentRegisterSubmit: (
        fullName: String,
        username: String,
        email: String,
        password: String,
        kelas: String
    ) -> Unit
) {
    var isStudentRegisterMode by remember { mutableStateOf(false) }
    var isEmailLinkMode by remember { mutableStateOf(false) }
    var identifier by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var emailLinkInput by remember { mutableStateOf("") }

    var studentName by remember { mutableStateOf("") }
    var studentUsername by remember { mutableStateOf("") }
    var studentEmail by remember { mutableStateOf("") }
    var studentPassword by remember { mutableStateOf("") }
    var studentKelas by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text("SDN PANCAWATI", style = MaterialTheme.typography.headlineSmall)
        Text(
            "pancawati.sdn",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(20.dp))

        if (!errorMessage.isNullOrBlank()) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = errorMessage,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(12.dp)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        if (!infoMessage.isNullOrBlank()) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = infoMessage,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(12.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        if (isStudentRegisterMode) {
            Text("Pendaftaran Mandiri Siswa", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = studentName,
                onValueChange = { studentName = it },
                label = { Text("Nama Lengkap Siswa") },
                singleLine = true,
                enabled = !isLoading,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = studentUsername,
                onValueChange = { studentUsername = it },
                label = { Text("Username Siswa") },
                singleLine = true,
                enabled = !isLoading,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = studentEmail,
                onValueChange = { studentEmail = it },
                label = { Text("Email Siswa") },
                singleLine = true,
                enabled = !isLoading,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = studentKelas,
                onValueChange = { studentKelas = it },
                label = { Text("Kelas (mis. 6A)") },
                singleLine = true,
                enabled = !isLoading,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = studentPassword,
                onValueChange = { studentPassword = it },
                label = { Text("Password (min. 6 karakter)") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                enabled = !isLoading,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))

            Button(
                onClick = {
                    onStudentRegisterSubmit(
                        studentName,
                        studentUsername,
                        studentEmail,
                        studentPassword,
                        studentKelas
                    )
                },
                enabled = !isLoading,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (isLoading) "Mendaftarkan..." else "Daftar sebagai Siswa")
            }

            Spacer(modifier = Modifier.height(8.dp))

            TextButton(
                onClick = { isStudentRegisterMode = false },
                enabled = !isLoading,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Kembali ke Halaman Masuk")
            }
        } else if (isEmailLinkMode) {
            Text("Masuk dengan Email Link", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                "Tautan masuk akan dikirim ke email Anda. Buka tautan di perangkat ini untuk masuk otomatis.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = emailLinkInput,
                onValueChange = { emailLinkInput = it },
                label = { Text("Alamat Email Terdaftar") },
                singleLine = true,
                enabled = !isLoading,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))

            Button(
                onClick = { onSendEmailLinkClick(emailLinkInput) },
                enabled = !isLoading,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (isLoading) "Mengirim Tautan..." else "Kirim Email Link")
            }

            Spacer(modifier = Modifier.height(8.dp))

            TextButton(
                onClick = { isEmailLinkMode = false },
                enabled = !isLoading,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Kembali ke Login Password")
            }
        } else {
            OutlinedTextField(
                value = identifier,
                onValueChange = { identifier = it },
                label = { Text("Username atau Email Terdaftar") },
                singleLine = true,
                enabled = !isLoading,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Password") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                enabled = !isLoading,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(14.dp))

            Button(
                onClick = { onLoginSubmit(identifier, password) },
                enabled = !isLoading,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (isLoading) "Memproses..." else "Masuk")
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedButton(
                onClick = onGoogleLoginClick,
                enabled = !isLoading,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Masuk dengan Google")
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedButton(
                onClick = {
                    if (identifier.contains("@")) {
                        emailLinkInput = identifier
                    }
                    isEmailLinkMode = true
                },
                enabled = !isLoading,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Masuk dengan Email Link")
            }

            Spacer(modifier = Modifier.height(12.dp))

            TextButton(
                onClick = { isStudentRegisterMode = true },
                enabled = !isLoading,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Daftar Mandiri Siswa")
            }
        }
    }
}

@Composable
fun MainAppScreen(
    currentUser: RegisteredUser,
    registeredUsers: List<RegisteredUser>,
    wargaPiketList: List<WargaPiketItem>,
    eskulList: List<EskulItem>,
    madingList: List<MadingItem>,
    pengumumanList: List<PengumumanItem>,
    belajarDaringList: List<BelajarDaringItem>,
    perpustakaanList: List<PerpustakaanItem>,
    ulanganUanList: List<UlanganUanItem>,
    absensiList: List<AbsensiItem>,
    nilaiList: List<NilaiItem>,
    bansosList: List<BansosItem>,
    appsScriptUrl: String,
    statusMessage: String?,
    onSaveAppsScriptUrl: (url: String) -> Unit,
    onExportModuleToSheet: (modul: String, ringkasan: List<Pair<String, String>>) -> Unit,
    onRegisterUser: (
        fullName: String,
        username: String,
        email: String,
        password: String,
        role: UserRole,
        kelas: String
    ) -> Unit,
    onToggleActive: (RegisteredUser) -> Unit,
    onUpdateSelfProfile: (fullName: String, kelas: String) -> Unit,
    onCreateWargaPiket: (hari: String, namaPetugas: String, jabatan: String, tugasPiket: String) -> Unit,
    onCreateEskul: (namaEskul: String, pembina: String, jadwal: String, keterangan: String) -> Unit,
    onCreateMading: (judul: String, karyaOleh: String, kelas: String, isi: String) -> Unit,
    onCreatePengumuman: (judul: String, isi: String) -> Unit,
    onCreateBelajarDaring: (kelas: String, mapel: String, judulMateri: String, tautanAtauTugas: String) -> Unit,
    onCreatePerpustakaan: (kodeBuku: String, judulBuku: String, penulis: String, kategori: String) -> Unit,
    onCreateUlanganUan: (kelas: String, mapel: String, jenisUjian: String, tanggalWaktu: String, tautanAtauRuang: String) -> Unit,
    onCreateAbsensi: (tanggal: String, kelas: String, siswaId: String, siswaNama: String, status: AttendanceStatus) -> Unit,
    onCreateNilai: (kelas: String, mapel: String, siswaId: String, siswaNama: String, jenisPenilaian: String, skor: Double) -> Unit,
    onCreateBansos: (program: String, siswaId: String, siswaNama: String, kelas: String, statusPenyaluran: String, catatan: String) -> Unit,
    onLogout: () -> Unit
) {
    val availableModules = remember(currentUser.role) {
        AppModule.entries.filter { module ->
            module != AppModule.PANEL_ADMIN || currentUser.role == UserRole.ADMIN_UTAMA
        }
    }
    var selectedModuleIndex by remember { mutableIntStateOf(0) }

    val canManageSchoolInfo = currentUser.role in listOf(
        UserRole.ADMIN_UTAMA,
        UserRole.KEPALA_SEKOLAH,
        UserRole.WALI_KELAS,
        UserRole.GURU,
        UserRole.STAF
    )
    val canManageAcademic = currentUser.role in listOf(
        UserRole.ADMIN_UTAMA,
        UserRole.KEPALA_SEKOLAH,
        UserRole.WALI_KELAS,
        UserRole.GURU
    )
    val canManageBansos = currentUser.role in listOf(
        UserRole.ADMIN_UTAMA,
        UserRole.KEPALA_SEKOLAH,
        UserRole.WALI_KELAS,
        UserRole.STAF
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("SDN PANCAWATI", style = MaterialTheme.typography.titleLarge)
                Text(
                    "${currentUser.fullName} • ${currentUser.role.label} • Kelas: ${currentUser.kelas.ifBlank { "-" }}",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            TextButton(onClick = onLogout) {
                Text("Keluar")
            }
        }

        if (!statusMessage.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = statusMessage,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        ScrollableTabRow(selectedTabIndex = selectedModuleIndex) {
            availableModules.forEachIndexed { index, module ->
                Tab(
                    selected = selectedModuleIndex == index,
                    onClick = { selectedModuleIndex = index },
                    text = { Text(module.title) }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        when (availableModules.getOrElse(selectedModuleIndex) { AppModule.BERANDA }) {
            AppModule.BERANDA -> {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    item {
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text("Ringkasan Sekolah & Akun", style = MaterialTheme.typography.titleMedium)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text("Nama: ${currentUser.fullName}")
                                Text("Peran: ${currentUser.role.label}")
                                Text("Kelas: ${currentUser.kelas.ifBlank { "Semua / Staf" }}")
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    "Pengumuman: ${pengumumanList.size} • Belajar Daring: ${belajarDaringList.size} • Ulangan/UAN: ${ulanganUanList.size} • Buku Perpus: ${perpustakaanList.size}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                    item {
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text("Menu Cepat Modul", style = MaterialTheme.typography.titleSmall)
                                Spacer(modifier = Modifier.height(8.dp))
                                availableModules.drop(1).chunked(2).forEach { rowModules ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        rowModules.forEach { mod ->
                                            val targetIdx = availableModules.indexOf(mod)
                                            OutlinedButton(
                                                onClick = { selectedModuleIndex = targetIdx },
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text(mod.title, maxLines = 1)
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                }
                            }
                        }
                    }
                }
            }

            AppModule.WARGA_PIKET -> {
                var hari by remember { mutableStateOf("") }
                var namaPetugas by remember { mutableStateOf("") }
                var jabatan by remember { mutableStateOf("") }
                var tugasPiket by remember { mutableStateOf("") }

                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (canManageSchoolInfo) {
                        item {
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("Tambah Data Warga & Jadwal Piket", style = MaterialTheme.typography.titleSmall)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedTextField(value = hari, onValueChange = { hari = it }, label = { Text("Hari / Kelompok") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedTextField(value = namaPetugas, onValueChange = { namaPetugas = it }, label = { Text("Nama Warga / Petugas") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedTextField(value = jabatan, onValueChange = { jabatan = it }, label = { Text("Jabatan / Kelas") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedTextField(value = tugasPiket, onValueChange = { tugasPiket = it }, label = { Text("Tugas Piket") }, minLines = 2, maxLines = 4, modifier = Modifier.fillMaxWidth())
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Button(
                                        onClick = {
                                            onCreateWargaPiket(hari, namaPetugas, jabatan, tugasPiket)
                                            hari = ""; namaPetugas = ""; jabatan = ""; tugasPiket = ""
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) { Text("Simpan Warga & Piket") }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedButton(
                                        onClick = {
                                            onExportModuleToSheet(
                                                "Warga_Piket",
                                                wargaPiketList.map { "${it.namaPetugas} (${it.hari})" to "${it.jabatan} - ${it.tugasPiket}" }
                                            )
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) { Text("Rekap Warga & Piket ke Spreadsheet") }
                                }
                            }
                        }
                    }
                    if (wargaPiketList.isEmpty()) {
                        item { EmptyModuleCard("Belum ada data warga & piket.") }
                    } else {
                        items(wargaPiketList, key = { it.id }) { item ->
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("${item.namaPetugas} (${item.jabatan})", style = MaterialTheme.typography.titleSmall)
                                    Text("Hari: ${item.hari} • Tugas: ${item.tugasPiket}", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }

            AppModule.ESKUL -> {
                var namaEskul by remember { mutableStateOf("") }
                var pembina by remember { mutableStateOf("") }
                var jadwal by remember { mutableStateOf("") }
                var keterangan by remember { mutableStateOf("") }

                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (canManageSchoolInfo) {
                        item {
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("Tambah Kegiatan Ekstrakurikuler", style = MaterialTheme.typography.titleSmall)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedTextField(value = namaEskul, onValueChange = { namaEskul = it }, label = { Text("Nama Eskul (mis. Pramuka)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedTextField(value = pembina, onValueChange = { pembina = it }, label = { Text("Pembina / Pelatih") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedTextField(value = jadwal, onValueChange = { jadwal = it }, label = { Text("Hari & Jam Latihan") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedTextField(value = keterangan, onValueChange = { keterangan = it }, label = { Text("Keterangan / Peserta") }, minLines = 2, maxLines = 4, modifier = Modifier.fillMaxWidth())
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Button(
                                        onClick = {
                                            onCreateEskul(namaEskul, pembina, jadwal, keterangan)
                                            namaEskul = ""; pembina = ""; jadwal = ""; keterangan = ""
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) { Text("Simpan Eskul") }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedButton(
                                        onClick = {
                                            onExportModuleToSheet(
                                                "Eskul",
                                                eskulList.map { it.namaEskul to "Pembina: ${it.pembina} | ${it.jadwal} | ${it.keterangan}" }
                                            )
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) { Text("Rekap Eskul ke Spreadsheet") }
                                }
                            }
                        }
                    }
                    if (eskulList.isEmpty()) {
                        item { EmptyModuleCard("Belum ada jadwal ekstrakurikuler.") }
                    } else {
                        items(eskulList, key = { it.id }) { item ->
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(item.namaEskul, style = MaterialTheme.typography.titleSmall)
                                    Text("Pembina: ${item.pembina} • Jadwal: ${item.jadwal}", style = MaterialTheme.typography.bodySmall)
                                    if (item.keterangan.isNotBlank()) Text(item.keterangan, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }
            }

            AppModule.MADING -> {
                var judul by remember { mutableStateOf("") }
                var karyaOleh by remember { mutableStateOf("") }
                var kelas by remember { mutableStateOf("") }
                var isi by remember { mutableStateOf("") }

                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (canManageSchoolInfo) {
                        item {
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("Terbitkan Karya Mading Sekolah", style = MaterialTheme.typography.titleSmall)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedTextField(value = judul, onValueChange = { judul = it }, label = { Text("Judul Karya / Artikel") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedTextField(value = karyaOleh, onValueChange = { karyaOleh = it }, label = { Text("Nama Penulis / Pembuat") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedTextField(value = kelas, onValueChange = { kelas = it }, label = { Text("Kelas") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedTextField(value = isi, onValueChange = { isi = it }, label = { Text("Isi Karya Mading") }, minLines = 3, maxLines = 6, modifier = Modifier.fillMaxWidth())
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Button(
                                        onClick = {
                                            onCreateMading(judul, karyaOleh, kelas, isi)
                                            judul = ""; karyaOleh = ""; kelas = ""; isi = ""
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) { Text("Pasang di Mading") }
                                }
                            }
                        }
                    }
                    if (madingList.isEmpty()) {
                        item { EmptyModuleCard("Belum ada kiriman di mading sekolah.") }
                    } else {
                        items(madingList, key = { it.id }) { item ->
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(item.judul, style = MaterialTheme.typography.titleSmall)
                                    Text("Karya: ${item.karyaOleh} (${item.kelas})", style = MaterialTheme.typography.bodySmall)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(item.isi, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }
            }

            AppModule.PENGUMUMAN -> {
                var judul by remember { mutableStateOf("") }
                var isi by remember { mutableStateOf("") }

                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (canManageSchoolInfo) {
                        item {
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("Buat Pengumuman", style = MaterialTheme.typography.titleSmall)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedTextField(value = judul, onValueChange = { judul = it }, label = { Text("Judul Pengumuman") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedTextField(value = isi, onValueChange = { isi = it }, label = { Text("Isi Pengumuman") }, minLines = 3, maxLines = 6, modifier = Modifier.fillMaxWidth())
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Button(
                                        onClick = {
                                            onCreatePengumuman(judul, isi)
                                            judul = ""; isi = ""
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) { Text("Publikasikan") }
                                }
                            }
                        }
                    }
                    if (pengumumanList.isEmpty()) {
                        item { EmptyModuleCard("Belum ada pengumuman yang dipublikasikan.") }
                    } else {
                        items(pengumumanList, key = { it.id }) { item ->
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(item.judul, style = MaterialTheme.typography.titleSmall)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(item.isi, style = MaterialTheme.typography.bodyMedium)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text("Oleh: ${item.authorName} (${item.authorRole})", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }

            AppModule.BELAJAR_DARING -> {
                var kelas by remember { mutableStateOf(if (currentUser.role == UserRole.WALI_KELAS) currentUser.kelas else "") }
                var mapel by remember { mutableStateOf("") }
                var judulMateri by remember { mutableStateOf("") }
                var tautanAtauTugas by remember { mutableStateOf("") }

                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (canManageAcademic) {
                        item {
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("Bagikan Materi / Tugas Belajar Daring", style = MaterialTheme.typography.titleSmall)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedTextField(value = kelas, onValueChange = { kelas = it }, label = { Text("Kelas (mis. 6A)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedTextField(value = mapel, onValueChange = { mapel = it }, label = { Text("Mata Pelajaran") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedTextField(value = judulMateri, onValueChange = { judulMateri = it }, label = { Text("Judul Materi / Tugas") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedTextField(value = tautanAtauTugas, onValueChange = { tautanAtauTugas = it }, label = { Text("Tautan Materi / Instruksi Tugas") }, minLines = 2, maxLines = 4, modifier = Modifier.fillMaxWidth())
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Button(
                                        onClick = {
                                            onCreateBelajarDaring(kelas, mapel, judulMateri, tautanAtauTugas)
                                            mapel = ""; judulMateri = ""; tautanAtauTugas = ""
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) { Text("Kirim Materi Daring") }
                                }
                            }
                        }
                    }
                    if (belajarDaringList.isEmpty()) {
                        item { EmptyModuleCard("Belum ada materi belajar daring untuk kelas ini.") }
                    } else {
                        items(belajarDaringList, key = { it.id }) { item ->
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("${item.mapel} • ${item.judulMateri}", style = MaterialTheme.typography.titleSmall)
                                    Text("Kelas ${item.kelas} • Guru: ${item.guruNama}", style = MaterialTheme.typography.bodySmall)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(item.tautanAtauTugas, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }
            }

            AppModule.PERPUSTAKAAN -> {
                var kodeBuku by remember { mutableStateOf("") }
                var judulBuku by remember { mutableStateOf("") }
                var penulis by remember { mutableStateOf("") }
                var kategori by remember { mutableStateOf("") }

                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (canManageSchoolInfo) {
                        item {
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("Tambah Koleksi Perpustakaan", style = MaterialTheme.typography.titleSmall)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedTextField(value = kodeBuku, onValueChange = { kodeBuku = it }, label = { Text("Kode Buku") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedTextField(value = judulBuku, onValueChange = { judulBuku = it }, label = { Text("Judul Buku") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedTextField(value = penulis, onValueChange = { penulis = it }, label = { Text("Penulis / Penerbit") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedTextField(value = kategori, onValueChange = { kategori = it }, label = { Text("Kategori (Pelajaran/Cerita)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Button(
                                        onClick = {
                                            onCreatePerpustakaan(kodeBuku, judulBuku, penulis, kategori)
                                            kodeBuku = ""; judulBuku = ""; penulis = ""; kategori = ""
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) { Text("Simpan Buku") }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedButton(
                                        onClick = {
                                            onExportModuleToSheet(
                                                "Perpustakaan",
                                                perpustakaanList.map { "[${it.kodeBuku}] ${it.judulBuku}" to "${it.penulis} (${it.kategori}) - ${it.statusTersedia}" }
                                            )
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) { Text("Rekap Perpustakaan ke Spreadsheet") }
                                }
                            }
                        }
                    }
                    if (perpustakaanList.isEmpty()) {
                        item { EmptyModuleCard("Belum ada katalog buku perpustakaan.") }
                    } else {
                        items(perpustakaanList, key = { it.id }) { item ->
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("[${item.kodeBuku}] ${item.judulBuku}", style = MaterialTheme.typography.titleSmall)
                                    Text("Penulis: ${item.penulis} • Kategori: ${item.kategori} • ${item.statusTersedia}", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }

            AppModule.ULANGAN_UAN -> {
                var kelas by remember { mutableStateOf(if (currentUser.role == UserRole.WALI_KELAS) currentUser.kelas else "") }
                var mapel by remember { mutableStateOf("") }
                var jenisUjian by remember { mutableStateOf("Ulangan Harian") }
                var tanggalWaktu by remember { mutableStateOf("") }
                var tautanAtauRuang by remember { mutableStateOf("") }

                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (canManageAcademic) {
                        item {
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("Jadwalkan Ulangan / UAN", style = MaterialTheme.typography.titleSmall)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedTextField(value = kelas, onValueChange = { kelas = it }, label = { Text("Kelas (mis. 6A)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedTextField(value = mapel, onValueChange = { mapel = it }, label = { Text("Mata Pelajaran") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedTextField(value = jenisUjian, onValueChange = { jenisUjian = it }, label = { Text("Jenis (UH / UTS / UAS / UAN)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedTextField(value = tanggalWaktu, onValueChange = { tanggalWaktu = it }, label = { Text("Tanggal & Jam Ujian") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedTextField(value = tautanAtauRuang, onValueChange = { tautanAtauRuang = it }, label = { Text("Link Soal / Ruang Ujian") }, minLines = 2, maxLines = 3, modifier = Modifier.fillMaxWidth())
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Button(
                                        onClick = {
                                            onCreateUlanganUan(kelas, mapel, jenisUjian, tanggalWaktu, tautanAtauRuang)
                                            mapel = ""; tanggalWaktu = ""; tautanAtauRuang = ""
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) { Text("Simpan Jadwal Ujian") }
                                }
                            }
                        }
                    }
                    if (ulanganUanList.isEmpty()) {
                        item { EmptyModuleCard("Belum ada jadwal Ulangan atau UAN.") }
                    } else {
                        items(ulanganUanList, key = { it.id }) { item ->
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("${item.jenisUjian} • ${item.mapel} (Kelas ${item.kelas})", style = MaterialTheme.typography.titleSmall)
                                    Text("Waktu: ${item.tanggalWaktu}", style = MaterialTheme.typography.bodySmall)
                                    Text("Info/Link: ${item.tautanAtauRuang}", style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }
            }

            AppModule.ABSENSI -> {
                var tanggal by remember { mutableStateOf("2026-12-06") }
                var kelas by remember { mutableStateOf(if (currentUser.role == UserRole.WALI_KELAS) currentUser.kelas else "") }
                var siswaId by remember { mutableStateOf("") }
                var siswaNama by remember { mutableStateOf("") }
                var status by remember { mutableStateOf(AttendanceStatus.HADIR) }

                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (canManageAcademic) {
                        item {
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("Catat Absensi Siswa", style = MaterialTheme.typography.titleSmall)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedTextField(value = tanggal, onValueChange = { tanggal = it }, label = { Text("Tanggal (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedTextField(value = kelas, onValueChange = { kelas = it }, label = { Text("Kelas (mis. 6A)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedTextField(value = siswaId, onValueChange = { siswaId = it }, label = { Text("UID Siswa") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedTextField(value = siswaNama, onValueChange = { siswaNama = it }, label = { Text("Nama Siswa") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                    Spacer(modifier = Modifier.height(6.dp))
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        items(AttendanceStatus.entries) { st ->
                                            FilterChip(
                                                selected = status == st,
                                                onClick = { status = st },
                                                label = { Text(st.label) }
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Button(
                                        onClick = {
                                            onCreateAbsensi(tanggal, kelas, siswaId, siswaNama, status)
                                            siswaId = ""; siswaNama = ""
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) { Text("Simpan Absensi") }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedButton(
                                        onClick = {
                                            onExportModuleToSheet(
                                                "Absensi",
                                                absensiList.map { "${it.siswaNama} (${it.kelas})" to "${it.tanggal} - ${it.status.label}" }
                                            )
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) { Text("Rekap Absensi ke Spreadsheet") }
                                }
                            }
                        }
                    }
                    if (absensiList.isEmpty()) {
                        item { EmptyModuleCard("Belum ada data absensi tercatat.") }
                    } else {
                        items(absensiList, key = { it.id }) { item ->
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("${item.siswaNama} • Kelas ${item.kelas}", style = MaterialTheme.typography.titleSmall)
                                    Text("Tanggal: ${item.tanggal} • Status: ${item.status.label}", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }

            AppModule.NILAI -> {
                var kelas by remember { mutableStateOf(if (currentUser.role == UserRole.WALI_KELAS) currentUser.kelas else "") }
                var mapel by remember { mutableStateOf("") }
                var siswaId by remember { mutableStateOf("") }
                var siswaNama by remember { mutableStateOf("") }
                var jenisPenilaian by remember { mutableStateOf("Tugas/UH") }
                var skorText by remember { mutableStateOf("") }

                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (canManageAcademic) {
                        item {
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("Input Nilai Siswa", style = MaterialTheme.typography.titleSmall)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedTextField(value = kelas, onValueChange = { kelas = it }, label = { Text("Kelas (mis. 6A)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedTextField(value = mapel, onValueChange = { mapel = it }, label = { Text("Mata Pelajaran") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedTextField(value = siswaId, onValueChange = { siswaId = it }, label = { Text("UID Siswa") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedTextField(value = siswaNama, onValueChange = { siswaNama = it }, label = { Text("Nama Siswa") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedTextField(value = jenisPenilaian, onValueChange = { jenisPenilaian = it }, label = { Text("Jenis Penilaian (UTS/UAS/Tugas)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedTextField(value = skorText, onValueChange = { skorText = it }, label = { Text("Skor (0 - 100)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Button(
                                        onClick = {
                                            val skorVal = skorText.toDoubleOrNull() ?: -1.0
                                            onCreateNilai(kelas, mapel, siswaId, siswaNama, jenisPenilaian, skorVal)
                                            mapel = ""; siswaId = ""; siswaNama = ""; skorText = ""
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) { Text("Simpan Nilai") }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedButton(
                                        onClick = {
                                            onExportModuleToSheet(
                                                "Nilai",
                                                nilaiList.map { "${it.siswaNama} (${it.kelas})" to "${it.mapel} [${it.jenisPenilaian}] = ${it.skor}" }
                                            )
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) { Text("Rekap Nilai ke Spreadsheet") }
                                }
                            }
                        }
                    }
                    if (nilaiList.isEmpty()) {
                        item { EmptyModuleCard("Belum ada data nilai tersimpan.") }
                    } else {
                        items(nilaiList, key = { it.id }) { item ->
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("${item.siswaNama} • ${item.mapel} (${item.jenisPenilaian})", style = MaterialTheme.typography.titleSmall)
                                    Text("Kelas: ${item.kelas} • Skor: ${item.skor}", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }

            AppModule.KIP_MBG_BANSOS -> {
                var program by remember { mutableStateOf("MBG (Makan Bergizi Gratis)") }
                var siswaId by remember { mutableStateOf("") }
                var siswaNama by remember { mutableStateOf("") }
                var kelas by remember { mutableStateOf("") }
                var statusPenyaluran by remember { mutableStateOf("Tersalurkan") }
                var catatan by remember { mutableStateOf("") }

                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (canManageBansos) {
                        item {
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("Catat Penerima KIP, MBG & Bansos", style = MaterialTheme.typography.titleSmall)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedTextField(value = program, onValueChange = { program = it }, label = { Text("Program (KIP / MBG / Bansos)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedTextField(value = siswaId, onValueChange = { siswaId = it }, label = { Text("UID Siswa") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedTextField(value = siswaNama, onValueChange = { siswaNama = it }, label = { Text("Nama Siswa Penerima") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedTextField(value = kelas, onValueChange = { kelas = it }, label = { Text("Kelas") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedTextField(value = statusPenyaluran, onValueChange = { statusPenyaluran = it }, label = { Text("Status Penyaluran") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedTextField(value = catatan, onValueChange = { catatan = it }, label = { Text("Catatan") }, minLines = 2, maxLines = 3, modifier = Modifier.fillMaxWidth())
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Button(
                                        onClick = {
                                            onCreateBansos(program, siswaId, siswaNama, kelas, statusPenyaluran, catatan)
                                            siswaId = ""; siswaNama = ""; catatan = ""
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) { Text("Simpan Data Bantuan") }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedButton(
                                        onClick = {
                                            onExportModuleToSheet(
                                                "KIP_MBG_Bansos",
                                                bansosList.map { "${it.siswaNama} (${it.kelas})" to "${it.program} - ${it.statusPenyaluran} (${it.catatan})" }
                                            )
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) { Text("Rekap KIP/MBG/Bansos ke Spreadsheet") }
                                }
                            }
                        }
                    }
                    if (bansosList.isEmpty()) {
                        item { EmptyModuleCard("Belum ada data KIP, MBG & Bansos.") }
                    } else {
                        items(bansosList, key = { it.id }) { item ->
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("${item.program} • ${item.siswaNama} (${item.kelas})", style = MaterialTheme.typography.titleSmall)
                                    Text("Status: ${item.statusPenyaluran}", style = MaterialTheme.typography.bodySmall)
                                    if (item.catatan.isNotBlank()) Text(item.catatan, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }
            }

            AppModule.AKUN_SAYA -> {
                var editName by remember { mutableStateOf(currentUser.fullName) }
                var editKelas by remember { mutableStateOf(currentUser.kelas) }

                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Akun Saya", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Username: ${currentUser.username}")
                        Text("Email: ${currentUser.email}")
                        Text("Peran: ${currentUser.role.label}")
                        Text("UID: ${currentUser.uid}")
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedTextField(
                            value = editName,
                            onValueChange = { editName = it },
                            label = { Text("Nama Lengkap") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = editKelas,
                            onValueChange = { editKelas = it },
                            label = { Text("Kelas") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = { onUpdateSelfProfile(editName, editKelas) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Simpan Perubahan Profil")
                        }
                    }
                }
            }

            AppModule.PANEL_ADMIN -> {
                if (currentUser.role == UserRole.ADMIN_UTAMA) {
                    var scriptUrlInput by remember(appsScriptUrl) { mutableStateOf(appsScriptUrl) }
                    var fullName by remember { mutableStateOf("") }
                    var username by remember { mutableStateOf("") }
                    var email by remember { mutableStateOf("") }
                    var password by remember { mutableStateOf("") }
                    var kelas by remember { mutableStateOf("") }
                    var selectedRole by remember { mutableStateOf(UserRole.GURU) }
                    var roleMenuExpanded by remember { mutableStateOf(false) }

                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("Pengaturan Google Apps Script (Web App URL)", style = MaterialTheme.typography.titleMedium)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedTextField(
                                        value = scriptUrlInput,
                                        onValueChange = { scriptUrlInput = it },
                                        label = { Text("https://script.google.com/macros/s/.../exec") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Button(
                                        onClick = { onSaveAppsScriptUrl(scriptUrlInput) },
                                        modifier = Modifier.fillMaxWidth()
                                    ) { Text("Simpan URL Apps Script") }
                                }
                            }
                        }

                        item {
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("Panel Admin Utama — Daftarkan Akun", style = MaterialTheme.typography.titleMedium)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Nama Lengkap") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedTextField(value = username, onValueChange = { username = it }, label = { Text("Username") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedTextField(value = password, onValueChange = { password = it }, label = { Text("Password Awal (min. 6 karakter)") }, singleLine = true, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedTextField(value = kelas, onValueChange = { kelas = it }, label = { Text("Kelas (mis. 6A)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Box {
                                        OutlinedButton(
                                            onClick = { roleMenuExpanded = true },
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text("Jabatan / Peran: ${selectedRole.label}")
                                        }
                                        DropdownMenu(
                                            expanded = roleMenuExpanded,
                                            onDismissRequest = { roleMenuExpanded = false }
                                        ) {
                                            UserRole.registrableRoles().forEach { role ->
                                                DropdownMenuItem(
                                                    text = { Text(role.label) },
                                                    onClick = {
                                                        selectedRole = role
                                                        roleMenuExpanded = false
                                                    }
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Button(
                                        onClick = {
                                            onRegisterUser(fullName, username, email, password, selectedRole, kelas)
                                            fullName = ""; username = ""; email = ""; password = ""; kelas = ""
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) { Text("Daftarkan Pengguna") }
                                }
                            }
                        }

                        item {
                            Text("Akun Terdaftar (${registeredUsers.size})", style = MaterialTheme.typography.titleMedium)
                        }

                        items(registeredUsers, key = { it.uid }) { item ->
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.fullName, style = MaterialTheme.typography.bodyLarge)
                                        Text(
                                            "${item.role.label} • Kelas: ${item.kelas} • ${item.email} • ${if (item.isActive) "AKTIF" else "NONAKTIF"}",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                    if (item.role != UserRole.ADMIN_UTAMA) {
                                        TextButton(onClick = { onToggleActive(item) }) {
                                            Text(if (item.isActive) "Nonaktifkan" else "Aktifkan")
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
}

@Composable
private fun EmptyModuleCard(message: String) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(16.dp)
        )
    }
}
