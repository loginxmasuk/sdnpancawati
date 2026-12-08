package pancawati.sdn

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.tasks.Task
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.ActionCodeSettings
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONArray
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
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private const val PREFS_NAME = "pancawati_sdn_prefs"
private const val KEY_APPS_SCRIPT_URL = "apps_script_url"
private const val KEY_PENDING_EMAIL_LINK = "pending_email_link"

class MainActivity : ComponentActivity() {
    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }
    private val db: FirebaseFirestore by lazy { FirebaseFirestore.getInstance() }

    private var onGoogleIdTokenResult: ((String?, String?) -> Unit)? = null

    private val googleSignInLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val task: Task<GoogleSignInAccount> = GoogleSignIn.getSignedInAccountFromIntent(result.data)
        try {
            val account: GoogleSignInAccount? = task.getResult(ApiException::class.java)
            val idToken: String? = account?.idToken
            if (!idToken.isNullOrBlank()) {
                onGoogleIdTokenResult?.invoke(idToken, null)
            } else {
                onGoogleIdTokenResult?.invoke(null, "Token Google tidak ditemukan.")
            }
        } catch (e: ApiException) {
            onGoogleIdTokenResult?.invoke(null, e.message ?: "Login Google dibatalkan.")
        } catch (e: Exception) {
            onGoogleIdTokenResult?.invoke(null, e.message ?: "Terjadi kesalahan saat login Google.")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val initialAppsScriptUrl = prefs.getString(KEY_APPS_SCRIPT_URL, "").orEmpty()

        setContent {
            PancawatiTheme(dynamicColor = false) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    PancawatiRoot(
                        auth = auth,
                        db = db,
                        initialAppsScriptUrl = initialAppsScriptUrl,
                        onSaveAppsScriptUrlToPrefs = { url ->
                            prefs.edit().putString(KEY_APPS_SCRIPT_URL, url).apply()
                        },
                        onSavePendingEmailLink = { email ->
                            prefs.edit().putString(KEY_PENDING_EMAIL_LINK, email).apply()
                        },
                        onGetPendingEmailLink = {
                            prefs.getString(KEY_PENDING_EMAIL_LINK, "").orEmpty()
                        },
                        onLaunchGoogleSignIn = { callback ->
                            onGoogleIdTokenResult = callback
                            val webClientId = getString(R.string.default_web_client_id)
                            val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                                .requestIdToken(webClientId)
                                .requestEmail()
                                .build()
                            val client: GoogleSignInClient = GoogleSignIn.getClient(this, gso)
                            client.signOut().addOnCompleteListener {
                                googleSignInLauncher.launch(client.signInIntent)
                            }
                        },
                        incomingIntent = intent
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
    }
}

@Composable
private fun PancawatiRoot(
    auth: FirebaseAuth,
    db: FirebaseFirestore,
    initialAppsScriptUrl: String,
    onSaveAppsScriptUrlToPrefs: (String) -> Unit,
    onSavePendingEmailLink: (String) -> Unit,
    onGetPendingEmailLink: () -> String,
    onLaunchGoogleSignIn: ((String?, String?) -> Unit) -> Unit,
    incomingIntent: Intent?
) {
    val scope = rememberCoroutineScope()

    var firebaseUser by remember { mutableStateOf(auth.currentUser) }
    var currentUserProfile by remember { mutableStateOf<RegisteredUser?>(null) }
    var isAuthChecking by remember { mutableStateOf(true) }
    var isSubmitting by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }
    var authInfo by remember { mutableStateOf<String?>(null) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var appsScriptUrl by remember { mutableStateOf(initialAppsScriptUrl) }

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

    fun currentWibCalendar(): Calendar {
        return Calendar.getInstance(TimeZone.getTimeZone("Asia/Jakarta"))
    }

    fun currentAttendanceCycleKey(): String {
        val cal = currentWibCalendar()
        if (cal.get(Calendar.HOUR_OF_DAY) < 6) {
            cal.add(Calendar.DAY_OF_YEAR, -1)
        }
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale("id", "ID")).apply {
            timeZone = TimeZone.getTimeZone("Asia/Jakarta")
        }
        return fmt.format(cal.time)
    }

    fun nowFormattedWib(): Pair<String, String> {
        val now = Date()
        val dateFmt = SimpleDateFormat("dd/MM/yyyy", Locale("id", "ID")).apply {
            timeZone = TimeZone.getTimeZone("Asia/Jakarta")
        }
        val timeFmt = SimpleDateFormat("HH:mm 'WIB'", Locale("id", "ID")).apply {
            timeZone = TimeZone.getTimeZone("Asia/Jakarta")
        }
        return dateFmt.format(now) to timeFmt.format(now)
    }

    fun resolveRoleFromString(raw: String?): UserRole {
        val normalized = raw.orEmpty().trim().uppercase().replace(" ", "_")
        return when (normalized) {
            "ADMIN_UTAMA", "ADMIN" -> UserRole.ADMIN_UTAMA
            "KEPALA_SEKOLAH" -> UserRole.KEPALA_SEKOLAH
            "WALI_KELAS" -> UserRole.WALI_KELAS
            "GURU" -> UserRole.GURU
            "STAF", "STAFF" -> UserRole.STAF
            else -> UserRole.SISWA
        }
    }

    fun parseUserDoc(uid: String, data: Map<String, Any?>, fallbackEmail: String = ""): RegisteredUser {
        return RegisteredUser(
            uid = uid,
            fullName = (data["fullName"] as? String).orEmpty().ifBlank {
                (data["name"] as? String).orEmpty()
            },
            username = (data["username"] as? String).orEmpty(),
            email = (data["email"] as? String).orEmpty().ifBlank { fallbackEmail },
            role = resolveRoleFromString(data["role"] as? String),
            kelas = (data["kelas"] as? String).orEmpty(),
            isActive = (data["isActive"] as? Boolean) ?: true
        )
    }

    suspend fun ensureUserProfileInFirestore(
        uid: String,
        email: String,
        preferredName: String = "",
        preferredUsername: String = "",
        preferredRole: UserRole? = null,
        preferredKelas: String = ""
    ): RegisteredUser {
        val docRef = db.collection("users").document(uid)
        val snap = docRef.get().await()
        val cleanEmail = email.trim().lowercase()
        val defaultUsername = preferredUsername.trim().lowercase().ifBlank {
            cleanEmail.substringBefore("@").replace(Regex("[^a-z0-9._-]"), "")
                .ifBlank { "warga_${uid.take(6)}" }
        }
        val defaultName = preferredName.trim().ifBlank {
            defaultUsername.replace(".", " ").replace("_", " ")
                .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale("id", "ID")) else it.toString() }
        }

        if (!snap.exists()) {
            val roleToSave = preferredRole ?: UserRole.SISWA
            val newUser = RegisteredUser(
                uid = uid,
                fullName = defaultName,
                username = defaultUsername,
                email = cleanEmail,
                role = roleToSave,
                kelas = if (roleToSave == UserRole.SISWA || roleToSave == UserRole.WALI_KELAS) {
                    preferredKelas.trim().ifBlank { ESKUL_CLASSES.first() }
                } else {
                    preferredKelas.trim()
                },
                isActive = true
            )
            val payload = mapOf(
                "uid" to newUser.uid,
                "fullName" to newUser.fullName,
                "username" to newUser.username,
                "email" to newUser.email,
                "role" to newUser.role.name,
                "kelas" to newUser.kelas,
                "isActive" to newUser.isActive
            )
            docRef.set(payload).await()
            return newUser
        }

        val existing = parseUserDoc(uid, snap.data.orEmpty(), cleanEmail)
        val updates = mutableMapOf<String, Any>()
        if (existing.email.isBlank() && cleanEmail.isNotBlank()) updates["email"] = cleanEmail
        if (existing.username.isBlank() && defaultUsername.isNotBlank()) updates["username"] = defaultUsername
        if (existing.fullName.isBlank() && defaultName.isNotBlank()) updates["fullName"] = defaultName
        if (updates.isNotEmpty()) {
            docRef.update(updates).await()
        }
        return parseUserDoc(uid, (snap.data.orEmpty() + updates), cleanEmail)
    }

    LaunchedEffect(incomingIntent) {
        val link = incomingIntent?.dataString
        if (!link.isNullOrBlank() && auth.isSignInWithEmailLink(link)) {
            val savedEmail = onGetPendingEmailLink()
            if (savedEmail.isNotBlank()) {
                isSubmitting = true
                authError = null
                try {
                    val result = auth.signInWithEmailLink(savedEmail, link).await()
                    val user = result.user
                    if (user != null) {
                        firebaseUser = user
                        ensureUserProfileInFirestore(user.uid, user.email.orEmpty().ifBlank { savedEmail })
                        onSavePendingEmailLink("")
                        authInfo = "Berhasil masuk menggunakan tautan email."
                    }
                } catch (e: Exception) {
                    authError = e.message ?: "Gagal memproses tautan masuk email."
                } finally {
                    isSubmitting = false
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            firebaseUser = firebaseAuth.currentUser
            if (firebaseAuth.currentUser == null) {
                currentUserProfile = null
                isAuthChecking = false
            }
        }
        auth.addAuthStateListener(listener)
        if (auth.currentUser == null) {
            isAuthChecking = false
        }
        try {
            awaitCancellation()
        } finally {
            auth.removeAuthStateListener(listener)
        }
    }

    LaunchedEffect(firebaseUser?.uid) {
        val user = firebaseUser
        if (user != null) {
            isAuthChecking = true
            try {
                ensureUserProfileInFirestore(user.uid, user.email.orEmpty())
            } catch (e: Exception) {
                authError = e.message ?: "Gagal memuat profil akun."
                isAuthChecking = false
            }
        } else {
            currentUserProfile = null
            isAuthChecking = false
        }
    }

    LaunchedEffect(firebaseUser?.uid) {
        val uid = firebaseUser?.uid
        if (uid != null) {
            val userDocRef = db.collection("users").document(uid)
            val reg = userDocRef.addSnapshotListener { snap, err ->
                if (err != null) {
                    authError = err.message
                    isAuthChecking = false
                } else if (snap != null && snap.exists()) {
                    val parsed = parseUserDoc(uid, snap.data.orEmpty(), firebaseUser?.email.orEmpty())
                    if (!parsed.isActive) {
                        authError = "Akun Anda sedang dinonaktifkan oleh Admin Utama."
                        currentUserProfile = null
                        isAuthChecking = false
                        auth.signOut()
                    } else {
                        authError = null
                        currentUserProfile = parsed
                        isAuthChecking = false
                    }
                } else {
                    isAuthChecking = false
                }
            }
            try {
                awaitCancellation()
            } finally {
                reg.remove()
            }
        }
    }

    LaunchedEffect(currentUserProfile?.uid, currentUserProfile?.role) {
        val me = currentUserProfile
        if (me != null) {
            val isAdmin = me.role == UserRole.ADMIN_UTAMA

            val usersReg = db.collection("users").addSnapshotListener { snap, _ ->
                if (snap != null) {
                    val list = snap.documents.mapNotNull { d ->
                        val data = d.data ?: return@mapNotNull null
                        parseUserDoc(d.id, data)
                    }.sortedBy { it.fullName.lowercase() }
                    directoryUsers = list.filter { it.isActive }
                    if (isAdmin) {
                        registeredUsers = list
                    }
                }
            }

            val piketReg = db.collection("warga_piket").addSnapshotListener { snap, _ ->
                if (snap != null) {
                    wargaPiketList = snap.documents.map { d ->
                        val data = d.data.orEmpty()
                        WargaPiketItem(
                            id = d.id,
                            hari = (data["hari"] as? String).orEmpty().ifBlank { ESKUL_DAYS.first() },
                            namaPetugas = (data["namaPetugas"] as? String).orEmpty(),
                            kategoriJabatan = (data["kategoriJabatan"] as? String).orEmpty().ifBlank { "Siswa" },
                            kelas = (data["kelas"] as? String).orEmpty(),
                            jabatan = (data["jabatan"] as? String).orEmpty(),
                            jamPiket = (data["jamPiket"] as? String).orEmpty(),
                            areaPiket = (data["areaPiket"] as? String).orEmpty(),
                            tugasPiket = (data["tugasPiket"] as? String).orEmpty(),
                            targetUid = (data["targetUid"] as? String).orEmpty()
                        )
                    }
                }
            }

            val eskulReg = db.collection("eskul").addSnapshotListener { snap, _ ->
                if (snap != null) {
                    eskulList = snap.documents.map { d ->
                        val data = d.data.orEmpty()
                        EskulItem(
                            id = d.id,
                            namaEskul = (data["namaEskul"] as? String).orEmpty(),
                            pembina = (data["pembina"] as? String).orEmpty(),
                            jadwal = (data["jadwal"] as? String).orEmpty(),
                            keterangan = (data["keterangan"] as? String).orEmpty()
                        )
                    }
                }
            }

            val pembinaReg = db.collection("eskul_pembina").addSnapshotListener { snap, _ ->
                if (snap != null) {
                    eskulPembinaList = snap.documents.map { d ->
                        val data = d.data.orEmpty()
                        EskulPembinaItem(
                            id = d.id,
                            pembinaNamaOrEmail = (data["pembinaNamaOrEmail"] as? String).orEmpty(),
                            kategoriPembina = (data["kategoriPembina"] as? String).orEmpty().ifBlank { "Guru" },
                            cabangEskul = (data["cabangEskul"] as? String).orEmpty().ifBlank { ESKUL_BRANCH_OPTIONS.first() },
                            hari = (data["hari"] as? String).orEmpty().ifBlank { ESKUL_DAYS.first() },
                            waktuWib = (data["waktuWib"] as? String).orEmpty().ifBlank { "14:00 WIB" },
                            lokasi = (data["lokasi"] as? String).orEmpty(),
                            isActiveAssigned = (data["isActiveAssigned"] as? Boolean) ?: true
                        )
                    }
                }
            }

            val pesertaReg = db.collection("eskul_peserta").addSnapshotListener { snap, _ ->
                if (snap != null) {
                    eskulPesertaList = snap.documents.map { d ->
                        val data = d.data.orEmpty()
                        EskulPesertaItem(
                            id = d.id,
                            siswaUid = (data["siswaUid"] as? String).orEmpty(),
                            namaSiswa = (data["namaSiswa"] as? String).orEmpty(),
                            kelas = (data["kelas"] as? String).orEmpty().ifBlank { ESKUL_CLASSES.first() },
                            cabangEskul = (data["cabangEskul"] as? String).orEmpty().ifBlank { ESKUL_BRANCH_OPTIONS.first() }
                        )
                    }
                }
            }

            val dokReg = db.collection("eskul_dokumentasi")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .addSnapshotListener { snap, _ ->
                    if (snap != null) {
                        eskulDokumentasiList = snap.documents.map { d ->
                            val data = d.data.orEmpty()
                            EskulDokumentasiItem(
                                id = d.id,
                                cabangEskul = (data["cabangEskul"] as? String).orEmpty().ifBlank { ESKUL_BRANCH_OPTIONS.first() },
                                namaSiswaAtauKelompok = (data["namaSiswaAtauKelompok"] as? String).orEmpty(),
                                fotoBase64 = (data["fotoBase64"] as? String).orEmpty(),
                                namaFileFoto = (data["namaFileFoto"] as? String).orEmpty(),
                                catatanKemajuan = (data["catatanKemajuan"] as? String).orEmpty(),
                                authorName = (data["authorName"] as? String).orEmpty(),
                                createdAt = (data["createdAt"] as? Long) ?: 0L
                            )
                        }
                    }
                }

            val madingReg = db.collection("mading")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .addSnapshotListener { snap, _ ->
                    if (snap != null) {
                        madingList = snap.documents.map { d ->
                            val data = d.data.orEmpty()
                            MadingItem(
                                id = d.id,
                                kategori = (data["kategori"] as? String).orEmpty().ifBlank { "Mading Kelas" },
                                judul = (data["judul"] as? String).orEmpty(),
                                karyaOleh = (data["karyaOleh"] as? String).orEmpty(),
                                kelas = (data["kelas"] as? String).orEmpty(),
                                isi = (data["isi"] as? String).orEmpty(),
                                fotoBase64 = (data["fotoBase64"] as? String).orEmpty(),
                                namaFileFoto = (data["namaFileFoto"] as? String).orEmpty(),
                                authorUid = (data["authorUid"] as? String).orEmpty(),
                                authorRole = (data["authorRole"] as? String).orEmpty(),
                                tanggalLabel = (data["tanggalLabel"] as? String).orEmpty(),
                                waktuLabel = (data["waktuLabel"] as? String).orEmpty(),
                                createdAt = (data["createdAt"] as? Long) ?: 0L
                            )
                        }
                    }
                }

            val pengumumanReg = db.collection("pengumuman").addSnapshotListener { snap, _ ->
                if (snap != null) {
                    pengumumanList = snap.documents.map { d ->
                        val data = d.data.orEmpty()
                        PengumumanItem(
                            id = d.id,
                            judul = (data["judul"] as? String).orEmpty(),
                            isi = (data["isi"] as? String).orEmpty(),
                            authorName = (data["authorName"] as? String).orEmpty(),
                            authorRole = (data["authorRole"] as? String).orEmpty()
                        )
                    }
                }
            }

            val belajarReg = db.collection("belajar_daring").addSnapshotListener { snap, _ ->
                if (snap != null) {
                    belajarDaringList = snap.documents.map { d ->
                        val data = d.data.orEmpty()
                        BelajarDaringItem(
                            id = d.id,
                            kelas = (data["kelas"] as? String).orEmpty(),
                            mapel = (data["mapel"] as? String).orEmpty(),
                            judulMateri = (data["judulMateri"] as? String).orEmpty(),
                            tautanAtauTugas = (data["tautanAtauTugas"] as? String).orEmpty(),
                            guruNama = (data["guruNama"] as? String).orEmpty()
                        )
                    }
                }
            }

            val perpusReg = db.collection("perpustakaan").addSnapshotListener { snap, _ ->
                if (snap != null) {
                    perpustakaanList = snap.documents.map { d ->
                        val data = d.data.orEmpty()
                        PerpustakaanItem(
                            id = d.id,
                            kodeBuku = (data["kodeBuku"] as? String).orEmpty(),
                            judulBuku = (data["judulBuku"] as? String).orEmpty(),
                            penulis = (data["penulis"] as? String).orEmpty(),
                            kategori = (data["kategori"] as? String).orEmpty(),
                            statusTersedia = (data["statusTersedia"] as? String).orEmpty().ifBlank { "Tersedia" }
                        )
                    }
                }
            }

            val ulanganReg = db.collection("ulangan_uan").addSnapshotListener { snap, _ ->
                if (snap != null) {
                    ulanganUanList = snap.documents.map { d ->
                        val data = d.data.orEmpty()
                        UlanganUanItem(
                            id = d.id,
                            kelas = (data["kelas"] as? String).orEmpty(),
                            mapel = (data["mapel"] as? String).orEmpty(),
                            jenisUjian = (data["jenisUjian"] as? String).orEmpty(),
                            tanggalWaktu = (data["tanggalWaktu"] as? String).orEmpty(),
                            tautanAtauRuang = (data["tautanAtauRuang"] as? String).orEmpty()
                        )
                    }
                }
            }

            val activeCycle = currentAttendanceCycleKey()
            val absensiReg = db.collection("absensi")
                .whereEqualTo("cycleKey", activeCycle)
                .addSnapshotListener { snap, _ ->
                    if (snap != null) {
                        absensiList = snap.documents.map { d ->
                            val data = d.data.orEmpty()
                            val stRaw = (data["status"] as? String).orEmpty().uppercase()
                            val parsedStatus = when (stRaw) {
                                "IZIN" -> AttendanceStatus.IZIN
                                "SAKIT" -> AttendanceStatus.SAKIT
                                "ALPA" -> AttendanceStatus.ALPA
                                else -> AttendanceStatus.HADIR
                            }
                            AbsensiItem(
                                id = d.id,
                                tanggal = (data["tanggal"] as? String).orEmpty(),
                                jamMasuk = (data["jamMasuk"] as? String).orEmpty(),
                                cycleKey = (data["cycleKey"] as? String).orEmpty().ifBlank { activeCycle },
                                kelas = (data["kelas"] as? String).orEmpty(),
                                siswaId = (data["siswaId"] as? String).orEmpty(),
                                siswaNama = (data["siswaNama"] as? String).orEmpty(),
                                status = parsedStatus
                            )
                        }
                    }
                }

            val nilaiReg = db.collection("nilai").addSnapshotListener { snap, _ ->
                if (snap != null) {
                    nilaiList = snap.documents.map { d ->
                        val data = d.data.orEmpty()
                        val skorNum = when (val raw = data["skor"]) {
                            is Double -> raw
                            is Long -> raw.toDouble()
                            is Int -> raw.toDouble()
                            is String -> raw.toDoubleOrNull() ?: 0.0
                            else -> 0.0
                        }
                        NilaiItem(
                            id = d.id,
                            kelas = (data["kelas"] as? String).orEmpty(),
                            mapel = (data["mapel"] as? String).orEmpty(),
                            siswaId = (data["siswaId"] as? String).orEmpty(),
                            siswaNama = (data["siswaNama"] as? String).orEmpty(),
                            jenisPenilaian = (data["jenisPenilaian"] as? String).orEmpty(),
                            skor = skorNum
                        )
                    }
                }
            }

            val bansosReg = db.collection("bansos").addSnapshotListener { snap, _ ->
                if (snap != null) {
                    bansosList = snap.documents.map { d ->
                        val data = d.data.orEmpty()
                        BansosItem(
                            id = d.id,
                            program = (data["program"] as? String).orEmpty(),
                            siswaId = (data["siswaId"] as? String).orEmpty(),
                            siswaNama = (data["siswaNama"] as? String).orEmpty(),
                            kelas = (data["kelas"] as? String).orEmpty(),
                            statusPenyaluran = (data["statusPenyaluran"] as? String).orEmpty(),
                            catatan = (data["catatan"] as? String).orEmpty()
                        )
                    }
                }
            }

            var rawPosts = emptyList<ForumPostItem>()
            var rawReplies = emptyList<ForumReplyItem>()

            fun mergeForum() {
                val groupedReplies = rawReplies.groupBy { it.postId }
                forumPosts = rawPosts
                    .map { post ->
                        post.copy(
                            replies = groupedReplies[post.id].orEmpty().sortedBy { it.createdAt }
                        )
                    }
                    .sortedByDescending { it.createdAt }
            }

            val forumPostsReg = db.collection("forum_posts").addSnapshotListener { snap, _ ->
                if (snap != null) {
                    rawPosts = snap.documents.map { d ->
                        val data = d.data.orEmpty()
                        ForumPostItem(
                            id = d.id,
                            title = (data["title"] as? String).orEmpty(),
                            content = (data["content"] as? String).orEmpty(),
                            category = (data["category"] as? String).orEmpty().ifBlank { "Umum" },
                            authorUid = (data["authorUid"] as? String).orEmpty(),
                            authorName = (data["authorName"] as? String).orEmpty(),
                            authorRole = (data["authorRole"] as? String).orEmpty(),
                            authorKelas = (data["authorKelas"] as? String).orEmpty(),
                            createdAt = (data["createdAt"] as? Long) ?: 0L
                        )
                    }
                    mergeForum()
                }
            }

            val forumRepliesReg = db.collection("forum_replies").addSnapshotListener { snap, _ ->
                if (snap != null) {
                    rawReplies = snap.documents.map { d ->
                        val data = d.data.orEmpty()
                        ForumReplyItem(
                            id = d.id,
                            postId = (data["postId"] as? String).orEmpty(),
                            content = (data["content"] as? String).orEmpty(),
                            authorUid = (data["authorUid"] as? String).orEmpty(),
                            authorName = (data["authorName"] as? String).orEmpty(),
                            authorRole = (data["authorRole"] as? String).orEmpty(),
                            createdAt = (data["createdAt"] as? Long) ?: 0L
                        )
                    }
                    mergeForum()
                }
            }

            val friendsReg = db.collection("users").document(me.uid).collection("friends")
                .addSnapshotListener { snap, _ ->
                    if (snap != null) {
                        friendsList = snap.documents.map { d ->
                            val data = d.data.orEmpty()
                            FriendItem(
                                uid = (data["uid"] as? String).orEmpty().ifBlank { d.id },
                                fullName = (data["fullName"] as? String).orEmpty(),
                                username = (data["username"] as? String).orEmpty(),
                                email = (data["email"] as? String).orEmpty(),
                                role = resolveRoleFromString(data["role"] as? String),
                                kelas = (data["kelas"] as? String).orEmpty(),
                                since = (data["since"] as? Long) ?: 0L
                            )
                        }
                    }
                }

            val incomingReqReg = db.collection("friend_requests")
                .whereEqualTo("toUid", me.uid)
                .addSnapshotListener { snap, _ ->
                    if (snap != null) {
                        incomingFriendRequests = snap.documents.mapNotNull { d ->
                            val data = d.data ?: return@mapNotNull null
                            val statusRaw = (data["status"] as? String).orEmpty().uppercase()
                            val st = when (statusRaw) {
                                "ACCEPTED" -> FriendRequestStatus.ACCEPTED
                                "REJECTED" -> FriendRequestStatus.REJECTED
                                else -> FriendRequestStatus.PENDING
                            }
                            if (st != FriendRequestStatus.PENDING) {
                                null
                            } else {
                                FriendRequestItem(
                                    id = d.id,
                                    fromUid = (data["fromUid"] as? String).orEmpty(),
                                    fromName = (data["fromName"] as? String).orEmpty(),
                                    fromUsername = (data["fromUsername"] as? String).orEmpty(),
                                    fromKelas = (data["fromKelas"] as? String).orEmpty(),
                                    fromRole = resolveRoleFromString(data["fromRole"] as? String),
                                    toUid = (data["toUid"] as? String).orEmpty(),
                                    toName = (data["toName"] as? String).orEmpty(),
                                    toUsername = (data["toUsername"] as? String).orEmpty(),
                                    status = st,
                                    createdAt = (data["createdAt"] as? Long) ?: 0L
                                )
                            }
                        }
                    }
                }

            val outgoingReqReg = db.collection("friend_requests")
                .whereEqualTo("fromUid", me.uid)
                .addSnapshotListener { snap, _ ->
                    if (snap != null) {
                        outgoingFriendRequests = snap.documents.mapNotNull { d ->
                            val data = d.data ?: return@mapNotNull null
                            val statusRaw = (data["status"] as? String).orEmpty().uppercase()
                            val st = when (statusRaw) {
                                "ACCEPTED" -> FriendRequestStatus.ACCEPTED
                                "REJECTED" -> FriendRequestStatus.REJECTED
                                else -> FriendRequestStatus.PENDING
                            }
                            if (st != FriendRequestStatus.PENDING) {
                                null
                            } else {
                                FriendRequestItem(
                                    id = d.id,
                                    fromUid = (data["fromUid"] as? String).orEmpty(),
                                    fromName = (data["fromName"] as? String).orEmpty(),
                                    fromUsername = (data["fromUsername"] as? String).orEmpty(),
                                    fromKelas = (data["fromKelas"] as? String).orEmpty(),
                                    fromRole = resolveRoleFromString(data["fromRole"] as? String),
                                    toUid = (data["toUid"] as? String).orEmpty(),
                                    toName = (data["toName"] as? String).orEmpty(),
                                    toUsername = (data["toUsername"] as? String).orEmpty(),
                                    status = st,
                                    createdAt = (data["createdAt"] as? Long) ?: 0L
                                )
                            }
                        }
                    }
                }

            try {
                awaitCancellation()
            } finally {
                usersReg.remove()
                piketReg.remove()
                eskulReg.remove()
                pembinaReg.remove()
                pesertaReg.remove()
                dokReg.remove()
                madingReg.remove()
                pengumumanReg.remove()
                belajarReg.remove()
                perpusReg.remove()
                ulanganReg.remove()
                absensiReg.remove()
                nilaiReg.remove()
                bansosReg.remove()
                forumPostsReg.remove()
                forumRepliesReg.remove()
                friendsReg.remove()
                incomingReqReg.remove()
                outgoingReqReg.remove()
            }
        }
    }

    if (isAuthChecking) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    val activeUser = currentUserProfile
    if (firebaseUser == null || activeUser == null) {
        LoginScreen(
            isLoading = isSubmitting,
            errorMessage = authError,
            infoMessage = authInfo,
            onLoginSubmit = { identifier, password ->
                val rawId = identifier.trim()
                if (rawId.isBlank() || password.isBlank()) {
                    authError = "Masukkan username/email dan password."
                } else {
                    isSubmitting = true
                    authError = null
                    authInfo = null
                    scope.launch {
                        try {
                            val emailToUse = if (rawId.contains("@")) {
                                rawId.lowercase()
                            } else {
                                val uname = rawId.lowercase().removePrefix("@")
                                val querySnap = db.collection("users")
                                    .whereEqualTo("username", uname)
                                    .limit(1)
                                    .get()
                                    .await()
                                val foundEmail = querySnap.documents.firstOrNull()?.getString("email").orEmpty()
                                if (foundEmail.isBlank()) {
                                    throw IllegalStateException("Username tidak ditemukan.")
                                }
                                foundEmail
                            }
                            val res = auth.signInWithEmailAndPassword(emailToUse, password).await()
                            val user = res.user ?: throw IllegalStateException("Gagal masuk.")
                            ensureUserProfileInFirestore(user.uid, user.email.orEmpty().ifBlank { emailToUse })
                        } catch (e: Exception) {
                            authError = e.message ?: "Gagal masuk ke akun."
                        } finally {
                            isSubmitting = false
                        }
                    }
                }
            },
            onGoogleLoginClick = {
                isSubmitting = true
                authError = null
                authInfo = null
                onLaunchGoogleSignIn { idToken, err ->
                    if (err != null || idToken.isNullOrBlank()) {
                        authError = err ?: "Login Google gagal."
                        isSubmitting = false
                    } else {
                        scope.launch {
                            try {
                                val cred = GoogleAuthProvider.getCredential(idToken, null)
                                val res = auth.signInWithCredential(cred).await()
                                val user = res.user ?: throw IllegalStateException("Akun Google tidak valid.")
                                ensureUserProfileInFirestore(
                                    uid = user.uid,
                                    email = user.email.orEmpty(),
                                    preferredName = user.displayName.orEmpty()
                                )
                            } catch (e: Exception) {
                                authError = e.message ?: "Gagal autentikasi Google."
                            } finally {
                                isSubmitting = false
                            }
                        }
                    }
                }
            },
            onSendEmailLinkClick = { emailInput ->
                val cleanEmail = emailInput.trim().lowercase()
                if (cleanEmail.isBlank() || !cleanEmail.contains("@")) {
                    authError = "Masukkan alamat email yang valid."
                } else {
                    isSubmitting = true
                    authError = null
                    authInfo = null
                    scope.launch {
                        try {
                            val settings = ActionCodeSettings.newBuilder()
                                .setUrl("https://sdnpancawati.firebaseapp.com/email-login")
                                .setHandleCodeInApp(true)
                                .setAndroidPackageName("pancawati.sdn", true, null)
                                .build()
                            auth.sendSignInLinkToEmail(cleanEmail, settings).await()
                            onSavePendingEmailLink(cleanEmail)
                            authInfo = "Tautan masuk telah dikirim ke $cleanEmail. Buka dari email Anda."
                        } catch (e: Exception) {
                            authError = e.message ?: "Gagal mengirim tautan masuk email."
                        } finally {
                            isSubmitting = false
                        }
                    }
                }
            },
            onStudentRegisterSubmit = { regName, regUsername, regEmail, regPassword, regKelas ->
                val cleanName = regName.trim()
                val cleanUsername = regUsername.trim().lowercase().removePrefix("@")
                val cleanEmail = regEmail.trim().lowercase()
                if (cleanName.isBlank() || cleanUsername.isBlank() || cleanEmail.isBlank() || regPassword.length < 6) {
                    authError = "Lengkapi nama, username, email, dan password minimal 6 karakter."
                } else {
                    isSubmitting = true
                    authError = null
                    authInfo = null
                    scope.launch {
                        try {
                            val existingUsername = db.collection("users")
                                .whereEqualTo("username", cleanUsername)
                                .limit(1)
                                .get()
                                .await()
                            if (!existingUsername.isEmpty) {
                                throw IllegalStateException("Username @$cleanUsername sudah digunakan.")
                            }
                            val res = auth.createUserWithEmailAndPassword(cleanEmail, regPassword).await()
                            val user = res.user ?: throw IllegalStateException("Gagal membuat akun siswa.")
                            ensureUserProfileInFirestore(
                                uid = user.uid,
                                email = cleanEmail,
                                preferredName = cleanName,
                                preferredUsername = cleanUsername,
                                preferredRole = UserRole.SISWA,
                                preferredKelas = regKelas.trim().ifBlank { ESKUL_CLASSES.first() }
                            )
                            authInfo = "Pendaftaran siswa berhasil."
                        } catch (e: Exception) {
                            authError = e.message ?: "Gagal mendaftarkan akun siswa."
