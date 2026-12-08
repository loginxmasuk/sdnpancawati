package pancawati.sdn

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialException
import androidx.lifecycle.lifecycleScope
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory
import com.google.firebase.auth.ActionCodeSettings
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONObject
import pancawati.sdn.model.AbsensiItem
import pancawati.sdn.model.AttendanceStatus
import pancawati.sdn.model.BansosItem
import pancawati.sdn.model.BelajarDaringItem
import pancawati.sdn.model.ESKUL_BRANCH_OPTIONS
import pancawati.sdn.model.ESKUL_CLASSES
import pancawati.sdn.model.ESKUL_DAYS
import pancawati.sdn.model.EskulDokumentasiItem
import pancawati.sdn.model.EskulItem
import pancawati.sdn.model.EskulPembinaItem
import pancawati.sdn.model.EskulPesertaItem
import pancawati.sdn.model.ForumPostItem
import pancawati.sdn.model.ForumReplyItem
import pancawati.sdn.model.FriendItem
import pancawati.sdn.model.FriendRequestItem
import pancawati.sdn.model.FriendRequestStatus
import pancawati.sdn.model.MadingItem
import pancawati.sdn.model.NilaiItem
import pancawati.sdn.model.PengumumanItem
import pancawati.sdn.model.PerpustakaanItem
import pancawati.sdn.model.RegisteredUser
import pancawati.sdn.model.UlanganUanItem
import pancawati.sdn.model.UserRole
import pancawati.sdn.model.WargaPiketItem
import pancawati.sdn.ui.LoginScreen
import pancawati.sdn.ui.MainAppScreen
import pancawati.sdn.ui.PancawatiTheme
import pancawati.sdn.ui.PiketSyncTarget
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

fun currentAttendanceCycleKeyWib(nowMillis: Long = System.currentTimeMillis()): String {
    val wibZone = TimeZone.getTimeZone("Asia/Jakarta")
    val sixHoursMillis = 6L * 60L * 60L * 1000L
    val shiftedMillis = nowMillis - sixHoursMillis
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
        timeZone = wibZone
    }
    return sdf.format(Date(shiftedMillis))
}

fun formatTanggalWib(nowMillis: Long = System.currentTimeMillis()): String {
    val wibZone = TimeZone.getTimeZone("Asia/Jakarta")
    val sdf = SimpleDateFormat("d/M/yyyy", Locale.US).apply {
        timeZone = wibZone
    }
    return sdf.format(Date(nowMillis))
}

fun formatJamMasukWib(nowMillis: Long = System.currentTimeMillis()): String {
    val wibZone = TimeZone.getTimeZone("Asia/Jakarta")
    val sdf = SimpleDateFormat("HH.mm.ss 'WIB'", Locale.US).apply {
        timeZone = wibZone
    }
    return sdf.format(Date(nowMillis))
}

fun formatWaktuMadingWib(nowMillis: Long = System.currentTimeMillis()): String {
    val wibZone = TimeZone.getTimeZone("Asia/Jakarta")
    val sdf = SimpleDateFormat("HH:mm:ss 'WIB'", Locale.US).apply {
        timeZone = wibZone
    }
    return sdf.format(Date(nowMillis))
}

