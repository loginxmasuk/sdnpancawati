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
import androidx.compose.ui.platform.LocalContext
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

    val context = LocalContext.current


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
                        } finally {
                            isSubmitting = false
                        }
                    }
                }
            }
        )
        return
    }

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
        onSaveAppsScriptUrl = { url ->
            val trimmed = url.trim()
            appsScriptUrl = trimmed
            onSaveAppsScriptUrlToPrefs(trimmed)
            statusMessage = "URL Google Apps Script disimpan."
        },
        onExportModuleToSheet = { moduleName, rows ->
            val targetUrl = appsScriptUrl.trim()
            if (targetUrl.isBlank()) {
                statusMessage = "Atur URL Google Apps Script terlebih dahulu di menu Akun Saya."
            } else {
                scope.launch {
                    try {
                        val resultMsg = withContext(Dispatchers.IO) {
                            val payload = JSONObject().apply {
                                put("module", moduleName)
                                put("exportedBy", activeUser.fullName)
                                val arr = JSONArray()
                                rows.forEach { (k, v) ->
                                    arr.put(JSONObject().apply {
                                        put("label", k)
                                        put("value", v)
                                    })
                                }
                                put("rows", arr)
                            }
                            val conn = (URL(targetUrl).openConnection() as HttpURLConnection).apply {
                                requestMethod = "POST"
                                doOutput = true
                                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                                connectTimeout = 15000
                                readTimeout = 15000
                            }
                            conn.outputStream.use { os ->
                                os.write(payload.toString().toByteArray(Charsets.UTF_8))
                            }
                            val code = conn.responseCode
                            conn.disconnect()
                            if (code in 200..299) "Rekap $moduleName berhasil dikirim ke Spreadsheet."
                            else "Gagal mengirim ke Spreadsheet (HTTP $code)."
                        }
                        statusMessage = resultMsg
                    } catch (e: Exception) {
                        statusMessage = "Gagal ekspor Spreadsheet: ${e.message}"
                    }
                }
            }
        },
                onRegisterUser = { fullName, username, email, password, role, kelas ->
            if (activeUser.role != UserRole.ADMIN_UTAMA) {
                statusMessage = "Hanya Admin Utama yang dapat membuat akun baru."
            } else {
                val cleanName = fullName.trim()
                val cleanUname = username.trim().lowercase().removePrefix("@")
                val cleanEmail = email.trim().lowercase()
                if (cleanName.isBlank() || cleanUname.isBlank() || cleanEmail.isBlank() || password.length < 6) {
                    statusMessage = "Lengkapi data akun baru dan password minimal 6 karakter."
                } else {
                    scope.launch {
                        try {
                            val secondaryApp = try {
                                FirebaseApp.getInstance("AdminCreateUserApp")
                            } catch (_: Exception) {
                                FirebaseApp.initializeApp(
                                    context.applicationContext,
                                    FirebaseApp.getInstance().options,
                                    "AdminCreateUserApp"
                                )
                            }
                            val secondaryAuth = FirebaseAuth.getInstance(secondaryApp)
                            val created = secondaryAuth.createUserWithEmailAndPassword(cleanEmail, password).await()
                            val newUid = created.user?.uid ?: throw IllegalStateException("UID pengguna baru kosong.")
                            ensureUserProfileInFirestore(
                                uid = newUid,
                                email = cleanEmail,
                                preferredName = cleanName,
                                preferredUsername = cleanUname,
                                preferredRole = role,
                                preferredKelas = kelas.trim()
                            )

                            secondaryAuth.signOut()
                            statusMessage = "Akun $cleanName (${role.label}) berhasil dibuat."
                        } catch (e: Exception) {
                            statusMessage = "Gagal membuat akun: ${e.message}"
                        }
                    }
                }
            }
        },
        onToggleActive = { targetUser ->
            if (activeUser.role == UserRole.ADMIN_UTAMA) {
                if (targetUser.uid == activeUser.uid) {
                    statusMessage = "Akun Admin Utama yang sedang aktif tidak bisa dinonaktifkan."
                } else {
                    scope.launch {
                        try {
                            val nextActive = !targetUser.isActive
                            db.collection("users").document(targetUser.uid)
                                .update("isActive", nextActive)
                                .await()
                            statusMessage = "Status ${targetUser.fullName} diperbarui."
                        } catch (e: Exception) {
                            statusMessage = "Gagal memperbarui status akun: ${e.message}"
                        }
                    }
                }
            }
        },
        onUpdateSelfProfile = { newName, newKelas ->
            val cleanName = newName.trim()
            if (cleanName.isBlank()) {
                statusMessage = "Nama lengkap tidak boleh kosong."
            } else {
                scope.launch {
                    try {
                        db.collection("users").document(activeUser.uid)
                            .update(
                                mapOf(
                                    "fullName" to cleanName,
                                    "kelas" to newKelas.trim()
                                )
                            )
                            .await()
                        statusMessage = "Profil akun berhasil diperbarui."
                    } catch (e: Exception) {
                        statusMessage = "Gagal menyimpan profil: ${e.message}"
                    }
                }
            }
        },
        onSaveWargaPiket = {
            editingId,
            hari,
            namaPetugas,
            kategoriJabatan,
            kelas,
            jabatan,
            jamPiket,
            areaPiket,
            tugasPiket
            ->
            val canManageAll = activeUser.role in listOf(UserRole.ADMIN_UTAMA, UserRole.KEPALA_SEKOLAH)
            val isWaliKelas = activeUser.role == UserRole.WALI_KELAS
            val cleanNama = namaPetugas.trim()
            if (!canManageAll && !isWaliKelas) {
                statusMessage = "Anda tidak memiliki izin mengubah jadwal Warga & Piket."
            } else if (cleanNama.isBlank()) {
                statusMessage = "Nama petugas / warga sekolah wajib diisi."
            } else {
                val finalKelas = if (isWaliKelas) activeUser.kelas.trim().ifBlank { kelas.trim() } else kelas.trim()
                scope.launch {
                    try {
                        val matchedUser = directoryUsers.firstOrNull {
                            it.fullName.equals(cleanNama, ignoreCase = true) ||
                                it.username.equals(cleanNama.removePrefix("@"), ignoreCase = true)
                        }
                        val dataMap = mapOf(
                            "hari" to hari.trim().ifBlank { ESKUL_DAYS.first() },
                            "namaPetugas" to cleanNama,
                            "kategoriJabatan" to kategoriJabatan.trim().ifBlank { "Siswa" },
                            "kelas" to finalKelas,
                            "jabatan" to jabatan.trim(),
                            "jamPiket" to jamPiket.trim(),
                            "areaPiket" to areaPiket.trim(),
                            "tugasPiket" to tugasPiket.trim(),
                            "targetUid" to (matchedUser?.uid ?: "")
                        )
                        if (editingId.isNullOrBlank()) {
                            db.collection("warga_piket").add(dataMap).await()
                            statusMessage = "Jadwal piket $cleanNama berhasil disimpan."
                        } else {
                            db.collection("warga_piket").document(editingId).set(dataMap).await()
                            statusMessage = "Jadwal piket $cleanNama berhasil diperbarui."
                        }
                    } catch (e: Exception) {
                        statusMessage = "Gagal menyimpan jadwal piket: ${e.message}"
                    }
                }
            }
        },
        onDeleteWargaPiket = { item ->
            val canManageAll = activeUser.role in listOf(UserRole.ADMIN_UTAMA, UserRole.KEPALA_SEKOLAH)
            val isWaliKelas = activeUser.role == UserRole.WALI_KELAS &&
                item.kelas.equals(activeUser.kelas, ignoreCase = true)
            if (!canManageAll && !isWaliKelas) {
                statusMessage = "Anda tidak memiliki izin menghapus data piket ini."
            } else {
                scope.launch {
                    try {
                        db.collection("warga_piket").document(item.id).delete().await()
                        statusMessage = "Jadwal piket ${item.namaPetugas} dihapus."
                    } catch (e: Exception) {
                        statusMessage = "Gagal menghapus data piket: ${e.message}"
                    }
                }
            }
        },
        onSyncAbsensiAndPiket = { targets: List<PiketSyncTarget>, status: AttendanceStatus ->
            val canSync = activeUser.role in listOf(
                UserRole.ADMIN_UTAMA, UserRole.KEPALA_SEKOLAH, UserRole.WALI_KELAS
            )
            if (!canSync) {
                statusMessage = "Hanya Admin Utama, Kepala Sekolah, atau Wali Kelas yang dapat menyinkronkan piket."
            } else if (targets.isEmpty()) {
                statusMessage = "Tidak ada petugas piket untuk disinkronkan."
            } else {
                scope.launch {
                    try {
                        val (tgl, jam) = nowFormattedWib()
                        val cycle = currentAttendanceCycleKey()
                        targets.forEach { t ->
                            if (t.namaPetugas.isNotBlank()) {
                                val docId = "${cycle}_${t.id.ifBlank { t.namaPetugas.lowercase().replace(" ", "_") }}"
                                val absDoc = mapOf(
                                    "tanggal" to tgl,
                                    "jamMasuk" to jam,
                                    "cycleKey" to cycle,
                                    "kelas" to t.kelas,
                                    "siswaId" to t.targetUid,
                                    "siswaNama" to t.namaPetugas,
                                    "status" to status.name
                                )
                                db.collection("absensi").document(docId).set(absDoc).await()
                            }
                        }
                        statusMessage = "${targets.size} petugas piket disinkronkan ke Absensi (${status.label})."
                    } catch (e: Exception) {
                        statusMessage = "Gagal sinkronisasi absensi: ${e.message}"
                    }
                }
            }
        },
        onSaveEskulPembina = { editingId, namaOrEmail, kategori, cabang, hari, waktu, lokasi ->
            val canManage = activeUser.role in listOf(UserRole.ADMIN_UTAMA, UserRole.KEPALA_SEKOLAH, UserRole.GURU)
            if (!canManage) {
                statusMessage = "Anda tidak memiliki izin mengelola pembina eskul."
            } else if (namaOrEmail.isBlank()) {
                statusMessage = "Nama atau email pembina wajib diisi."
            } else {
                scope.launch {
                    try {
                        val data = mapOf(
                            "pembinaNamaOrEmail" to namaOrEmail.trim(),
                            "kategoriPembina" to kategori.trim().ifBlank { "Guru" },
                            "cabangEskul" to cabang.trim().ifBlank { ESKUL_BRANCH_OPTIONS.first() },
                            "hari" to hari.trim().ifBlank { ESKUL_DAYS.first() },
                            "waktuWib" to waktu.trim().ifBlank { "14:00 WIB" },
                            "lokasi" to lokasi.trim(),
                            "isActiveAssigned" to true
                        )
                        if (editingId.isNullOrBlank()) {
                            db.collection("eskul_pembina").add(data).await()
                        } else {
                            db.collection("eskul_pembina").document(editingId).set(data).await()
                        }
                        statusMessage = "Data pembina eskul disimpan."
                    } catch (e: Exception) {
                        statusMessage = "Gagal menyimpan pembina eskul: ${e.message}"
                    }
                }
            }
        },
        onDeleteEskulPembina = { item ->
            scope.launch {
                try {
                    db.collection("eskul_pembina").document(item.id).delete().await()
                    statusMessage = "Data pembina eskul dihapus."
                } catch (e: Exception) {
                    statusMessage = "Gagal menghapus pembina eskul: ${e.message}"
                }
            }
        },
        onSaveEskulPeserta = { editingId, namaSiswa, kelas, cabang ->
            val cleanNama = namaSiswa.trim().ifBlank { activeUser.fullName }
            if (cleanNama.isBlank()) {
                statusMessage = "Nama siswa wajib diisi."
            } else {
                scope.launch {
                    try {
                        val data = mapOf(
                            "siswaUid" to activeUser.uid,
                            "namaSiswa" to cleanNama,
                            "kelas" to kelas.trim().ifBlank { ESKUL_CLASSES.first() },
                            "cabangEskul" to cabang.trim().ifBlank { ESKUL_BRANCH_OPTIONS.first() }
                        )
                        if (editingId.isNullOrBlank()) {
                            db.collection("eskul_peserta").add(data).await()
                        } else {
                            db.collection("eskul_peserta").document(editingId).set(data).await()
                        }
                        statusMessage = "Peserta eskul $cleanNama tersimpan."
                    } catch (e: Exception) {
                        statusMessage = "Gagal menyimpan peserta eskul: ${e.message}"
                    }
                }
            }
        },
        onDeleteEskulPeserta = { item ->
            scope.launch {
                try {
                    db.collection("eskul_peserta").document(item.id).delete().await()
                    statusMessage = "Peserta eskul dihapus."
                } catch (e: Exception) {
                    statusMessage = "Gagal menghapus peserta eskul: ${e.message}"
                }
            }
        },
        onSaveEskulDokumentasi = { cabang, kelompok, fotoBase64, namaFile, catatan ->
            if (catatan.isBlank() && fotoBase64.isBlank()) {
                statusMessage = "Isi catatan atau pilih foto dokumentasi eskul."
            } else {
                scope.launch {
                    try {
                        val data = mapOf(
                            "cabangEskul" to cabang.trim().ifBlank { ESKUL_BRANCH_OPTIONS.first() },
                            "namaSiswaAtauKelompok" to kelompok.trim(),
                            "fotoBase64" to fotoBase64,
                            "namaFileFoto" to namaFile,
                            "catatanKemajuan" to catatan.trim(),
                            "authorName" to activeUser.fullName.ifBlank { activeUser.username },
                            "createdAt" to System.currentTimeMillis()
                        )
                        db.collection("eskul_dokumentasi").add(data).await()
                        statusMessage = "Dokumentasi eskul berhasil diunggah."
                    } catch (e: Exception) {
                        statusMessage = "Gagal mengunggah dokumentasi eskul: ${e.message}"
                    }
                }
            }
        },
        onSaveMading = { editingId, kategori, judul, karyaOleh, kelas, isi, fotoBase64, namaFile ->
            if (judul.isBlank() || isi.isBlank()) {
                statusMessage = "Judul dan isi mading wajib diisi."
            } else {
                scope.launch {
                    try {
                        val (tgl, jam) = nowFormattedWib()
                        val data = mapOf(
                            "kategori" to kategori.trim().ifBlank { "Mading Kelas" },
                            "judul" to judul.trim(),
                            "karyaOleh" to karyaOleh.trim().ifBlank { activeUser.fullName },
                            "kelas" to kelas.trim(),
                            "isi" to isi.trim(),
                            "fotoBase64" to fotoBase64,
                            "namaFileFoto" to namaFile,
                            "authorUid" to activeUser.uid,
                            "authorRole" to activeUser.role.label,
                            "tanggalLabel" to tgl,
                            "waktuLabel" to jam,
                            "createdAt" to System.currentTimeMillis()
                        )
                        if (editingId.isNullOrBlank()) {
                            db.collection("mading").add(data).await()
                            statusMessage = "Karya mading berhasil dipublikasikan."
                        } else {
                            db.collection("mading").document(editingId).set(data).await()
                            statusMessage = "Karya mading berhasil diperbarui."
                        }
                    } catch (e: Exception) {
                        statusMessage = "Gagal menyimpan mading: ${e.message}"
                    }
                }
            }
        },
        onDeleteMading = { item ->
            val canDelete = activeUser.role in listOf(UserRole.ADMIN_UTAMA, UserRole.KEPALA_SEKOLAH) ||
                item.authorUid == activeUser.uid
            if (!canDelete) {
                statusMessage = "Anda tidak memiliki izin menghapus mading ini."
            } else {
                scope.launch {
                    try {
                        db.collection("mading").document(item.id).delete().await()
                        statusMessage = "Mading dihapus."
                    } catch (e: Exception) {
                        statusMessage = "Gagal menghapus mading: ${e.message}"
                    }
                }
            }
        },
        onCreateEskul = { namaEskul, pembina, jadwal, keterangan ->
            if (namaEskul.isNotBlank()) {
                scope.launch {
                    try {
                        db.collection("eskul").add(
                            mapOf(
                                "namaEskul" to namaEskul.trim(),
                                "pembina" to pembina.trim(),
                                "jadwal" to jadwal.trim(),
                                "keterangan" to keterangan.trim()
                            )
                        ).await()
                        statusMessage = "Data eskul tersimpan."
                    } catch (e: Exception) {
                        statusMessage = "Gagal menyimpan eskul: ${e.message}"
                    }
                }
            }
        },
        onCreateMading = { kategori, judul, karyaOleh, kelas, isi ->
            if (judul.isNotBlank() && isi.isNotBlank()) {
                scope.launch {
                    try {
                        val (tgl, jam) = nowFormattedWib()
                        db.collection("mading").add(
                            mapOf(
                                "kategori" to kategori.trim().ifBlank { "Mading Kelas" },
                                "judul" to judul.trim(),
                                "karyaOleh" to karyaOleh.trim().ifBlank { activeUser.fullName },
                                "kelas" to kelas.trim(),
                                "isi" to isi.trim(),
                                "authorUid" to activeUser.uid,
                                "authorRole" to activeUser.role.label,
                                "tanggalLabel" to tgl,
                                "waktuLabel" to jam,
                                "createdAt" to System.currentTimeMillis()
                            )
                        ).await()
                        statusMessage = "Mading dipublikasikan."
                    } catch (e: Exception) {
                        statusMessage = "Gagal menyimpan mading: ${e.message}"
                    }
                }
            }
        },
        onCreatePengumuman = { judul, isi ->
            if (activeUser.role == UserRole.SISWA) {
                statusMessage = "Siswa tidak dapat membuat pengumuman baru."
            } else if (judul.isBlank() || isi.isBlank()) {
                statusMessage = "Judul dan isi pengumuman wajib diisi."
            } else {
                scope.launch {
                    try {
                        db.collection("pengumuman").add(
                            mapOf(
                                "judul" to judul.trim(),
                                "isi" to isi.trim(),
                                "authorName" to activeUser.fullName.ifBlank { activeUser.username },
                                "authorRole" to activeUser.role.label
                            )
                        ).await()
                        statusMessage = "Pengumuman dipublikasikan."
                    } catch (e: Exception) {
                        statusMessage = "Gagal membuat pengumuman: ${e.message}"
                    }
                }
            }
        },
        onCreateBelajarDaring = { kelas, mapel, judulMateri, tautanAtauTugas ->
            if (judulMateri.isNotBlank()) {
                scope.launch {
                    try {
                        db.collection("belajar_daring").add(
                            mapOf(
                                "kelas" to kelas.trim(),
                                "mapel" to mapel.trim(),
                                "judulMateri" to judulMateri.trim(),
                                "tautanAtauTugas" to tautanAtauTugas.trim(),
                                "guruNama" to activeUser.fullName
                            )
                        ).await()
                        statusMessage = "Materi belajar daring disimpan."
                    } catch (e: Exception) {
                        statusMessage = "Gagal menyimpan materi: ${e.message}"
                    }
                }
            }
        },
        onCreatePerpustakaan = { kodeBuku, judulBuku, penulis, kategori ->
            if (judulBuku.isNotBlank()) {
                scope.launch {
                    try {
                        db.collection("perpustakaan").add(
                            mapOf(
                                "kodeBuku" to kodeBuku.trim(),
                                "judulBuku" to judulBuku.trim(),
                                "penulis" to penulis.trim(),
                                "kategori" to kategori.trim(),
                                "statusTersedia" to "Tersedia"
                            )
                        ).await()
                        statusMessage = "Koleksi perpustakaan disimpan."
                    } catch (e: Exception) {
                        statusMessage = "Gagal menyimpan buku: ${e.message}"
                    }
                }
            }
        },
        onCreateUlanganUan = { kelas, mapel, jenisUjian, tanggalWaktu, tautanAtauRuang ->
            if (mapel.isNotBlank() || jenisUjian.isNotBlank()) {
                scope.launch {
                    try {
                        db.collection("ulangan_uan").add(
                            mapOf(
                                "kelas" to kelas.trim(),
                                "mapel" to mapel.trim(),
                                "jenisUjian" to jenisUjian.trim(),
                                "tanggalWaktu" to tanggalWaktu.trim(),
                                "tautanAtauRuang" to tautanAtauRuang.trim()
                            )
                        ).await()
                        statusMessage = "Jadwal ulangan/ujian disimpan."
                    } catch (e: Exception) {
                        statusMessage = "Gagal menyimpan jadwal ujian: ${e.message}"
                    }
                }
            }
        },
        onCreateAbsensi = { kelas, siswaId, siswaNama, _, status ->
            val cleanNama = siswaNama.trim()
            if (cleanNama.isBlank()) {
                statusMessage = "Nama wajib diisi untuk mencatat absensi."
            } else {
                scope.launch {
                    try {
                        val (tgl, jam) = nowFormattedWib()
                        val cycle = currentAttendanceCycleKey()
                        val targetId = siswaId.ifBlank { activeUser.uid }
                        val docId = "${cycle}_${targetId}_${cleanNama.lowercase().replace(" ", "_")}"
                        db.collection("absensi").document(docId).set(
                            mapOf(
                                "tanggal" to tgl,
                                "jamMasuk" to jam,
                                "cycleKey" to cycle,
                                "kelas" to kelas.trim(),
                                "siswaId" to targetId,
                                "siswaNama" to cleanNama,
                                "status" to status.name
                            )
                        ).await()
                        statusMessage = "Absensi $cleanNama (${status.label}) tersimpan."
                    } catch (e: Exception) {
                        statusMessage = "Gagal menyimpan absensi: ${e.message}"
                    }
                }
            }
        },
        onCreateNilai = { kelas, mapel, siswaId, siswaNama, jenisPenilaian, skor ->
            if (siswaNama.isNotBlank() && mapel.isNotBlank()) {
                scope.launch {
                    try {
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
                        statusMessage = "Nilai ${siswaNama.trim()} tersimpan."
                    } catch (e: Exception) {
                        statusMessage = "Gagal menyimpan nilai: ${e.message}"
                    }
                }
            }
        },
        onCreateBansos = { program, siswaId, siswaNama, kelas, statusPenyaluran, catatan ->
            if (siswaNama.isNotBlank()) {
                scope.launch {
                    try {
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
                        statusMessage = "Data program ${program.trim()} tersimpan."
                    } catch (e: Exception) {
                        statusMessage = "Gagal menyimpan data program: ${e.message}"
                    }
                }
            }
        },
        onCreateForumPost = { title, category, content ->
            val cleanTitle = title.trim()
            val cleanContent = content.trim()
            if (cleanTitle.isBlank() || cleanContent.isBlank()) {
                statusMessage = "Judul dan isi diskusi wajib diisi."
            } else {
                scope.launch {
                    try {
                        db.collection("forum_posts").add(
                            mapOf(
                                "title" to cleanTitle,
                                "content" to cleanContent,
                                "category" to category.trim().ifBlank { "Umum" },
                                "authorUid" to activeUser.uid,
                                "authorName" to activeUser.fullName.ifBlank { activeUser.username },
                                "authorRole" to activeUser.role.label,
                                "authorKelas" to activeUser.kelas,
                                "createdAt" to System.currentTimeMillis()
                            )
                        ).await()
                        statusMessage = "Topik diskusi berhasil dikirim."
                    } catch (e: Exception) {
                        statusMessage = "Gagal mengirim topik forum: ${e.message}"
                    }
                }
            }
        },
        onReplyForumPost = { postId, replyContent ->
            val cleanReply = replyContent.trim()
            if (postId.isBlank() || cleanReply.isBlank()) {
                statusMessage = "Tulis balasan terlebih dahulu."
            } else {
                scope.launch {
                    try {
                        db.collection("forum_replies").add(
                            mapOf(
                                "postId" to postId,
                                "content" to cleanReply,
                                "authorUid" to activeUser.uid,
                                "authorName" to activeUser.fullName.ifBlank { activeUser.username },
                                "authorRole" to activeUser.role.label,
                                "createdAt" to System.currentTimeMillis()
                            )
                        ).await()
                        statusMessage = "Balasan diskusi terkirim."
                    } catch (e: Exception) {
                        statusMessage = "Gagal mengirim balasan: ${e.message}"
                    }
                }
            }
        },
        onDeleteForumPost = { postId ->
            scope.launch {
                try {
                    db.collection("forum_posts").document(postId).delete().await()
                    statusMessage = "Topik forum dihapus."
                } catch (e: Exception) {
                    statusMessage = "Gagal menghapus topik forum: ${e.message}"
                }
            }
        },
        onSendFriendRequest = { targetUser ->
            if (targetUser.uid != activeUser.uid) {
                scope.launch {
                    try {
                        val reqId = "${activeUser.uid}_${targetUser.uid}"
                        db.collection("friend_requests").document(reqId).set(
                            mapOf(
                                "fromUid" to activeUser.uid,
                                "fromName" to activeUser.fullName.ifBlank { activeUser.username },
                                "fromUsername" to activeUser.username,
                                "fromKelas" to activeUser.kelas,
                                "fromRole" to activeUser.role.name,
                                "toUid" to targetUser.uid,
                                "toName" to targetUser.fullName.ifBlank { targetUser.username },
                                "toUsername" to targetUser.username,
                                "status" to FriendRequestStatus.PENDING.name,
                                "createdAt" to System.currentTimeMillis()
                            )
                        ).await()
                        statusMessage = "Permintaan pertemanan dikirim ke ${targetUser.fullName}."
                    } catch (e: Exception) {
                        statusMessage = "Gagal mengirim permintaan pertemanan: ${e.message}"
                    }
                }
            }
        },
        onAcceptFriendRequest = { req ->
            scope.launch {
                try {
                    val now = System.currentTimeMillis()
                    db.collection("users").document(activeUser.uid)
                        .collection("friends").document(req.fromUid)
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
                    db.collection("users").document(req.fromUid)
                        .collection("friends").document(activeUser.uid)
                        .set(
                            mapOf(
                                "uid" to activeUser.uid,
                                "fullName" to activeUser.fullName.ifBlank { activeUser.username },
                                "username" to activeUser.username,
                                "role" to activeUser.role.name,
                                "kelas" to activeUser.kelas,
                                "since" to now
                            )
                        ).await()
                    db.collection("friend_requests").document(req.id)
                        .update("status", FriendRequestStatus.ACCEPTED.name)
                        .await()
                    statusMessage = "Pertemanan dengan ${req.fromName} diterima."
                } catch (e: Exception) {
                    statusMessage = "Gagal menerima permintaan pertemanan: ${e.message}"
                }
            }
        },
        onRejectFriendRequest = { req ->
            scope.launch {
                try {
                    db.collection("friend_requests").document(req.id)
                        .update("status", FriendRequestStatus.REJECTED.name)
                        .await()
                    statusMessage = "Permintaan pertemanan dari ${req.fromName} ditolak."
                } catch (e: Exception) {
                    statusMessage = "Gagal menolak permintaan pertemanan: ${e.message}"
                }
            }
        },
        onAddFriendByQrPayload = { payload ->
            val clean = payload.trim()
            if (clean.isBlank()) {
                statusMessage = "Masukkan kode QR teman terlebih dahulu."
            } else {
                val targetUid = clean.removePrefix("pancawati.sdn:user:").trim()
                val foundUser = directoryUsers.firstOrNull {
                    it.uid.equals(targetUid, ignoreCase = true) ||
                        it.username.equals(clean.removePrefix("@"), ignoreCase = true)
                }
                if (foundUser == null) {
                    statusMessage = "Pengguna dari kode QR tidak ditemukan."
                } else if (foundUser.uid == activeUser.uid) {
                    statusMessage = "Itu adalah kode QR akun Anda sendiri."
                } else {
                    scope.launch {
                        try {
                            val now = System.currentTimeMillis()
                            db.collection("users").document(activeUser.uid)
                                .collection("friends").document(foundUser.uid)
                                .set(
                                    mapOf(
                                        "uid" to foundUser.uid,
                                        "fullName" to foundUser.fullName,
                                        "username" to foundUser.username,
                                        "email" to foundUser.email,
                                        "role" to foundUser.role.name,
                                        "kelas" to foundUser.kelas,
                                        "since" to now
                                    )
                                ).await()
                            statusMessage = "${foundUser.fullName} ditambahkan ke daftar teman."
                        } catch (e: Exception) {
                            statusMessage = "Gagal menambah teman dari QR: ${e.message}"
                        }
                    }
                }
            }
        },
        onLogout = {
            scope.launch {
                auth.signOut()
                currentUserProfile = null
                statusMessage = null
            }
        }
    )
}
