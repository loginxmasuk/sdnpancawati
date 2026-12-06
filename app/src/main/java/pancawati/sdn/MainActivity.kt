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
import pancawati.sdn.model.EskulItem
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
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Menghitung kunci siklus 24 jam dengan reset otomatis setiap pukul 06.00 WIB (Asia/Jakarta).
 */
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

        private const val PRIORITY_ADMIN_USERNAME = "admin"
        private const val PRIORITY_ADMIN_EMAIL = "sdnpancawatiku@gmail.com"
        private const val PRIORITY_ADMIN_PASSWORD = "naura2017"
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

                fun isPriorityAdminCredential(identifier: String, rawPassword: String): Boolean {
                    val cleanId = identifier.trim().lowercase()
                    val isAdminId = cleanId == PRIORITY_ADMIN_USERNAME || cleanId == PRIORITY_ADMIN_EMAIL
                    return isAdminId && rawPassword == PRIORITY_ADMIN_PASSWORD
                }

                fun parseRole(rawRole: String, email: String, username: String): UserRole {
                    val cleanEmail = email.trim().lowercase()
                    val cleanUsername = username.trim().lowercase()
                    if (cleanEmail == PRIORITY_ADMIN_EMAIL || cleanUsername == PRIORITY_ADMIN_USERNAME) {
                        return UserRole.ADMIN_UTAMA
                    }
                    return UserRole.entries.firstOrNull {
                        it.name.equals(rawRole.trim(), ignoreCase = true)
                    } ?: UserRole.SISWA
                }

                fun getWebClientIdOrEmpty(): String {
                    val resId = resources.getIdentifier(
                        "default_web_client_id",
                        "string",
                        packageName
                    )
                    return if (resId != 0) getString(resId).trim() else ""
                }

                suspend fun createFriendRequestDocument(fromUser: RegisteredUser, toUser: RegisteredUser) {
                    val docId = "${fromUser.uid}_${toUser.uid}"
                    db.collection("friend_requests").document(docId).set(
                        mapOf(
                            "fromUid" to fromUser.uid,
                            "fromName" to fromUser.fullName,
                            "fromUsername" to fromUser.username,
                            "fromKelas" to fromUser.kelas,
                            "fromRole" to fromUser.role.name,
                            "fromEmail" to fromUser.email,
                            "toUid" to toUser.uid,
                            "toName" to toUser.fullName,
                            "toUsername" to toUser.username,
                            "status" to FriendRequestStatus.PENDING.name,
                            "createdAt" to System.currentTimeMillis()
                        )
                    ).await()
                }

                suspend fun loadAllSessionData(user: RegisteredUser?) {
                    if (user == null || !user.isActive) {
                        clearSessionLists()
                        return
                    }

                    val wargaSnap = db.collection("warga_piket").limit(100).get().await()
                    wargaPiketList = wargaSnap.documents.map { doc ->
                        val kat = doc.getString("kategoriJabatan").orEmpty().ifBlank {
                            doc.getString("jabatan").orEmpty().ifBlank { "Siswa" }
                        }
                        val kls = doc.getString("kelas").orEmpty().ifBlank {
                            if (kat.equals("Siswa", ignoreCase = true)) "Kelas 1" else "Staf / Umum"
                        }
                        WargaPiketItem(
                            id = doc.id,
                            hari = doc.getString("hari").orEmpty().ifBlank { "Senin" },
                            namaPetugas = doc.getString("namaPetugas").orEmpty(),
                            kategoriJabatan = kat,
                            kelas = kls,
                            jabatan = doc.getString("jabatan").orEmpty().ifBlank { kat },
                            tugasPiket = doc.getString("tugasPiket").orEmpty(),
                            targetUid = doc.getString("targetUid").orEmpty()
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

                    val madingSnap = db.collection("mading")
                        .orderBy("createdAt", Query.Direction.DESCENDING)
                        .limit(30)
                        .get()
                        .await()
                    madingList = madingSnap.documents.map { doc ->
                        val kelasVal = doc.getString("kelas").orEmpty()
                        MadingItem(
                            id = doc.id,
                            kategori = doc.getString("kategori").orEmpty().ifBlank {
                                if (kelasVal.isBlank()) "Mading Sekolah" else "Mading Kelas"
                            },
                            judul = doc.getString("judul").orEmpty(),
                            karyaOleh = doc.getString("karyaOleh").orEmpty(),
                            kelas = kelasVal,
                            isi = doc.getString("isi").orEmpty()
                        )
                    }

                    val pengumumanSnap = db.collection("pengumuman")
                        .orderBy("createdAt", Query.Direction.DESCENDING)
                        .limit(30)
                        .get()
                        .await()
                    pengumumanList = pengumumanSnap.documents.map { doc ->
                        PengumumanItem(
                            id = doc.id,
                            judul = doc.getString("judul").orEmpty(),
                            isi = doc.getString("isi").orEmpty(),
                            authorName = doc.getString("authorName").orEmpty(),
                            authorRole = doc.getString("authorRole").orEmpty()
                        )
                    }

                    val daringSnap = if (user.role == UserRole.SISWA && user.kelas.isNotBlank()) {
                        db.collection("belajar_daring").whereEqualTo("kelas", user.kelas).limit(30).get().await()
                    } else {
                        db.collection("belajar_daring").limit(30).get().await()
                    }
                    belajarDaringList = daringSnap.documents.map { doc ->
                        BelajarDaringItem(
                            id = doc.id,
                            kelas = doc.getString("kelas").orEmpty(),
                            mapel = doc.getString("mapel").orEmpty(),
                            judulMateri = doc.getString("judulMateri").orEmpty(),
                            tautanAtauTugas = doc.getString("tautanAtauTugas")
                                .orEmpty()
                                .ifBlank { doc.getString("tautanAtauRuang").orEmpty() },
                            guruNama = doc.getString("guruNama").orEmpty()
                        )
                    }

                    val perpusSnap = db.collection("perpustakaan").limit(30).get().await()
                    perpustakaanList = perpusSnap.documents.map { doc ->
                        val statusText = when (val rawStatus = doc.get("statusTersedia")) {
                            is Boolean -> if (rawStatus) "Tersedia" else "Dipinjam"
                            is String -> rawStatus.ifBlank { "Tersedia" }
                            else -> "Tersedia"
                        }
                        PerpustakaanItem(
                            id = doc.id,
                            kodeBuku = doc.getString("kodeBuku").orEmpty(),
                            judulBuku = doc.getString("judulBuku").orEmpty(),
                            penulis = doc.getString("penulis").orEmpty(),
                            kategori = doc.getString("kategori").orEmpty(),
                            statusTersedia = statusText
                        )
                    }

                    val ujianSnap = if (user.role == UserRole.SISWA && user.kelas.isNotBlank()) {
                        db.collection("ulangan_uan").whereEqualTo("kelas", user.kelas).limit(30).get().await()
                    } else {
                        db.collection("ulangan_uan").limit(30).get().await()
                    }
                    ulanganUanList = ujianSnap.documents.map { doc ->
                        UlanganUanItem(
                            id = doc.id,
                            kelas = doc.getString("kelas").orEmpty(),
                            mapel = doc.getString("mapel").orEmpty(),
                            jenisUjian = doc.getString("jenisUjian").orEmpty(),
                            tanggalWaktu = doc.getString("tanggalWaktu").orEmpty(),
                            tautanAtauRuang = doc.getString("tautanAtauRuang")
                                .orEmpty()
                                .ifBlank { doc.getString("keterangan").orEmpty() }
                        )
                    }

                    val absensiSnap = db.collection("absensi")
                        .orderBy("createdAt", Query.Direction.DESCENDING)
                        .limit(100)
                        .get()
                        .await()
                    absensiList = absensiSnap.documents.map { doc ->
                        val rawStatus = doc.getString("status").orEmpty()
                        val parsedStatus = AttendanceStatus.entries.firstOrNull {
                            it.name.equals(rawStatus, ignoreCase = true) ||
                                it.label.equals(rawStatus, ignoreCase = true)
                        } ?: AttendanceStatus.HADIR
                        AbsensiItem(
                            id = doc.id,
                            tanggal = doc.getString("tanggal").orEmpty(),
                            jamMasuk = doc.getString("jamMasuk").orEmpty(),
                            cycleKey = doc.getString("cycleKey").orEmpty(),
                            kelas = doc.getString("kelas").orEmpty(),
                            siswaId = doc.getString("siswaId").orEmpty(),
                            siswaNama = doc.getString("siswaNama").orEmpty(),
                            status = parsedStatus
                        )
                    }

                    val nilaiSnap = when (user.role) {
                        UserRole.ADMIN_UTAMA, UserRole.KEPALA_SEKOLAH -> {
                            db.collection("nilai").limit(30).get().await()
                        }
                        UserRole.WALI_KELAS, UserRole.GURU -> {
                            db.collection("nilai").whereEqualTo("kelas", user.kelas).limit(30).get().await()
                        }
                        else -> {
                            db.collection("nilai").whereEqualTo("siswaId", user.uid).limit(30).get().await()
                        }
                    }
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

                    val bansosSnap = if (user.role == UserRole.SISWA) {
                        db.collection("bansos").whereEqualTo("siswaId", user.uid).limit(30).get().await()
                    } else {
                        db.collection("bansos").limit(30).get().await()
                    }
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
                        .limit(25)
                        .get()
                        .await()
                    forumPosts = forumSnap.documents.map { doc ->
                        val repliesSnap = doc.reference.collection("replies")
                            .orderBy("createdAt", Query.Direction.ASCENDING)
                            .limit(15)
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

                    val allUsersSnap = db.collection("users").limit(100).get().await()
                    val parsedUsers = allUsersSnap.documents.map { doc ->
                        val docEmail = doc.getString("email").orEmpty()
                        val docUsername = doc.getString("username").orEmpty()
                        RegisteredUser(
                            uid = doc.getString("uid").orEmpty().ifBlank { doc.id },
                            fullName = doc.getString("fullName").orEmpty(),
                            username = docUsername,
                            email = docEmail,
                            role = parseRole(doc.getString("role").orEmpty(), docEmail, docUsername),
                            kelas = doc.getString("kelas").orEmpty(),
                            isActive = doc.getBoolean("isActive") ?: true
                        )
                    }
                    directoryUsers = parsedUsers
                    registeredUsers = if (user.role == UserRole.ADMIN_UTAMA) parsedUsers else emptyList()

                    val friendsSnap = db.collection("friends")
                        .document(user.uid)
                        .collection("list")
                        .limit(100)
                        .get()
                        .await()
                    friendsList = friendsSnap.documents.map { doc ->
                        val fEmail = doc.getString("email").orEmpty()
                        val fUsername = doc.getString("username").orEmpty()
                        FriendItem(
                            uid = doc.getString("uid").orEmpty().ifBlank { doc.id },
                            fullName = doc.getString("fullName").orEmpty(),
                            username = fUsername,
                            email = fEmail,
                            role = parseRole(doc.getString("role").orEmpty(), fEmail, fUsername),
                            kelas = doc.getString("kelas").orEmpty(),
                            since = doc.getLong("since") ?: 0L
                        )
                    }

                    val incomingSnap = db.collection("friend_requests")
                        .whereEqualTo("toUid", user.uid)
                        .limit(50)
                        .get()
                        .await()
                    incomingFriendRequests = incomingSnap.documents.mapNotNull { doc ->
                        val statusRaw = doc.getString("status").orEmpty()
                        val status = FriendRequestStatus.entries.firstOrNull {
                            it.name.equals(statusRaw, ignoreCase = true)
                        } ?: FriendRequestStatus.PENDING
                        if (status != FriendRequestStatus.PENDING) {
                            null
                        } else {
                            val rEmail = doc.getString("fromEmail").orEmpty()
                            val rUsername = doc.getString("fromUsername").orEmpty()
                            FriendRequestItem(
                                id = doc.id,
                                fromUid = doc.getString("fromUid").orEmpty(),
                                fromName = doc.getString("fromName").orEmpty(),
                                fromUsername = rUsername,
                                fromKelas = doc.getString("fromKelas").orEmpty(),
                                fromRole = parseRole(doc.getString("fromRole").orEmpty(), rEmail, rUsername),
                                toUid = doc.getString("toUid").orEmpty(),
                                toName = doc.getString("toName").orEmpty(),
                                toUsername = doc.getString("toUsername").orEmpty(),
                                status = status,
                                createdAt = doc.getLong("createdAt") ?: 0L
                            )
                        }
                    }

                    val outgoingSnap = db.collection("friend_requests")
                        .whereEqualTo("fromUid", user.uid)
                        .limit(50)
                        .get()
                        .await()
                    outgoingFriendRequests = outgoingSnap.documents.map { doc ->
                        val statusRaw = doc.getString("status").orEmpty()
                        val status = FriendRequestStatus.entries.firstOrNull {
                            it.name.equals(statusRaw, ignoreCase = true)
                        } ?: FriendRequestStatus.PENDING
                        val rEmail = doc.getString("fromEmail").orEmpty()
                        val rUsername = doc.getString("fromUsername").orEmpty()
                        FriendRequestItem(
                            id = doc.id,
                            fromUid = doc.getString("fromUid").orEmpty(),
                            fromName = doc.getString("fromName").orEmpty(),
                            fromUsername = rUsername,
                            fromKelas = doc.getString("fromKelas").orEmpty(),
                            fromRole = parseRole(doc.getString("fromRole").orEmpty(), rEmail, rUsername),
                            toUid = doc.getString("toUid").orEmpty(),
                            toName = doc.getString("toName").orEmpty(),
                            toUsername = doc.getString("toUsername").orEmpty(),
                            status = status,
                            createdAt = doc.getLong("createdAt") ?: 0L
                        )
                    }
                }

                suspend fun resolveOrCreateUserProfile(
                    uid: String,
                    fallbackEmail: String,
                    fallbackName: String,
                    fallbackUsername: String
                ): RegisteredUser {
                    val cleanEmail = fallbackEmail.trim().lowercase()
                    val cleanFallbackUsername = fallbackUsername.trim().lowercase()
                        .ifBlank { cleanEmail.substringBefore("@") }
                    val resolvedRole = parseRole("", cleanEmail, cleanFallbackUsername)
                    val resolvedName = if (resolvedRole == UserRole.ADMIN_UTAMA) {
                        fallbackName.ifBlank { "Admin Utama SDN Pancawati" }
                    } else {
                        fallbackName.ifBlank { cleanEmail.substringBefore("@") }
                    }

                    val docRef = db.collection("users").document(uid)
                    val snap = docRef.get().await()
                    if (snap.exists()) {
                        val isActive = snap.getBoolean("isActive") ?: true
                        val existingUsername = snap.getString("username").orEmpty()
                        val cleanUsername = if (existingUsername.isBlank()) {
                            if (resolvedRole == UserRole.ADMIN_UTAMA) PRIORITY_ADMIN_USERNAME else cleanFallbackUsername
                        } else {
                            existingUsername
                        }
                        val existingEmail = snap.getString("email").orEmpty().ifBlank { cleanEmail }
                        val role = parseRole(snap.getString("role").orEmpty(), existingEmail, cleanUsername)
                        val user = RegisteredUser(
                            uid = uid,
                            fullName = snap.getString("fullName").orEmpty().ifBlank { resolvedName },
                            username = cleanUsername,
                            email = existingEmail,
                            role = role,
                            kelas = snap.getString("kelas").orEmpty(),
                            isActive = isActive
                        )
                        if (existingUsername.isBlank() && cleanUsername.isNotBlank()) {
                            docRef.update("username", cleanUsername).await()
                        }
                        if (role == UserRole.ADMIN_UTAMA && snap.getString("role") != UserRole.ADMIN_UTAMA.name) {
                            docRef.update("role", UserRole.ADMIN_UTAMA.name).await()
                        }
                        return user
                    }

                    val finalUsername = if (resolvedRole == UserRole.ADMIN_UTAMA) {
                        PRIORITY_ADMIN_USERNAME
                    } else {
                        cleanFallbackUsername
                    }
                    val newProfile = RegisteredUser(
                        uid = uid,
                        fullName = resolvedName,
                        username = finalUsername,
                        email = cleanEmail,
                        role = resolvedRole,
                        kelas = "",
                        isActive = true
                    )
                    docRef.set(
                        mapOf(
                            "uid" to newProfile.uid,
                            "fullName" to newProfile.fullName,
                            "username" to newProfile.username,
                            "email" to newProfile.email,
                            "role" to newProfile.role.name,
                            "kelas" to newProfile.kelas,
                            "isActive" to true
                        )
                    ).await()
                    return newProfile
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
                            val signedInUser = resolveOrCreateUserProfile(
                                uid = uid,
                                fallbackEmail = email,
                                fallbackName = fbUser?.displayName.orEmpty(),
                                fallbackUsername = email.substringBefore("@")
                            )
                            if (!signedInUser.isActive) {
                                auth.signOut()
                                errorMessage = "Akun Anda sedang dinonaktifkan."
                            } else {
                                currentUser = signedInUser
                                infoMessage = null
                                loadAllSessionData(signedInUser)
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
                        val doc = db.collection("users").document(firebaseUser.uid).get().await()
                        if (doc.exists()) {
                            val isActive = doc.getBoolean("isActive") ?: true
                            if (isActive) {
                                val docEmail = doc.getString("email").orEmpty().ifBlank { firebaseUser.email.orEmpty() }
                                val docUsername = doc.getString("username").orEmpty()
                                val loaded = RegisteredUser(
                                    uid = firebaseUser.uid,
                                    fullName = doc.getString("fullName").orEmpty(),
                                    username = docUsername,
                                    email = docEmail,
                                    role = parseRole(doc.getString("role").orEmpty(), docEmail, docUsername),
                                    kelas = doc.getString("kelas").orEmpty(),
                                    isActive = true
                                )
                                currentUser = loaded
                                loadAllSessionData(loaded)
                            } else {
                                auth.signOut()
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
                                onLoginSubmit = { identifier, rawPassword ->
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
                                                val lowerId = cleanId.lowercase()
                                                val isAdminAttempt = lowerId == PRIORITY_ADMIN_USERNAME ||
                                                    lowerId == PRIORITY_ADMIN_EMAIL

                                                val emailToUse = if (cleanId.contains("@")) {
                                                    lowerId
                                                } else if (lowerId == PRIORITY_ADMIN_USERNAME) {
                                                    PRIORITY_ADMIN_EMAIL
                                                } else {
                                                    val snap = db.collection("users")
                                                        .whereEqualTo("username", lowerId)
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
                                                    errorMessage = "Username atau email tidak ditemukan."
                                                } else {
                                                    val authResult = try {
                                                        auth.signInWithEmailAndPassword(emailToUse, rawPassword).await()
                                                    } catch (signInEx: Exception) {
                                                        if (isPriorityAdminCredential(cleanId, rawPassword)) {
                                                            auth.createUserWithEmailAndPassword(
                                                                PRIORITY_ADMIN_EMAIL,
                                                                PRIORITY_ADMIN_PASSWORD
                                                            ).await()
                                                        } else {
                                                            throw signInEx
                                                        }
                                                    }

                                                    val uid = authResult.user?.uid.orEmpty()
                                                    val signedInUser = resolveOrCreateUserProfile(
                                                        uid = uid,
                                                        fallbackEmail = emailToUse,
                                                        fallbackName = if (isAdminAttempt) {
                                                            "Admin Utama SDN Pancawati"
                                                        } else {
                                                            authResult.user?.displayName.orEmpty()
                                                        },
                                                        fallbackUsername = if (isAdminAttempt) {
                                                            PRIORITY_ADMIN_USERNAME
                                                        } else {
                                                            cleanId
                                                        }
                                                    )

                                                    if (!signedInUser.isActive) {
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

                                                val signedInUser = resolveOrCreateUserProfile(
                                                    uid = uid,
                                                    fallbackEmail = email,
                                                    fallbackName = displayName,
                                                    fallbackUsername = email.substringBefore("@")
                                                )

                                                if (!signedInUser.isActive) {
                                                    auth.signOut()
                                                    errorMessage = "Akun Google Anda sedang dinonaktifkan."
                                                } else {
                                                    currentUser = signedInUser
                                                    loadAllSessionData(signedInUser)
                                                }
                                            }
                                        } catch (e: GetCredentialException) {
                                            errorMessage = e.localizedMessage ?: "Login Google dibatalkan atau gagal."
                                        } catch (e: Exception) {
                                            errorMessage = e.localizedMessage ?: "Gagal masuk dengan Google."
                                        } finally {
                                            isLoading = false
                                        }
                                    }
                                },
                                onSendEmailLinkClick = { emailInput ->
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
                                onStudentRegisterSubmit = { fullName, username, email, password, kelas ->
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
                                onSaveAppsScriptUrl = { newUrl ->
                                    val clean = newUrl.trim()
                                    saveAppsScriptUrl(clean)
                                    appsScriptUrl = clean
                                    statusMessage = "URL Google Apps Script tersimpan."
                                },
                                onExportModuleToSheet = { modul, rows ->
                                    lifecycleScope.launch {
                                        try {
                                            if (rows.isEmpty()) {
                                                statusMessage = "Tidak ada data $modul untuk direkap."
                                            } else {
                                                rows.forEach { (judul, detail) ->
                                                    postRekapRow(
                                                        scriptUrl = appsScriptUrl,
                                                        modul = modul,
                                                        actor = activeUser,
                                                        kelas = activeUser.kelas,
                                                        judulOrNama = judul,
                                                        detailOrStatus = detail
                                                    )
                                                }
                                                statusMessage = "Rekap $modul (${rows.size} baris) terkirim ke Spreadsheet."
                                            }
                                        } catch (e: Exception) {
                                            statusMessage = e.localizedMessage ?: "Gagal merekap ke Spreadsheet."
                                        }
                                    }
                                },
                                onRegisterUser = { fullName, username, email, password, role, kelas ->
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
                                onToggleActive = { target ->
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
                                onUpdateSelfProfile = { newName, newKelas ->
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
                                onSaveWargaPiket = { existingId, namaLengkap, kategoriJabatan, kelas, hariPiket, tugasPiket, targetUid ->
                                    lifecycleScope.launch {
                                        try {
                                            val cleanName = namaLengkap.trim()
                                            val cleanTugas = tugasPiket.trim()
                                            val isFullControl = activeUser.role in listOf(UserRole.ADMIN_UTAMA, UserRole.KEPALA_SEKOLAH)
                                            val isWaliKelas = activeUser.role == UserRole.WALI_KELAS

                                            if (!isFullControl && !isWaliKelas) {
                                                statusMessage = "Anda tidak memiliki izin menambah atau mengedit data warga & piket."
                                                return@launch
                                            }
                                            if (cleanName.isBlank() || cleanTugas.isBlank()) {
                                                statusMessage = "Nama lengkap dan tugas piket wajib diisi."
                                                return@launch
                                            }

                                            val finalKelas = if (isWaliKelas) {
                                                activeUser.kelas.trim().ifBlank { "Kelas 1" }
                                            } else {
                                                kelas.trim().ifBlank { "Kelas 1" }
                                            }
                                            val finalKategori = if (isWaliKelas) {
                                                "Siswa"
                                            } else {
                                                kategoriJabatan.trim().ifBlank { "Siswa" }
                                            }
                                            val finalHari = hariPiket.trim().ifBlank { "Senin" }

                                            val payload = mapOf(
                                                "hari" to finalHari,
                                                "namaPetugas" to cleanName,
                                                "kategoriJabatan" to finalKategori,
                                                "kelas" to finalKelas,
                                                "jabatan" to finalKategori,
                                                "tugasPiket" to cleanTugas,
                                                "targetUid" to targetUid.trim(),
                                                "updatedAt" to System.currentTimeMillis()
                                            )

                                            if (existingId.isNullOrBlank()) {
                                                db.collection("warga_piket").add(payload).await()
                                            } else {
                                                db.collection("warga_piket").document(existingId).set(payload).await()
                                            }

                                            if (appsScriptUrl.isNotBlank()) {
                                                runCatching {
                                                    postRekapRow(
                                                        scriptUrl = appsScriptUrl,
                                                        modul = "Warga_Piket",
                                                        actor = activeUser,
                                                        kelas = finalKelas,
                                                        judulOrNama = cleanName,
                                                        detailOrStatus = "$finalKategori • $finalHari - $cleanTugas"
                                                    )
                                                }
                                            }

                                            statusMessage = if (existingId.isNullOrBlank()) {
                                                "Data warga & piket $cleanName tersimpan."
                                            } else {
                                                "Data warga & piket $cleanName diperbarui."
                                            }
                                            loadAllSessionData(activeUser)
                                        } catch (e: Exception) {
                                            statusMessage = e.localizedMessage ?: "Gagal menyimpan data warga & piket."
                                        }
                                    }
                                },
                                onDeleteWargaPiket = { item ->
                                    lifecycleScope.launch {
                                        try {
                                            val isFullControl = activeUser.role in listOf(UserRole.ADMIN_UTAMA, UserRole.KEPALA_SEKOLAH)
                                            val isWaliKelas = activeUser.role == UserRole.WALI_KELAS
                                            val isSelf = (item.targetUid.isNotBlank() && item.targetUid == activeUser.uid) ||
                                                item.namaPetugas.equals(activeUser.fullName, ignoreCase = true)
                                            val isWaliStudent = isWaliKelas &&
                                                activeUser.kelas.isNotBlank() &&
                                                item.kelas.equals(activeUser.kelas, ignoreCase = true) &&
                                                item.kategoriJabatan.equals("Siswa", ignoreCase = true)

                                            if (!isFullControl && !(isWaliKelas && (isSelf || isWaliStudent))) {
                                                statusMessage = "Anda tidak memiliki izin menghapus data ${item.namaPetugas}."
                                                return@launch
                                            }

                                            db.collection("warga_piket").document(item.id).delete().await()
                                            statusMessage = "Data ${item.namaPetugas} dihapus."
                                            loadAllSessionData(activeUser)
                                        } catch (e: Exception) {
                                            statusMessage = e.localizedMessage ?: "Gagal menghapus data."
                                        }
                                    }
                                },
                                onSyncAbsensiAndPiket = { targetRows, status ->
                                    lifecycleScope.launch {
                                        try {
                                            if (targetRows.isEmpty()) {
                                                statusMessage = "Tidak ada data target yang dapat disinkronkan."
                                                return@launch
                                            }
                                            val now = System.currentTimeMillis()
                                            val cycleKey = currentAttendanceCycleKeyWib(now)
                                            val tanggalWib = formatTanggalWib(now)
                                            val jamMasukWib = formatJamMasukWib(now)
                                            val isFullControl = activeUser.role in listOf(UserRole.ADMIN_UTAMA, UserRole.KEPALA_SEKOLAH)

                                            var syncedCount = 0
                                            targetRows.forEach { row ->
                                                val targetUid = row.item.targetUid.trim().ifBlank {
                                                    "warga_${row.resolvedName.trim().lowercase()}"
                                                }
                                                val alreadyInCycle = absensiList.any { abs ->
                                                    val sameCycle = abs.cycleKey == cycleKey || abs.tanggal == tanggalWib
                                                    val sameUser = (abs.siswaId.isNotBlank() && abs.siswaId == targetUid) ||
                                                        abs.siswaNama.equals(row.resolvedName, ignoreCase = true)
                                                    sameCycle && sameUser
                                                }

                                                if (isFullControl || !alreadyInCycle) {
                                                    db.collection("absensi").add(
                                                        mapOf(
                                                            "tanggal" to tanggalWib,
                                                            "jamMasuk" to jamMasukWib,
                                                            "cycleKey" to cycleKey,
                                                            "kelas" to row.resolvedClass,
                                                            "siswaId" to targetUid,
                                                            "siswaNama" to row.resolvedName,
                                                            "status" to status.name,
                                                            "recordedByUid" to activeUser.uid,
                                                            "recordedByName" to activeUser.fullName,
                                                            "createdAt" to now
                                                        )
                                                    ).await()

                                                    if (appsScriptUrl.isNotBlank()) {
                                                        runCatching {
                                                            postRekapRow(
                                                                scriptUrl = appsScriptUrl,
                                                                modul = "Absensi_Piket",
                                                                actor = activeUser,
                                                                kelas = row.resolvedClass,
                                                                judulOrNama = "${row.resolvedName} (${row.item.hari} - ${row.item.tugasPiket})",
                                                                detailOrStatus = "$tanggalWib $jamMasukWib • ${status.label}"
                                                            )
                                                        }
                                                    }
                                                    syncedCount++
                                                }
                                            }

                                            statusMessage = if (syncedCount > 0) {
                                                "Sinkronisasi absensi & piket berhasil ($syncedCount data disinkronkan)."
                                            } else {
                                                "Data target pada siklus ini sudah tersinkronisasi sebelumnya."
                                            }
                                            loadAllSessionData(activeUser)
                                        } catch (e: Exception) {
                                            statusMessage = e.localizedMessage ?: "Gagal menyinkronkan absensi & piket."
                                        }
                                    }
                                },
                                onCreateEskul = { namaEskul, pembina, jadwal, keterangan ->
                                    lifecycleScope.launch {
                                        try {
                                            if (namaEskul.isBlank() || jadwal.isBlank()) {
                                                statusMessage = "Nama eskul dan jadwal wajib diisi."
                                            } else {
                                                db.collection("eskul").add(
                                                    mapOf(
                                                        "namaEskul" to namaEskul.trim(),
                                                        "pembina" to pembina.trim(),
                                                        "jadwal" to jadwal.trim(),
                                                        "keterangan" to keterangan.trim()
                                                    )
                                                ).await()
                                                if (appsScriptUrl.isNotBlank()) {
                                                    runCatching {
                                                        postRekapRow(appsScriptUrl, "Eskul", activeUser, "", namaEskul, "Pembina: ${pembina.trim()} | ${jadwal.trim()}")
                                                    }
                                                }
                                                statusMessage = "Data eskul tersimpan."
                                                loadAllSessionData(activeUser)
                                            }
                                        } catch (e: Exception) {
                                            statusMessage = e.localizedMessage ?: "Gagal menyimpan eskul."
                                        }
                                    }
                                },
                                onCreateMading = { kategori, judul, karyaOleh, kelas, isi ->
                                    lifecycleScope.launch {
                                        try {
                                            val cleanKategori = kategori.trim().ifBlank { "Mading Sekolah" }
                                            val cleanKelas = if (cleanKategori == "Mading Kelas") {
                                                kelas.trim().ifBlank { activeUser.kelas }
                                            } else {
                                                kelas.trim()
                                            }
                                            if (judul.isBlank() || isi.isBlank()) {
                                                statusMessage = "Judul dan isi karya mading wajib diisi."
                                            } else if (cleanKategori == "Mading Kelas" && cleanKelas.isBlank()) {
                                                statusMessage = "Nama kelas wajib diisi untuk Mading Kelas."
                                            } else {
                                                db.collection("mading").add(
                                                    mapOf(
                                                        "kategori" to cleanKategori,
                                                        "judul" to judul.trim(),
                                                        "karyaOleh" to karyaOleh.trim().ifBlank { activeUser.fullName },
                                                        "kelas" to cleanKelas,
                                                        "isi" to isi.trim(),
                                                        "authorUid" to activeUser.uid,
                                                        "createdAt" to System.currentTimeMillis()
                                                    )
                                                ).await()
                                                statusMessage = "$cleanKategori berhasil dipasang."
                                                loadAllSessionData(activeUser)
                                            }
                                        } catch (e: Exception) {
                                            statusMessage = e.localizedMessage ?: "Gagal memasang karya mading."
                                        }
                                    }
                                },
                                onCreatePengumuman = { judul, isi ->
                                    lifecycleScope.launch {
                                        try {
                                            if (judul.isBlank() || isi.isBlank()) {
                                                statusMessage = "Judul dan isi pengumuman wajib diisi."
                                            } else {
                                                db.collection("pengumuman").add(
                                                    mapOf(
                                                        "judul" to judul.trim(),
                                                        "isi" to isi.trim(),
                                                        "authorName" to activeUser.fullName,
                                                        "authorRole" to activeUser.role.label,
                                                        "createdAt" to System.currentTimeMillis()
                                                    )
                                                ).await()
                                                statusMessage = "Pengumuman dipublikasikan."
                                                loadAllSessionData(activeUser)
                                            }
                                        } catch (e: Exception) {
                                            statusMessage = e.localizedMessage ?: "Gagal menyimpan pengumuman."
                                        }
                                    }
                                },
                                onCreateBelajarDaring = { kelas, mapel, judulMateri, tautanAtauTugas ->
                                    lifecycleScope.launch {
                                        try {
                                            if (kelas.isBlank() || mapel.isBlank() || judulMateri.isBlank()) {
                                                statusMessage = "Kelas, mapel, dan judul materi wajib diisi."
                                            } else {
                                                db.collection("belajar_daring").add(
                                                    mapOf(
                                                        "kelas" to kelas.trim(),
                                                        "mapel" to mapel.trim(),
                                                        "judulMateri" to judulMateri.trim(),
                                                        "tautanAtauTugas" to tautanAtauTugas.trim(),
                                                        "guruNama" to activeUser.fullName
                                                    )
                                                ).await()
                                                statusMessage = "Materi belajar daring terkirim."
                                                loadAllSessionData(activeUser)
                                            }
                                        } catch (e: Exception) {
                                            statusMessage = e.localizedMessage ?: "Gagal menyimpan materi daring."
                                        }
                                    }
                                },
                                onCreatePerpustakaan = { kodeBuku, judulBuku, penulis, kategori ->
                                    lifecycleScope.launch {
                                        try {
                                            if (kodeBuku.isBlank() || judulBuku.isBlank()) {
                                                statusMessage = "Kode buku dan judul buku wajib diisi."
                                            } else {
                                                db.collection("perpustakaan").add(
                                                    mapOf(
                                                        "kodeBuku" to kodeBuku.trim(),
                                                        "judulBuku" to judulBuku.trim(),
                                                        "penulis" to penulis.trim(),
                                                        "kategori" to kategori.trim(),
                                                        "statusTersedia" to "Tersedia"
                                                    )
                                                ).await()
                                                statusMessage = "Buku perpustakaan ditambahkan."
                                                loadAllSessionData(activeUser)
                                            }
                                        } catch (e: Exception) {
                                            statusMessage = e.localizedMessage ?: "Gagal menambah buku."
                                        }
                                    }
                                },
                                onCreateUlanganUan = { kelas, mapel, jenisUjian, tanggalWaktu, tautanAtauRuang ->
                                    lifecycleScope.launch {
                                        try {
                                            if (kelas.isBlank() || mapel.isBlank() || tanggalWaktu.isBlank()) {
                                                statusMessage = "Kelas, mapel, dan waktu ujian wajib diisi."
                                            } else {
                                                db.collection("ulangan_uan").add(
                                                    mapOf(
                                                        "kelas" to kelas.trim(),
                                                        "mapel" to mapel.trim(),
                                                        "jenisUjian" to jenisUjian.trim(),
                                                        "tanggalWaktu" to tanggalWaktu.trim(),
                                                        "tautanAtauRuang" to tautanAtauRuang.trim()
                                                    )
                                                ).await()
                                                statusMessage = "Jadwal ujian tersimpan."
                                                loadAllSessionData(activeUser)
                                            }
                                        } catch (e: Exception) {
                                            statusMessage = e.localizedMessage ?: "Gagal menyimpan jadwal ujian."
                                        }
                                    }
                                },
                                onCreateAbsensi = { _, kelas, siswaId, siswaNama, status ->
                                    lifecycleScope.launch {
                                        try {
                                            val now = System.currentTimeMillis()
                                            val cycleKey = currentAttendanceCycleKeyWib(now)
                                            val tanggalWib = formatTanggalWib(now)
                                            val jamMasukWib = formatJamMasukWib(now)

                                            val isFullControl = activeUser.role in listOf(UserRole.ADMIN_UTAMA, UserRole.KEPALA_SEKOLAH)
                                            val isWaliKelas = activeUser.role == UserRole.WALI_KELAS

                                            val targetUid = when {
                                                isFullControl -> siswaId.trim().ifBlank { "manual_${siswaNama.trim().lowercase()}" }
                                                isWaliKelas -> siswaId.trim().ifBlank { activeUser.uid }
                                                else -> activeUser.uid
                                            }
                                            val targetName = when {
                                                isFullControl -> siswaNama.trim()
                                                isWaliKelas -> siswaNama.trim().ifBlank { activeUser.fullName }
                                                else -> activeUser.fullName
                                            }
                                            val defaultUnit = if (activeUser.role == UserRole.SISWA) {
                                                activeUser.kelas.ifBlank { "Kelas 1" }
                                            } else {
                                                "Guru & Staf"
                                            }
                                            val targetKelas = when {
                                                isFullControl -> kelas.trim().ifBlank { "Guru & Staf" }
                                                isWaliKelas -> {
                                                    val requestedKelas = kelas.trim()
                                                    if (targetUid == activeUser.uid) {
                                                        requestedKelas.ifBlank { "Guru & Staf" }
                                                    } else {
                                                        activeUser.kelas.ifBlank { requestedKelas }
                                                    }
                                                }
                                                else -> defaultUnit
                                            }

                                            if (targetName.isBlank()) {
                                                statusMessage = "Nama warga sekolah wajib diisi."
                                                return@launch
                                            }

                                            if (isWaliKelas && targetUid != activeUser.uid) {
                                                val waliKelasNorm = activeUser.kelas.trim().lowercase()
                                                val targetKelasNorm = targetKelas.trim().lowercase()
                                                if (waliKelasNorm.isBlank() || targetKelasNorm != waliKelasNorm) {
                                                    statusMessage = "Wali Kelas hanya dapat mengisi absensi untuk dirinya sendiri dan siswa di ${activeUser.kelas}."
                                                    return@launch
                                                }
                                            }

                                            if (!isFullControl) {
                                                val alreadySubmitted = absensiList.any { existing ->
                                                    val sameCycle = existing.cycleKey == cycleKey || existing.tanggal == tanggalWib
                                                    val sameUser = (existing.siswaId.isNotBlank() && existing.siswaId == targetUid) ||
                                                        existing.siswaNama.equals(targetName, ignoreCase = true)
                                                    sameCycle && sameUser
                                                }
                                                if (alreadySubmitted) {
                                                    statusMessage = "Absensi untuk $targetName pada siklus hari ini sudah tercatat (maksimal 1x, reset otomatis pukul 06.00 WIB)."
                                                    return@launch
                                                }
                                            }

                                            db.collection("absensi").add(
                                                mapOf(
                                                    "tanggal" to tanggalWib,
                                                    "jamMasuk" to jamMasukWib,
                                                    "cycleKey" to cycleKey,
                                                    "kelas" to targetKelas,
                                                    "siswaId" to targetUid,
                                                    "siswaNama" to targetName,
                                                    "status" to status.name,
                                                    "recordedByUid" to activeUser.uid,
                                                    "recordedByName" to activeUser.fullName,
                                                    "createdAt" to now
                                                )
                                            ).await()

                                            val sheetSynced = if (appsScriptUrl.isNotBlank()) {
                                                runCatching {
                                                    postRekapRow(
                                                        scriptUrl = appsScriptUrl,
                                                        modul = "Absensi",
                                                        actor = activeUser,
                                                        kelas = targetKelas,
                                                        judulOrNama = "$targetName ($jamMasukWib)",
                                                        detailOrStatus = "$tanggalWib - ${status.label}"
                                                    )
                                                }.isSuccess
                                            } else {
                                                false
                                            }

                                            statusMessage = if (sheetSynced) {
                                                "Absensi $targetName ($tanggalWib $jamMasukWib • ${status.label}) tersimpan & tersinkron otomatis ke Sheet."
                                            } else {
                                                "Absensi $targetName ($tanggalWib $jamMasukWib • ${status.label}) tersimpan."
                                            }
                                            loadAllSessionData(activeUser)
                                        } catch (e: Exception) {
                                            statusMessage = e.localizedMessage ?: "Gagal menyimpan absensi."
                                        }
                                    }
                                },
                                onCreateNilai = { kelas, mapel, siswaId, siswaNama, jenisPenilaian, skor ->
                                    lifecycleScope.launch {
                                        try {
                                            if (kelas.isBlank() || mapel.isBlank() ||
                                                siswaId.isBlank() || siswaNama.isBlank() ||
                                                skor !in 0.0..100.0
                                            ) {
                                                statusMessage = "Lengkapi data nilai dan pastikan skor 0 - 100."
                                            } else {
                                                db.collection("nilai").add(
                                                    mapOf(
                                                        "kelas" to kelas.trim(),
                                                        "mapel" to mapel.trim(),
                                                        "siswaId" to siswaId.trim(),
                                                        "siswaNama" to siswaNama.trim(),
                                                        "jenisPenilaian" to jenisPenilaian.trim(),
                                                        "skor" to skor
                                                    )
                                                ).await()
                                                if (appsScriptUrl.isNotBlank()) {
                                                    runCatching {
                                                        postRekapRow(appsScriptUrl, "Nilai", activeUser, kelas, siswaNama, "${mapel.trim()} (${jenisPenilaian.trim()}) = $skor")
                                                    }
                                                }
                                                statusMessage = "Nilai tersimpan."
                                                loadAllSessionData(activeUser)
                                            }
                                        } catch (e: Exception) {
                                            statusMessage = e.localizedMessage ?: "Gagal menyimpan nilai."
                                        }
                                    }
                                },
                                onCreateBansos = { program, siswaId, siswaNama, kelas, statusPenyaluran, catatan ->
                                    lifecycleScope.launch {
                                        try {
                                            if (program.isBlank() || siswaNama.isBlank()) {
                                                statusMessage = "Program dan nama siswa wajib diisi."
                                            } else {
                                                db.collection("bansos").add(
                                                    mapOf(
                                                        "program" to program.trim(),
                                                        "siswaId" to siswaId.trim(),
                                                        "siswaNama" to siswaNama.trim(),
                                                        "kelas" to kelas.trim(),
                                                        "statusPenyaluran" to statusPenyaluran.trim(),
                                                        "catatan" to catatan.trim()
                                                    )
                                                ).await()
                                                if (appsScriptUrl.isNotBlank()) {
                                                    runCatching {
                                                        postRekapRow(appsScriptUrl, "KIP_MBG_Bansos", activeUser, kelas, siswaNama, "${program.trim()} - ${statusPenyaluran.trim()}")
                                                    }
                                                }
                                                statusMessage = "Data KIP/MBG/Bansos tersimpan."
                                                loadAllSessionData(activeUser)
                                            }
                                        } catch (e: Exception) {
                                            statusMessage = e.localizedMessage ?: "Gagal menyimpan data bantuan."
                                        }
                                    }
                                },
                                onCreateForumPost = { title, category, content ->
                                    lifecycleScope.launch {
                                        try {
                                            if (title.isBlank() || content.isBlank()) {
                                                statusMessage = "Judul dan isi diskusi wajib diisi."
                                            } else {
                                                db.collection("forum_posts").add(
                                                    mapOf(
                                                        "title" to title.trim(),
                                                        "category" to category.trim().ifBlank { "Umum" },
                                                        "content" to content.trim(),
                                                        "authorUid" to activeUser.uid,
                                                        "authorName" to activeUser.fullName,
                                                        "authorRole" to activeUser.role.label,
                                                        "authorKelas" to activeUser.kelas,
                                                        "createdAt" to System.currentTimeMillis()
                                                    )
                                                ).await()
                                                statusMessage = "Topik forum berhasil dipublikasikan."
                                                loadAllSessionData(activeUser)
                                            }
                                        } catch (e: Exception) {
                                            statusMessage = e.localizedMessage ?: "Gagal membuat topik forum."
                                        }
                                    }
                                },
                                onReplyForumPost = { postId, content ->
                                    lifecycleScope.launch {
                                        try {
                                            if (content.isBlank()) {
                                                statusMessage = "Balasan tidak boleh kosong."
                                            } else {
                                                db.collection("forum_posts")
                                                    .document(postId)
                                                    .collection("replies")
                                                    .add(
                                                        mapOf(
                                                            "content" to content.trim(),
                                                            "authorUid" to activeUser.uid,
                                                            "authorName" to activeUser.fullName,
                                                            "authorRole" to activeUser.role.label,
                                                            "createdAt" to System.currentTimeMillis()
                                                        )
                                                    ).await()
                                                statusMessage = "Balasan terkirim."
                                                loadAllSessionData(activeUser)
                                            }
                                        } catch (e: Exception) {
                                            statusMessage = e.localizedMessage ?: "Gagal mengirim balasan."
                                        }
                                    }
                                },
                                onDeleteForumPost = { postId ->
                                    lifecycleScope.launch {
                                        try {
                                            db.collection("forum_posts").document(postId).delete().await()
                                            statusMessage = "Topik forum dihapus."
                                            loadAllSessionData(activeUser)
                                        } catch (e: Exception) {
                                            statusMessage = e.localizedMessage ?: "Gagal menghapus topik forum."
                                        }
                                    }
                                },
                                onSendFriendRequest = { targetUser ->
                                    lifecycleScope.launch {
                                        try {
                                            if (targetUser.uid == activeUser.uid) {
                                                statusMessage = "Tidak dapat mengirim permintaan ke akun sendiri."
                                                return@launch
                                            }
                                            createFriendRequestDocument(activeUser, targetUser)
                                            statusMessage = "Permintaan pertemanan dikirim ke ${targetUser.fullName}."
                                            loadAllSessionData(activeUser)
                                        } catch (e: Exception) {
                                            statusMessage = e.localizedMessage ?: "Gagal mengirim permintaan pertemanan."
                                        }
                                    }
                                },
                                onAcceptFriendRequest = { request ->
                                    lifecycleScope.launch {
                                        try {
                                            val now = System.currentTimeMillis()
                                            val senderDoc = db.collection("users").document(request.fromUid).get().await()
                                            val senderEmail = senderDoc.getString("email").orEmpty()
                                            val senderRole = parseRole(senderDoc.getString("role").orEmpty(), senderEmail, request.fromUsername)
                                            val senderKelas = senderDoc.getString("kelas").orEmpty().ifBlank { request.fromKelas }

                                            db.collection("friends")
                                                .document(activeUser.uid)
                                                .collection("list")
                                                .document(request.fromUid)
                                                .set(
                                                    mapOf(
                                                        "uid" to request.fromUid,
                                                        "fullName" to request.fromName,
                                                        "username" to request.fromUsername,
                                                        "email" to senderEmail,
                                                        "role" to senderRole.name,
                                                        "kelas" to senderKelas,
                                                        "since" to now
                                                    )
                                                ).await()

                                            db.collection("friends")
                                                .document(request.fromUid)
                                                .collection("list")
                                                .document(activeUser.uid)
                                                .set(
                                                    mapOf(
                                                        "uid" to activeUser.uid,
                                                        "fullName" to activeUser.fullName,
                                                        "username" to activeUser.username,
                                                        "email" to activeUser.email,
                                                        "role" to activeUser.role.name,
                                                        "kelas" to activeUser.kelas,
                                                        "since" to now
                                                    )
                                                ).await()

                                            db.collection("friend_requests")
                                                .document(request.id)
                                                .update("status", FriendRequestStatus.ACCEPTED.name)
                                                .await()

                                            statusMessage = "Pertemanan dengan ${request.fromName} diterima."
                                            loadAllSessionData(activeUser)
                                        } catch (e: Exception) {
                                            statusMessage = e.localizedMessage ?: "Gagal menerima permintaan pertemanan."
                                        }
                                    }
                                },
                                onRejectFriendRequest = { request ->
                                    lifecycleScope.launch {
                                        try {
                                            db.collection("friend_requests")
                                                .document(request.id)
                                                .update("status", FriendRequestStatus.REJECTED.name)
                                                .await()
                                            statusMessage = "Permintaan pertemanan ditolak."
                                            loadAllSessionData(activeUser)
                                        } catch (e: Exception) {
                                            statusMessage = e.localizedMessage ?: "Gagal menolak permintaan pertemanan."
                                        }
                                    }
                                },
                                onAddFriendByQrPayload = { rawPayload ->
                                    lifecycleScope.launch {
                                        try {
                                            val trimmed = rawPayload.trim()
                                            val targetUid = if (trimmed.startsWith("pancawati.sdn:user:")) {
                                                trimmed.removePrefix("pancawati.sdn:user:").trim()
                                            } else {
                                                trimmed
                                            }
                                            if (targetUid.isBlank()) {
                                                statusMessage = "Kode QR tidak valid."
                                                return@launch
                                            }
                                            if (targetUid == activeUser.uid) {
                                                statusMessage = "Ini adalah kode QR akun Anda sendiri."
                                                return@launch
                                            }
                                            val snap = db.collection("users").document(targetUid).get().await()
                                            if (!snap.exists()) {
                                                statusMessage = "Pengguna dari kode QR tidak ditemukan."
                                                return@launch
                                            }
                                            val targetEmail = snap.getString("email").orEmpty()
                                            val targetUsername = snap.getString("username").orEmpty()
                                            val targetUser = RegisteredUser(
                                                uid = snap.getString("uid").orEmpty().ifBlank { snap.id },
                                                fullName = snap.getString("fullName").orEmpty(),
                                                username = targetUsername,
                                                email = targetEmail,
                                                role = parseRole(snap.getString("role").orEmpty(), targetEmail, targetUsername),
                                                kelas = snap.getString("kelas").orEmpty(),
                                                isActive = snap.getBoolean("isActive") ?: true
                                            )
                                            createFriendRequestDocument(activeUser, targetUser)
                                            statusMessage = "Permintaan pertemanan lewat QR dikirim ke ${targetUser.fullName}."
                                            loadAllSessionData(activeUser)
                                        } catch (e: Exception) {
                                            statusMessage = e.localizedMessage ?: "Gagal memproses kode QR."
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
