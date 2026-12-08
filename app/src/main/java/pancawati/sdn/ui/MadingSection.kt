package pancawati.sdn.ui

import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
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
import androidx.compose.runtime.Composable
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
import pancawati.sdn.model.MadingItem
import pancawati.sdn.model.RegisteredUser
import pancawati.sdn.model.UserRole
import java.io.ByteArrayOutputStream

private val MADING_CATEGORIES: List<String> = listOf(
    "Mading Kelas",
    "Mading Sekolah"
)

private val MADING_CLASSES: List<String> = listOf(
    "Kelas 1",
    "Kelas 2",
    "Kelas 3",
    "Kelas 4",
    "Kelas 5",
    "Kelas 6"
)

private fun decodeBase64ToBitmap(base64Str: String) = try {
    val clean = base64Str.substringAfter(",")
    val bytes = Base64.decode(clean, Base64.DEFAULT)
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
} catch (_: Exception) {
    null
}

private fun encodeUriToBase64Jpeg(
    context: android.content.Context,
    uri: Uri,
    maxBytes: Int = 650_000
): Pair<String, String> {
    val resolver = context.contentResolver
    val fileName = resolver.query(uri, null, null, null, null)?.use { cursor ->
        val nameIdx = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
        if (nameIdx >= 0 && cursor.moveToFirst()) cursor.getString(nameIdx) else null
    } ?: "mading_foto.jpg"

    val rawBytes = resolver.openInputStream(uri)?.use { it.readBytes() } ?: ByteArray(0)
    if (rawBytes.isEmpty()) return "" to fileName

    val originalBitmap = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size)
        ?: return Base64.encodeToString(rawBytes, Base64.NO_WRAP) to fileName

    var quality = 80
    val out = ByteArrayOutputStream()
    originalBitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, quality, out)
    while (out.size() > maxBytes && quality > 25) {
        out.reset()
        quality -= 15
        originalBitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, quality, out)
    }
    return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP) to fileName
}

