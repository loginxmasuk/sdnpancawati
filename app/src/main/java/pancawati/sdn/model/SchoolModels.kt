package pancawati.sdn.model

val ESKUL_BRANCH_OPTIONS = listOf(
    "Pramuka (Siaga & Penggalang)",
    "Usaha Kesehatan Sekolah (UKS) / Dokter Kecil (Dokcil)",
    "Palang Merah Remaja (PMR) Mula",
    "Paskibra / Baris-Berbaris (PBB)",
    "Patroli Keamanan Sekolah (PKS) / Polisi Cilik (Pocil)",
    "Permainan Bola Besar",
    "Permainan Bola Kecil & Raket",
    "Atletik & Akuatik",
    "Bela Diri",
    "Olahraga Konsentrasi & Tradisional",
    "Seni Musik",
    "Seni Tari",
    "Seni Rupa & Kriya",
    "Seni Tradisional & Kearifan Lokal",
    "Sastra, Teater & Literasi",
    "Klub Sains & Matematika (Science & Math Club)",
    "Teknologi Informasi & Digital",
    "Klub Bahasa (Language Club)",
    "Kelompok Ilmiah Remaja (KIR) Tingkat Dasar & Pencinta Alam",
    "Baca Tulis Al-Qur'an (BTQ)",
    "Tahsin & Tahfidz (hafalan surat pendek/Juz 30)",
    "Tilawah/MTQ",
    "Marawis/Hadroh",
    "Dai Cilik (Pildacil)",
    "Pesantren Kilat"
)

val ESKUL_DAYS = listOf(
    "Senin",
    "Selasa",
    "Rabu",
    "Kamis",
    "Jum'at",
    "Sabtu",
    "Minggu"
)

val ESKUL_CLASSES = listOf(
    "Kelas 1",
    "Kelas 2",
    "Kelas 3",
    "Kelas 4",
    "Kelas 5",
    "Kelas 6"
)

enum class UserRole(val label: String) {
    ADMIN_UTAMA("Admin Utama"),
    KEPALA_SEKOLAH("Kepala Sekolah"),
    WALI_KELAS("Wali Kelas"),
    GURU("Guru"),
    STAF("Staf"),
    SISWA("Siswa");

    companion object {
        fun registrableRoles(): List<UserRole> = entries.filter { it != ADMIN_UTAMA }
    }
}

enum class AttendanceStatus(val label: String) {
    HADIR("Hadir"),
    SAKIT("Sakit"),
    IZIN("Izin"),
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
    ULANGAN_UAN("Ulangan / UAN"),
    ABSENSI("Absensi"),
    NILAI("Nilai"),
    KIP_MBG_BANSOS("KIP, MBG & Bansos"),
    FORUM("Forum"),
    PERTEMANAN("Pertemanan"),
    AKUN_SAYA("Akun Saya"),
    PANEL_ADMIN("Panel Admin")
}

enum class FriendRequestStatus(val label: String) {
    PENDING("Menunggu"),
    ACCEPTED("Diterima"),
    REJECTED("Ditolak")
}

data class RegisteredUser(
    val uid: String = "",
    val fullName: String = "",
    val username: String = "",
    val email: String = "",
    val role: UserRole = UserRole.SISWA,
    val kelas: String = "",
    val isActive: Boolean = true
) {
    fun qrPayload(): String = "pancawati.sdn:user:$uid"
}

data class EskulPembinaItem(
    val id: String = "",
    val pembinaNamaOrEmail: String = "",
    val kategoriPembina: String = "Guru",
    val cabangEskul: String = ESKUL_BRANCH_OPTIONS.first(),
    val hari: String = "Senin",
    val waktuWib: String = "14:00 WIB",
    val lokasi: String = "",
    val isActiveAssigned: Boolean = true
)

data class EskulPesertaItem(
    val id: String = "",
    val siswaUid: String = "",
    val namaSiswa: String = "",
    val kelas: String = "Kelas 1",
    val cabangEskul: String = ESKUL_BRANCH_OPTIONS.first()
)

data class EskulDokumentasiItem(
    val id: String = "",
    val cabangEskul: String = ESKUL_BRANCH_OPTIONS.first(),
    val namaSiswaAtauKelompok: String = "",
    val fotoBase64: String = "",
    val namaFileFoto: String = "",
    val catatanKemajuan: String = "",
    val authorName: String = "",
    val createdAt: Long = 0L
)

data class WargaPiketItem(
    val id: String = "",
    val hari: String = "Senin",
    val namaPetugas: String = "",
    val kategoriJabatan: String = "Siswa",
    val kelas: String = "Kelas 1",
    val jabatan: String = "",
    val tugasPiket: String = "",
    val targetUid: String = ""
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
    val kategori: String = "Mading Kelas",
    val judul: String = "",
    val karyaOleh: String = "",
    val kelas: String = "",
    val isi: String = "",
    val fotoBase64: String = "",
    val namaFileFoto: String = "",
    val authorUid: String = "",
    val authorRole: String = "",
    val tanggalLabel: String = "",
    val waktuLabel: String = "",
    val createdAt: Long = 0L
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
    val jamMasuk: String = "",
    val cycleKey: String = "",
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

data class ForumReplyItem(
    val id: String = "",
    val postId: String = "",
    val content: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val authorRole: String = "",
    val createdAt: Long = 0L
)

data class ForumPostItem(
    val id: String = "",
    val title: String = "",
    val content: String = "",
    val category: String = "Umum",
    val authorUid: String = "",
    val authorName: String = "",
    val authorRole: String = "",
    val authorKelas: String = "",
    val createdAt: Long = 0L,
    val replies: List<ForumReplyItem> = emptyList()
)

data class FriendItem(
    val uid: String = "",
    val fullName: String = "",
    val username: String = "",
    val email: String = "",
    val role: UserRole = UserRole.SISWA,
    val kelas: String = "",
    val since: Long = 0L
)

data class FriendRequestItem(
    val id: String = "",
    val fromUid: String = "",
    val fromName: String = "",
    val fromUsername: String = "",
    val fromKelas: String = "",
    val fromRole: UserRole = UserRole.SISWA,
    val toUid: String = "",
    val toName: String = "",
    val toUsername: String = "",
    val status: FriendRequestStatus = FriendRequestStatus.PENDING,
    val createdAt: Long = 0L
)
