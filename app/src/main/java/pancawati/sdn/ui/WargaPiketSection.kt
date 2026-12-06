package pancawati.sdn.ui

import android.content.Context
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import pancawati.sdn.currentAttendanceCycleKeyWib
import pancawati.sdn.formatJamMasukWib
import pancawati.sdn.formatTanggalWib
import pancawati.sdn.model.AbsensiItem
import pancawati.sdn.model.AttendanceStatus
import pancawati.sdn.model.RegisteredUser
import pancawati.sdn.model.UserRole
import pancawati.sdn.model.WargaPiketItem

private val CardRadius = RoundedCornerShape(16.dp)
private val FieldRadius = RoundedCornerShape(12.dp)
private val BadgeRadius = RoundedCornerShape(999.dp)

data class WargaPiketRowUi(
    val item: WargaPiketItem,
    val resolvedName: String,
    val resolvedCategory: String,
    val resolvedClass: String,
    val lastAttendanceLabel: String,
    val canEditOrDelete: Boolean
)

fun printWargaPiketRekapHtml(
    context: Context,
    actor: RegisteredUser,
    rows: List<WargaPiketRowUi>
) {
    val rowsHtml = rows.mapIndexed { idx, row ->
        """
        <tr>
            <td>${idx + 1}</td>
            <td>${row.resolvedName}</td>
            <td>${row.resolvedCategory}</td>
            <td>${row.resolvedClass}</td>
            <td>${row.item.hari}</td>
            <td>${row.item.tugasPiket}</td>
            <td>${row.lastAttendanceLabel}</td>
        </tr>
        """.trimIndent()
    }.joinToString("\n")

    val html = """
        <!DOCTYPE html>
        <html>
        <head>
            <meta charset="utf-8" />
            <style>
                body { font-family: sans-serif; padding: 16px; color: #181C20; }
                h2 { margin: 0 0 4px 0; color: #0D5C9E; }
                p { margin: 2px 0 12px 0; font-size: 12px; color: #444; }
                table { width: 100%; border-collapse: collapse; font-size: 12px; }
                th, td { border: 1px solid #C4C9D2; padding: 6px 8px; text-align: left; }
                th { background-color: #EAF1F6; }
            </style>
        </head>
        <body>
            <h2>REKAP WARGA & JADWAL PIKET — SDN PANCAWATI</h2>
            <p>Dicetak oleh: ${actor.fullName} (${actor.role.label}) • Waktu: ${formatTanggalWib()} ${formatJamMasukWib()} • Total: ${rows.size} data</p>
            <table>
                <thead>
                    <tr>
                        <th>No</th>
                        <th>Nama</th>
                        <th>Kategori Jabatan</th>
                        <th>Kelas</th>
                        <th>Hari Piket</th>
                        <th>Tugas Piket</th>
                        <th>Absensi Terakhir</th>
                    </tr>
                </thead>
                <tbody>
                    $rowsHtml
                </tbody>
            </table>
        </body>
        </html>
    """.trimIndent()

    val webView = WebView(context)
    webView.webViewClient = object : WebViewClient() {
        override fun onPageFinished(view: WebView?, url: String?) {
            val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
            val jobName = "Rekap_Warga_Piket_SDN_Pancawati_${currentAttendanceCycleKeyWib()}"
            val adapter = view?.createPrintDocumentAdapter(jobName) ?: return
            printManager?.print(jobName, adapter, PrintAttributes.Builder().build())
        }
    }
    webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
}

