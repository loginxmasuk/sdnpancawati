package pancawati.sdn.data

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.tasks.await
import pancawati.sdn.model.*

class SchoolRepository(
    private val db: FirebaseFirestore
) {
    suspend fun getUserByUid(uid: String): RegisteredUser? {
        val doc = db.collection("users").document(uid).get().await()
        if (!doc.exists()) return null
        val email = doc.getString("email").orEmpty()
        val username = doc.getString("username").orEmpty()
        return RegisteredUser(
            uid = doc.getString("uid").orEmpty().ifBlank { doc.id },
            fullName = doc.getString("fullName").orEmpty(),
            username = username,
            email = email,
            role = parseRole(doc.getString("role").orEmpty(), email, username),
            kelas = doc.getString("kelas").orEmpty(),
            isActive = doc.getBoolean("isActive") ?: true
        )
    }

    suspend fun getAllUsers(): List<RegisteredUser> {
        val snap = db.collection("users").limit(100).get().await()
        return snap.documents.map { doc ->
            val email = doc.getString("email").orEmpty()
            val username = doc.getString("username").orEmpty()
            RegisteredUser(
                uid = doc.getString("uid").orEmpty().ifBlank { doc.id },
                fullName = doc.getString("fullName").orEmpty(),
                username = username,
                email = email,
                role = parseRole(doc.getString("role").orEmpty(), email, username),
                kelas = doc.getString("kelas").orEmpty(),
                isActive = doc.getBoolean("isActive") ?: true
            )
        }
    }

    suspend fun getPengumuman(): List<PengumumanItem> {
        val snap = db.collection("pengumuman")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(50)
            .get()
            .await()
        return snap.documents.map { doc ->
            PengumumanItem(
                id = doc.id,
                judul = doc.getString("judul").orEmpty(),
                isi = doc.getString("isi").orEmpty(),
                authorName = doc.getString("authorName").orEmpty(),
                authorRole = doc.getString("authorRole").orEmpty()
            )
        }
    }

    suspend fun addPengumuman(judul: String, isi: String, author: RegisteredUser) {
        db.collection("pengumuman").add(
            mapOf(
                "judul" to judul.trim(),
                "isi" to isi.trim(),
                "authorName" to author.fullName,
                "authorRole" to author.role.label,
                "createdAt" to System.currentTimeMillis()
            )
        ).await()
    }

    suspend fun getAbsensiForUser(user: RegisteredUser): List<AbsensiItem> {
        val snap = when (user.role) {
            UserRole.ADMIN_UTAMA, UserRole.KEPALA_SEKOLAH -> {
                db.collection("absensi").orderBy("tanggal", Query.Direction.DESCENDING).limit(50).get().await()
            }
            UserRole.WALI_KELAS, UserRole.GURU -> {
                db.collection("absensi").whereEqualTo("kelas", user.kelas).limit(50).get().await()
            }
            else -> {
                db.collection("absensi").whereEqualTo("siswaId", user.uid).limit(50).get().await()
            }
        }
        return snap.documents.map { doc ->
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
    }

    suspend fun addAbsensi(
        tanggal: String,
        kelas: String,
        siswaId: String,
        siswaNama: String,
        status: AttendanceStatus
    ) {
        db.collection("absensi").add(
            mapOf(
                "tanggal" to tanggal.trim(),
                "kelas" to kelas.trim(),
                "siswaId" to siswaId.trim(),
                "siswaNama" to siswaNama.trim(),
                "status" to status.name
            )
        ).await()
    }

    suspend fun getNilaiForUser(user: RegisteredUser): List<NilaiItem> {
        val snap = when (user.role) {
            UserRole.ADMIN_UTAMA, UserRole.KEPALA_SEKOLAH -> {
                db.collection("nilai").limit(50).get().await()
            }
            UserRole.WALI_KELAS, UserRole.GURU -> {
                db.collection("nilai").whereEqualTo("kelas", user.kelas).limit(50).get().await()
            }
            else -> {
                db.collection("nilai").whereEqualTo("siswaId", user.uid).limit(50).get().await()
            }
        }
        return snap.documents.map { doc ->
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
    }

    suspend fun addNilai(
        kelas: String,
        mapel: String,
        siswaId: String,
        siswaNama: String,
        jenisPenilaian: String,
        skor: Double
    ) {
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
    }

    private fun parseRole(rawRole: String, email: String, username: String): UserRole {
        if (email.trim().lowercase() == "sdnpancawatiku@gmail.com" ||
            username.trim().lowercase() == "admin"
        ) {
            return UserRole.ADMIN_UTAMA
        }
        return UserRole.entries.firstOrNull {
            it.name.equals(rawRole.trim(), ignoreCase = true)
        } ?: UserRole.SISWA
    }
}
