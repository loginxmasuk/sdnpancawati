package pancawati.sdn.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Class
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import pancawati.sdn.model.ESKUL_CLASSES
import pancawati.sdn.model.MadingItem
import pancawati.sdn.model.RegisteredUser
import pancawati.sdn.model.UserRole
import java.io.ByteArrayOutputStream

private fun decodeMadingBase64(base64Str: String): Bitmap? {
    if (base64Str.isBlank()) return null
    return runCatching {
        val clean = base64Str.substringAfter(",")
        val bytes = Base64.decode(clean, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    }.getOrNull()
}

private fun encodeMadingBitmap(bitmap: Bitmap): String {
    val maxSide = 960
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
    scaled.compress(Bitmap.CompressFormat.JPEG, 80, out)
    return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
}

@Composable
fun MadingSection(
    currentUser: RegisteredUser,
    madingList: List<MadingItem>,
    onSaveMading: (
        existingId: String?,
        kategori: String,
        judul: String,
        nama: String,
        kelas: String,
        isi: String,
        fotoBase64: String,
        namaFileFoto: String
    ) -> Unit,
    onDeleteMading: (MadingItem) -> Unit
) {
    val context = LocalContext.current

    val isAdminUtama = currentUser.role == UserRole.ADMIN_UTAMA
    val isKepalaSekolah = currentUser.role == UserRole.KEPALA_SEKOLAH
    val isWaliKelas = currentUser.role == UserRole.WALI_KELAS
    val isGuruOrStaf = currentUser.role in listOf(UserRole.GURU, UserRole.STAF)
    val isSiswa = currentUser.role == UserRole.SISWA

    val canToggleMadingKelasButton = isAdminUtama || isKepalaSekolah || isWaliKelas
    val canPostMadingSekolah = isAdminUtama || isKepalaSekolah || isWaliKelas || isGuruOrStaf

    var activeTab by remember { mutableStateOf("Mading Kelas") }

    // --- State Mading Kelas ---
    var editingKelasPostId by remember { mutableStateOf<String?>(null) }
    var judulKelas by remember { mutableStateOf("") }
    var namaKelasPost by remember {
        mutableStateOf(if (isSiswa) currentUser.fullName else "")
    }
    var selectedKelas by remember {
        mutableStateOf(
            if (isSiswa || isWaliKelas) {
                currentUser.kelas.ifBlank { ESKUL_CLASSES.first() }
            } else {
                ESKUL_CLASSES.first()
            }
        )
    }
    var isiKelas by remember { mutableStateOf("") }
    var fotoKelasBase64 by remember { mutableStateOf("") }
    var fotoKelasName by remember { mutableStateOf("") }
    var fotoKelasError by remember { mutableStateOf<String?>(null) }
    var showKelasPickerDialog by remember { mutableStateOf(false) }

    // --- State Mading Sekolah ---
    var editingSekolahPostId by remember { mutableStateOf<String?>(null) }
    var judulSekolah by remember { mutableStateOf("") }
    var namaSekolahPost by remember {
        mutableStateOf(if (isAdminUtama) "" else currentUser.fullName)
    }
    var isiSekolah by remember { mutableStateOf("") }
    var fotoSekolahBase64 by remember { mutableStateOf("") }
    var fotoSekolahName by remember { mutableStateOf("") }
    var fotoSekolahError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(currentUser) {
        if (editingKelasPostId == null) {
            namaKelasPost = if (isSiswa) currentUser.fullName else ""
            if (isSiswa || isWaliKelas) {
                selectedKelas = currentUser.kelas.ifBlank { ESKUL_CLASSES.first() }
            }
        }
        if (editingSekolahPostId == null) {
            namaSekolahPost = if (isAdminUtama) "" else currentUser.fullName
        }
    }

    val kelasGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        val name = uri.lastPathSegment.orEmpty().substringAfterLast("/")
        runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val bmp = BitmapFactory.decodeStream(stream)
                if (bmp != null) {
                    fotoKelasBase64 = encodeMadingBitmap(bmp)
                    fotoKelasName = name.ifBlank { "mading_kelas.jpg" }
                    fotoKelasError = null
                } else {
                    fotoKelasError = "Gagal memuat foto dari perangkat."
                }
            }
        }.onFailure {
            fotoKelasError = "Gagal membaca file foto."
        }
    }

    val kelasCameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap: Bitmap? ->
        if (bitmap != null) {
            fotoKelasBase64 = encodeMadingBitmap(bitmap)
            fotoKelasName = "kamera_mading_kelas_${System.currentTimeMillis()}.jpg"
            fotoKelasError = null
        } else {
            fotoKelasError = "Pengambilan foto kamera dibatalkan."
        }
    }

    val sekolahGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        val name = uri.lastPathSegment.orEmpty().substringAfterLast("/")
        runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val bmp = BitmapFactory.decodeStream(stream)
                if (bmp != null) {
                    fotoSekolahBase64 = encodeMadingBitmap(bmp)
                    fotoSekolahName = name.ifBlank { "mading_sekolah.jpg" }
                    fotoSekolahError = null
                } else {
                    fotoSekolahError = "Gagal memuat foto dari perangkat."
                }
            }
        }.onFailure {
            fotoSekolahError = "Gagal membaca file foto."
        }
    }

    val sekolahCameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap: Bitmap? ->
        if (bitmap != null) {
            fotoSekolahBase64 = encodeMadingBitmap(bitmap)
            fotoSekolahName = "kamera_mading_sekolah_${System.currentTimeMillis()}.jpg"
            fotoSekolahError = null
        } else {
            fotoSekolahError = "Pengambilan foto kamera dibatalkan."
        }
    }

    if (showKelasPickerDialog) {
        AlertDialog(
            onDismissRequest = { showKelasPickerDialog = false },
            title = { Text("Pilih Kelas") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    ESKUL_CLASSES.forEach { kelasOption ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedKelas = kelasOption
                                    showKelasPickerDialog = false
                                }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selectedKelas == kelasOption,
                                onClick = {
                                    selectedKelas = kelasOption
                                    showKelasPickerDialog = false
                                }
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(kelasOption)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showKelasPickerDialog = false }) {
                    Text("Tutup")
                }
            }
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Navigasi Tab Mading Kelas & Mading Sekolah
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (canToggleMadingKelasButton) {
                Button(
                    onClick = { activeTab = "Mading Kelas" },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (activeTab == "Mading Kelas") {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        contentColor = if (activeTab == "Mading Kelas") {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    ),
                    border = if (activeTab != "Mading Kelas") {
                        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    } else {
                        null
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Class, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Mading Kelas")
                }
            } else {
                Surface(
                    color = if (activeTab == "Mading Kelas") {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    contentColor = if (activeTab == "Mading Kelas") {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .weight(1f)
                        .clickable { activeTab = "Mading Kelas" }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Default.Class, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Mading Kelas", fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            OutlinedButton(
                onClick = { activeTab = "Mading Sekolah" },
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = if (activeTab == "Mading Sekolah") {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    contentColor = if (activeTab == "Mading Sekolah") {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                ),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.AccountBalance, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Mading Sekolah")
            }
        }

        if (activeTab == "Mading Kelas") {
            val isKelasLocked = isSiswa || isWaliKelas
            val isNamaKelasLocked = isSiswa
            val effectiveKelasFilter = if (isSiswa || isWaliKelas) {
                currentUser.kelas.ifBlank { selectedKelas }
            } else {
                ""
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F1FB))
            ) {
                Text(
                    text = if (isSiswa) {
                        "Mading Kelas hanya dapat disimpan dan dilihat oleh siswa sesuai kelasnya (${effectiveKelasFilter.ifBlank { "Kelas Anda" }})."
                    } else if (isWaliKelas) {
                        "Wali Kelas dapat memposting, mengedit, menghapus, dan melihat Mading Kelas sesuai kelasnya (${effectiveKelasFilter.ifBlank { "Kelas Anda" }})."
                    } else {
                        "Mading Kelas dapat dikelola penuh oleh Admin Utama dan Kepala Sekolah serta dilihat sesuai akses masing-masing."
                    },
                    modifier = Modifier.padding(12.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF1D4ED8)
                )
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
                        text = "Form Mading Kelas",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    OutlinedTextField(
                        value = judulKelas,
                        onValueChange = { judulKelas = it },
                        label = { Text("Judul Kegiatan / Karya Kelas") },
                        placeholder = { Text("Contoh: Karya Gambar Kelas") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = if (isNamaKelasLocked) currentUser.fullName else namaKelasPost,
                        onValueChange = { if (!isNamaKelasLocked) namaKelasPost = it },
                        enabled = !isNamaKelasLocked,
                        label = { Text("Nama") },
                        placeholder = { Text("Nama pembuat / siswa / pembina") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Text("Kelas", style = MaterialTheme.typography.labelLarge)
                    if (isKelasLocked) {
                        OutlinedTextField(
                            value = effectiveKelasFilter,
                            onValueChange = {},
                            readOnly = true,
                            enabled = false,
                            label = { Text("Kelas Terkunci") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                    } else {
                        OutlinedButton(
                            onClick = { showKelasPickerDialog = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(selectedKelas)
                                Text("▼")
                            }
                        }
                    }

                    OutlinedTextField(
                        value = isiKelas,
                        onValueChange = { isiKelas = it },
                        label = { Text("Keterangan / Catatan Karya Kelas") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2
                    )

                    Text("Pilih Foto", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { kelasGalleryLauncher.launch("image/*") },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Pilih File")
                        }
                        OutlinedButton(
                            onClick = { kelasCameraLauncher.launch(null) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Kamera")
                        }
                    }

                    Text(
                        text = if (fotoKelasName.isBlank()) "Tidak ada file foto dipilih" else "File: $fotoKelasName",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (fotoKelasError != null) {
                        Text(
                            text = fotoKelasError.orEmpty(),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    val kelasPreviewBmp = remember(fotoKelasBase64) { decodeMadingBase64(fotoKelasBase64) }
                    if (kelasPreviewBmp != null) {
                        Image(
                            bitmap = kelasPreviewBmp.asImageBitmap(),
                            contentDescription = "Pratinjau Foto Mading Kelas",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp)
                        )
                        TextButton(
                            onClick = {
                                fotoKelasBase64 = ""
                                fotoKelasName = ""
                            }
                        ) {
                            Text("Hapus Foto")
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                val finalNama = if (isNamaKelasLocked) {
                                    currentUser.fullName
                                } else {
                                    namaKelasPost.trim().ifBlank { currentUser.fullName }
                                }
                                val finalKelas = if (isKelasLocked) {
                                    effectiveKelasFilter
                                } else {
                                    selectedKelas
                                }
                                onSaveMading(
                                    editingKelasPostId,
                                    "Mading Kelas",
                                    judulKelas.trim(),
                                    finalNama,
                                    finalKelas,
                                    isiKelas.trim(),
                                    fotoKelasBase64,
                                    fotoKelasName
                                )
                                editingKelasPostId = null
                                judulKelas = ""
                                if (!isNamaKelasLocked) namaKelasPost = ""
                                isiKelas = ""
                                fotoKelasBase64 = ""
                                fotoKelasName = ""
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                if (editingKelasPostId == null) "Simpan ke Mading Kelas"
                                else "Perbarui Mading Kelas"
                            )
                        }
                        if (editingKelasPostId != null) {
                            OutlinedButton(
                                onClick = {
                                    editingKelasPostId = null
                                    judulKelas = ""
                                    if (!isNamaKelasLocked) namaKelasPost = ""
                                    isiKelas = ""
                                    fotoKelasBase64 = ""
                                    fotoKelasName = ""
                                }
                            ) {
                                Text("Batal")
                            }
                        }
                    }
                }
            }

            val visibleKelasPosts = remember(madingList, currentUser, effectiveKelasFilter) {
                madingList
                    .filter { it.kategori.equals("Mading Kelas", ignoreCase = true) }
                    .filter { item ->
                        if (isAdminUtama || isKepalaSekolah) {
                            true
                        } else {
                            effectiveKelasFilter.isBlank() ||
                                item.kelas.equals(effectiveKelasFilter, ignoreCase = true)
                        }
                    }
                    .sortedByDescending { it.createdAt }
            }

            visibleKelasPosts.forEach { post ->
                val isOwnPost = post.authorUid == currentUser.uid ||
                    post.karyaOleh.equals(currentUser.fullName, ignoreCase = true)
                val isSameClassAsWali = isWaliKelas &&
                    post.kelas.equals(effectiveKelasFilter, ignoreCase = true)
                val canEditOrDeleteKelasPost = isAdminUtama || isKepalaSekolah ||
                    (isWaliKelas && (isOwnPost || isSameClassAsWali))

                val bmp = remember(post.fotoBase64) { decodeMadingBase64(post.fotoBase64) }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = post.judul,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(210.dp)
                            )
                        }
                        Text(
                            text = post.judul,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(
                            color = Color(0xFFDCE8FA),
                            shape = MaterialTheme.shapes.small
                        ) {
                            Text(
                                text = post.kelas.ifBlank { "Kelas" },
                                color = Color(0xFF1E40AF),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        if (post.isi.isNotBlank()) {
                            Text(post.isi, style = MaterialTheme.typography.bodyMedium)
                        }
                        Text(
                            text = "Oleh: ${post.karyaOleh.ifBlank { "-" }} • ${post.tanggalLabel}, ${post.waktuLabel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (canEditOrDeleteKelasPost) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        editingKelasPostId = post.id
                                        judulKelas = post.judul
                                        namaKelasPost = post.karyaOleh
                                        selectedKelas = post.kelas.ifBlank { ESKUL_CLASSES.first() }
                                        isiKelas = post.isi
                                        fotoKelasBase64 = post.fotoBase64
                                        fotoKelasName = post.namaFileFoto
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Edit")
                                }
                                OutlinedButton(
                                    onClick = { onDeleteMading(post) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text("Hapus", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // =================================================================
            // MADING SEKOLAH
            // =================================================================
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F1FB))
            ) {
                Text(
                    text = "Mading Sekolah dapat dilihat seluruh warga sekolah. Admin Utama memiliki kontrol penuh; Kepala Sekolah dapat membuat, mengedit postingan sendiri, dan menghapus; Wali Kelas, Guru, dan Staf dapat mengelola postingan sendiri; Siswa hanya dapat melihat.",
                    modifier = Modifier.padding(12.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF1D4ED8)
                )
            }

            if (canPostMadingSekolah) {
                val isNamaSekolahLocked = !isAdminUtama
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Form Mading Sekolah",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )

                        OutlinedTextField(
                            value = judulSekolah,
                            onValueChange = { judulSekolah = it },
                            label = { Text("Judul Kegiatan / Pengumuman Mading Sekolah") },
                            placeholder = { Text("Contoh: Upacara Bendera & Prestasi") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )

                        OutlinedTextField(
                            value = if (isNamaSekolahLocked) currentUser.fullName else namaSekolahPost,
                            onValueChange = { if (!isNamaSekolahLocked) namaSekolahPost = it },
                            enabled = !isNamaSekolahLocked,
                            label = { Text("Nama") },
                            placeholder = { Text("Nama pembuat / pengumuman") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )

                        OutlinedTextField(
                            value = isiSekolah,
                            onValueChange = { isiSekolah = it },
                            label = { Text("Isi Pengumuman / Informasi Mading Sekolah") },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 2
                        )

                        Text("Pilih Foto", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { sekolahGalleryLauncher.launch("image/*") },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Pilih File")
                            }
                            OutlinedButton(
                                onClick = { sekolahCameraLauncher.launch(null) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Kamera")
                            }
                        }

                        Text(
                            text = if (fotoSekolahName.isBlank()) "Tidak ada file foto dipilih" else "File: $fotoSekolahName",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (fotoSekolahError != null) {
                            Text(
                                text = fotoSekolahError.orEmpty(),
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }

                        val sekolahPreviewBmp = remember(fotoSekolahBase64) { decodeMadingBase64(fotoSekolahBase64) }
                        if (sekolahPreviewBmp != null) {
                            Image(
                                bitmap = sekolahPreviewBmp.asImageBitmap(),
                                contentDescription = "Pratinjau Foto Mading Sekolah",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(180.dp)
                            )
                            TextButton(
                                onClick = {
                                    fotoSekolahBase64 = ""
                                    fotoSekolahName = ""
                                }
                            ) {
                                Text("Hapus Foto")
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    val finalNama = if (isNamaSekolahLocked) {
                                        currentUser.fullName
                                    } else {
                                        namaSekolahPost.trim().ifBlank { currentUser.fullName }
                                    }
                                    onSaveMading(
                                        editingSekolahPostId,
                                        "Mading Sekolah",
                                        judulSekolah.trim(),
                                        finalNama,
                                        "",
                                        isiSekolah.trim(),
                                        fotoSekolahBase64,
                                        fotoSekolahName
                                    )
                                    editingSekolahPostId = null
                                    judulSekolah = ""
                                    if (!isNamaSekolahLocked) namaSekolahPost = ""
                                    isiSekolah = ""
                                    fotoSekolahBase64 = ""
                                    fotoSekolahName = ""
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF0F766E),
                                    contentColor = Color.White
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    if (editingSekolahPostId == null) "Simpan ke Mading Sekolah"
                                    else "Perbarui Mading Sekolah"
                                )
                            }
                            if (editingSekolahPostId != null) {
                                OutlinedButton(
                                    onClick = {
                                        editingSekolahPostId = null
                                        judulSekolah = ""
                                        if (!isNamaSekolahLocked) namaSekolahPost = ""
                                        isiSekolah = ""
                                        fotoSekolahBase64 = ""
                                        fotoSekolahName = ""
                                    }
                                ) {
                                    Text("Batal")
                                }
                            }
                        }
                    }
                }
            }

            val sekolahPosts = remember(madingList) {
                madingList
                    .filter { it.kategori.equals("Mading Sekolah", ignoreCase = true) }
                    .sortedByDescending { it.createdAt }
            }

            sekolahPosts.forEach { post ->
                val isOwnPost = post.authorUid == currentUser.uid ||
                    post.karyaOleh.equals(currentUser.fullName, ignoreCase = true)
                val canEditSekolahPost = isAdminUtama ||
                    ((isKepalaSekolah || isWaliKelas || isGuruOrStaf) && isOwnPost)
                val canDeleteSekolahPost = isAdminUtama || isKepalaSekolah ||
                    ((isWaliKelas || isGuruOrStaf) && isOwnPost)

                val bmp = remember(post.fotoBase64) { decodeMadingBase64(post.fotoBase64) }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = post.judul,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(210.dp)
                            )
                        }
                        Text(
                            text = post.judul,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(
                            color = Color(0xFFD1FAE5),
                            shape = MaterialTheme.shapes.small
                        ) {
                            Text(
                                text = "Mading Sekolah",
                                color = Color(0xFF065F46),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        if (post.isi.isNotBlank()) {
                            Text(post.isi, style = MaterialTheme.typography.bodyMedium)
                        }
                        Text(
                            text = "Oleh: ${post.karyaOleh.ifBlank { "-" }} • ${post.tanggalLabel}, ${post.waktuLabel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (canEditSekolahPost || canDeleteSekolahPost) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (canEditSekolahPost) {
                                    OutlinedButton(
                                        onClick = {
                                            editingSekolahPostId = post.id
                                            judulSekolah = post.judul
                                            namaSekolahPost = post.karyaOleh
                                            isiSekolah = post.isi
                                            fotoSekolahBase64 = post.fotoBase64
                                            fotoSekolahName = post.namaFileFoto
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Edit")
                                    }
                                }
                                if (canDeleteSekolahPost) {
                                    OutlinedButton(
                                        onClick = { onDeleteMading(post) },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            Icons.Default.Delete,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text("Hapus", color = MaterialTheme.colorScheme.error)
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
