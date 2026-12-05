package pancawati.sdn.model

enum class UserRole(val label: String) {
    ADMIN_UTAMA("Admin Utama"),
    KEPALA_SEKOLAH("Kepala Sekolah"),
    WALI_KELAS("Wali Kelas"),
    GURU("Guru"),
    STAF("Staf"),
    SISWA("Siswa");

    companion object {
        fun registrableRoles(): List<UserRole> = listOf(
            KEPALA_SEKOLAH,
            WALI_KELAS,
            GURU,
            STAF,
            SISWA
        )
    }
}

enum class AttendanceStatus(val label: String) {
    HADIR("Hadir"),
    IZIN("Izin"),
    SAKIT("Sakit"),
    ALPA("Alpa")
}

enum class AppModule(val title: String) {
    BERANDA("Beranda"),
    WARGA_PIKET("Warga & Piket"),
    ESKUL("Eskul"),
    MADING("Mading"),
    PENGUMUMAN("Pengumuman"),
    BELAJAR_DARING("Belajar Daring"),
    PERPUSTAKAAN("Perpustakaan"),
    ULANGAN_UAN("Ulangan/Uan"),
    ABSENSI("Absensi"),
    NILAI("Nilai"),
    KIP_MBG_BANSOS("KIP, MBG & Bansos"),
    AKUN_SAYA("Akun Saya"),
    PANEL_ADMIN("Panel Admin")
}

data class RegisteredUser(
    val uid: String = "",
    val fullName: String = "",
    val username: String = "",
    val email: String = "",
    val role: UserRole = UserRole.SISWA,
    val kelas: String = "",
    val isActive: Boolean = true
)

data class WargaPiketItem(
    val id: String = "",
    val hari: String = "",
    val namaPetugas: String = "",
    val jabatan: String = "",
    val tugasPiket: String = ""
)

data class EskulItem(
    val id: String = "",
    val namaEskul: String = "",
    val pembina: String = "",
    val jadwal: String = "",
    val keterangan: String = ""
)

data class MadingItem(
    val id: String = "",
    val judul: String = "",
    val karyaOleh: String = "",
    val kelas: String = "",
    val isi: String = ""
)

data class PengumumanItem(
    val id: String = "",
    val judul: String = "",
    val isi: String = "",
    val authorName: String = "",
    val authorRole: String = ""
)

data class BelajarDaringItem(
    val id: String = "",
    val kelas: String = "",
    val mapel: String = "",
    val judulMateri: String = "",
    val tautanAtauTugas: String = "",
    val guruNama: String = ""
)

data class PerpustakaanItem(
    val id: String = "",
    val kodeBuku: String = "",
    val judulBuku: String = "",
    val penulis: String = "",
    val kategori: String = "",
    val statusTersedia: String = "Tersedia"
)

data class UlanganUanItem(
    val id: String = "",
    val kelas: String = "",
    val mapel: String = "",
    val jenisUjian: String = "",
    val tanggalWaktu: String = "",
    val tautanAtauRuang: String = ""
)

data class AbsensiItem(
    val id: String = "",
    val tanggal: String = "",
    val kelas: String = "",
    val siswaId: String = "",
    val siswaNama: String = "",
    val status: AttendanceStatus = AttendanceStatus.HADIR
)

data class NilaiItem(
    val id: String = "",
    val kelas: String = "",
    val mapel: String = "",
    val siswaId: String = "",
    val siswaNama: String = "",
    val jenisPenilaian: String = "",
    val skor: Double = 0.0
)

data class BansosItem(
    val id: String = "",
    val program: String = "",
    val siswaId: String = "",
    val siswaNama: String = "",
    val kelas: String = "",
    val statusPenyaluran: String = "",
    val catatan: String = ""
)
