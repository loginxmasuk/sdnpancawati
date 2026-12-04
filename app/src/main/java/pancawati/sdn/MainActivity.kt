package pancawati.sdn

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import kotlinx.coroutines.launch
import pancawati.sdn.data.SchoolRepository
import pancawati.sdn.model.*
import pancawati.sdn.ui.LoginScreen
import pancawati.sdn.ui.MainAppScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val webClientId = "YOUR_FIREBASE_WEB_CLIENT_ID.apps.googleusercontent.com"
        val repo = SchoolRepository()

        setContent {
            val scope = rememberCoroutineScope()
            var isLoading by remember { mutableStateOf(true) }
            var currentUser by remember { mutableStateOf<RegisteredUser?>(null) }
            var registeredUsers by remember { mutableStateOf<List<RegisteredUser>>(emptyList()) }
            var pengumumanList by remember { mutableStateOf<List<PengumumanItem>>(emptyList()) }
            var absensiList by remember { mutableStateOf<List<AbsensiItem>>(emptyList()) }
            var nilaiList by remember { mutableStateOf<List<NilaiItem>>(emptyList()) }
            var errorMessage by remember { mutableStateOf<String?>(null) }
            var statusMessage by remember { mutableStateOf<String?>(null) }

            suspend fun loadAllSessionData(user: RegisteredUser?) {
                if (user == null) {
                    registeredUsers = emptyList()
                    pengumumanList = emptyList()
                    absensiList = emptyList()
                    nilaiList = emptyList()
                    return
                }
                pengumumanList = repo.getPengumuman()
                absensiList = repo.getAbsensi()
                nilaiList = repo.getNilaiForUser(user)
                registeredUsers = if (user.role == UserRole.ADMIN_UTAMA) {
                    repo.getAllRegisteredUsers()
                } else {
                    emptyList()
                }
            }

            LaunchedEffect(Unit) {
                val existing = repo.getCurrentRegisteredUser()
                currentUser = existing
                loadAllSessionData(existing)
                isLoading = false
            }

            if (currentUser == null) {
                LoginScreen(
                    isLoading = isLoading,
                    errorMessage = errorMessage,
                    onLoginSubmit = { id, pass ->
                        scope.launch {
                            isLoading = true
                            errorMessage = null
                            repo.loginWithIdentifierAndPassword(id, pass)
                                .onSuccess { user ->
                                    currentUser = user
                                    loadAllSessionData(user)
                                }
                                .onFailure { err ->
                                    errorMessage = err.message
                                }
                            isLoading = false
                        }
                    },
                    onGoogleLoginClick = {
                        scope.launch {
                            isLoading = true
                            errorMessage = null
                            repo.loginWithGoogle(this@MainActivity, webClientId)
                                .onSuccess { user ->
                                    currentUser = user
                                    loadAllSessionData(user)
                                }
                                .onFailure { err ->
                                    errorMessage = err.message
                                }
                            isLoading = false
                        }
                    },
                    onStudentRegisterSubmit = { fullName, username, email, password, kelas ->
                        scope.launch {
                            isLoading = true
                            errorMessage = null
                            repo.registerSelfStudent(
                                fullName = fullName,
                                username = username,
                                email = email,
                                password = password,
                                kelas = kelas
                            ).onSuccess { student ->
                                statusMessage = "Pendaftaran mandiri siswa ${student.fullName} berhasil."
                                currentUser = student
                                loadAllSessionData(student)
                            }.onFailure { err ->
                                errorMessage = err.message
                            }
                            isLoading = false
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
                        scope.launch {
                            statusMessage = null
                            repo.registerUserByAdmin(
                                adminEmail = activeUser.email,
                                fullName = fullName,
                                username = username,
                                email = email,
                                password = password,
                                role = role,
                                kelas = kelas
                            ).onSuccess {
                                statusMessage = "Akun $fullName (${role.label}) berhasil didaftarkan."
                                loadAllSessionData(activeUser)
                            }.onFailure { err ->
                                statusMessage = "Gagal: ${err.message}"
                            }
                        }
                    },
                    onToggleActive = { target ->
                        scope.launch {
                            repo.toggleUserActive(target)
                                .onSuccess {
                                    statusMessage = "Status akun ${target.fullName} diperbarui."
                                    loadAllSessionData(activeUser)
                                }
                                .onFailure { err ->
                                    statusMessage = "Gagal: ${err.message}"
                                }
                        }
                    },
                    onCreatePengumuman = { judul, isi ->
                        scope.launch {
                            repo.createPengumuman(activeUser, judul, isi)
                                .onSuccess {
                                    statusMessage = "Pengumuman berhasil dipublikasikan."
                                    loadAllSessionData(activeUser)
                                }
                                .onFailure { err ->
                                    statusMessage = "Gagal: ${err.message}"
                                }
                        }
                    },
                    onCreateAbsensi = { tanggal, kelas, siswaId, siswaNama, status ->
                        scope.launch {
                            repo.createAbsensi(activeUser, tanggal, kelas, siswaId, siswaNama, status)
                                .onSuccess {
                                    statusMessage = "Absensi $siswaNama berhasil disimpan."
                                    loadAllSessionData(activeUser)
                                }
                                .onFailure { err ->
                                    statusMessage = "Gagal: ${err.message}"
                                }
                        }
                    },
                    onCreateNilai = { kelas, mapel, siswaId, siswaNama, jenisPenilaian, skor ->
                        scope.launch {
                            repo.createNilai(activeUser, kelas, mapel, siswaId, siswaNama, jenisPenilaian, skor)
                                .onSuccess {
                                    statusMessage = "Nilai $siswaNama ($mapel) berhasil disimpan."
                                    loadAllSessionData(activeUser)
                                }
                                .onFailure { err ->
                                    statusMessage = "Gagal: ${err.message}"
                                }
                        }
                    },
                    onLogout = {
                        repo.logout()
                        currentUser = null
                        loadAllSessionData(null)
                        statusMessage = null
                        errorMessage = null
                    }
                )
            }
        }
    }
}
