package pancawati.sdn

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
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
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import pancawati.sdn.model.*
import pancawati.sdn.ui.LoginScreen
import pancawati.sdn.ui.MainAppScreen

class MainActivity : ComponentActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private lateinit var credentialManager: CredentialManager

    private var pendingEmailLink by mutableStateOf<String?>(null)

    companion object {
        private const val PREFS_NAME = "pancawati_auth_prefs"
        private const val KEY_EMAIL_FOR_LINK = "email_for_signin_link"
        private const val AUTH_LINK_BASE_URL = "https://sdn-pancawati.firebaseapp.com/login"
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
            MaterialTheme {
                var isLoading by remember { mutableStateOf(false) }
                var errorMessage by remember { mutableStateOf<String?>(null) }
                var infoMessage by remember { mutableStateOf<String?>(null) }
                var statusMessage by remember { mutableStateOf<String?>(null) }

                var currentUser by remember { mutableStateOf<RegisteredUser?>(null) }
                var registeredUsers by remember { mutableStateOf<List<RegisteredUser>>(emptyList()) }
                var pengumumanList by remember { mutableStateOf<List<PengumumanItem>>(emptyList()) }
                var absensiList by remember { mutableStateOf<List<AbsensiItem>>(emptyList()) }
                var nilaiList by remember { mutableStateOf<List<NilaiItem>>(emptyList()) }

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

                suspend fun refreshSessionData(user: RegisteredUser?) {
                    if (user == null || !user.isActive) {
                        registeredUsers = emptyList()
                        pengumumanList = emptyList()
                        absensiList = emptyList()
                        nilaiList = emptyList()
                        return
                    }

                    val pengumumanSnap = db.collection("pengumuman")
                        .orderBy("createdAt", Query.Direction.DESCENDING)
                        .limit(50)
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

                    val absensiSnap = when (user.role) {
                        UserRole.ADMIN_UTAMA, UserRole.KEPALA_SEKOLAH -> {
                            db.collection("absensi")
                                .orderBy("tanggal", Query.Direction.DESCENDING)
                                .limit(50)
                                .get()
                                .await()
                        }
                        UserRole.WALI_KELAS, UserRole.GURU -> {
                            db.collection("absensi")
                                .whereEqualTo("kelas", user.kelas)
                                .limit(50)
                                .get()
                                .await()
                        }
                        else -> {
                            db.collection("absensi")
                                .whereEqualTo("siswaId", user.uid)
                                .limit(50)
                                .get()
                                .await()
                        }
                    }
                    absensiList = absensiSnap.documents.map { doc ->
                        val rawStatus = doc.getString("status").orEmpty()
                        val parsedStatus = AttendanceStatus.entries.firstOrNull {
                            it.name.equals(rawStatus, ignoreCase = true) ||
                                it.label.equals(rawStatus, ignoreCase = true)
                        } ?: AttendanceStatus.HADIR
                        AbsensiItem(
                            id = doc.id,
                            tanggal = doc.getString("tanggal").orEmpty(),
                            kelas = doc.getString("kelas").orEmpty(),
                            siswaId = doc.getString("siswaId").orEmpty(),
                            siswaNama = doc.getString("siswaNama").orEmpty(),
                            status = parsedStatus
                        )
                    }

                    val nilaiSnap = when (user.role) {
                        UserRole.ADMIN_UTAMA, UserRole.KEPALA_SEKOLAH -> {
                            db.collection("nilai")
                                .limit(50)
                                .get()
                                .await()
                        }
                        UserRole.WALI_KELAS, UserRole.GURU -> {
                            db.collection("nilai")
                                .whereEqualTo("kelas", user.kelas)
                                .limit(50)
                                .get()
                                .await()
                        }
                        else -> {
                            db.collection("nilai")
                                .whereEqualTo("siswaId", user.uid)
                                .limit(50)
                                .get()
                                .await()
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

                    if (user.role == UserRole.ADMIN_UTAMA) {
                        val usersSnap = db.collection("users")
                            .limit(100)
                            .get()
                            .await()
                        registeredUsers = usersSnap.documents.map { doc ->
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
                    } else {
                        registeredUsers = emptyList()
                    }
                }

                suspend fun loadAllSessionData(user: RegisteredUser?) {
                    refreshSessionData(user)
                }

                suspend fun resolveOrCreateUserProfile(
                    uid: String,
                    fallbackEmail: String,
                    fallbackName: String,
                    fallbackUsername: String
                ): RegisteredUser {
                    val docRef = db.collection("users").document(uid)
                    val snap = docRef.get().await()
                    if (snap.exists()) {
                        val isActive = snap.getBoolean("isActive") ?: true
                        val existingUsername = snap.getString("username").orEmpty()
                        val cleanUsername = if (existingUsername.isBlank()) {
                            fallbackUsername.lowercase()
                        } else {
                            existingUsername
                        }
                        val user = RegisteredUser(
                            uid = uid,
                            fullName = snap.getString("fullName").orEmpty().ifBlank { fallbackName },
                            username = cleanUsername,
                            email = snap.getString("email").orEmpty().ifBlank { fallbackEmail },
                            role = parseRole(snap.getString("role").orEmpty()),
                            kelas = snap.getString("kelas").orEmpty(),
                            isActive = isActive
                        )
                        if (existingUsername.isBlank() && cleanUsername.isNotBlank()) {
                            docRef.update("username", cleanUsername).await()
                        }
                        return user
                    }

                    val generatedUsername = fallbackUsername.lowercase()
                        .ifBlank { fallbackEmail.substringBefore("@").lowercase() }
                    val newProfile = RegisteredUser(
                        uid = uid,
                        fullName = fallbackName.ifBlank { fallbackEmail.substringBefore("@") },
                        username = generatedUsername,
                        email = fallbackEmail,
                        role = UserRole.SISWA,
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
                                val loaded = RegisteredUser(
                                    uid = firebaseUser.uid,
                                    fullName = doc.getString("fullName").orEmpty(),
                                    username = doc.getString("username").orEmpty(),
                                    email = doc.getString("email").orEmpty()
                                        .ifBlank { firebaseUser.email.orEmpty() },
                                    role = parseRole(doc.getString("role").orEmpty()),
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
                                onLoginSubmit = { identifier, password ->
                                    lifecycleScope.launch {
                                        isLoading = true
                                        errorMessage = null
                                        infoMessage = null
                                        statusMessage = null
                                        try {
                                            val cleanId = identifier.trim()
                                            if (cleanId.isBlank() || password.isBlank()) {
                                                errorMessage = "Username/email dan password wajib diisi."
                                            } else {
                                                val emailToUse = if (cleanId.contains("@")) {
                                                    cleanId.lowercase()
                                                } else {
                                                    val normalizedUsername = cleanId.lowercase()
                                                    val snap = db.collection("users")
                                                        .whereEqualTo("username", normalizedUsername)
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
                                                    matchedDoc?.getString("email").orEmpty().trim()
                                                }

                                                if (emailToUse.isBlank()) {
                                                    errorMessage = "Username atau email tidak ditemukan."
                                                } else {
                                                    val authResult = auth.signInWithEmailAndPassword(
                                                        emailToUse,
                                                        password
                                                    ).await()
                                                    val uid = authResult.user?.uid.orEmpty()
                                                    val signedInUser = resolveOrCreateUserProfile(
                                                        uid = uid,
                                                        fallbackEmail = emailToUse,
                                                        fallbackName = authResult.user?.displayName.orEmpty(),
                                                        fallbackUsername = cleanId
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
                                                val email = googleIdTokenCredential.id
                                                    .ifBlank { fbUser?.email.orEmpty() }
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
                                                    .setAndroidPackageName(
                                                        packageName,
                                                        true,
                                                        null
                                                    )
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
                                                    val created = auth.createUserWithEmailAndPassword(
                                                        cleanEmail,
                                                        password
                                                    ).await()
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
                                pengumumanList = pengumumanList,
                                absensiList = absensiList,
                                nilaiList = nilaiList,
                                statusMessage = statusMessage,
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
                                                val created = auth.createUserWithEmailAndPassword(
                                                    cleanEmail,
                                                    password
                                                ).await()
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
                                onCreateAbsensi = { tanggal, kelas, siswaId, siswaNama, status ->
                                    lifecycleScope.launch {
                                        try {
                                            if (tanggal.isBlank() || kelas.isBlank() ||
                                                siswaId.isBlank() || siswaNama.isBlank()
                                            ) {
                                                statusMessage = "Lengkapi data absensi siswa."
                                            } else {
                                                db.collection("absensi").add(
                                                    mapOf(
                                                        "tanggal" to tanggal.trim(),
                                                        "kelas" to kelas.trim(),
                                                        "siswaId" to siswaId.trim(),
                                                        "siswaNama" to siswaNama.trim(),
                                                        "status" to status.name
                                                    )
                                                ).await()
                                                statusMessage = "Absensi tersimpan."
                                                loadAllSessionData(activeUser)
                                            }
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
                                                statusMessage = "Nilai tersimpan."
                                                loadAllSessionData(activeUser)
                                            }
                                        } catch (e: Exception) {
                                            statusMessage = e.localizedMessage ?: "Gagal menyimpan nilai."
                                        }
                                    }
                                },
                                onLogout = {
                                    lifecycleScope.launch {
                                        auth.signOut()
                                        currentUser = null
                                        registeredUsers = emptyList()
                                        pengumumanList = emptyList()
                                        absensiList = emptyList()
                                        nilaiList = emptyList()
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
}