@Composable
fun WargaPiketModuleSection(
    currentUser: RegisteredUser,
    directoryUsers: List<RegisteredUser>,
    wargaPiketList: List<WargaPiketItem>,
    absensiList: List<AbsensiItem>,
    onSaveWargaPiket: (
        existingId: String?,
        namaLengkap: String,
        kategoriJabatan: String,
        kelas: String,
        hariPiket: String,
        tugasPiket: String,
        targetUid: String
    ) -> Unit,
    onDeleteWargaPiket: (item: WargaPiketItem) -> Unit,
    onSyncAbsensiAndPiket: (
        targetRows: List<WargaPiketRowUi>,
        status: AttendanceStatus
    ) -> Unit
) {
    val context = LocalContext.current

    val isFullControl = currentUser.role in listOf(UserRole.ADMIN_UTAMA, UserRole.KEPALA_SEKOLAH)
    val isWaliKelas = currentUser.role == UserRole.WALI_KELAS
    val isSiswa = currentUser.role == UserRole.SISWA
    val canShowForm = isFullControl || isWaliKelas

    val kategoriFormOptions = remember(isFullControl) {
        if (isFullControl) {
            listOf("Siswa", "Wali Kelas", "Guru Mata Pelajaran", "Staf / Tendik", "Kepala Sekolah")
        } else {
            listOf("Siswa")
        }
    }
    val kategoriFilterOptions = remember {
        listOf("Semua Kategori", "Siswa", "Wali Kelas", "Guru Mata Pelajaran", "Staf / Tendik", "Kepala Sekolah")
    }
    val kelasFormOptions = remember(isFullControl, currentUser.kelas) {
        if (isFullControl) {
            listOf("Kelas 1", "Kelas 2", "Kelas 3", "Kelas 4", "Kelas 5", "Kelas 6", "Staf / Umum")
        } else {
            listOf(currentUser.kelas.ifBlank { "Kelas 1" })
        }
    }
    val kelasFilterOptions = remember {
        listOf("Semua Kelas", "Kelas 1", "Kelas 2", "Kelas 3", "Kelas 4", "Kelas 5", "Kelas 6", "Staf / Umum")
    }
    val hariOptions = remember {
        listOf("Senin", "Selasa", "Rabu", "Kamis", "Jum'at", "Sabtu")
    }
    val hariFilterOptions = remember {
        listOf("Semua Hari", "Senin", "Selasa", "Rabu", "Kamis", "Jum'at", "Sabtu")
    }

    val waliStudents = remember(directoryUsers, currentUser) {
        if (!isWaliKelas || currentUser.kelas.isBlank()) {
            emptyList()
        } else {
            directoryUsers.filter { u ->
                u.isActive &&
                    u.role == UserRole.SISWA &&
                    u.kelas.equals(currentUser.kelas, ignoreCase = true)
            }
        }
    }

    var editingId by remember { mutableStateOf<String?>(null) }
    var editingTargetUid by remember { mutableStateOf("") }
    var formNama by remember { mutableStateOf("") }
    var formKategori by remember(kategoriFormOptions) {
        mutableStateOf(kategoriFormOptions.first())
    }
    var formKelas by remember(kelasFormOptions) {
        mutableStateOf(kelasFormOptions.first())
    }
    var formHari by remember { mutableStateOf("Senin") }
    var formTugas by remember { mutableStateOf("") }

    var filterQuery by remember { mutableStateOf("") }
    var filterKategori by remember { mutableStateOf("Semua Kategori") }
    var filterKelas by remember(currentUser, isSiswa) {
        mutableStateOf(
            if (isSiswa && currentUser.kelas.isNotBlank()) currentUser.kelas else "Semua Kelas"
        )
    }
    var filterHari by remember { mutableStateOf("Semua Hari") }

    fun resetFormState() {
        editingId = null
        editingTargetUid = ""
        formNama = ""
        formKategori = kategoriFormOptions.first()
        formKelas = kelasFormOptions.first()
        formHari = "Senin"
        formTugas = ""
    }

    fun startEditItem(item: WargaPiketItem) {
        editingId = item.id
        editingTargetUid = item.targetUid
        formNama = item.namaPetugas
        formKategori = item.kategoriJabatan.ifBlank {
            item.jabatan.ifBlank { "Siswa" }
        }
        formKelas = if (isWaliKelas) {
            currentUser.kelas.ifBlank { item.kelas }
        } else {
            item.kelas.ifBlank { "Kelas 1" }
        }
        formHari = item.hari.ifBlank { "Senin" }
        formTugas = item.tugasPiket
    }

    val allEnrichedRows by remember(wargaPiketList, absensiList, directoryUsers, currentUser, waliStudents) {
        derivedStateOf {
            val studentUidSet = waliStudents.map { it.uid }.toSet()
            val studentNameSet = waliStudents.map { it.fullName.trim().lowercase() }.toSet()
            val waliClassNorm = currentUser.kelas.trim().lowercase()

            wargaPiketList.map { item ->
                val resolvedName = item.namaPetugas.trim()
                val resolvedCategory = item.kategoriJabatan.trim().ifBlank {
                    item.jabatan.trim().ifBlank { "Siswa" }
                }
                val resolvedClass = item.kelas.trim().ifBlank {
                    if (resolvedCategory.equals("Siswa", ignoreCase = true)) {
                        currentUser.kelas.ifBlank { "Kelas 1" }
                    } else {
                        "Staf / Umum"
                    }
                }

                val isSelfRow = (item.targetUid.isNotBlank() && item.targetUid == currentUser.uid) ||
                    resolvedName.equals(currentUser.fullName, ignoreCase = true)
                val isWaliStudentRow = isWaliKelas && (
                    (item.targetUid.isNotBlank() && item.targetUid in studentUidSet) ||
                        resolvedName.lowercase() in studentNameSet ||
                        (waliClassNorm.isNotBlank() && resolvedClass.lowercase() == waliClassNorm &&
                            resolvedCategory.equals("Siswa", ignoreCase = true))
                    )

                val canEditOrDelete = when {
                    isFullControl -> true
                    isWaliKelas -> isSelfRow || isWaliStudentRow
                    else -> false
                }

                val matchingAbsensi = absensiList.firstOrNull { abs ->
                    val samePerson = (item.targetUid.isNotBlank() && abs.siswaId == item.targetUid) ||
                        abs.siswaNama.equals(resolvedName, ignoreCase = true)
                    if (!samePerson) return@firstOrNull false

                    when {
                        isFullControl -> true
                        isWaliKelas -> isSelfRow || isWaliStudentRow
                        else -> abs.siswaId == currentUser.uid ||
                            abs.siswaNama.equals(currentUser.fullName, ignoreCase = true)
                    }
                }

                val lastAttendanceLabel = matchingAbsensi?.status?.label ?: "Belum Absen"

                WargaPiketRowUi(
                    item = item,
                    resolvedName = resolvedName,
                    resolvedCategory = resolvedCategory,
                    resolvedClass = resolvedClass,
                    lastAttendanceLabel = lastAttendanceLabel,
                    canEditOrDelete = canEditOrDelete
                )
            }
        }
    }

    val roleScopedRows by remember(allEnrichedRows, currentUser, isSiswa) {
        derivedStateOf {
            if (isSiswa) {
                val studentClassNorm = currentUser.kelas.trim().lowercase()
                allEnrichedRows.filter { row ->
                    val isStudentCategory = row.resolvedCategory.equals("Siswa", ignoreCase = true)
                    val sameClass = studentClassNorm.isBlank() ||
                        row.resolvedClass.trim().lowercase() == studentClassNorm
                    isStudentCategory && sameClass
                }
            } else {
                allEnrichedRows
            }
        }
    }

    val filteredRows by remember(
        roleScopedRows,
        filterQuery,
        filterKategori,
        filterKelas,
        filterHari
    ) {
        derivedStateOf {
            val q = filterQuery.trim().lowercase()
            roleScopedRows.filter { row ->
                val matchQuery = q.isBlank() ||
                    row.resolvedName.lowercase().contains(q) ||
                    row.item.tugasPiket.lowercase().contains(q)
                val matchKategori = filterKategori == "Semua Kategori" ||
                    row.resolvedCategory.equals(filterKategori, ignoreCase = true)
                val matchKelas = filterKelas == "Semua Kelas" ||
                    row.resolvedClass.equals(filterKelas, ignoreCase = true)
                val matchHari = filterHari == "Semua Hari" ||
                    row.item.hari.equals(filterHari, ignoreCase = true)
                matchQuery && matchKategori && matchKelas && matchHari
            }
        }
    }

    val syncTargets by remember(filteredRows, roleScopedRows, currentUser, isFullControl, isWaliKelas) {
        derivedStateOf {
            val source = if (filteredRows.isNotEmpty()) filteredRows else roleScopedRows
            when {
                isFullControl -> source
                isWaliKelas -> source.filter { it.canEditOrDelete }
                else -> source.filter {
                    it.item.targetUid == currentUser.uid ||
                        it.resolvedName.equals(currentUser.fullName, ignoreCase = true)
                }
            }
        }
    }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 20.dp)
    ) {
        if (canShowForm) {
            item(key = "warga_piket_form_card") {
                SurfaceCard {
                    Text(
                        text = if (editingId == null) "Tambah / Edit Data Warga" else "Edit Data Warga & Piket",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isFullControl) {
                            "Kontrol penuh untuk seluruh warga dan jadwal piket sekolah."
                        } else {
                            "Wali Kelas hanya mengelola data siswa di kelas ${currentUser.kelas}."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    Text("Nama Lengkap", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedTextField(
                        value = formNama,
                        onValueChange = { typed ->
                            formNama = typed
                            val matchedUser = directoryUsers.firstOrNull {
                                it.fullName.equals(typed.trim(), ignoreCase = true)
                            }
                            if (matchedUser != null && editingId == null) {
                                editingTargetUid = matchedUser.uid
                            }
                        },
                        placeholder = { Text("Nama warga sekolah...") },
                        singleLine = true,
                        shape = FieldRadius,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (isWaliKelas && waliStudents.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        DropdownField(
                            label = "Pilih Siswa Kelas ${currentUser.kelas} (Opsional)",
                            selectedValue = formNama.ifBlank { "Pilih siswa kelas..." },
                            options = waliStudents.map { it.fullName },
                            onSelect = { chosenName ->
                                formNama = chosenName
                                editingTargetUid = waliStudents.firstOrNull { it.fullName == chosenName }?.uid.orEmpty()
                                formKategori = "Siswa"
                                formKelas = currentUser.kelas.ifBlank { "Kelas 1" }
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    DropdownField(
                        label = "Kategori Jabatan / Peran",
                        selectedValue = formKategori,
                        options = kategoriFormOptions,
                        onSelect = { chosen ->
                            formKategori = chosen
                            if (!isWaliKelas && chosen == "Siswa" && formKelas == "Staf / Umum") {
                                formKelas = "Kelas 1"
                            } else if (!isWaliKelas && chosen != "Siswa") {
                                formKelas = "Staf / Umum"
                            }
                        }
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    DropdownField(
                        label = "Kelas",
                        selectedValue = formKelas,
                        options = kelasFormOptions,
                        onSelect = { chosen ->
                            formKelas = if (isWaliKelas) currentUser.kelas.ifBlank { chosen } else chosen
                        }
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    DropdownField(
                        label = "Hari Piket",
                        selectedValue = formHari,
                        options = hariOptions,
                        onSelect = { formHari = it }
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Tugas Piket", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedTextField(
                        value = formTugas,
                        onValueChange = { formTugas = it },
                        placeholder = { Text("Contoh: Menyapu & Merapikan Meja") },
                        singleLine = true,
                        shape = FieldRadius,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = {
                            onSaveWargaPiket(
                                editingId,
                                formNama,
                                formKategori,
                                if (isWaliKelas) currentUser.kelas.ifBlank { formKelas } else formKelas,
                                formHari,
                                formTugas,
                                editingTargetUid
                            )
                            resetFormState()
                        },
                        shape = FieldRadius,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (editingId == null) "Simpan Data" else "Perbarui Data")
                    }

                    if (editingId != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedButton(
                            onClick = { resetFormState() },
                            shape = FieldRadius,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Batal Edit")
                        }
                    }
                }
            }
        }

        item(key = "warga_piket_sync_card") {
            SurfaceCard(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)) {
                Text(
                    text = "Sinkronisasi Absensi Harian & Piket Siswa",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.secondary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = when {
                        isFullControl -> "Menyingkronkan rekap absensi harian dan jadwal piket seluruh warga sekolah (akses penuh)."
                        isWaliKelas -> "Menyingkronkan rekap absensi harian dan jadwal piket untuk diri sendiri & siswa kelas ${currentUser.kelas}."
                        else -> "Menyingkronkan rekap absensi harian dan jadwal piket untuk diri sendiri (${currentUser.fullName})."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = {
                        onSyncAbsensiAndPiket(syncTargets, AttendanceStatus.HADIR)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary
                    ),
                    shape = FieldRadius,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Sinkronkan Absensi Harian & Piket")
                }
            }
        }

        item(key = "warga_piket_summary_actions") {
            SurfaceCard {
                Text(
                    text = "Menampilkan ${filteredRows.size} dari ${roleScopedRows.size} data warga & piket",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = {
                            filterQuery = ""
                            filterKategori = "Semua Kategori"
                            filterKelas = if (isSiswa && currentUser.kelas.isNotBlank()) {
                                currentUser.kelas
                            } else {
                                "Semua Kelas"
                            }
                            filterHari = "Semua Hari"
                        },
                        shape = FieldRadius
                    ) {
                        Text("Reset Filter")
                    }

                    Button(
                        onClick = {
                            printWargaPiketRekapHtml(
                                context = context,
                                actor = currentUser,
                                rows = filteredRows
                            )
                        },
                        enabled = filteredRows.isNotEmpty(),
                        shape = FieldRadius
                    ) {
                        Text("Cetak Rekap Piket")
                    }
                }
            }
        }

        item(key = "warga_piket_filter_card") {
            SurfaceCard {
                Text("Cari Nama / Tugas Piket", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedTextField(
                    value = filterQuery,
                    onValueChange = { filterQuery = it },
                    placeholder = { Text("Ketik nama atau tugas piket...") },
                    singleLine = true,
                    shape = FieldRadius,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))
                DropdownField(
                    label = "Kategori Jabatan",
                    selectedValue = filterKategori,
                    options = if (isSiswa) listOf("Semua Kategori", "Siswa") else kategoriFilterOptions,
                    onSelect = { filterKategori = it }
                )

                Spacer(modifier = Modifier.height(8.dp))
                DropdownField(
                    label = "Kelas",
                    selectedValue = filterKelas,
                    options = if (isSiswa && currentUser.kelas.isNotBlank()) {
                        listOf(currentUser.kelas)
                    } else {
                        kelasFilterOptions
                    },
                    onSelect = { chosen ->
                        if (!isSiswa) filterKelas = chosen
                    }
                )

                Spacer(modifier = Modifier.height(8.dp))
                DropdownField(
                    label = "Hari Piket",
                    selectedValue = filterHari,
                    options = hariFilterOptions,
                    onSelect = { filterHari = it }
                )
            }
        }

        item(key = "warga_piket_table_card") {
            SurfaceCard {
                if (filteredRows.isEmpty()) {
                    Text(
                        text = "Tidak ada data warga & piket yang sesuai dengan filter.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    val hScroll = rememberScrollState()
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(hScroll)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp)
                        ) {
                            Row(modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp)) {
                                Text("No", fontWeight = FontWeight.Bold, modifier = Modifier.width(42.dp))
                                Text("Nama", fontWeight = FontWeight.Bold, modifier = Modifier.width(155.dp))
                                Text("Kategori Jabatan", fontWeight = FontWeight.Bold, modifier = Modifier.width(140.dp))
                                Text("Kelas", fontWeight = FontWeight.Bold, modifier = Modifier.width(95.dp))
                                Text("Hari Piket", fontWeight = FontWeight.Bold, modifier = Modifier.width(95.dp))
                                Text("Tugas Piket", fontWeight = FontWeight.Bold, modifier = Modifier.width(160.dp))
                                Text("Absensi Terakhir", fontWeight = FontWeight.Bold, modifier = Modifier.width(115.dp))
                                Text("Aksi", fontWeight = FontWeight.Bold, modifier = Modifier.width(110.dp))
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        filteredRows.forEachIndexed { index, row ->
                            Row(
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("${index + 1}", modifier = Modifier.width(42.dp))
                                Text(
                                    text = row.resolvedName,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.width(155.dp)
                                )
                                Box(modifier = Modifier.width(140.dp)) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                        shape = BadgeRadius
                                    ) {
                                        Text(
                                            text = row.resolvedCategory,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                Text(row.resolvedClass, modifier = Modifier.width(95.dp))
                                Text(row.item.hari, modifier = Modifier.width(95.dp))
                                Text(row.item.tugasPiket, modifier = Modifier.width(160.dp))
                                Text(
                                    text = row.lastAttendanceLabel,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.width(115.dp)
                                )
                                Column(
                                    modifier = Modifier.width(110.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (row.canEditOrDelete) {
                                        OutlinedButton(
                                            onClick = { startEditItem(row.item) },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                            modifier = Modifier.height(32.dp)
                                        ) {
                                            Text("Edit", style = MaterialTheme.typography.labelMedium)
                                        }
                                        Button(
                                            onClick = { onDeleteWargaPiket(row.item) },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                                contentColor = MaterialTheme.colorScheme.onErrorContainer
                                            ),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                            modifier = Modifier.height(32.dp)
                                        ) {
                                            Text("Hapus", style = MaterialTheme.typography.labelMedium)
                                        }
                                    } else {
                                        Text(
                                            text = "-",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            if (index < filteredRows.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SurfaceCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = CardRadius,
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp), content = content)
    }
}

@Composable
private fun DropdownField(
    label: String,
    selectedValue: String,
    options: List<String>,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(4.dp))
        Box(modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = { expanded = true },
                shape = FieldRadius,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = selectedValue,
                        maxLines = 1,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text("▼", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                options.forEach { option ->
                    DropdownMenuItem(
                        text = {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(option)
                                if (option == selectedValue) {
                                    Text("●", color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        },
                        onClick = {
                            onSelect(option)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}
