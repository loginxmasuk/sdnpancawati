package pancawati.sdn.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import pancawati.sdn.model.ESKUL_BRANCH_OPTIONS
import pancawati.sdn.model.ESKUL_CLASSES
import pancawati.sdn.model.ESKUL_DAYS
import pancawati.sdn.model.EskulDokumentasiItem
import pancawati.sdn.model.EskulPembinaItem
import pancawati.sdn.model.EskulPesertaItem
import pancawati.sdn.model.RegisteredUser
import pancawati.sdn.model.UserRole
import java.io.ByteArrayOutputStream

private fun decodeBase64ToBitmap(base64Str: String): Bitmap? {
    if (base64Str.isBlank()) return null
    return runCatching {
        val clean = base64Str.substringAfter(",")
        val bytes = Base64.decode(clean, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    }.getOrNull()
}

private fun bitmapToCompressedBase64(bitmap: Bitmap): String {
    val maxSide = 900
    val ratio = minOf(
        maxSide.toFloat() / bitmap.width.coerceAtLeast(1),
        maxSide.toFloat() / bitmap.height.coerceAtLeast(1),
        1f
    )
    val scaled = Bitmap.createScaledBitmap(
        bitmap,
        (bitmap.width * ratio).toInt().coerceAtLeast(1),
        (bitmap.height * ratio).toInt().coerceAtLeast(1),
        true
    )
    val out = ByteArrayOutputStream()
    scaled.compress(Bitmap.CompressFormat.JPEG, 78, out)
    return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EskulDropdownField(
    label: String,
    selectedValue: String,
    options: List<String>,
    enabled: Boolean = true,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded && enabled,
        onExpandedChange = { if (enabled) expanded = !expanded },
        modifier = Modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = selectedValue,
            onValueChange = {},
            readOnly = true,
            enabled = enabled,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded && enabled) },
            modifier = Modifier
                .menuAnchor()
                .fillMaxWidth()
        )
        DropdownMenu(
            expanded = expanded && enabled,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
fun EskulSection(
    currentUser: RegisteredUser,
    pembinaList: List<EskulPembinaItem>,
    pesertaList: List<EskulPesertaItem>,
    dokumentasiList: List<EskulDokumentasiItem>,
    onSavePembina: (
        existingId: String?,
        pembinaNamaOrEmail: String,
        kategoriPembina: String,
        cabangEskul: String,
        hari: String,
        waktuWib: String,
        lokasi: String
    ) -> Unit,
    onDeletePembina: (EskulPembinaItem) -> Unit,
    onSavePeserta: (
        existingId: String?,
        namaSiswa: String,
        kelas: String,
        cabangEskul: String
    ) -> Unit,
    onDeletePeserta: (EskulPesertaItem) -> Unit,
    onSaveDokumentasi: (
        cabangEskul: String,
        namaSiswaAtauKelompok: String,
        fotoBase64: String,
        namaFileFoto: String,
        catatanKemajuan: String
    ) -> Unit
) {
    val context = LocalContext.current

    val isAdminOrKepsek = currentUser.role in listOf(
        UserRole.ADMIN_UTAMA,
        UserRole.KEPALA_SEKOLAH
    )
    val isSiswa = currentUser.role == UserRole.SISWA

    val appointedBranchesForCurrentUser: List<String> = remember(currentUser, pembinaList, isAdminOrKepsek) {
        if (isAdminOrKepsek) {
            ESKUL_BRANCH_OPTIONS
        } else {
            pembinaList
                .filter { item ->
                    item.isActiveAssigned && (
                        item.pembinaNamaOrEmail.equals(currentUser.fullName, ignoreCase = true) ||
                            item.pembinaNamaOrEmail.equals(currentUser.email, ignoreCase = true) ||
                            item.pembinaNamaOrEmail.equals(currentUser.username, ignoreCase = true)
                        )
                }
                .map { it.cabangEskul }
                .distinct()
        }
    }

    val isAppointedPembina = appointedBranchesForCurrentUser.isNotEmpty()
    val canManagePeserta = isAdminOrKepsek || isAppointedPembina || isSiswa
    val canCreateDokumentasi = isAdminOrKepsek || isAppointedPembina

    // --- State 1: Penunjukan Pembina Ekstrakurikuler ---
    var editingPembinaId by remember { mutableStateOf<String?>(null) }
    var pembinaInput by remember { mutableStateOf("") }
    var kategoriPembina by remember { mutableStateOf("Guru") }
    var cabangPembina by remember { mutableStateOf(ESKUL_BRANCH_OPTIONS.first()) }
    var hariPembina by remember { mutableStateOf(ESKUL_DAYS.first()) }
    var waktuWib by remember { mutableStateOf("14:00 WIB") }
    var lokasiPembina by remember { mutableStateOf("") }

    // --- State 2: Kelola Peserta Eskul ---
    var editingPesertaId by remember { mutableStateOf<String?>(null) }
    var namaPeserta by remember { mutableStateOf(if (isSiswa) currentUser.fullName else "") }
    var kelasPeserta by remember {
        mutableStateOf(
            if (isSiswa) currentUser.kelas.ifBlank { ESKUL_CLASSES.first() }
            else ESKUL_CLASSES.first()
        )
    }
    var cabangPeserta by remember {
        mutableStateOf(
            if (!isAdminOrKepsek && appointedBranchesForCurrentUser.isNotEmpty()) {
                appointedBranchesForCurrentUser.first()
            } else {
                ESKUL_BRANCH_OPTIONS.first()
            }
        )
    }

    LaunchedEffect(currentUser, isSiswa, appointedBranchesForCurrentUser) {
        if (isSiswa && editingPesertaId == null) {
            namaPeserta = currentUser.fullName
            kelasPeserta = currentUser.kelas.ifBlank { ESKUL_CLASSES.first() }
        }
        if (!isAdminOrKepsek && appointedBranchesForCurrentUser.isNotEmpty() && editingPesertaId == null) {
            if (cabangPeserta !in appointedBranchesForCurrentUser) {
                cabangPeserta = appointedBranchesForCurrentUser.first()
            }
        }
    }

    // --- State 3: Catatan Kegiatan Eskul, Kemajuan Siswa & Dokumentasi ---
    var cabangDok by remember {
        mutableStateOf(
            if (!isAdminOrKepsek && appointedBranchesForCurrentUser.isNotEmpty()) {
                appointedBranchesForCurrentUser.first()
            } else {
                ESKUL_BRANCH_OPTIONS.first()
            }
        )
    }
    var namaKelompokOrSiswa by remember { mutableStateOf("") }
    var catatanKemajuan by remember { mutableStateOf("") }
    var fotoBase64 by remember { mutableStateOf("") }
    var namaFileFoto by remember { mutableStateOf("") }
    var fotoError by remember { mutableStateOf<String?>(null) }

    val galleryOrFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        val mime = context.contentResolver.getType(uri).orEmpty().lowercase()
        val displayName = uri.lastPathSegment.orEmpty().substringAfterLast("/")
        val allowedExt = mime.contains("jpeg") || mime.contains("jpg") || mime.contains("png") ||
            displayName.endsWith(".jpg", true) ||
            displayName.endsWith(".jpeg", true) ||
            displayName.endsWith(".png", true)

        if (!allowedExt && mime.isNotBlank()) {
            fotoError = "Hanya file gambar JPG, JPEG, atau PNG yang diizinkan."
            return@rememberLauncherForActivityResult
        }

        runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val bmp = BitmapFactory.decodeStream(stream)
                if (bmp != null) {
                    fotoBase64 = bitmapToCompressedBase64(bmp)
                    namaFileFoto = displayName.ifBlank { "dokumentasi_eskul.jpg" }
                    fotoError = null
                } else {
                    fotoError = "Gagal membaca file foto."
                }
            }
        }.onFailure {
            fotoError = "Gagal memuat gambar dari perangkat."
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap: Bitmap? ->
        if (bitmap != null) {
            fotoBase64 = bitmapToCompressedBase64(bitmap)
            namaFileFoto = "kamera_eskul_${System.currentTimeMillis()}.jpg"
            fotoError = null
        } else {
            fotoError = "Pengambilan foto kamera dibatalkan."
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "Ekstrakurikuler SDN Pancawati",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )

        // =====================================================================
        // 1. PENUNJUKAN PEMBINA EKSTRAKURIKULER (Admin Utama & Kepala Sekolah)
        // =====================================================================
        if (isAdminOrKepsek) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Penunjukan Pembina Ekstrakurikuler",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Tetapkan pembina aktif beserta cabang eskul, hari, waktu (jam:menit WIB), dan lokasi kegiatan.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = pembinaInput,
                        onValueChange = { pembinaInput = it },
                        label = { Text("Nama / Email Pembina") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Text("Kategori Pembina", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Guru", "Honorer/Staf").forEach { kat ->
                            FilterChip(
                                selected = kategoriPembina == kat,
                                onClick = { kategoriPembina = kat },
                                label = { Text(kat) }
                            )
                        }
                    }

                    EskulDropdownField(
                        label = "Cabang Eskul yang Dibina",
                        selectedValue = cabangPembina,
                        options = ESKUL_BRANCH_OPTIONS,
                        onSelect = { cabangPembina = it }
                    )

                    EskulDropdownField(
                        label = "Jadwal / Hari",
                        selectedValue = hariPembina,
                        options = ESKUL_DAYS,
                        onSelect = { hariPembina = it }
                    )

                    OutlinedTextField(
                        value = waktuWib,
                        onValueChange = { waktuWib = it },
                        label = { Text("Waktu (contoh: 14:30 WIB)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = lokasiPembina,
                        onValueChange = { lokasiPembina = it },
                        label = { Text("Lokasi") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                onSavePembina(
                                    editingPembinaId,
                                    pembinaInput,
                                    kategoriPembina,
                                    cabangPembina,
                                    hariPembina,
                                    waktuWib,
                                    lokasiPembina
                                )
                                editingPembinaId = null
                                pembinaInput = ""
                                lokasiPembina = ""
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                if (editingPembinaId == null) "Tetapkan Pembina Eskul"
                                else "Perbarui Pembina Eskul"
                            )
                        }
                        if (editingPembinaId != null) {
                            OutlinedButton(
                                onClick = {
                                    editingPembinaId = null
                                    pembinaInput = ""
                                    lokasiPembina = ""
                                }
                            ) {
                                Text("Batal")
                            }
                        }
                    }
                }
            }
        }

        // =====================================================================
        // 2. KELOLA PESERTA ESKUL (Tambah/Edit Siswa)
        // =====================================================================
        if (canManagePeserta) {
            val branchChoicesForPeserta = if (isAdminOrKepsek || isSiswa) {
                ESKUL_BRANCH_OPTIONS
            } else {
                appointedBranchesForCurrentUser
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Kelola Peserta Eskul (Tambah / Edit Siswa)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (isSiswa) {
                        Text(
                            text = "Nama dan kelas terkunci otomatis sesuai profil siswa Anda.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else if (!isAdminOrKepsek) {
                        Text(
                            text = "Anda dapat mendaftarkan/mengedit peserta pada cabang eskul yang Anda bina.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    OutlinedTextField(
                        value = namaPeserta,
                        onValueChange = { if (!isSiswa) namaPeserta = it },
                        enabled = !isSiswa,
                        label = { Text("Nama Peserta (Siswa)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    EskulDropdownField(
                        label = "Kelas",
                        selectedValue = kelasPeserta,
                        options = ESKUL_CLASSES,
                        enabled = !isSiswa,
                        onSelect = { kelasPeserta = it }
                    )

                    EskulDropdownField(
                        label = "Cabang Eskul",
                        selectedValue = cabangPeserta,
                        options = branchChoicesForPeserta,
                        onSelect = { cabangPeserta = it }
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                val finalNama = if (isSiswa) currentUser.fullName else namaPeserta
                                val finalKelas = if (isSiswa) {
                                    currentUser.kelas.ifBlank { ESKUL_CLASSES.first() }
                                } else {
                                    kelasPeserta
                                }
                                onSavePeserta(editingPesertaId, finalNama, finalKelas, cabangPeserta)
                                editingPesertaId = null
                                if (!isSiswa) namaPeserta = ""
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Simpan Peserta Eskul")
                        }
                        if (editingPesertaId != null && !isSiswa) {
                            OutlinedButton(
                                onClick = {
                                    editingPesertaId = null
                                    namaPeserta = ""
                                }
                            ) {
                                Text("Batal")
                            }
                        }
                    }
                }
            }
        }

        // =====================================================================
        // 3. CATATAN KEGIATAN ESKUL, KEMAJUAN SISWA & DOKUMENTASI KEGIATAN
        // =====================================================================
        if (canCreateDokumentasi) {
            val branchChoicesForDok = if (isAdminOrKepsek) {
                ESKUL_BRANCH_OPTIONS
            } else {
                appointedBranchesForCurrentUser
            }
            val previewBitmap = remember(fotoBase64) { decodeBase64ToBitmap(fotoBase64) }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Catatan Kegiatan Eskul, Kemajuan Siswa & Dokumentasi Kegiatan",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    EskulDropdownField(
                        label = "Cabang Eskul",
                        selectedValue = cabangDok,
                        options = branchChoicesForDok,
                        onSelect = { cabangDok = it }
                    )

                    OutlinedTextField(
                        value = namaKelompokOrSiswa,
                        onValueChange = { namaKelompokOrSiswa = it },
                        label = { Text("Nama Siswa / Kelompok") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Text(
                        text = "Dokumentasi Kegiatan (JPG, JPEG, PNG)",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { cameraLauncher.launch(null) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CameraAlt,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Kamera")
                        }
                        OutlinedButton(
                            onClick = { galleryOrFileLauncher.launch("image/*") },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PhotoLibrary,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Galeri / File")
                        }
                    }

                    if (fotoError != null) {
                        Text(
                            text = fotoError.orEmpty(),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    if (previewBitmap != null) {
                        Text(
                            text = "File terpilih: ${namaFileFoto.ifBlank { "foto_kegiatan.jpg" }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Image(
                            bitmap = previewBitmap.asImageBitmap(),
                            contentDescription = "Pratinjau Dokumentasi Eskul",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(170.dp)
                        )
                        TextButton(
                            onClick = {
                                fotoBase64 = ""
                                namaFileFoto = ""
                            }
                        ) {
                            Text("Hapus Foto Terpilih")
                        }
                    }

                    OutlinedTextField(
                        value = catatanKemajuan,
                        onValueChange = { catatanKemajuan = it },
                        label = { Text("Catatan Kemajuan & Kegiatan Siswa") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2
                    )

                    Button(
                        onClick = {
                            onSaveDokumentasi(
                                cabangDok,
                                namaKelompokOrSiswa,
                                fotoBase64,
                                namaFileFoto,
                                catatanKemajuan
                            )
                            namaKelompokOrSiswa = ""
                            catatanKemajuan = ""
                            fotoBase64 = ""
                            namaFileFoto = ""
                            fotoError = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Simpan & Sinkron")
                    }
                }
            }
        }

        // =====================================================================
        // 4. TABEL INFORMASI ESKUL AKTIF (Untuk Seluruh Warga Sekolah)
        // =====================================================================
        val activePembinaList = remember(pembinaList) {
            pembinaList.filter { it.isActiveAssigned && it.pembinaNamaOrEmail.isNotBlank() }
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
                    text = "Informasi Cabang Eskul Aktif (${activePembinaList.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Menampilkan cabang eskul yang sudah memiliki pembina yang ditetapkan.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (activePembinaList.isEmpty()) {
                    Text(
                        text = "Belum ada cabang eskul aktif yang ditetapkan pembina.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Kategori Cabang Eskul", fontWeight = FontWeight.Bold, modifier = Modifier.width(220.dp))
                            Text("Jumlah Siswa", fontWeight = FontWeight.Bold, modifier = Modifier.width(105.dp))
                            Text("Nama Pembina", fontWeight = FontWeight.Bold, modifier = Modifier.width(160.dp))
                            Text("Jadwal", fontWeight = FontWeight.Bold, modifier = Modifier.width(150.dp))
                            Text("Lokasi", fontWeight = FontWeight.Bold, modifier = Modifier.width(130.dp))
                            if (isAdminOrKepsek) {
                                Text("Aksi", fontWeight = FontWeight.Bold, modifier = Modifier.width(96.dp))
                            }
                        }

                        activePembinaList.forEach { item ->
                            val enrolledCount = pesertaList.count {
                                it.cabangEskul.equals(item.cabangEskul, ignoreCase = true)
                            }
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                ),
                                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(item.cabangEskul, modifier = Modifier.width(220.dp), style = MaterialTheme.typography.bodySmall)
                                    Text("$enrolledCount siswa", modifier = Modifier.width(105.dp), style = MaterialTheme.typography.bodySmall)
                                    Text(
                                        "${item.pembinaNamaOrEmail} (${item.kategoriPembina})",
                                        modifier = Modifier.width(160.dp),
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Text(
                                        "${item.hari}, ${item.waktuWib}",
                                        modifier = Modifier.width(150.dp),
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Text(
                                        item.lokasi.ifBlank { "-" },
                                        modifier = Modifier.width(130.dp),
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    if (isAdminOrKepsek) {
                                        Row(modifier = Modifier.width(96.dp)) {
                                            IconButton(
                                                onClick = {
                                                    editingPembinaId = item.id
                                                    pembinaInput = item.pembinaNamaOrEmail
                                                    kategoriPembina = item.kategoriPembina
                                                    cabangPembina = item.cabangEskul
                                                    hariPembina = item.hari
                                                    waktuWib = item.waktuWib
                                                    lokasiPembina = item.lokasi
                                                }
                                            ) {
                                                Icon(Icons.Default.Edit, contentDescription = "Edit Eskul")
                                            }
                                            IconButton(onClick = { onDeletePembina(item) }) {
                                                Icon(
                                                    Icons.Default.Delete,
                                                    contentDescription = "Hapus Eskul",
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

        // =====================================================================
        // 5. TABEL PESERTA ESKUL
        // =====================================================================
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Tabel Peserta Eskul (${pesertaList.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                if (pesertaList.isEmpty()) {
                    Text(
                        text = "Belum ada peserta ekstrakurikuler yang terdaftar.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Nama Siswa", fontWeight = FontWeight.Bold, modifier = Modifier.width(160.dp))
                            Text("Kelas", fontWeight = FontWeight.Bold, modifier = Modifier.width(90.dp))
                            Text("Cabang Eskul", fontWeight = FontWeight.Bold, modifier = Modifier.width(220.dp))
                            Text("Aksi", fontWeight = FontWeight.Bold, modifier = Modifier.width(96.dp))
                        }

                        pesertaList.forEach { peserta ->
                            val canEditOrDeleteThisPeserta = isAdminOrKepsek || (
                                isAppointedPembina &&
                                    peserta.cabangEskul in appointedBranchesForCurrentUser
                                )

                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                ),
                                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(peserta.namaSiswa, modifier = Modifier.width(160.dp), style = MaterialTheme.typography.bodySmall)
                                    Text(peserta.kelas, modifier = Modifier.width(90.dp), style = MaterialTheme.typography.bodySmall)
                                    Text(peserta.cabangEskul, modifier = Modifier.width(220.dp), style = MaterialTheme.typography.bodySmall)
                                    Row(modifier = Modifier.width(96.dp)) {
                                        if (canEditOrDeleteThisPeserta) {
                                            IconButton(
                                                onClick = {
                                                    editingPesertaId = peserta.id
                                                    namaPeserta = peserta.namaSiswa
                                                    kelasPeserta = peserta.kelas
                                                    cabangPeserta = peserta.cabangEskul
                                                }
                                            ) {
                                                Icon(Icons.Default.Edit, contentDescription = "Edit Peserta")
                                            }
                                            IconButton(onClick = { onDeletePeserta(peserta) }) {
                                                Icon(
                                                    Icons.Default.Delete,
                                                    contentDescription = "Hapus Peserta",
                                                    tint = MaterialTheme.colorScheme.error
                                                )
                                            }
                                        } else {
                                            Text(
                                                text = "Lihat saja",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(vertical = 10.dp)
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

        // =====================================================================
        // HASIL DOKUMENTASI & CATATAN KEGIATAN ESKUL (Terbuka untuk Seluruh Warga)
        // =====================================================================
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Dokumentasi & Catatan Kegiatan Eskul (${dokumentasiList.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                if (dokumentasiList.isEmpty()) {
                    Text(
                        text = "Belum ada dokumentasi kegiatan ekstrakurikuler.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    dokumentasiList.forEach { dok ->
                        val bmp = remember(dok.fotoBase64) { decodeBase64ToBitmap(dok.fotoBase64) }
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = dok.cabangEskul,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Siswa / Kelompok: ${dok.namaSiswaAtauKelompok.ifBlank { "-" }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (bmp != null) {
                                    Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = "Foto ${dok.cabangEskul}",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(175.dp)
                                    )
                                }
                                Text(
                                    text = dok.catatanKemajuan,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Text(
                                    text = "Dicatat oleh: ${dok.authorName.ifBlank { "Pembina" }}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
