package pancawati.sdn.model

enum class UserRole(val label: String) {
    ADMIN_UTAMA("Admin Utama"),
    KEPALA_SEKOLAH("Kepala Sekolah"),
    WALI_KELAS("Wali Kelas"),
    GURU("Guru"),
    STAF("Staf"),
    SISWA("Siswa");

    companion object {
        fun registrableRoles(): List<UserRole> =
            listOf(KEPALA_SEKOLAH, WALI_KELAS, GURU, STAF, SISWA)

        fun fromString(value: String?): UserRole? =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) }
    }
}

enum class AttendanceStatus(val label: String) {
    HADIR("Hadir"),
    IZIN("Izin"),
    SAKIT("Sakit"),
    ALPA("Alpa");

    companion object {
        fun fromString(value: String?): AttendanceStatus =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: HADIR
    }
}

data class RegisteredUser(
    val uid: String = "",
    val fullName: String = "",
    val username: String = "",
    val email: String = "",
    val role: UserRole = UserRole.SISWA,
    val kelas: String = "-",
    val isActive: Boolean = true,
    val registeredBy: String = ""
)

data class PengumumanItem(
    val id: String = "",
    val judul: String = "",
    val isi: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val authorRole: String = ""
)

data class AbsensiItem(
    val id: String = "",
    val tanggal: String = "",
    val kelas: String = "",
    val siswaId: String = "",
    val siswaNama: String = "",
    val status: AttendanceStatus = AttendanceStatus.HADIR,
    val recordedByUid: String = ""
)

data class NilaiItem(
    val id: String = "",
    val kelas: String = "",
    val mapel: String = "",
    val siswaId: String = "",
    val siswaNama: String = "",
    val jenisPenilaian: String = "",
    val skor: Double = 0.0,
    val gradedByUid: String = ""
)
