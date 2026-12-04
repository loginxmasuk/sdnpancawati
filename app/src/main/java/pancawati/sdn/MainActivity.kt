package pancawati.sdn

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory
import com.google.firebase.auth.FirebaseAuth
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

        setContent {
            MaterialTheme {
                var isInitializing by remember { mutableStateOf(true) }
                var isLoading by remember { mutableStateOf(false) }
                var errorMessage by remember { mutableStateOf<String?>(null) }
                var statusMessage by remember { mutableStateOf<String?>(null) }

                var currentUser by remember { mutableStateOf<RegisteredUser?>(null) }
                var registeredUsers by remember { mutableStateOf<List<RegisteredUser>>(emptyList()) }
                var pengumumanList by remember { mutableStateOf<List<PengumumanItem>>(emptyList()) }
                var absensiList by remember { mutableStateOf<List<AbsensiItem>>(emptyList()) }
                var nilaiList by remember { mutableStateOf<List<NilaiItem>>(emptyList()) }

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
                            val roleName = doc.getString("role").orEmpty()
                            val role = UserRole.entries.firstOrNull {
                                it.name.equals(roleName, ignoreCase = true)
                            } ?: UserRole.SISWA
                            RegisteredUser(
                                uid = doc.getString("uid").orEmpty().ifBlank { doc.id },
                                fullName = doc.getString("fullName").orEmpty(),
                                username = doc.getString("username").orEmpty(),
                                email = doc.getString("email").orEmpty(),
                                role = role,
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

                LaunchedEffect(Unit) {
                    try {
                        val firebaseUser = auth.currentUser
                        if (firebaseUser != null) {
                            val doc = db.collection("users").document(firebaseUser.uid).get().await()
                            if (doc.exists()) {
                                val isActive = doc.getBoolean("isActive") ?: true
                                if (isActive) {
                                    val roleName = doc.getString("role").orEmpty()
                                    val role = UserRole.entries.firstOrNull {
                                        it.name.equals(roleName, ignoreCase = true)
                                    } ?: UserRole.SISWA
                                    val loaded = RegisteredUser(
                                        uid = firebaseUser.uid,
                                        fullName = doc.getString("fullName").orEmpty(),
                                        username = doc.getString("username").orEmpty(),
                                        email = doc.getString("email").orEmpty()
                                            .ifBlank { firebaseUser.email.orEmpty() },
                                        role = role,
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
                        }
                    } catch (e: Exception) {
                        errorMessage = e.localizedMessage ?: "Gagal memuat sesi awal."
                    } finally {
                        isInitializing = false
                    }
                }

                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (isInitializing) {
                            CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                        } else if (currentUser == null) {
                            LoginScreen(
                                isLoading = isLoading,
                                errorMessage = errorMessage,
                                onLoginSubmit = { identifier, password ->
                                    lifecycleScope.launch {
                                        isLoading = true
                                        errorMessage = null
                                        statusMessage = null
                                        try {
                                            val cleanId = identifier.trim()
                                            if (cleanId.isBlank() || password.isBlank()) {
                                                errorMessage = "Username/email dan password wajib diisi."
                                                return@launch
                                            }

                                            val emailToUse = if (cleanId.contains("@")) {
                                                cleanId
                                            } else {
                                                val snap = db.collection("users")
                                                    .whereEqualTo("username", cleanId)
                                                    .limit(1)
                                                    .get()
                                                    .await()
                                                snap.documents.firstOrNull()?.getString("email").orEmpty()
                                            }

                                            if (emailToUse.isBlank()) {
                                                errorMessage = "Akun tidak ditemukan."
                                                return@launch
                                            }

                                            val authResult = auth.signInWithEmailAndPassword(
                                                emailToUse,
                                                password
                                            ).await()
                                            val uid = authResult.user?.uid.orEmpty()
                                            val userDoc = db.collection("users").document(uid).get().await()
                                            val isActive = userDoc.getBoolean("isActive") ?: true
                                            if (!isActive) {
                                                auth.signOut()
                                                errorMessage = "Akun Anda sedang dinonaktifkan."
                                                return@launch
                                            }

                                            val roleName = userDoc.getString("role").orEmpty()
                                            val role = UserRole.entries.firstOrNull {
                                                it.name.equals(roleName, ignoreCase = true)
                                            } ?: UserRole.SISWA

                                            val signedInUser = RegisteredUser(
                                                uid = uid,
                                                fullName = userDoc.getString("fullName").orEmpty(),
                                                username = userDoc.getString("username").orEmpty(),
                                                email = userDoc.getString("email").orEmpty()
                                                    .ifBlank { emailToUse },
                                                role = role,
                                                kelas = userDoc.getString("kelas").orEmpty(),
                                                isActive = true
                                            )
                                            currentUser = signedInUser
                                            loadAllSessionData(signedInUser)
                                        } catch (e: Exception) {
                                            errorMessage = e.localizedMessage ?: "Gagal masuk."
                                        } finally {
                                            isLoading = false
                                        }
                                    }
                                },
                                onGoogleLoginClick = {
                                    errorMessage = "Gunakan login email/username terdaftar atau lengkapi Credential Manager."
                                },
                                onStudentRegisterSubmit = { fullName, username, email, password, kelas ->
                                    lifecycleScope.launch {
                                        isLoading = true
                                        errorMessage = null
                                        try {
                                            if (fullName.isBlank() || username.isBlank() ||
                                                email.isBlank() || password.length < 6 || kelas.isBlank()
                                            ) {
                                                errorMessage = "Lengkapi semua data siswa (password minimal 6 karakter)."
                                                return@launch
                                            }

                                            val created = auth.createUserWithEmailAndPassword(
                                                email.trim(),
                                                password
                                            ).await()
                                            val uid = created.user?.uid.orEmpty()
                                            val newStudent = RegisteredUser(
                                                uid = uid,
                                                fullName = fullName.trim(),
                                                username = username.trim(),
                                                email = email.trim(),
                                                role = UserRole.SISWA,
                                                kelas = kelas.trim(),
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
                                        } catch (e: Exception) {
                                            errorMessage = e.localizedMessage ?: "Gagal mendaftar."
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
                                            if (fullName.isBlank() || username.isBlank() ||
                                                email.isBlank() || password.length < 6
                                            ) {
                                                statusMessage = "Data pendaftaran pengguna belum lengkap."
                                                return@launch
                                            }
                                            val created = auth.createUserWithEmailAndPassword(
                                                email.trim(),
                                                password
                                            ).await()
                                            val uid = created.user?.uid.orEmpty()
                                            db.collection("users").document(uid).set(
                                                mapOf(
                                                    "uid" to uid,
                                                    "fullName" to fullName.trim(),
                                                    "username" to username.trim(),
                                                    "email" to email.trim(),
                                                    "role" to role.name,
                                                    "kelas" to kelas.trim(),
                                                    "isActive" to true
                                                )
                                            ).await()
                                            statusMessage = "Akun ${fullName.trim()} berhasil didaftarkan."
                                            loadAllSessionData(activeUser)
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
                                                return@launch
                                            }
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
                                                return@launch
                                            }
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
                                                return@launch
                                            }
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
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
