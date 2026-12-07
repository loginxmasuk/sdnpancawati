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
                                onSaveWargaPiket = { _: String?, _: String, _: String, _: String, _: String, _: String, _: String -> },
                                onDeleteWargaPiket = { _: WargaPiketItem -> },
                                onSyncAbsensiAndPiket = { _: List<PiketSyncTarget>, _: AttendanceStatus -> },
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
                                            if (appsScriptUrl.isNotBlank()) {
                                                runCatching {
                                                    postRekapRow(
                                                        scriptUrl = appsScriptUrl,
                                                        modul = "Eskul_Pembina",
                                                        actor = activeUser,
                                                        kelas = "",
                                                        judulOrNama = "${cabangVal.trim()} - ${pembinaVal.trim()}",
                                                        detailOrStatus = "${hariVal.trim()}, $cleanWaktu • ${lokasiVal.trim()}"
                                                    )
                                                }
                                            }
                                            statusMessage = "Pembina eskul ${pembinaVal.trim()} ditetapkan untuk ${cabangVal.trim()}."
                                            loadAllSessionData(activeUser)
                                        } catch (e: Exception) {
                                            statusMessage = e.localizedMessage ?: "Gagal menetapkan pembina eskul."
                                        }
                                    }
                                },
                                onDeleteEskulPembina = { item: EskulPembinaItem ->
                                    lifecycleScope.launch {
                                        try {
                                            val isAdminOrKepsek = activeUser.role in listOf(
                                                UserRole.ADMIN_UTAMA,
                                                UserRole.KEPALA_SEKOLAH
                                            )
                                            if (!isAdminOrKepsek) {
                                                statusMessage = "Hanya Admin Utama dan Kepala Sekolah yang dapat menghapus data eskul."
                                                return@launch
                                            }
                                            db.collection("eskul_pembina").document(item.id).delete().await()
                                            statusMessage = "Data cabang eskul ${item.cabangEskul} dihapus."
                                            loadAllSessionData(activeUser)
                                        } catch (e: Exception) {
                                            statusMessage = e.localizedMessage ?: "Gagal menghapus data eskul."
                                        }
                                    }
                                },
                                onSaveEskulPeserta = { existingId: String?, namaSiswaVal: String, kelasVal: String, cabangVal: String ->
                                    lifecycleScope.launch {
                                        try {
                                            val isAdminOrKepsek = activeUser.role in listOf(
                                                UserRole.ADMIN_UTAMA,
                                                UserRole.KEPALA_SEKOLAH
                                            )
                                            val isSiswa = activeUser.role == UserRole.SISWA
                                            val appointedBranches = eskulPembinaList
                                                .filter { item: EskulPembinaItem ->
                                                    item.isActiveAssigned && (
                                                        item.pembinaNamaOrEmail.equals(activeUser.fullName, ignoreCase = true) ||
                                                            item.pembinaNamaOrEmail.equals(activeUser.email, ignoreCase = true) ||
                                                            item.pembinaNamaOrEmail.equals(activeUser.username, ignoreCase = true)
                                                        )
                                                }
                                                .map { item: EskulPembinaItem -> item.cabangEskul }

                                            val canManage = isAdminOrKepsek || appointedBranches.isNotEmpty() || isSiswa
                                            if (!canManage) {
                                                statusMessage = "Anda tidak memiliki izin mengelola peserta eskul."
                                                return@launch
                                            }
                                            if (!isAdminOrKepsek && !isSiswa && cabangVal !in appointedBranches) {
                                                statusMessage = "Pembina hanya dapat mengelola peserta pada cabang eskul yang dibinanya."
                                                return@launch
                                            }

                                            val finalNama = if (isSiswa) activeUser.fullName else namaSiswaVal.trim()
                                            val finalKelas = if (isSiswa) {
                                                activeUser.kelas.ifBlank { ESKUL_CLASSES.first() }
                                            } else {
                                                kelasVal.trim()
                                            }

                                            if (finalNama.isBlank() || finalKelas.isBlank() || cabangVal.isBlank()) {
                                                statusMessage = "Nama siswa, kelas, dan cabang eskul wajib diisi."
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
                                            if (appsScriptUrl.isNotBlank()) {
                                                runCatching {
                                                    postRekapRow(
                                                        scriptUrl = appsScriptUrl,
                                                        modul = "Eskul_Peserta",
                                                        actor = activeUser,
                                                        kelas = finalKelas,
                                                        judulOrNama = finalNama,
                                                        detailOrStatus = cabangVal.trim()
                                                    )
                                                }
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
                                            val isAdminOrKepsek = activeUser.role in listOf(
                                                UserRole.ADMIN_UTAMA,
                                                UserRole.KEPALA_SEKOLAH
                                            )
                                            val appointedBranches = eskulPembinaList
                                                .filter { item: EskulPembinaItem ->
                                                    item.isActiveAssigned && (
                                                        item.pembinaNamaOrEmail.equals(activeUser.fullName, ignoreCase = true) ||
                                                            item.pembinaNamaOrEmail.equals(activeUser.email, ignoreCase = true) ||
                                                            item.pembinaNamaOrEmail.equals(activeUser.username, ignoreCase = true)
                                                        )
                                                }
                                                .map { item: EskulPembinaItem -> item.cabangEskul }

                                            if (!isAdminOrKepsek && peserta.cabangEskul !in appointedBranches) {
                                                statusMessage = "Anda hanya dapat menghapus peserta di cabang eskul yang Anda bina."
                                                return@launch
                                            }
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
                                            val isAdminOrKepsek = activeUser.role in listOf(
                                                UserRole.ADMIN_UTAMA,
                                                UserRole.KEPALA_SEKOLAH
                                            )
                                            val appointedBranches = eskulPembinaList
                                                .filter { item: EskulPembinaItem ->
                                                    item.isActiveAssigned && (
                                                        item.pembinaNamaOrEmail.equals(activeUser.fullName, ignoreCase = true) ||
                                                            item.pembinaNamaOrEmail.equals(activeUser.email, ignoreCase = true) ||
                                                            item.pembinaNamaOrEmail.equals(activeUser.username, ignoreCase = true)
                                                        )
                                                }
                                                .map { item: EskulPembinaItem -> item.cabangEskul }

                                            if (!isAdminOrKepsek && appointedBranches.isEmpty()) {
                                                statusMessage = "Hanya Admin Utama, Kepala Sekolah, dan Pembina Eskul yang ditunjuk yang dapat mencatat kegiatan."
                                                return@launch
                                            }
                                            if (!isAdminOrKepsek && cabangVal !in appointedBranches) {
                                                statusMessage = "Anda hanya dapat mencatat kegiatan untuk cabang eskul yang Anda bina."
                                                return@launch
                                            }
                                            if (catatanVal.isBlank()) {
                                                statusMessage = "Catatan kemajuan & kegiatan siswa wajib diisi."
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
                                            if (appsScriptUrl.isNotBlank()) {
                                                runCatching {
                                                    postRekapRow(
                                                        scriptUrl = appsScriptUrl,
                                                        modul = "Eskul_Dokumentasi",
                                                        actor = activeUser,
                                                        kelas = "",
                                                        judulOrNama = "${cabangVal.trim()} - ${namaKelompokVal.trim()}",
                                                        detailOrStatus = catatanVal.trim()
                                                    )
                                                }
                                            }
                                            statusMessage = "Catatan & dokumentasi kegiatan eskul tersimpan."
                                            loadAllSessionData(activeUser)
                                        } catch (e: Exception) {
                                            statusMessage = e.localizedMessage ?: "Gagal menyimpan dokumentasi eskul."
                                        }
                                    }
                                },
                                onCreateEskul = { _: String, _: String, _: String, _: String -> },
                                onCreateMading = { _: String, _: String, _: String, _: String, _: String -> },
                                onCreatePengumuman = { _: String, _: String -> },
                                onCreateBelajarDaring = { _: String, _: String, _: String, _: String -> },
                                onCreatePerpustakaan = { _: String, _: String, _: String, _: String -> },
                                onCreateUlanganUan = { _: String, _: String, _: String, _: String, _: String -> },
                                onCreateAbsensi = { _: String, _: String, _: String, _: String, _: AttendanceStatus -> },
                                onCreateNilai = { _: String, _: String, _: String, _: String, _: String, _: Double -> },
                                onCreateBansos = { _: String, _: String, _: String, _: String, _: String, _: String -> },
                                onCreateForumPost = { _: String, _: String, _: String -> },
                                onReplyForumPost = { _: String, _: String -> },
                                onDeleteForumPost = { _: String -> },
                                onSendFriendRequest = { _: RegisteredUser -> },
                                onAcceptFriendRequest = { _: FriendRequestItem -> },
                                onRejectFriendRequest = { _: FriendRequestItem -> },
                                onAddFriendByQrPayload = { _: String -> },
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