fun printAbsensiRekapHtml(
    context: Context,
    actor: RegisteredUser,
    records: List<AbsensiItem>
) {
    val rowsHtml = records.mapIndexed { idx, item ->
        """
        <tr>
            <td>${idx + 1}</td>
            <td>${item.tanggal}</td>
            <td>${item.jamMasuk.ifBlank { "-" }}</td>
            <td>${item.siswaNama}</td>
            <td>${item.kelas.ifBlank { "-" }}</td>
            <td>${item.status.label}</td>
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
            <h2>REKAP ABSENSI HARIAN — SDN PANCAWATI</h2>
            <p>Dicetak oleh: ${actor.fullName} (${actor.role.label}) • Waktu: ${formatTanggalWib()} ${formatJamMasukWib()} • Total: ${records.size} data</p>
            <table>
                <thead>
                    <tr>
                        <th>No</th>
                        <th>Tanggal</th>
                        <th>Jam Masuk Pertama</th>
                        <th>Nama</th>
                        <th>Kelas / Unit</th>
                        <th>Status</th>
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
            val jobName = "Rekap_Absensi_SDN_Pancawati_${currentAttendanceCycleKeyWib()}"
            val adapter = view?.createPrintDocumentAdapter(jobName) ?: return
            printManager?.print(jobName, adapter, PrintAttributes.Builder().build())
        }
    }
    webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
}

class MainActivity : ComponentActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private lateinit var credentialManager: CredentialManager

    private var pendingEmailLink by mutableStateOf<String?>(null)

    companion object {
        private const val PREFS_NAME = "pancawati_auth_prefs"
        private const val KEY_EMAIL_FOR_LINK = "email_for_signin_link"
        private const val KEY_APPS_SCRIPT_URL = "apps_script_web_app_url"
        private const val AUTH_LINK_BASE_URL = "https://sdn-pancawati.firebaseapp.com/login"
        private const val APPS_SCRIPT_SECRET = "PANCAWATI_SDN_REKAP_2026"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        FirebaseApp.initializeApp(this)
        val appCheck = FirebaseAppCheck.getInstance()
        if (BuildConfig.DEBUG) {
            appCheck.installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance()
            )
        } else {
            appCheck.installAppCheckProviderFactory(
                PlayIntegrityAppCheckProviderFactory.getInstance()
            )
        }

        auth = Firebase.auth
        db = Firebase.firestore
        credentialManager = CredentialManager.create(this)

        extractEmailLinkFromIntent(intent)

        setContent {
            PancawatiTheme(dynamicColor = false) {
                var isLoading by remember { mutableStateOf(false) }
                var errorMessage by remember { mutableStateOf<String?>(null) }
                var infoMessage by remember { mutableStateOf<String?>(null) }
                var statusMessage by remember { mutableStateOf<String?>(null) }
                var appsScriptUrl by remember { mutableStateOf(getSavedAppsScriptUrl()) }

                var currentUser by remember { mutableStateOf<RegisteredUser?>(null) }
                var registeredUsers by remember { mutableStateOf<List<RegisteredUser>>(emptyList()) }
                var directoryUsers by remember { mutableStateOf<List<RegisteredUser>>(emptyList()) }
                var wargaPiketList by remember { mutableStateOf<List<WargaPiketItem>>(emptyList()) }
                var eskulList by remember { mutableStateOf<List<EskulItem>>(emptyList()) }
                var eskulPembinaList by remember { mutableStateOf<List<EskulPembinaItem>>(emptyList()) }
                var eskulPesertaList by remember { mutableStateOf<List<EskulPesertaItem>>(emptyList()) }
                var eskulDokumentasiList by remember { mutableStateOf<List<EskulDokumentasiItem>>(emptyList()) }
                var madingList by remember { mutableStateOf<List<MadingItem>>(emptyList()) }
                var pengumumanList by remember { mutableStateOf<List<PengumumanItem>>(emptyList()) }
                var belajarDaringList by remember { mutableStateOf<List<BelajarDaringItem>>(emptyList()) }
                var perpustakaanList by remember { mutableStateOf<List<PerpustakaanItem>>(emptyList()) }
                var ulanganUanList by remember { mutableStateOf<List<UlanganUanItem>>(emptyList()) }
                var absensiList by remember { mutableStateOf<List<AbsensiItem>>(emptyList()) }
                var nilaiList by remember { mutableStateOf<List<NilaiItem>>(emptyList()) }
                var bansosList by remember { mutableStateOf<List<BansosItem>>(emptyList()) }
                var forumPosts by remember { mutableStateOf<List<ForumPostItem>>(emptyList()) }
                var friendsList by remember { mutableStateOf<List<FriendItem>>(emptyList()) }
                var incomingFriendRequests by remember { mutableStateOf<List<FriendRequestItem>>(emptyList()) }
                var outgoingFriendRequests by remember { mutableStateOf<List<FriendRequestItem>>(emptyList()) }

                fun clearSessionLists() {
                    registeredUsers = emptyList()
                    directoryUsers = emptyList()
                    wargaPiketList = emptyList()
                    eskulList = emptyList()
                    eskulPembinaList = emptyList()
                    eskulPesertaList = emptyList()
                    eskulDokumentasiList = emptyList()
                    madingList = emptyList()
                    pengumumanList = emptyList()
                    belajarDaringList = emptyList()
                    perpustakaanList = emptyList()
                    ulanganUanList = emptyList()
                    absensiList = emptyList()
                    nilaiList = emptyList()
                    bansosList = emptyList()
                    forumPosts = emptyList()
                    friendsList = emptyList()
                    incomingFriendRequests = emptyList()
                    outgoingFriendRequests = emptyList()
                }

                suspend fun postRekapRow(
                    scriptUrl: String,
                    modul: String,
                    actor: RegisteredUser,
                    kelas: String,
                    judulOrNama: String,
                    detailOrStatus: String
                ) = withContext(Dispatchers.IO) {
                    val cleanUrl = scriptUrl.trim()
                    require(cleanUrl.startsWith("https://")) {
                        "URL Google Apps Script belum diisi atau tidak valid."
                    }
                    val body = JSONObject().apply {
                        put("secretKey", APPS_SCRIPT_SECRET)
                        put("modul", modul)
                        put("actorName", actor.fullName)
                        put("actorRole", actor.role.label)
                        put("kelas", kelas)
                        put("judulOrNama", judulOrNama)
                        put("detailOrStatus", detailOrStatus)
                    }.toString()

                    val conn = (URL(cleanUrl).openConnection() as HttpURLConnection).apply {
                        requestMethod = "POST"
                        connectTimeout = 15000
                        readTimeout = 15000
                        doOutput = true
                        setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                    }
                    try {
                        OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                            writer.write(body)
                            writer.flush()
                        }
                        val code = conn.responseCode
                        require(code in 200..299) { "Apps Script merespons HTTP $code" }
                    } finally {
                        conn.disconnect()
                    }
                }

                fun parseRole(rawRole: String): UserRole {
                    return UserRole.entries.firstOrNull {
                        it.name.equals(rawRole.trim(), ignoreCase = true)
                    } ?: UserRole.SISWA
                }

                fun parseAttendanceStatus(raw: String): AttendanceStatus {
                    return AttendanceStatus.entries.firstOrNull {
                        it.name.equals(raw.trim(), ignoreCase = true) ||
                            it.label.equals(raw.trim(), ignoreCase = true)
                    } ?: AttendanceStatus.HADIR
                }

                fun parseFriendStatus(raw: String): FriendRequestStatus {
                    return FriendRequestStatus.entries.firstOrNull {
                        it.name.equals(raw.trim(), ignoreCase = true)
                    } ?: FriendRequestStatus.PENDING
                }

                fun getWebClientIdOrEmpty(): String {
                    val resId = resources.getIdentifier(
                        "default_web_client_id",
                        "string",
                        packageName
                    )
                    return if (resId != 0) getString(resId).trim() else ""
                }

                suspend fun loadAllSessionData(user: RegisteredUser?) {
                    if (user == null || !user.isActive) {
                        clearSessionLists()
                        return
                    }

                    val piketSnap = db.collection("warga_piket").limit(100).get().await()
                    wargaPiketList = piketSnap.documents.map { doc ->
                        WargaPiketItem(
                            id = doc.id,
                            hari = doc.getString("hari").orEmpty().ifBlank { ESKUL_DAYS.first() },
                            namaPetugas = doc.getString("namaPetugas").orEmpty(),
                            kategoriJabatan = doc.getString("kategoriJabatan").orEmpty().ifBlank { "Siswa" },
                            kelas = doc.getString("kelas").orEmpty(),
                            jabatan = doc.getString("jabatan").orEmpty(),
                            jamPiket = doc.getString("jamPiket").orEmpty(),
                            areaPiket = doc.getString("areaPiket").orEmpty(),
                            tugasPiket = doc.getString("tugasPiket").orEmpty(),
                            targetUid = doc.getString("targetUid").orEmpty()
                        )
                    }

                    val madingSnap = db.collection("mading")
                        .orderBy("createdAt", Query.Direction.DESCENDING)
                        .limit(100)
                        .get()
                        .await()
                    madingList = madingSnap.documents.map { doc ->
                        val created = doc.getLong("createdAt") ?: 0L
                        val fallbackDate = if (created > 0L) formatTanggalWib(created) else formatTanggalWib()
                        val fallbackTime = if (created > 0L) formatWaktuMadingWib(created) else formatWaktuMadingWib()
                        MadingItem(
                            id = doc.id,
                            kategori = doc.getString("kategori").orEmpty().ifBlank { "Mading Kelas" },
                            judul = doc.getString("judul").orEmpty(),
                            karyaOleh = doc.getString("karyaOleh").orEmpty(),
                            kelas = doc.getString("kelas").orEmpty(),
                            isi = doc.getString("isi").orEmpty(),
                            fotoBase64 = doc.getString("fotoBase64").orEmpty(),
                            namaFileFoto = doc.getString("namaFileFoto").orEmpty(),
                            authorUid = doc.getString("authorUid").orEmpty(),
                            authorRole = doc.getString("authorRole").orEmpty(),
                            tanggalLabel = doc.getString("tanggalLabel").orEmpty().ifBlank { fallbackDate },
                            waktuLabel = doc.getString("waktuLabel").orEmpty().ifBlank { fallbackTime },
                            createdAt = created
                        )
                    }

                    val pembinaSnap = db.collection("eskul_pembina").limit(100).get().await()
                    eskulPembinaList = pembinaSnap.documents.map { doc ->
                        EskulPembinaItem(
                            id = doc.id,
                            pembinaNamaOrEmail = doc.getString("pembinaNamaOrEmail").orEmpty(),
                            kategoriPembina = doc.getString("kategoriPembina").orEmpty().ifBlank { "Guru" },
                            cabangEskul = doc.getString("cabangEskul").orEmpty().ifBlank { ESKUL_BRANCH_OPTIONS.first() },
                            hari = doc.getString("hari").orEmpty().ifBlank { ESKUL_DAYS.first() },
                            waktuWib = doc.getString("waktuWib").orEmpty().ifBlank { "14:00 WIB" },
                            lokasi = doc.getString("lokasi").orEmpty(),
                            isActiveAssigned = doc.getBoolean("isActiveAssigned") ?: true
                        )
                    }

                    val pesertaSnap = db.collection("eskul_peserta").limit(200).get().await()
                    eskulPesertaList = pesertaSnap.documents.map { doc ->
                        EskulPesertaItem(
                            id = doc.id,
                            siswaUid = doc.getString("siswaUid").orEmpty(),
                            namaSiswa = doc.getString("namaSiswa").orEmpty(),
                            kelas = doc.getString("kelas").orEmpty().ifBlank { ESKUL_CLASSES.first() },
                            cabangEskul = doc.getString("cabangEskul").orEmpty().ifBlank { ESKUL_BRANCH_OPTIONS.first() }
                        )
                    }

                    val dokSnap = db.collection("eskul_dokumentasi")
                        .orderBy("createdAt", Query.Direction.DESCENDING)
                        .limit(60)
                        .get()
                        .await()
                    eskulDokumentasiList = dokSnap.documents.map { doc ->
                        EskulDokumentasiItem(
                            id = doc.id,
                            cabangEskul = doc.getString("cabangEskul").orEmpty().ifBlank { ESKUL_BRANCH_OPTIONS.first() },
                            namaSiswaAtauKelompok = doc.getString("namaSiswaAtauKelompok").orEmpty(),
                            fotoBase64 = doc.getString("fotoBase64").orEmpty(),
                            namaFileFoto = doc.getString("namaFileFoto").orEmpty(),
                            catatanKemajuan = doc.getString("catatanKemajuan").orEmpty(),
                            authorName = doc.getString("authorName").orEmpty(),
                            createdAt = doc.getLong("createdAt") ?: 0L
                        )
                    }

                    val eskulSnap = db.collection("eskul").limit(30).get().await()
                    eskulList = eskulSnap.documents.map { doc ->
                        EskulItem(
                            id = doc.id,
                            namaEskul = doc.getString("namaEskul").orEmpty(),
                            pembina = doc.getString("pembina").orEmpty(),
                            jadwal = doc.getString("jadwal").orEmpty(),
                            keterangan = doc.getString("keterangan").orEmpty()
                        )
                    }

                    val pengumumanSnap = db.collection("pengumuman").limit(50).get().await()
                    pengumumanList = pengumumanSnap.documents.map { doc ->
                        PengumumanItem(
                            id = doc.id,
                            judul = doc.getString("judul").orEmpty(),
                            isi = doc.getString("isi").orEmpty(),
                            authorName = doc.getString("authorName").orEmpty(),
                            authorRole = doc.getString("authorRole").orEmpty()
                        )
                    }

                    val belajarSnap = db.collection("belajar_daring").limit(50).get().await()
                    belajarDaringList = belajarSnap.documents.map { doc ->
                        BelajarDaringItem(
                            id = doc.id,
                            kelas = doc.getString("kelas").orEmpty(),
                            mapel = doc.getString("mapel").orEmpty(),
                            judulMateri = doc.getString("judulMateri").orEmpty(),
                            tautanAtauTugas = doc.getString("tautanAtauTugas").orEmpty(),
                            guruNama = doc.getString("guruNama").orEmpty()
                        )
                    }

                    val perpusSnap = db.collection("perpustakaan").limit(50).get().await()
                    perpustakaanList = perpusSnap.documents.map { doc ->
                        PerpustakaanItem(
                            id = doc.id,
                            kodeBuku = doc.getString("kodeBuku").orEmpty(),
                            judulBuku = doc.getString("judulBuku").orEmpty(),
                            penulis = doc.getString("penulis").orEmpty(),
                            kategori = doc.getString("kategori").orEmpty(),
                            statusTersedia = doc.getString("statusTersedia").orEmpty().ifBlank { "Tersedia" }
                        )
                    }

                    val ujianSnap = db.collection("ulangan_uan").limit(50).get().await()
                    ulanganUanList = ujianSnap.documents.map { doc ->
                        UlanganUanItem(
                            id = doc.id,
                            kelas = doc.getString("kelas").orEmpty(),
                            mapel = doc.getString("mapel").orEmpty(),
                            jenisUjian = doc.getString("jenisUjian").orEmpty(),
                            tanggalWaktu = doc.getString("tanggalWaktu").orEmpty(),
                            tautanAtauRuang = doc.getString("tautanAtauRuang").orEmpty()
                        )
                    }

                    val absensiSnap = db.collection("absensi").limit(150).get().await()
                    absensiList = absensiSnap.documents.map { doc ->
                        AbsensiItem(
                            id = doc.id,
                            tanggal = doc.getString("tanggal").orEmpty(),
                            jamMasuk = doc.getString("jamMasuk").orEmpty(),
                            cycleKey = doc.getString("cycleKey").orEmpty(),
                            kelas = doc.getString("kelas").orEmpty(),
                            siswaId = doc.getString("siswaId").orEmpty(),
                            siswaNama = doc.getString("siswaNama").orEmpty(),
                            status = parseAttendanceStatus(doc.getString("status").orEmpty())
                        )
                    }

                    val nilaiSnap = db.collection("nilai").limit(100).get().await()
                    nilaiList = nilaiSnap.documents.map { doc ->
                        NilaiItem(
                            id = doc.id,
                            kelas = doc.getString("kelas").orEmpty(),
                            mapel = doc.getString("mapel").orEmpty(),
                            siswaId = doc.getString("siswaId").orEmpty(),
                            siswaNama = doc.getString("siswaNama").orEmpty(),
                            jenisPenilaian = doc.getString("jenisPenilaian").orEmpty(),
                            skor = doc.getDouble("skor") ?: 0.0
                        )
                    }

                    val bansosSnap = db.collection("bansos").limit(100).get().await()
                    bansosList = bansosSnap.documents.map { doc ->
                        BansosItem(
                            id = doc.id,
                            program = doc.getString("program").orEmpty(),
                            siswaId = doc.getString("siswaId").orEmpty(),
                            siswaNama = doc.getString("siswaNama").orEmpty(),
                            kelas = doc.getString("kelas").orEmpty(),
                            statusPenyaluran = doc.getString("statusPenyaluran").orEmpty(),
                            catatan = doc.getString("catatan").orEmpty()
                        )
                    }

                    val forumSnap = db.collection("forum_posts")
                        .orderBy("createdAt", Query.Direction.DESCENDING)
                        .limit(50)
                        .get()
                        .await()
                    forumPosts = forumSnap.documents.map { doc ->
                        val repliesSnap = doc.reference.collection("replies")
                            .orderBy("createdAt", Query.Direction.ASCENDING)
                            .get()
                            .await()
                        val replies = repliesSnap.documents.map { rDoc ->
                            ForumReplyItem(
                                id = rDoc.id,
                                postId = doc.id,
                                content = rDoc.getString("content").orEmpty(),
                                authorUid = rDoc.getString("authorUid").orEmpty(),
                                authorName = rDoc.getString("authorName").orEmpty(),
                                authorRole = rDoc.getString("authorRole").orEmpty(),
                                createdAt = rDoc.getLong("createdAt") ?: 0L
                            )
                        }
                        ForumPostItem(
                            id = doc.id,
                            title = doc.getString("title").orEmpty(),
                            content = doc.getString("content").orEmpty(),
                            category = doc.getString("category").orEmpty().ifBlank { "Umum" },
                            authorUid = doc.getString("authorUid").orEmpty(),
                            authorName = doc.getString("authorName").orEmpty(),
                            authorRole = doc.getString("authorRole").orEmpty(),
                            authorKelas = doc.getString("authorKelas").orEmpty(),
                            createdAt = doc.getLong("createdAt") ?: 0L,
                            replies = replies
                        )
                    }

                    val friendsSnap = db.collection("friends").document(user.uid).collection("list").get().await()
                    friendsList = friendsSnap.documents.map { doc ->
                        FriendItem(
                            uid = doc.getString("uid").orEmpty().ifBlank { doc.id },
                            fullName = doc.getString("fullName").orEmpty(),
                            username = doc.getString("username").orEmpty(),
                            email = doc.getString("email").orEmpty(),
                            role = parseRole(doc.getString("role").orEmpty()),
                            kelas = doc.getString("kelas").orEmpty(),
                            since = doc.getLong("since") ?: 0L
                        )
                    }

                    val inReqSnap = db.collection("friend_requests")
                        .whereEqualTo("toUid", user.uid)
                        .get()
                        .await()
                    incomingFriendRequests = inReqSnap.documents.mapNotNull { doc ->
                        val st = parseFriendStatus(doc.getString("status").orEmpty())
                        if (st != FriendRequestStatus.PENDING) null
                        else FriendRequestItem(
                            id = doc.id,
                            fromUid = doc.getString("fromUid").orEmpty(),
                            fromName = doc.getString("fromName").orEmpty(),
                            fromUsername = doc.getString("fromUsername").orEmpty(),
                            fromKelas = doc.getString("fromKelas").orEmpty(),
                            fromRole = parseRole(doc.getString("fromRole").orEmpty()),
                            toUid = doc.getString("toUid").orEmpty(),
                            toName = doc.getString("toName").orEmpty(),
                            toUsername = doc.getString("toUsername").orEmpty(),
                            status = st,
                            createdAt = doc.getLong("createdAt") ?: 0L
                        )
                    }

                    val outReqSnap = db.collection("friend_requests")
                        .whereEqualTo("fromUid", user.uid)
                        .get()
                        .await()
                    outgoingFriendRequests = outReqSnap.documents.mapNotNull { doc ->
                        val st = parseFriendStatus(doc.getString("status").orEmpty())
                        if (st != FriendRequestStatus.PENDING) null
                        else FriendRequestItem(
                            id = doc.id,
                            fromUid = doc.getString("fromUid").orEmpty(),
                            fromName = doc.getString("fromName").orEmpty(),
                            fromUsername = doc.getString("fromUsername").orEmpty(),
                            fromKelas = doc.getString("fromKelas").orEmpty(),
                            fromRole = parseRole(doc.getString("fromRole").orEmpty()),
                            toUid = doc.getString("toUid").orEmpty(),
                            toName = doc.getString("toName").orEmpty(),
                            toUsername = doc.getString("toUsername").orEmpty(),
                            status = st,
                            createdAt = doc.getLong("createdAt") ?: 0L
                        )
                    }

                    val allUsersSnap = db.collection("users").limit(100).get().await()
                    val parsedUsers = allUsersSnap.documents.map { doc ->
                        RegisteredUser(
                            uid = doc.getString("uid").orEmpty().ifBlank { doc.id },
                            fullName = doc.getString("fullName").orEmpty(),
                            username = doc.getString("username").orEmpty(),
                            email = doc.getString("email").orEmpty(),
                            role = parseRole(doc.getString("role").orEmpty()),
                            kelas = doc.getString("kelas").orEmpty(),
                            isActive = doc.getBoolean("isActive") ?: true
                        )
                    }
                    directoryUsers = parsedUsers
                    registeredUsers = if (user.role == UserRole.ADMIN_UTAMA) parsedUsers else emptyList()
                }

                suspend fun resolveExistingFirestoreUser(
                    uid: String,
                    fallbackEmail: String,
                    fallbackName: String
                ): RegisteredUser? {
                    val docRef = db.collection("users").document(uid)
                    val snap = docRef.get().await()
                    if (!snap.exists()) {
                        return null
                    }
                    val cleanEmail = snap.getString("email").orEmpty().ifBlank { fallbackEmail.trim().lowercase() }
                    val cleanUsername = snap.getString("username").orEmpty().ifBlank { cleanEmail.substringBefore("@") }
                    val cleanFullName = snap.getString("fullName").orEmpty().ifBlank {
                        fallbackName.ifBlank { cleanUsername }
                    }
                    return RegisteredUser(
                        uid = uid,
                        fullName = cleanFullName,
                        username = cleanUsername,
                        email = cleanEmail,
                        role = parseRole(snap.getString("role").orEmpty()),
                        kelas = snap.getString("kelas").orEmpty(),
                        isActive = snap.getBoolean("isActive") ?: true
                    )
                }

                LaunchedEffect(pendingEmailLink) {
                    val emailLink = pendingEmailLink ?: return@LaunchedEffect
                    isLoading = true
                    errorMessage = null
                    try {
                        val savedEmail = getSavedEmailForLink().orEmpty().trim().lowercase()
                        if (savedEmail.isBlank()) {
                            errorMessage = "Email untuk verifikasi link tidak ditemukan di perangkat ini. Kirim ulang Email Link dari layar login."
                        } else {
                            val signInResult = auth.signInWithEmailLink(savedEmail, emailLink).await()
                            clearSavedEmailForLink()
                            val fbUser = signInResult.user
                            val uid = fbUser?.uid.orEmpty()
                            val email = fbUser?.email.orEmpty().ifBlank { savedEmail }
                            val profile = resolveExistingFirestoreUser(uid, email, fbUser?.displayName.orEmpty())
                            if (profile == null) {
                                auth.signOut()
                                errorMessage = "Profil pengguna belum terdaftar di database sekolah."
                            } else if (!profile.isActive) {
                                auth.signOut()
                                errorMessage = "Akun Anda sedang dinonaktifkan."
                            } else {
                                currentUser = profile
                                infoMessage = null
                                loadAllSessionData(profile)
                            }
                        }
                    } catch (e: Exception) {
                        errorMessage = e.localizedMessage ?: "Gagal masuk melalui Email Link."
                    } finally {
                        pendingEmailLink = null
                        isLoading = false
                    }
                }

                LaunchedEffect(Unit) {
                    val firebaseUser = auth.currentUser ?: return@LaunchedEffect
                    try {
                        val loaded = resolveExistingFirestoreUser(
                            uid = firebaseUser.uid,
                            fallbackEmail = firebaseUser.email.orEmpty(),
                            fallbackName = firebaseUser.displayName.orEmpty()
                        )
                        if (loaded != null && loaded.isActive) {
                            currentUser = loaded
                            loadAllSessionData(loaded)
                        } else {
                            auth.signOut()
                            if (loaded != null && !loaded.isActive) {
                                errorMessage = "Akun sedang dinonaktifkan."
                            }
                        }
                    } catch (e: Exception) {
                        errorMessage = e.localizedMessage ?: "Gagal memuat sesi."
                    }
                }

                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (currentUser == null) {
                            LoginScreen(
                                isLoading = isLoading,
                                errorMessage = errorMessage,
                                infoMessage = infoMessage,
                                onLoginSubmit = { identifier: String, rawPassword: String ->
                                    lifecycleScope.launch {
                                        isLoading = true
                                        errorMessage = null
                                        infoMessage = null
                                        statusMessage = null
                                        try {
                                            val cleanId = identifier.trim()
                                            if (cleanId.isBlank() || rawPassword.isBlank()) {
                                                errorMessage = "Username/email dan password wajib diisi."
                                            } else {
                                                val emailToUse = if (cleanId.contains("@")) {
                                                    cleanId.lowercase()
                                                } else {
                                                    val lowerUsername = cleanId.lowercase()
                                                    val snap = db.collection("users")
                                                        .whereEqualTo("username", lowerUsername)
                                                        .limit(1)
                                                        .get()
                                                        .await()
                                                    val matchedDoc = snap.documents.firstOrNull()
                                                        ?: db.collection("users")
                                                            .whereEqualTo("username", cleanId)
                                                            .limit(1)
                                                            .get()
                                                            .await()
                                                            .documents
                                                            .firstOrNull()
                                                    matchedDoc?.getString("email").orEmpty().trim().lowercase()
                                                }

                                                if (emailToUse.isBlank()) {
                                                    errorMessage = "Username atau email tidak ditemukan di Firestore."
                                                } else {
                                                    val authResult = auth.signInWithEmailAndPassword(
                                                        emailToUse,
                                                        rawPassword
                                                    ).await()
                                                    val uid = authResult.user?.uid.orEmpty()
                                                    val signedInUser = resolveExistingFirestoreUser(
                                                        uid = uid,
                                                        fallbackEmail = emailToUse,
                                                        fallbackName = authResult.user?.displayName.orEmpty()
                                                    )

                                                    if (signedInUser == null) {
                                                        auth.signOut()
                                                        errorMessage = "Data profil akun belum ditemukan di koleksi users Firestore."
                                                    } else if (!signedInUser.isActive) {
                                                        auth.signOut()
                                                        errorMessage = "Akun Anda sedang dinonaktifkan."
                                                    } else {
                                                        currentUser = signedInUser
                                                        loadAllSessionData(signedInUser)
                                                    }
                                                }
                                            }
                                        } catch (e: Exception) {
                                            errorMessage = e.localizedMessage ?: "Gagal masuk."
                                        } finally {
                                            isLoading = false
                                        }
                                    }
                                },
                                onGoogleLoginClick = {
                                    lifecycleScope.launch {
                                        isLoading = true
                                        errorMessage = null
                                        infoMessage = null
                                        statusMessage = null
                                        try {
                                            val webClientId = getWebClientIdOrEmpty()
                                            if (webClientId.isBlank()) {
                                                errorMessage = "Konfigurasi Google Sign-In belum lengkap (Web Client ID tidak ditemukan)."
                                            } else {
                                                val googleIdOption = GetGoogleIdOption.Builder()
                                                    .setFilterByAuthorizedAccounts(false)
                                                    .setServerClientId(webClientId)
                                                    .setAutoSelectEnabled(false)
                                                    .build()

                                                val request = GetCredentialRequest.Builder()
                                                    .addCredentialOption(googleIdOption)
                                                    .build()

                                                val result = credentialManager.getCredential(
                                                    request = request,
                                                    context = this@MainActivity
                                                )
                                                val googleIdTokenCredential =
                                                    GoogleIdTokenCredential.createFrom(result.credential.data)
                                                val firebaseCredential =
                                                    GoogleAuthProvider.getCredential(
                                                        googleIdTokenCredential.idToken,
                                                        null
                                                    )

                                                val authResult = auth.signInWithCredential(firebaseCredential).await()
                                                val fbUser = authResult.user
                                                val uid = fbUser?.uid.orEmpty()
                                                val email = googleIdTokenCredential.id.ifBlank { fbUser?.email.orEmpty() }
                                                val displayName = googleIdTokenCredential.displayName
                                                    .orEmpty()
                                                    .ifBlank { fbUser?.displayName.orEmpty() }

                                                val signedInUser = resolveExistingFirestoreUser(
                                                    uid = uid,
                                                    fallbackEmail = email,
                                                    fallbackName = displayName
                                                )

                                                if (signedInUser == null) {
                                                    auth.signOut()
                                                    errorMessage = "Akun Google belum terdaftar pada data warga sekolah di Firestore."
                                                } else if (!signedInUser.isActive) {
                                                    auth.signOut()
                                                    errorMessage = "Akun Google Anda sedang dinonaktifkan."
                                                } else {
                                                    currentUser = signedInUser
                                                    loadAllSessionData(signedInUser)
                                                }
                                            }
                                        } catch (e: GetCredentialException) {
                                            val rawMsg = e.localizedMessage.orEmpty()
                                            errorMessage = if (rawMsg.contains("No credentials available", ignoreCase = true)) {
                                                "Tidak ada akun Google tersedia di perangkat/emulator ini. Gunakan login Username/Email & Password atau Email Link."
                                            } else {
                                                rawMsg.ifBlank { "Login Google dibatalkan atau gagal." }
                                            }
                                        } catch (e: Exception) {
                                            errorMessage = e.localizedMessage ?: "Gagal masuk dengan Google."
                                        } finally {
                                            isLoading = false
                                        }
                                    }
                                },
                                onSendEmailLinkClick = { emailInput: String ->
                                    lifecycleScope.launch {
                                        isLoading = true
                                        errorMessage = null
                                        infoMessage = null
                                        try {
                                            val cleanEmail = emailInput.trim().lowercase()
                                            if (cleanEmail.isBlank() || !cleanEmail.contains("@")) {
                                                errorMessage = "Masukkan alamat email yang valid."
                                            } else {
                                                val actionCodeSettings = ActionCodeSettings.newBuilder()
                                                    .setUrl("$AUTH_LINK_BASE_URL?email=$cleanEmail")
                                                    .setHandleCodeInApp(true)
                                                    .setAndroidPackageName(packageName, true, null)
                                                    .build()

                                                auth.sendSignInLinkToEmail(cleanEmail, actionCodeSettings).await()
                                                saveEmailForLink(cleanEmail)
                                                infoMessage = "Tautan masuk telah dikirim ke $cleanEmail. Cek kotak masuk atau folder Spam lalu buka tautan tersebut."
                                            }
                                        } catch (e: Exception) {
                                            errorMessage = e.localizedMessage ?: "Gagal mengirim Email Link."
                                        } finally {
                                            isLoading = false
                                        }
                                    }
                                },
                                onStudentRegisterSubmit = { fullName: String, username: String, email: String, password: String, kelas: String ->
                                    lifecycleScope.launch {
                                        isLoading = true
                                        errorMessage = null
                                        infoMessage = null
                                        try {
                                            val cleanName = fullName.trim()
                                            val cleanUsername = username.trim().lowercase()
                                            val cleanEmail = email.trim().lowercase()
                                            val cleanKelas = kelas.trim()

                                            if (cleanName.isBlank() || cleanUsername.isBlank() ||
                                                cleanEmail.isBlank() || password.length < 6 || cleanKelas.isBlank()
                                            ) {
                                                errorMessage = "Lengkapi semua data siswa (password minimal 6 karakter)."
                                            } else {
                                                val existingUsername = db.collection("users")
                                                    .whereEqualTo("username", cleanUsername)
                                                    .limit(1)
                                                    .get()
                                                    .await()
                                                if (!existingUsername.isEmpty) {
                                                    errorMessage = "Username sudah digunakan, pilih username lain."
                                                } else {
                                                    val created = auth.createUserWithEmailAndPassword(cleanEmail, password).await()
                                                    val uid = created.user?.uid.orEmpty()
                                                    val newStudent = RegisteredUser(
                                                        uid = uid,
                                                        fullName = cleanName,
                                                        username = cleanUsername,
                                                        email = cleanEmail,
                                                        role = UserRole.SISWA,
                                                        kelas = cleanKelas,
                                                        isActive = true
                                                    )

                                                    db.collection("users").document(uid).set(
                                                        mapOf(
                                                            "uid" to newStudent.uid,
                                                            "fullName" to newStudent.fullName,
                                                            "username" to newStudent.username,
                                                            "email" to newStudent.email,
                                                            "role" to newStudent.role.name,
                                                            "kelas" to newStudent.kelas,
                                                            "isActive" to true
                                                        )
                                                    ).await()

                                                    currentUser = newStudent
                                                    statusMessage = "Pendaftaran siswa berhasil."
                                                    loadAllSessionData(newStudent)
                                                }
                                            }
                                        } catch (e: Exception) {
                                            errorMessage = e.localizedMessage ?: "Gagal mendaftar siswa."
                                        } finally {
                                            isLoading = false
                                        }
                                    }
                                }
                            )
                        } else {
                            val activeUser = currentUser!!
                            MainAppScreen(
                                currentUser = activeUser,
                                registeredUsers = registeredUsers,
                                directoryUsers = directoryUsers,
                                wargaPiketList = wargaPiketList,
                                eskulList = eskulList,
                                eskulPembinaList = eskulPembinaList,
                                eskulPesertaList = eskulPesertaList,
                                eskulDokumentasiList = eskulDokumentasiList,
                                madingList = madingList,
                                pengumumanList = pengumumanList,
                                belajarDaringList = belajarDaringList,
                                perpustakaanList = perpustakaanList,
                                ulanganUanList = ulanganUanList,
                                absensiList = absensiList,
                                nilaiList = nilaiList,
                                bansosList = bansosList,
                                forumPosts = forumPosts,
                                friendsList = friendsList,
                                incomingFriendRequests = incomingFriendRequests,
                                outgoingFriendRequests = outgoingFriendRequests,
                                appsScriptUrl = appsScriptUrl,
                                statusMessage = statusMessage,
                                onSaveAppsScriptUrl = { newUrl: String ->
                                    val clean = newUrl.trim()
                                    saveAppsScriptUrl(clean)
                                    appsScriptUrl = clean
                                    statusMessage = "URL Google Apps Script tersimpan."
                                },
                                onExportModuleToSheet = { modul: String, rows: List<Pair<String, String>> ->
                                    lifecycleScope.launch {
                                        try {
                                            if (rows.isEmpty()) {
                                                statusMessage = "Tidak ada data $modul untuk direkap."
                                            } else {
                                                rows.forEach { pair: Pair<String, String> ->
                                                    postRekapRow(
                                                        scriptUrl = appsScriptUrl,
                                                        modul = modul,
                                                        actor = activeUser,
                                                        kelas = activeUser.kelas,
                                                        judulOrNama = pair.first,
                                                        detailOrStatus = pair.second
                                                    )
                                                }
                                                statusMessage = "Rekap $modul (${rows.size} baris) terkirim ke Spreadsheet."
                                            }
                                        } catch (e: Exception) {
                                            statusMessage = e.localizedMessage ?: "Gagal merekap ke Spreadsheet."
                                        }
                                    }
                                },
                                onRegisterUser = { fullName: String, username: String, email: String, password: String, role: UserRole, kelas: String ->
                                    lifecycleScope.launch {
                                        try {
                                            val cleanName = fullName.trim()
                                            val cleanUsername = username.trim().lowercase()
                                            val cleanEmail = email.trim().lowercase()
                                            if (cleanName.isBlank() || cleanUsername.isBlank() ||
                                                cleanEmail.isBlank() || password.length < 6
                                            ) {
                                                statusMessage = "Data pendaftaran pengguna belum lengkap."
                                            } else {
                                                val created = auth.createUserWithEmailAndPassword(cleanEmail, password).await()
                                                val uid = created.user?.uid.orEmpty()
                                                db.collection("users").document(uid).set(
                                                    mapOf(
                                                        "uid" to uid,
                                                        "fullName" to cleanName,
                                                        "username" to cleanUsername,
                                                        "email" to cleanEmail,
                                                        "role" to role.name,
                                                        "kelas" to kelas.trim(),
                                                        "isActive" to true
                                                    )
                                                ).await()
                                                statusMessage = "Akun $cleanName berhasil didaftarkan."
                                                loadAllSessionData(activeUser)
                                            }
                                        } catch (e: Exception) {
                                            statusMessage = e.localizedMessage ?: "Gagal mendaftarkan pengguna."
                                        }
                                    }
                                },
                                onToggleActive = { target: RegisteredUser ->
                                    lifecycleScope.launch {
                                        try {
                                            db.collection("users").document(target.uid)
                                                .update("isActive", !target.isActive)
                                                .await()
                                            statusMessage = "Status ${target.fullName} diperbarui."
                                            loadAllSessionData(activeUser)
                                        } catch (e: Exception) {
                                            statusMessage = e.localizedMessage ?: "Gagal mengubah status."
                                        }
                                    }
                                },
                                onUpdateSelfProfile = { newName: String, newKelas: String ->
                                    lifecycleScope.launch {
                                        try {
                                            val cleanName = newName.trim()
                                            val cleanKelas = newKelas.trim()
                                            if (cleanName.isBlank()) {
                                                statusMessage = "Nama lengkap tidak boleh kosong."
                                            } else {
                                                db.collection("users").document(activeUser.uid)
                                                    .update(mapOf("fullName" to cleanName, "kelas" to cleanKelas))
                                                    .await()
                                                val updated = activeUser.copy(fullName = cleanName, kelas = cleanKelas)
                                                currentUser = updated
                                                statusMessage = "Profil berhasil diperbarui."
                                                loadAllSessionData(updated)
                                            }
                                        } catch (e: Exception) {
                                            statusMessage = e.localizedMessage ?: "Gagal memperbarui profil."
                                        }
                                    }
                                },
                                onSaveWargaPiket = { existingId: String?, hariVal: String, namaVal: String, kategoriVal: String, kelasVal: String, jabatanVal: String, jamPiketVal: String, areaPiketVal: String, tugasVal: String ->
                                    lifecycleScope.launch {
                                        try {
                                            if (namaVal.isBlank()) {
                                                statusMessage = "Nama petugas wajib diisi."
                                                return@launch
                                            }
                                            val finalKelas = if (activeUser.role == UserRole.WALI_KELAS) {
                                                activeUser.kelas.ifBlank { kelasVal.trim() }
                                            } else {
                                                kelasVal.trim()
                                            }
                                            val payload = mapOf(
                                                "hari" to hariVal.trim(),
                                                "namaPetugas" to namaVal.trim(),
                                                "kategoriJabatan" to kategoriVal.trim(),
                                                "kelas" to finalKelas,
                                                "jabatan" to jabatanVal.trim(),
                                                "jamPiket" to jamPiketVal.trim(),
                                                "areaPiket" to areaPiketVal.trim(),
                                                "tugasPiket" to tugasVal.trim(),
                                                "targetUid" to activeUser.uid,
                                                "updatedAt" to System.currentTimeMillis()
                                            )
                                            if (existingId.isNullOrBlank()) {
                                                db.collection("warga_piket").add(payload).await()
                                            } else {
                                                db.collection("warga_piket").document(existingId).set(payload).await()
                                            }
                                            statusMessage = "Jadwal Warga & Piket tersimpan."
                                            loadAllSessionData(activeUser)
                                        } catch (e: Exception) {
                                            statusMessage = e.localizedMessage ?: "Gagal menyimpan jadwal piket."
                                        }
                                    }
                                },
                                onDeleteWargaPiket = { item: WargaPiketItem ->
                                    lifecycleScope.launch {
                                        try {
                                            db.collection("warga_piket").document(item.id).delete().await()
                                            statusMessage = "Data piket ${item.namaPetugas} dihapus."
                                            loadAllSessionData(activeUser)
                                        } catch (e: Exception) {
                                            statusMessage = e.localizedMessage ?: "Gagal menghapus data piket."
                                        }
                                    }
                                },
                                onSyncAbsensiAndPiket = { targets: List<PiketSyncTarget>, st: AttendanceStatus ->
                                    lifecycleScope.launch {
                                        try {
                                            val now = System.currentTimeMillis()
                                            val tgl = formatTanggalWib(now)
                                            val jam = formatJamMasukWib(now)
                                            val cycle = currentAttendanceCycleKeyWib(now)
                                            targets.forEach { t ->
                                                db.collection("absensi").add(
                                                    mapOf(
                                                        "tanggal" to tgl,
                                                        "jamMasuk" to jam,
                                                        "cycleKey" to cycle,
                                                        "kelas" to t.kelas,
                                                        "siswaId" to t.targetUid,
                                                        "siswaNama" to t.namaPetugas,
                                                        "status" to st.name,
                                                        "createdAt" to now
                                                    )
                                                ).await()
                                            }
                                            statusMessage = "Sinkronisasi ${targets.size} petugas piket ke absensi berhasil."
                                            loadAllSessionData(activeUser)
                                        } catch (e: Exception) {
                                            statusMessage = e.localizedMessage ?: "Gagal menyinkronkan absensi piket."
                                        }
                                    }
                                },
                                onSaveEskulPembina = { existingId: String?, pembinaVal: String, kategoriVal: String, cabangVal: String, hariVal: String, waktuVal: String, lokasiVal: String ->
                                    lifecycleScope.launch {
                                        try {
                                            val isAdminOrKepsek = activeUser.role in listOf(
                                                UserRole.ADMIN_UTAMA,
                                                UserRole.KEPALA_SEKOLAH
                                            )
                                            if (!isAdminOrKepsek) {
                                                statusMessage = "Hanya Admin Utama dan Kepala Sekolah yang dapat menetapkan pembina eskul."
                                                return@launch
                                            }
                                            if (pembinaVal.isBlank() || cabangVal.isBlank() || hariVal.isBlank()) {
                                                statusMessage = "Nama/email pembina, cabang eskul, dan hari wajib diisi."
                                                return@launch
                                            }
                                            val cleanWaktu = waktuVal.trim().ifBlank { "14:00 WIB" }
                                            val payload = mapOf(
                                                "pembinaNamaOrEmail" to pembinaVal.trim(),
                                                "kategoriPembina" to kategoriVal.trim().ifBlank { "Guru" },
                                                "cabangEskul" to cabangVal.trim(),
                                                "hari" to hariVal.trim(),
                                                "waktuWib" to cleanWaktu,
                                                "lokasi" to lokasiVal.trim(),
                                                "isActiveAssigned" to true,
                                                "updatedAt" to System.currentTimeMillis()
                                            )
                                            if (existingId.isNullOrBlank()) {
                                                db.collection("eskul_pembina").add(payload).await()
                                            } else {
                                                db.collection("eskul_pembina").document(existingId).set(payload).await()
                                            }
                                            statusMessage = "Pembina eskul ${pembinaVal.trim()} ditetapkan."
                                            loadAllSessionData(activeUser)
                                        } catch (e: Exception) {
                                            statusMessage = e.localizedMessage ?: "Gagal menetapkan pembina eskul."
                                        }
                                    }
                                },
                                onDeleteEskulPembina = { item: EskulPembinaItem ->
                                    lifecycleScope.launch {
                                        try {
                                            db.collection("eskul_pembina").document(item.id).delete().await()
                                            statusMessage = "Cabang eskul ${item.cabangEskul} dihapus."
                                            loadAllSessionData(activeUser)
                                        } catch (e: Exception) {
                                            statusMessage = e.localizedMessage ?: "Gagal menghapus data eskul."
                                        }
                                    }
                                },
                                onSaveEskulPeserta = { existingId: String?, namaSiswaVal: String, kelasVal: String, cabangVal: String ->
                                    lifecycleScope.launch {
                                        try {
                                            val isSiswa = activeUser.role == UserRole.SISWA
                                            val finalNama = if (isSiswa) activeUser.fullName else namaSiswaVal.trim()
                                            val finalKelas = if (isSiswa) activeUser.kelas.ifBlank { ESKUL_CLASSES.first() } else kelasVal.trim()
                                            if (finalNama.isBlank()) {
                                                statusMessage = "Nama peserta wajib diisi."
                                                return@launch
                                            }
                                            val payload = mapOf(
                                                "siswaUid" to if (isSiswa) activeUser.uid else "",
                                                "namaSiswa" to finalNama,
                                                "kelas" to finalKelas,
                                                "cabangEskul" to cabangVal.trim(),
                                                "updatedAt" to System.currentTimeMillis()
                                            )
                                            if (existingId.isNullOrBlank()) {
                                                db.collection("eskul_peserta").add(payload).await()
                                            } else {
                                                db.collection("eskul_peserta").document(existingId).set(payload).await()
                                            }
                                            statusMessage = "Peserta eskul $finalNama tersimpan."
                                            loadAllSessionData(activeUser)
                                        } catch (e: Exception) {
                                            statusMessage = e.localizedMessage ?: "Gagal menyimpan peserta eskul."
                                        }
                                    }
                                },
                                onDeleteEskulPeserta = { peserta: EskulPesertaItem ->
                                    lifecycleScope.launch {
                                        try {
                                            db.collection("eskul_peserta").document(peserta.id).delete().await()
                                            statusMessage = "Peserta ${peserta.namaSiswa} dihapus."
                                            loadAllSessionData(activeUser)
                                        } catch (e: Exception) {
                                            statusMessage = e.localizedMessage ?: "Gagal menghapus peserta eskul."
                                        }
                                    }
                                },
                                onSaveEskulDokumentasi = { cabangVal: String, namaKelompokVal: String, fotoBase64Val: String, namaFileVal: String, catatanVal: String ->
                                    lifecycleScope.launch {
                                        try {
                                            if (catatanVal.isBlank()) {
                                                statusMessage = "Catatan kegiatan wajib diisi."
                                                return@launch
                                            }
                                            db.collection("eskul_dokumentasi").add(
                                                mapOf(
                                                    "cabangEskul" to cabangVal.trim(),
                                                    "namaSiswaAtauKelompok" to namaKelompokVal.trim(),
                                                    "fotoBase64" to fotoBase64Val,
                                                    "namaFileFoto" to namaFileVal.trim(),
                                                    "catatanKemajuan" to catatanVal.trim(),
                                                    "authorUid" to activeUser.uid,
                                                    "authorName" to activeUser.fullName,
                                                    "createdAt" to System.currentTimeMillis()
                                                )
                                            ).await()
                                            statusMessage = "Dokumentasi eskul tersimpan."
                                            loadAllSessionData(activeUser)
                                        } catch (e: Exception) {
                                            statusMessage = e.localizedMessage ?: "Gagal menyimpan dokumentasi eskul."
                                        }
                                    }
                                },
                                onSaveMading = { existingId: String?, kategoriVal: String, judulVal: String, namaVal: String, kelasVal: String, isiVal: String, fotoBase64Val: String, namaFileFotoVal: String ->
                                    lifecycleScope.launch {
                                        try {
                                            if (judulVal.isBlank()) {
                                                statusMessage = "Judul kegiatan wajib diisi."
                                                return@launch
                                            }
                                            val isMadingSekolah = kategoriVal.equals("Mading Sekolah", ignoreCase = true)
                                            if (isMadingSekolah && activeUser.role == UserRole.SISWA) {
                                                statusMessage = "Siswa hanya dapat melihat Mading Sekolah."
                                                return@launch
                                            }
                                            val now = System.currentTimeMillis()
                                            val tanggalNow = formatTanggalWib(now)
                                            val waktuNow = formatWaktuMadingWib(now)
                                            val finalNama = when {
                                                isMadingSekolah && activeUser.role != UserRole.ADMIN_UTAMA -> activeUser.fullName
                                                !isMadingSekolah && activeUser.role == UserRole.SISWA -> activeUser.fullName
                                                else -> namaVal.trim().ifBlank { activeUser.fullName }
                                            }
                                            val finalKelas = when {
                                                isMadingSekolah -> ""
                                                activeUser.role == UserRole.SISWA || activeUser.role == UserRole.WALI_KELAS -> {
                                                    activeUser.kelas.ifBlank { kelasVal.trim() }
                                                }
                                                else -> kelasVal.trim()
                                            }
                                            val payload = mapOf(
                                                "kategori" to if (isMadingSekolah) "Mading Sekolah" else "Mading Kelas",
                                                "judul" to judulVal.trim(),
                                                "karyaOleh" to finalNama,
                                                "kelas" to finalKelas,
                                                "isi" to isiVal.trim(),
                                                "fotoBase64" to fotoBase64Val,
                                                "namaFileFoto" to namaFileFotoVal.trim(),
                                                "authorUid" to activeUser.uid,
                                                "authorRole" to activeUser.role.name,
                                                "tanggalLabel" to tanggalNow,
                                                "waktuLabel" to waktuNow,
                                                "createdAt" to now
                                            )
                                            if (existingId.isNullOrBlank()) {
                                                db.collection("mading").add(payload).await()
                                            } else {
                                                db.collection("mading").document(existingId).set(payload).await()
                                            }
                                            statusMessage = "Postingan ${if (isMadingSekolah) "Mading Sekolah" else "Mading Kelas"} tersimpan."
                                            loadAllSessionData(activeUser)
                                        } catch (e: Exception) {
                                            statusMessage = e.localizedMessage ?: "Gagal menyimpan postingan Mading."
                                        }
                                    }
                                },
                                onDeleteMading = { item: MadingItem ->
                                    lifecycleScope.launch {
                                        try {
                                            db.collection("mading").document(item.id).delete().await()
                                            statusMessage = "Postingan \"${item.judul}\" dihapus."
                                            loadAllSessionData(activeUser)
                                        } catch (e: Exception) {
                                            statusMessage = e.localizedMessage ?: "Gagal menghapus postingan Mading."
                                        }
                                    }
                                },
                                onCreateEskul = { _: String, _: String, _: String, _: String -> },
                                onCreateMading = { _: String, _: String, _: String, _: String, _: String -> },
                                onCreatePengumuman = { judulVal: String, isiVal: String ->
                                    lifecycleScope.launch {
                                        try {
                                            if (judulVal.isBlank() || isiVal.isBlank()) {
                                                statusMessage = "Judul dan isi pengumuman wajib diisi."
                                                return@launch
                                            }
                                            db.collection("pengumuman").add(
                                                mapOf(
                                                    "judul" to judulVal.trim(),
                                                    "isi" to isiVal.trim(),
                                                    "authorName" to activeUser.fullName,
                                                    "authorRole" to activeUser.role.label,
                                                    "createdAt" to System.currentTimeMillis()
                                                )
                                            ).await()
                                            statusMessage = "Pengumuman dipublikasikan."
                                            loadAllSessionData(activeUser)
                                        } catch (e: Exception) {
                                            statusMessage = e.localizedMessage ?: "Gagal menyimpan pengumuman."
                                        }
                                    }
                                },
                                onCreateBelajarDaring = { kelasVal: String, mapelVal: String, judulVal: String, tautanVal: String ->
                                    lifecycleScope.launch {
                                        try {
                                            db.collection("belajar_daring").add(
                                                mapOf(
                                                    "kelas" to kelasVal.trim(),
                                                    "mapel" to mapelVal.trim(),
                                                    "judulMateri" to judulVal.trim(),
                                                    "tautanAtauTugas" to tautanVal.trim(),
                                                    "guruNama" to activeUser.fullName,
                                                    "createdAt" to System.currentTimeMillis()
                                                )
                                            ).await()
                                            statusMessage = "Materi belajar daring tersimpan."
                                            loadAllSessionData(activeUser)
                                        } catch (e: Exception) {
                                            statusMessage = e.localizedMessage ?: "Gagal menyimpan materi."
                                        }
                                    }
                                },
                                onCreatePerpustakaan = { kodeVal: String, judulVal: String, penulisVal: String, kategoriVal: String ->
                                    lifecycleScope.launch {
                                        try {
                                            db.collection("perpustakaan").add(
                                                mapOf(
                                                    "kodeBuku" to kodeVal.trim(),
                                                    "judulBuku" to judulVal.trim(),
                                                    "penulis" to penulisVal.trim(),
                                                    "kategori" to kategoriVal.trim(),
                                                    "statusTersedia" to "Tersedia",
                                                    "createdAt" to System.currentTimeMillis()
                                                )
                                            ).await()
                                            statusMessage = "Buku perpustakaan tersimpan."
                                            loadAllSessionData(activeUser)
                                        } catch (e: Exception) {
                                            statusMessage = e.localizedMessage ?: "Gagal menyimpan buku."
                                        }
                                    }
                                },
                                onCreateUlanganUan = { kelasVal: String, mapelVal: String, jenisVal: String, waktuVal: String, ruangVal: String ->
                                    lifecycleScope.launch {
                                        try {
                                            db.collection("ulangan_uan").add(
                                                mapOf(
                                                    "kelas" to kelasVal.trim(),
                                                    "mapel" to mapelVal.trim(),
                                                    "jenisUjian" to jenisVal.trim(),
                                                    "tanggalWaktu" to waktuVal.trim(),
                                                    "tautanAtauRuang" to ruangVal.trim(),
                                                    "createdAt" to System.currentTimeMillis()
                                                )
                                            ).await()
                                            statusMessage = "Jadwal ujian tersimpan."
                                            loadAllSessionData(activeUser)
                                        } catch (e: Exception) {
                                            statusMessage = e.localizedMessage ?: "Gagal menyimpan jadwal ujian."
                                        }
                                    }
                                },
                                onCreateAbsensi = { kelasVal: String, siswaIdVal: String, siswaNamaVal: String, _: String, st: AttendanceStatus ->
                                    lifecycleScope.launch {
                                        try {
                                            val now = System.currentTimeMillis()
                                            db.collection("absensi").add(
                                                mapOf(
                                                    "tanggal" to formatTanggalWib(now),
                                                    "jamMasuk" to formatJamMasukWib(now),
                                                    "cycleKey" to currentAttendanceCycleKeyWib(now),
                                                    "kelas" to kelasVal.trim(),
                                                    "siswaId" to siswaIdVal.ifBlank { activeUser.uid },
                                                    "siswaNama" to siswaNamaVal.trim().ifBlank { activeUser.fullName },
                                                    "status" to st.name,
                                                    "createdAt" to now
                                                )
                                            ).await()
                                            statusMessage = "Absensi tersimpan."
                                            loadAllSessionData(activeUser)
                                        } catch (e: Exception) {
                                            statusMessage = e.localizedMessage ?: "Gagal menyimpan absensi."
                                        }
                                    }
                                },
                                onCreateNilai = { kelasVal: String, mapelVal: String, _: String, siswaNamaVal: String, jenisVal: String, skorVal: Double ->
                                    lifecycleScope.launch {
                                        try {
                                            db.collection("nilai").add(
                                                mapOf(
                                                    "kelas" to kelasVal.trim(),
                                                    "mapel" to mapelVal.trim(),
                                                    "siswaNama" to siswaNamaVal.trim(),
                                                    "jenisPenilaian" to jenisVal.trim(),
                                                    "skor" to skorVal,
                                                    "createdAt" to System.currentTimeMillis()
                                                )
                                            ).await()
                                            statusMessage = "Nilai tersimpan."
                                            loadAllSessionData(activeUser)
                                        } catch (e: Exception) {
                                            statusMessage = e.localizedMessage ?: "Gagal menyimpan nilai."
                                        }
                                    }
                                },
                                onCreateBansos = { programVal: String, _: String, siswaNamaVal: String, kelasVal: String, statusVal: String, catatanVal: String ->
                                    lifecycleScope.launch {
                                        try {
                                            db.collection("bansos").add(
                                                mapOf(
                                                    "program" to programVal.trim(),
                                                    "siswaNama" to siswaNamaVal.trim(),
                                                    "kelas" to kelasVal.trim(),
                                                    "statusPenyaluran" to statusVal.trim(),
                                                    "catatan" to catatanVal.trim(),
                                                    "createdAt" to System.currentTimeMillis()
                                                )
                                            ).await()
                                            statusMessage = "Data program tersimpan."
                                            loadAllSessionData(activeUser)
                                        } catch (e: Exception) {
                                            statusMessage = e.localizedMessage ?: "Gagal menyimpan data program."
                                        }
                                    }
                                },
                                onCreateForumPost = { titleVal: String, categoryVal: String, contentVal: String ->
                                    lifecycleScope.launch {
                                        try {
                                            if (titleVal.isBlank() || contentVal.isBlank()) {
                                                statusMessage = "Judul dan isi forum wajib diisi."
                                                return@launch
                                            }
                                            db.collection("forum_posts").add(
                                                mapOf(
                                                    "title" to titleVal.trim(),
                                                    "category" to categoryVal.trim().ifBlank { "Umum" },
                                                    "content" to contentVal.trim(),
                                                    "authorUid" to activeUser.uid,
                                                    "authorName" to activeUser.fullName,
                                                    "authorRole" to activeUser.role.label,
                                                    "authorKelas" to activeUser.kelas,
                                                    "createdAt" to System.currentTimeMillis()
                                                )
                                            ).await()
                                            statusMessage = "Topik forum terkirim."
                                            loadAllSessionData(activeUser)
                                        } catch (e: Exception) {
                                            statusMessage = e.localizedMessage ?: "Gagal mengirim topik forum."
                                        }
                                    }
                                },
                                onReplyForumPost = { postIdVal: String, replyContent: String ->
                                    lifecycleScope.launch {
                                        try {
                                            if (replyContent.isBlank()) {
                                                statusMessage = "Isi balasan tidak boleh kosong."
                                                return@launch
                                            }
                                            db.collection("forum_posts")
                                                .document(postIdVal)
                                                .collection("replies")
                                                .add(
                                                    mapOf(
                                                        "content" to replyContent.trim(),
                                                        "authorUid" to activeUser.uid,
                                                        "authorName" to activeUser.fullName,
                                                        "authorRole" to activeUser.role.label,
                                                        "createdAt" to System.currentTimeMillis()
                                                    )
                                                )
                                                .await()
                                            statusMessage = "Balasan terkirim."
                                            loadAllSessionData(activeUser)
                                        } catch (e: Exception) {
                                            statusMessage = e.localizedMessage ?: "Gagal mengirim balasan."
                                        }
                                    }
                                },
                                onDeleteForumPost = { postIdVal: String ->
                                    lifecycleScope.launch {
                                        try {
                                            db.collection("forum_posts").document(postIdVal).delete().await()
                                            statusMessage = "Topik forum dihapus."
                                            loadAllSessionData(activeUser)
                                        } catch (e: Exception) {
                                            statusMessage = e.localizedMessage ?: "Gagal menghapus topik forum."
                                        }
                                    }
                                },
                                onSendFriendRequest = { targetUser: RegisteredUser ->
                                    lifecycleScope.launch {
                                        try {
                                            db.collection("friend_requests").add(
                                                mapOf(
                                                    "fromUid" to activeUser.uid,
                                                    "fromName" to activeUser.fullName,
                                                    "fromUsername" to activeUser.username,
                                                    "fromKelas" to activeUser.kelas,
                                                    "fromRole" to activeUser.role.name,
                                                    "toUid" to targetUser.uid,
                                                    "toName" to targetUser.fullName,
                                                    "toUsername" to targetUser.username,
                                                    "status" to FriendRequestStatus.PENDING.name,
                                                    "createdAt" to System.currentTimeMillis()
                                                )
                                            ).await()
                                            statusMessage = "Permintaan pertemanan dikirim ke ${targetUser.fullName}."
                                            loadAllSessionData(activeUser)
                                        } catch (e: Exception) {
                                            statusMessage = e.localizedMessage ?: "Gagal mengirim permintaan."
                                        }
                                    }
                                },
                                onAcceptFriendRequest = { req: FriendRequestItem ->
                                    lifecycleScope.launch {
                                        try {
                                            db.collection("friend_requests").document(req.id)
                                                .update("status", FriendRequestStatus.ACCEPTED.name)
                                                .await()
                                            val now = System.currentTimeMillis()
                                            db.collection("friends").document(activeUser.uid)
                                                .collection("list").document(req.fromUid)
                                                .set(
                                                    mapOf(
                                                        "uid" to req.fromUid,
                                                        "fullName" to req.fromName,
                                                        "username" to req.fromUsername,
                                                        "role" to req.fromRole.name,
                                                        "kelas" to req.fromKelas,
                                                        "since" to now
                                                    )
                                                ).await()
                                            db.collection("friends").document(req.fromUid)
                                                .collection("list").document(activeUser.uid)
                                                .set(
                                                    mapOf(
                                                        "uid" to activeUser.uid,
                                                        "fullName" to activeUser.fullName,
                                                        "username" to activeUser.username,
                                                        "role" to activeUser.role.name,
                                                        "kelas" to activeUser.kelas,
                                                        "since" to now
                                                    )
                                                ).await()
                                            statusMessage = "Pertemanan dengan ${req.fromName} diterima."
                                            loadAllSessionData(activeUser)
                                        } catch (e: Exception) {
                                            statusMessage = e.localizedMessage ?: "Gagal menerima pertemanan."
                                        }
                                    }
                                },
                                onRejectFriendRequest = { req: FriendRequestItem ->
                                    lifecycleScope.launch {
                                        try {
                                            db.collection("friend_requests").document(req.id)
                                                .update("status", FriendRequestStatus.REJECTED.name)
                                                .await()
                                            statusMessage = "Permintaan pertemanan ditolak."
                                            loadAllSessionData(activeUser)
                                        } catch (e: Exception) {
                                            statusMessage = e.localizedMessage ?: "Gagal menolak permintaan."
                                        }
                                    }
                                },
                                onAddFriendByQrPayload = { payload: String ->
                                    lifecycleScope.launch {
                                        try {
                                            val clean = payload.trim()
                                            val targetUid = clean.removePrefix("pancawati.sdn:user:").trim()
                                            val matched = directoryUsers.firstOrNull {
                                                it.uid == targetUid || it.qrPayload() == clean
                                            }
                                            if (matched == null || matched.uid == activeUser.uid) {
                                                statusMessage = "Kode QR tidak valid atau milik akun sendiri."
                                                return@launch
                                            }
                                            val now = System.currentTimeMillis()
                                            db.collection("friends").document(activeUser.uid)
                                                .collection("list").document(matched.uid)
                                                .set(
                                                    mapOf(
                                                        "uid" to matched.uid,
                                                        "fullName" to matched.fullName,
                                                        "username" to matched.username,
                                                        "role" to matched.role.name,
                                                        "kelas" to matched.kelas,
                                                        "since" to now
                                                    )
                                                ).await()
                                            statusMessage = "${matched.fullName} ditambahkan ke daftar teman."
                                            loadAllSessionData(activeUser)
                                        } catch (e: Exception) {
                                            statusMessage = e.localizedMessage ?: "Gagal menambah teman via QR."
                                        }
                                    }
                                },
                                onLogout = {
                                    lifecycleScope.launch {
                                        auth.signOut()
                                        currentUser = null
                                        clearSessionLists()
                                        statusMessage = null
                                        errorMessage = null
                                        infoMessage = null
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractEmailLinkFromIntent(intent)
    }

    private fun extractEmailLinkFromIntent(incomingIntent: Intent?) {
        val link = incomingIntent?.data?.toString()
        if (!link.isNullOrBlank() && auth.isSignInWithEmailLink(link)) {
            pendingEmailLink = link
        }
    }

    private fun saveEmailForLink(email: String) {
        getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_EMAIL_FOR_LINK, email)
            .apply()
    }

    private fun getSavedEmailForLink(): String? {
        return getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_EMAIL_FOR_LINK, null)
    }

    private fun clearSavedEmailForLink() {
        getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_EMAIL_FOR_LINK)
            .apply()
    }

    private fun saveAppsScriptUrl(url: String) {
        getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_APPS_SCRIPT_URL, url)
            .apply()
    }

    private fun getSavedAppsScriptUrl(): String {
        return getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_APPS_SCRIPT_URL, "")
            .orEmpty()
    }
}
