package pancawati.sdn.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import pancawati.sdn.model.AttendanceStatus
import pancawati.sdn.model.RegisteredUser
import pancawati.sdn.model.UserRole
import pancawati.sdn.model.WargaPiketItem
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private val WIB_TIME_ZONE: TimeZone = TimeZone.getTimeZone("Asia/Jakarta")

private val PIKET_DAYS: List<String> = listOf(
    "Senin",
    "Selasa",
    "Rabu",
    "Kamis",
    "Jumat",
    "Sabtu",
    "Minggu"
)

private val PIKET_CLASSES: List<String> = listOf(
    "Kelas 1",
    "Kelas 2",
    "Kelas 3",
    "Kelas 4",
    "Kelas 5",
    "Kelas 6"
)

private val JAM_PIKET_OPTIONS: List<String> = listOf(
    "06:30 - 07:15 WIB",
    "07:15 - 08:00 WIB",
    "09:30 - 10:00 WIB",
    "12:30 - 13:15 WIB"
)

private val AREA_PIKET_OPTIONS: List<String> = listOf(
    "Ruang Kelas",
    "Halaman",
    "Perpustakaan",
    "Toilet Kantor Sekolah"
)

fun currentAttendanceCycleKeyWib(nowMillis: Long = System.currentTimeMillis()): String {
    val cal = Calendar.getInstance(WIB_TIME_ZONE).apply {
        timeInMillis = nowMillis
        if (get(Calendar.HOUR_OF_DAY) < 6) {
            add(Calendar.DAY_OF_YEAR, -1)
        }
    }
    val formatter = SimpleDateFormat("yyyy-MM-dd", Locale("id", "ID")).apply {
        timeZone = WIB_TIME_ZONE
    }
    return formatter.format(cal.time)
}

fun formatTanggalWib(nowMillis: Long = System.currentTimeMillis()): String {
    val formatter = SimpleDateFormat("dd/MM/yyyy", Locale("id", "ID")).apply {
        timeZone = WIB_TIME_ZONE
    }
    return formatter.format(Date(nowMillis))
}

fun formatJamMasukWib(nowMillis: Long = System.currentTimeMillis()): String {
    val formatter = SimpleDateFormat("HH:mm 'WIB'", Locale("id", "ID")).apply {
        timeZone = WIB_TIME_ZONE
    }
    return formatter.format(Date(nowMillis))
}

@Composable
fun WargaPiketSection(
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
    var hari by remember { mutableStateOf(PIKET_DAYS.first()) }
    var namaPetugas by remember { mutableStateOf("") }
    var kategoriJabatan by remember { mutableStateOf("Siswa") }
    var kelas by remember {
        mutableStateOf(
            if (isWaliKelas) currentUser.kelas.ifBlank { PIKET_CLASSES.first() }
            else PIKET_CLASSES.first()
        )
    }
    var jabatan by remember { mutableStateOf("") }
    var jamPiket by remember { mutableStateOf(JAM_PIKET_OPTIONS.first()) }
    var areaPiket by remember { mutableStateOf(AREA_PIKET_OPTIONS.first()) }
    var tugasPiket by remember { mutableStateOf("") }
    var syncStatus by remember { mutableStateOf(AttendanceStatus.HADIR) }

    var filterHari by remember { mutableStateOf("Semua") }
    var searchQuery by remember { mutableStateOf("") }

    val cycleKey = remember { currentAttendanceCycleKeyWib() }
    val tanggalLabel = remember { formatTanggalWib() }
    val jamLabel = remember { formatJamMasukWib() }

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

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                    text = "Siklus Absensi WIB: $cycleKey ($tanggalLabel • $jamLabel)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
                        PIKET_DAYS.take(4).forEach { h ->
                            FilterChip(
                                selected = hari == h,
                                onClick = { hari = h },
                                label = { Text(h) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PIKET_DAYS.drop(4).forEach { h ->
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
                            PIKET_CLASSES.take(3).forEach { kls ->
                                FilterChip(
                                    selected = kelas == kls,
                                    onClick = { kelas = kls },
                                    label = { Text(kls) }
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            PIKET_CLASSES.drop(3).forEach { kls ->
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
                        text = "Sinkronisasi Petugas Piket ke Absensi ($cycleKey)",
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
}
