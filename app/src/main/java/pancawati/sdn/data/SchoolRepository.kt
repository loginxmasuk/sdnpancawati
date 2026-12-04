package pancawati.sdn.data

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import pancawati.sdn.model.*
import java.security.MessageDigest

class SchoolRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    private val usersCol = db.collection("registered_users")
    private val pengumumanCol = db.collection("pengumuman")
    private val absensiCol = db.collection("absensi")
    private val nilaiCol = db.collection("nilai")

    private fun mapDocToUser(docId: String, data: Map<String, Any?>): RegisteredUser? {
        val role = UserRole.fromString(data["role"] as? String) ?: return null
        return RegisteredUser(
            uid = (data["uid"] as? String).orEmpty().ifBlank { docId },
            fullName = (data["fullName"] as? String).orEmpty(),
            username = (data["username"] as? String).orEmpty(),
            email = (data["email"] as? String).orEmpty().lowercase(),
            role = role,
            kelas = (data["kelas"] as? String).orEmpty().ifBlank { "-" },
            isActive = (data["isActive"] as? Boolean) ?: false,
            registeredBy = (data["registeredBy"] as? String).orEmpty()
        )
    }

    suspend fun getCurrentRegisteredUser(): RegisteredUser? {
        val current = auth.currentUser ?: return null
        val email = current.email?.lowercase() ?: return null
        val user = findRegisteredUserByEmail(email)
        if (user == null || !user.isActive) {
            auth.signOut()
            return null
        }
        return user
    }

    private suspend fun findRegisteredUserByEmail(email: String): RegisteredUser? {
        val snap = usersCol
            .whereEqualTo("email", email.trim().lowercase())
            .limit(1)
            .get()
            .await()
        val doc = snap.documents.firstOrNull() ?: return null
        return mapDocToUser(doc.id, doc.data.orEmpty())
    }

    private suspend fun findRegisteredUserByUsername(username: String): RegisteredUser? {
        val snap = usersCol
            .whereEqualTo("username", username.trim().lowercase())
            .limit(1)
            .get()
            .await()
        val doc = snap.documents.firstOrNull() ?: return null
        return mapDocToUser(doc.id, doc.data.orEmpty())
    }

    // Pendaftaran mandiri khusus SISWA tanpa lewat Admin Utama
    suspend fun registerSelfStudent(
        fullName: String,
        username: String,
        email: String,
        password: String,
        kelas: String
    ): Result<RegisteredUser> {
        return try {
            val cleanName = fullName.trim()
            val cleanUsername = username.trim().lowercase()
            val cleanEmail = email.trim().lowercase()
            val cleanKelas = kelas.trim()

            if (
                cleanName.isBlank() ||
                cleanUsername.isBlank() ||
                cleanEmail.isBlank() ||
                cleanKelas.isBlank() ||
                password.length < 6
            ) {
                return Result.failure(
                    IllegalArgumentException("Lengkapi nama, username, email, kelas, dan password minimal 6 karakter.")
                )
            }

            if (findRegisteredUserByUsername(cleanUsername) != null) {
                return Result.failure(IllegalStateException("Username sudah digunakan."))
            }
            if (findRegisteredUserByEmail(cleanEmail) != null) {
                return Result.failure(IllegalStateException("Email sudah terdaftar."))
            }

            val authResult = auth.createUserWithEmailAndPassword(cleanEmail, password).await()
            val uid = authResult.user?.uid
                ?: return Result.failure(IllegalStateException("Gagal membuat akun siswa."))

            val student = RegisteredUser(
                uid = uid,
                fullName = cleanName,
                username = cleanUsername,
                email = cleanEmail,
                role = UserRole.SISWA,
                kelas = cleanKelas,
                isActive = true,
                registeredBy = "SELF_SISWA"
            )

            val payload = mapOf(
                "uid" to student.uid,
                "packageName" to "pancawati.sdn",
                "fullName" to student.fullName,
                "username" to student.username,
                "email" to student.email,
                "role" to student.role.name,
                "kelas" to student.kelas,
                "isActive" to true,
                "registeredBy" to "SELF_SISWA"
            )

            usersCol.document(uid).set(payload).await()
            Result.success(student)
        } catch (e: Exception) {
            auth.signOut()
            Result.failure(e)
        }
    }

    suspend fun loginWithIdentifierAndPassword(
        identifier: String,
        password: String
    ): Result<RegisteredUser> {
        return try {
            val cleanId = identifier.trim().lowercase()
            if (cleanId.isBlank() || password.isBlank()) {
                return Result.failure(IllegalArgumentException("Username/email dan password wajib diisi."))
            }

            val registered = if (cleanId.contains("@")) {
                findRegisteredUserByEmail(cleanId)
            } else {
                findRegisteredUserByUsername(cleanId)
            }

            if (registered == null) {
                return Result.failure(
                    IllegalStateException("Akun belum terdaftar. Hubungi Admin Utama (atau daftar mandiri jika Siswa).")
                )
            }

            if (!registered.isActive) {
                return Result.failure(
                    IllegalStateException("Akun Anda sedang dinonaktifkan oleh Admin Utama.")
                )
            }

            auth.signInWithEmailAndPassword(registered.email, password).await()

            val verified = findRegisteredUserByEmail(registered.email)
            if (verified == null || !verified.isActive) {
                auth.signOut()
                return Result.failure(
                    IllegalStateException("Akses ditolak. Akun tidak aktif atau belum terdaftar.")
                )
            }

            Result.success(verified)
        } catch (_: Exception) {
            auth.signOut()
            Result.failure(
                IllegalArgumentException("Username/email atau password salah / tidak terdaftar.")
            )
        }
    }

    suspend fun loginWithGoogle(
        activityContext: Context,
        webClientId: String
    ): Result<RegisteredUser> {
        return try {
            val credentialManager = CredentialManager.create(activityContext)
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
                context = activityContext
            )

            val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(result.credential.data)
            val firebaseCredential = GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)

            val authResult = auth.signInWithCredential(firebaseCredential).await()
            val googleEmail = authResult.user?.email?.trim()?.lowercase()

            if (googleEmail.isNullOrBlank()) {
                auth.signOut()
                return Result.failure(IllegalStateException("Email Google tidak ditemukan."))
            }

            val registered = findRegisteredUserByEmail(googleEmail)
            if (registered == null || !registered.isActive) {
                auth.signOut()
                return Result.failure(
                    IllegalStateException(
                        "Email $googleEmail belum terdaftar di sistem. Daftarkan akun siswa terlebih dahulu atau hubungi Admin Utama."
                    )
                )
            }

            Result.success(registered)
        } catch (e: Exception) {
            auth.signOut()
            Result.failure(
                e as? IllegalStateException
                    ?: IllegalStateException("Login Google dibatalkan atau gagal: ${e.message}")
            )
        }
    }

    suspend fun registerUserByAdmin(
        adminEmail: String,
        fullName: String,
        username: String,
        email: String,
        password: String,
        role: UserRole,
        kelas: String
    ): Result<Unit> {
        return try {
            if (role == UserRole.ADMIN_UTAMA) {
                return Result.failure(IllegalArgumentException("Role Admin Utama tidak dapat dibuat dari form ini."))
            }

            val cleanFullName = fullName.trim()
            val cleanUsername = username.trim().lowercase()
            val cleanEmail = email.trim().lowercase()
            val cleanKelas = kelas.trim().ifBlank { "-" }

            if (
                cleanFullName.isBlank() ||
                cleanUsername.isBlank() ||
                cleanEmail.isBlank() ||
                password.length < 6
            ) {
                return Result.failure(
                    IllegalArgumentException("Lengkapi nama, username, email, dan password minimal 6 karakter.")
                )
            }

            if (findRegisteredUserByUsername(cleanUsername) != null) {
                return Result.failure(IllegalStateException("Username sudah digunakan."))
            }
            if (findRegisteredUserByEmail(cleanEmail) != null) {
                return Result.failure(IllegalStateException("Email sudah terdaftar."))
            }

            val secondaryApp = try {
                FirebaseApp.getInstance("SecondaryAuthApp")
            } catch (_: IllegalStateException) {
                FirebaseApp.initializeApp(
                    FirebaseApp.getInstance().applicationContext,
                    FirebaseApp.getInstance().options,
                    "SecondaryAuthApp"
                )
            }
            val secondaryAuth = FirebaseAuth.getInstance(secondaryApp)
            val createdAuth = secondaryAuth.createUserWithEmailAndPassword(cleanEmail, password).await()
            val newUid = createdAuth.user?.uid ?: sha256(cleanEmail)
            secondaryAuth.signOut()

            val payload = mapOf(
                "uid" to newUid,
                "packageName" to "pancawati.sdn",
                "fullName" to cleanFullName,
                "username" to cleanUsername,
                "email" to cleanEmail,
                "role" to role.name,
                "kelas" to cleanKelas,
                "isActive" to true,
                "registeredBy" to adminEmail.lowercase()
            )

            usersCol.document(newUid).set(payload).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getAllRegisteredUsers(): List<RegisteredUser> {
        val snap = usersCol.get().await()
        return snap.documents.mapNotNull { doc -> mapDocToUser(doc.id, doc.data.orEmpty()) }
    }

    suspend fun toggleUserActive(user: RegisteredUser): Result<Unit> {
        return try {
            if (user.role == UserRole.ADMIN_UTAMA) {
                return Result.failure(IllegalStateException("Akun Admin Utama tidak boleh dinonaktifkan."))
            }
            usersCol.document(user.uid).update("isActive", !user.isActive).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Pengumuman ---
    suspend fun getPengumuman(): List<PengumumanItem> {
        val snap = pengumumanCol.get().await()
        return snap.documents.map { doc ->
            val d = doc.data.orEmpty()
            PengumumanItem(
                id = doc.id,
                judul = (d["judul"] as? String).orEmpty(),
                isi = (d["isi"] as? String).orEmpty(),
                authorUid = (d["authorUid"] as? String).orEmpty(),
                authorName = (d["authorName"] as? String).orEmpty(),
                authorRole = (d["authorRole"] as? String).orEmpty()
            )
        }
    }

    suspend fun createPengumuman(
        currentUser: RegisteredUser,
        judul: String,
        isi: String
    ): Result<Unit> {
        return try {
            val cleanJudul = judul.trim()
            val cleanIsi = isi.trim()
            if (cleanJudul.isBlank() || cleanIsi.isBlank()) {
                return Result.failure(IllegalArgumentException("Judul dan isi pengumuman wajib diisi."))
            }
            val payload = mapOf(
                "judul" to cleanJudul,
                "isi" to cleanIsi,
                "authorUid" to currentUser.uid,
                "authorName" to currentUser.fullName,
                "authorRole" to currentUser.role.name
            )
            pengumumanCol.add(payload).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Absensi ---
    suspend fun getAbsensi(): List<AbsensiItem> {
        val snap = absensiCol.get().await()
        return snap.documents.map { doc ->
            val d = doc.data.orEmpty()
            AbsensiItem(
                id = doc.id,
                tanggal = (d["tanggal"] as? String).orEmpty(),
                kelas = (d["kelas"] as? String).orEmpty(),
                siswaId = (d["siswaId"] as? String).orEmpty(),
                siswaNama = (d["siswaNama"] as? String).orEmpty(),
                status = AttendanceStatus.fromString(d["status"] as? String),
                recordedByUid = (d["recordedByUid"] as? String).orEmpty()
            )
        }
    }

    suspend fun createAbsensi(
        currentUser: RegisteredUser,
        tanggal: String,
        kelas: String,
        siswaId: String,
        siswaNama: String,
        status: AttendanceStatus
    ): Result<Unit> {
        return try {
            if (
                tanggal.isBlank() ||
                kelas.isBlank() ||
                siswaId.isBlank() ||
                siswaNama.isBlank()
            ) {
                return Result.failure(IllegalArgumentException("Lengkapi tanggal, kelas, ID siswa, dan nama siswa."))
            }
            val payload = mapOf(
                "tanggal" to tanggal.trim(),
                "kelas" to kelas.trim(),
                "siswaId" to siswaId.trim(),
                "siswaNama" to siswaNama.trim(),
                "status" to status.name,
                "recordedByUid" to currentUser.uid
            )
            absensiCol.add(payload).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Nilai (Siswa wajib difilter whereEqualTo("siswaId", currentUser.uid)) ---
    suspend fun getNilaiForUser(currentUser: RegisteredUser): List<NilaiItem> {
        val snap = if (currentUser.role == UserRole.SISWA) {
            nilaiCol.whereEqualTo("siswaId", currentUser.uid).get().await()
        } else {
            nilaiCol.get().await()
        }
        return snap.documents.map { doc ->
            val d = doc.data.orEmpty()
            val skorVal = when (val raw = d["skor"]) {
                is Number -> raw.toDouble()
                else -> 0.0
            }
            NilaiItem(
                id = doc.id,
                kelas = (d["kelas"] as? String).orEmpty(),
                mapel = (d["mapel"] as? String).orEmpty(),
                siswaId = (d["siswaId"] as? String).orEmpty(),
                siswaNama = (d["siswaNama"] as? String).orEmpty(),
                jenisPenilaian = (d["jenisPenilaian"] as? String).orEmpty(),
                skor = skorVal,
                gradedByUid = (d["gradedByUid"] as? String).orEmpty()
            )
        }
    }

    suspend fun createNilai(
        currentUser: RegisteredUser,
        kelas: String,
        mapel: String,
        siswaId: String,
        siswaNama: String,
        jenisPenilaian: String,
        skor: Double
    ): Result<Unit> {
        return try {
            if (
                kelas.isBlank() ||
                mapel.isBlank() ||
                siswaId.isBlank() ||
                siswaNama.isBlank() ||
                jenisPenilaian.isBlank() ||
                skor < 0.0 ||
                skor > 100.0
            ) {
                return Result.failure(IllegalArgumentException("Lengkapi data nilai dan pastikan skor 0-100."))
            }
            val payload = mapOf(
                "kelas" to kelas.trim(),
                "mapel" to mapel.trim(),
                "siswaId" to siswaId.trim(),
                "siswaNama" to siswaNama.trim(),
                "jenisPenilaian" to jenisPenilaian.trim(),
                "skor" to skor,
                "gradedByUid" to currentUser.uid
            )
            nilaiCol.add(payload).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun logout() {
        auth.signOut()
    }

    private fun sha256(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