@Composable
fun MadingSection(
    currentUser: RegisteredUser,
    madingList: List<MadingItem>,
    onSaveMading: (String?, String, String, String, String, String, String, String) -> Unit,
    onDeleteMading: (MadingItem) -> Unit
) {
    val context = LocalContext.current
    val canPostSchoolMading = currentUser.role != UserRole.SISWA

    var editingId by remember { mutableStateOf<String?>(null) }
    var kategori by remember { mutableStateOf("Mading Kelas") }
    var judul by remember { mutableStateOf("") }
    var karyaOleh by remember {
        mutableStateOf(currentUser.fullName.ifBlank { currentUser.username })
    }
    var kelas by remember {
        mutableStateOf(currentUser.kelas.ifBlank { MADING_CLASSES.first() })
    }
    var isi by remember { mutableStateOf("") }
    var fotoBase64 by remember { mutableStateOf("") }
    var namaFileFoto by remember { mutableStateOf("") }

    var filterKategori by remember { mutableStateOf("Semua") }
    var filterKelas by remember { mutableStateOf("Semua") }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            val (encoded, fileName) = encodeUriToBase64Jpeg(context, uri)
            if (encoded.isNotBlank()) {
                fotoBase64 = encoded
                namaFileFoto = fileName
            }
        }
    }

    val filteredMading = remember(madingList, filterKategori, filterKelas) {
        madingList.filter { item ->
            val matchKat = filterKategori == "Semua" ||
                item.kategori.equals(filterKategori, ignoreCase = true)
            val matchKelas = filterKelas == "Semua" ||
                item.kelas.equals(filterKelas, ignoreCase = true)
            matchKat && matchKelas
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (editingId == null) "Publikasi Mading" else "Edit Mading",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                Text("Kategori Mading", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MADING_CATEGORIES.forEach { kat ->
                        val enabledKat = kat == "Mading Kelas" || canPostSchoolMading
                        FilterChip(
                            selected = kategori == kat,
                            onClick = { if (enabledKat) kategori = kat },
                            enabled = enabledKat,
                            label = { Text(kat) }
                        )
                    }
                }

                if (kategori == "Mading Kelas") {
                    Text("Pilihan Kelas Cepat", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        MADING_CLASSES.take(3).forEach { kls ->
                            FilterChip(
                                selected = kelas == kls,
                                onClick = { kelas = kls },
                                label = { Text(kls) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        MADING_CLASSES.drop(3).forEach { kls ->
                            FilterChip(
                                selected = kelas == kls,
                                onClick = { kelas = kls },
                                label = { Text(kls) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = kelas,
                        onValueChange = { kelas = it },
                        label = { Text("Kelas") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }

                OutlinedTextField(
                    value = judul,
                    onValueChange = { judul = it },
                    label = { Text("Judul Karya / Informasi") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = karyaOleh,
                    onValueChange = { karyaOleh = it },
                    label = { Text("Karya / Disusun Oleh") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = isi,
                    onValueChange = { isi = it },
                    label = { Text("Isi Mading") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(onClick = { imagePickerLauncher.launch("image/*") }) {
                        Text(if (fotoBase64.isBlank()) "Pilih Foto Mading" else "Ganti Foto")
                    }
                    if (fotoBase64.isNotBlank()) {
                        OutlinedButton(
                            onClick = {
                                fotoBase64 = ""
                                namaFileFoto = ""
                            }
                        ) {
                            Text("Hapus Foto")
                        }
                    }
                }

                if (namaFileFoto.isNotBlank()) {
                    Text(
                        text = "File terpilih: $namaFileFoto",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                val previewBitmap = remember(fotoBase64) {
                    if (fotoBase64.isNotBlank()) decodeBase64ToBitmap(fotoBase64) else null
                }
                if (previewBitmap != null) {
                    Image(
                        bitmap = previewBitmap,
                        contentDescription = "Pratinjau Foto Mading",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp),
                        contentScale = ContentScale.Crop
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            val finalKategori = if (kategori == "Mading Sekolah" && !canPostSchoolMading) {
                                "Mading Kelas"
                            } else {
                                kategori
                            }
                            onSaveMading(
                                editingId,
                                finalKategori,
                                judul,
                                karyaOleh,
                                if (finalKategori == "Mading Kelas") kelas else "",
                                isi,
                                fotoBase64,
                                namaFileFoto
                            )
                            editingId = null
                            judul = ""
                            isi = ""
                            fotoBase64 = ""
                            namaFileFoto = ""
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (editingId == null) "Publikasikan Mading" else "Perbarui Mading")
                    }
                    if (editingId != null) {
                        OutlinedButton(
                            onClick = {
                                editingId = null
                                judul = ""
                                isi = ""
                                fotoBase64 = ""
                                namaFileFoto = ""
                            }
                        ) {
                            Text("Batal")
                        }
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
                    text = "Filter Mading (${filteredMading.size}/${madingList.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Semua", "Mading Kelas", "Mading Sekolah").forEach { fk ->
                        FilterChip(
                            selected = filterKategori == fk,
                            onClick = { filterKategori = fk },
                            label = { Text(fk) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (listOf("Semua") + MADING_CLASSES.take(3)).forEach { fcl ->
                        FilterChip(
                            selected = filterKelas == fcl,
                            onClick = { filterKelas = fcl },
                            label = { Text(fcl) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MADING_CLASSES.drop(3).forEach { fcl ->
                        FilterChip(
                            selected = filterKelas == fcl,
                            onClick = { filterKelas = fcl },
                            label = { Text(fcl) }
                        )
                    }
                }
            }
        }

        filteredMading.forEach { item ->
            val canManage = currentUser.role in listOf(UserRole.ADMIN_UTAMA, UserRole.KEPALA_SEKOLAH) ||
                item.authorUid == currentUser.uid
            val itemBitmap = remember(item.fotoBase64) {
                if (item.fotoBase64.isNotBlank()) decodeBase64ToBitmap(item.fotoBase64) else null
            }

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
                                text = item.judul,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${item.kategori}${if (item.kelas.isNotBlank()) " • ${item.kelas}" else ""} • Oleh: ${item.karyaOleh.ifBlank { "-" }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (item.tanggalLabel.isNotBlank() || item.waktuLabel.isNotBlank()) {
                                Text(
                                    text = "${item.tanggalLabel} ${item.waktuLabel}".trim(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (canManage) {
                            Row {
                                IconButton(
                                    onClick = {
                                        editingId = item.id
                                        kategori = item.kategori.ifBlank { "Mading Kelas" }
                                        judul = item.judul
                                        karyaOleh = item.karyaOleh
                                        kelas = item.kelas.ifBlank { MADING_CLASSES.first() }
                                        isi = item.isi
                                        fotoBase64 = item.fotoBase64
                                        namaFileFoto = item.namaFileFoto
                                    }
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit Mading")
                                }
                                IconButton(onClick = { onDeleteMading(item) }) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = "Hapus Mading",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }

                    if (itemBitmap != null) {
                        Image(
                            bitmap = itemBitmap,
                            contentDescription = item.judul,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp),
                            contentScale = ContentScale.Crop
                        )
                    }

                    Text(
                        text = item.isi,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
    }
}
