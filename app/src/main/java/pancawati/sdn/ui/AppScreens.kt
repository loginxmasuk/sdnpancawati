package pancawati.sdn.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
                "Kami akan mengirimkan tautan masuk ke email Anda. Buka tautan dari perangkat ini untuk masuk otomatis.",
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
    pengumumanList: List<PengumumanItem>,
    absensiList: List<AbsensiItem>,
    nilaiList: List<NilaiItem>,
    statusMessage: String?,
    onRegisterUser: (
        fullName: String,
        username: String,
        email: String,
        password: String,
        role: UserRole,
        kelas: String
    ) -> Unit,
    onToggleActive: (RegisteredUser) -> Unit,
    onCreatePengumuman: (judul: String, isi: String) -> Unit,
    onCreateAbsensi: (
        tanggal: String,
        kelas: String,
        siswaId: String,
        siswaNama: String,
        status: AttendanceStatus
    ) -> Unit,
    onCreateNilai: (
        kelas: String,
        mapel: String,
        siswaId: String,
        siswaNama: String,
        jenisPenilaian: String,
        skor: Double
    ) -> Unit,
    onLogout: () -> Unit
) {
    val tabs = buildList {
        add("Beranda")
        add("Pengumuman")
        add("Absensi")
        add("Nilai")
        if (currentUser.role == UserRole.ADMIN_UTAMA) {
            add("Admin")
        }
    }
    var selectedTab by remember { mutableIntStateOf(0) }

    val canWritePengumuman = currentUser.role in listOf(
        UserRole.ADMIN_UTAMA,
        UserRole.KEPALA_SEKOLAH,
        UserRole.WALI_KELAS,
        UserRole.GURU,
        UserRole.STAF
    )
    val canWriteKelasData = currentUser.role in listOf(
        UserRole.ADMIN_UTAMA,
        UserRole.KEPALA_SEKOLAH,
        UserRole.WALI_KELAS,
        UserRole.GURU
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
            Column {
                Text("SDN PANCAWATI", style = MaterialTheme.typography.titleLarge)
                Text(
                    "${currentUser.fullName} • ${currentUser.role.label} • Kelas: ${currentUser.kelas}",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            TextButton(onClick = onLogout) {
                Text("Keluar")
            }
        }

        if (!statusMessage.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = statusMessage,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        ScrollableTabRow(selectedTabIndex = selectedTab) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = { Text(title) }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        when (tabs.getOrElse(selectedTab) { "Beranda" }) {
            "Beranda" -> {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Profil Akun Terdaftar", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Nama: ${currentUser.fullName}")
                        Text("Username: ${currentUser.username}")
                        Text("Email: ${currentUser.email}")
                        Text("Jabatan / Peran: ${currentUser.role.label}")
                        Text("Kelas: ${currentUser.kelas}")
                        Text("UID: ${currentUser.uid}")
                    }
                }
            }

            "Pengumuman" -> {
                var judul by remember { mutableStateOf("") }
                var isi by remember { mutableStateOf("") }

                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (canWritePengumuman) {
                        item {
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("Buat Pengumuman", style = MaterialTheme.typography.titleSmall)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedTextField(
                                        value = judul,
                                        onValueChange = { judul = it },
                                        label = { Text("Judul Pengumuman") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedTextField(
                                        value = isi,
                                        onValueChange = { isi = it },
                                        label = { Text("Isi Pengumuman") },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Button(
                                        onClick = {
                                            onCreatePengumuman(judul, isi)
                                            judul = ""
                                            isi = ""
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Publikasikan")
                                    }
                                }
                            }
                        }
                    }

                    items(pengumumanList, key = { it.id }) { item ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(item.judul, style = MaterialTheme.typography.titleSmall)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(item.isi, style = MaterialTheme.typography.bodyMedium)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    "Oleh: ${item.authorName} (${item.authorRole})",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
            }

            "Absensi" -> {
                var tanggal by remember { mutableStateOf("2026-12-05") }
                var kelas by remember {
                    mutableStateOf(if (currentUser.role == UserRole.WALI_KELAS) currentUser.kelas else "")
                }
                var siswaId by remember { mutableStateOf("") }
                var siswaNama by remember { mutableStateOf("") }
                var status by remember { mutableStateOf(AttendanceStatus.HADIR) }

                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (canWriteKelasData) {
                        item {
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("Catat Absensi Siswa", style = MaterialTheme.typography.titleSmall)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedTextField(
                                        value = tanggal,
                                        onValueChange = { tanggal = it },
                                        label = { Text("Tanggal (YYYY-MM-DD)") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedTextField(
                                        value = kelas,
                                        onValueChange = { kelas = it },
                                        label = { Text("Kelas (mis. 6A)") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedTextField(
                                        value = siswaId,
                                        onValueChange = { siswaId = it },
                                        label = { Text("UID Siswa") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedTextField(
                                        value = siswaNama,
                                        onValueChange = { siswaNama = it },
                                        label = { Text("Nama Siswa") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        AttendanceStatus.entries.forEach { st ->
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
                                            siswaId = ""
                                            siswaNama = ""
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Simpan Absensi")
                                    }
                                }
                            }
                        }
                    }

                    items(absensiList, key = { it.id }) { item ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("${item.siswaNama} • Kelas ${item.kelas}", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Tanggal: ${item.tanggal} • Status: ${item.status.label}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
            }

            "Nilai" -> {
                var kelas by remember {
                    mutableStateOf(if (currentUser.role == UserRole.WALI_KELAS) currentUser.kelas else "")
                }
                var mapel by remember { mutableStateOf("") }
                var siswaId by remember { mutableStateOf("") }
                var siswaNama by remember { mutableStateOf("") }
                var jenisPenilaian by remember { mutableStateOf("Tugas/UH") }
                var skorText by remember { mutableStateOf("") }

                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (canWriteKelasData) {
                        item {
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("Input Nilai Siswa", style = MaterialTheme.typography.titleSmall)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedTextField(
                                        value = kelas,
                                        onValueChange = { kelas = it },
                                        label = { Text("Kelas (mis. 6A)") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedTextField(
                                        value = mapel,
                                        onValueChange = { mapel = it },
                                        label = { Text("Mata Pelajaran") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedTextField(
                                        value = siswaId,
                                        onValueChange = { siswaId = it },
                                        label = { Text("UID Siswa") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedTextField(
                                        value = siswaNama,
                                        onValueChange = { siswaNama = it },
                                        label = { Text("Nama Siswa") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedTextField(
                                        value = jenisPenilaian,
                                        onValueChange = { jenisPenilaian = it },
                                        label = { Text("Jenis Penilaian (UTS/UAS/Tugas)") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedTextField(
                                        value = skorText,
                                        onValueChange = { skorText = it },
                                        label = { Text("Skor (0 - 100)") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Button(
                                        onClick = {
                                            val skorVal = skorText.toDoubleOrNull() ?: -1.0
                                            onCreateNilai(
                                                kelas,
                                                mapel,
                                                siswaId,
                                                siswaNama,
                                                jenisPenilaian,
                                                skorVal
                                            )
                                            mapel = ""
                                            siswaId = ""
                                            siswaNama = ""
                                            skorText = ""
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Simpan Nilai")
                                    }
                                }
                            }
                        }
                    }

                    items(nilaiList, key = { it.id }) { item ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    "${item.siswaNama} • ${item.mapel} (${item.jenisPenilaian})",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    "Kelas: ${item.kelas} • Skor: ${item.skor}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
            }

            "Admin" -> {
                if (currentUser.role == UserRole.ADMIN_UTAMA) {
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
                                    Text("Panel Admin Utama — Daftarkan Akun", style = MaterialTheme.typography.titleMedium)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    OutlinedTextField(
                                        value = fullName,
                                        onValueChange = { fullName = it },
                                        label = { Text("Nama Lengkap") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedTextField(
                                        value = username,
                                        onValueChange = { username = it },
                                        label = { Text("Username") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedTextField(
                                        value = email,
                                        onValueChange = { email = it },
                                        label = { Text("Email (sama dengan Google jika pakai Login Google)") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedTextField(
                                        value = password,
                                        onValueChange = { password = it },
                                        label = { Text("Password Awal (min. 6 karakter)") },
                                        singleLine = true,
                                        visualTransformation = PasswordVisualTransformation(),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedTextField(
                                        value = kelas,
                                        onValueChange = { kelas = it },
                                        label = { Text("Kelas (mis. 6A)") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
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
                                            fullName = ""
                                            username = ""
                                            email = ""
                                            password = ""
                                            kelas = ""
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Daftarkan Pengguna")
                                    }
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
