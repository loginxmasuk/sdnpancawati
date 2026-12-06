package pancawati.sdn.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import pancawati.sdn.model.*

private val CardShape = RoundedCornerShape(16.dp)
private val ChipShape = RoundedCornerShape(10.dp)

@Composable
private fun LightSurfaceCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = CardShape,
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            content = content
        )
    }
}

@Composable
fun ForumScreenSection(
    currentUser: RegisteredUser,
    posts: List<ForumPostItem>,
    onCreatePost: (title: String, category: String, content: String) -> Unit,
    onReplyPost: (postId: String, content: String) -> Unit,
    onDeletePost: (postId: String) -> Unit
) {
    val categories = remember { listOf("Semua", "Umum", "Pelajaran", "Kegiatan Kelas", "Eskul") }
    var selectedFilter by remember { mutableStateOf("Semua") }
    var searchQuery by remember { mutableStateOf("") }

    var newTitle by remember { mutableStateOf("") }
    var newCategory by remember { mutableStateOf("Umum") }
    var newContent by remember { mutableStateOf("") }

    val replyDrafts = remember { mutableStateMapOf<String, String>() }

    val filteredPosts by remember(posts, selectedFilter, searchQuery) {
        derivedStateOf {
            val q = searchQuery.trim().lowercase()
            posts.filter { post ->
                val matchCategory = selectedFilter == "Semua" ||
                    post.category.equals(selectedFilter, ignoreCase = true)
                val matchQuery = q.isBlank() ||
                    post.title.lowercase().contains(q) ||
                    post.content.lowercase().contains(q) ||
                    post.authorName.lowercase().contains(q)
                matchCategory && matchQuery
            }
        }
    }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        item(key = "forum_composer") {
            LightSurfaceCard {
                Text(
                    "Buat Topik Diskusi",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = newTitle,
                    onValueChange = { newTitle = it },
                    label = { Text("Judul Diskusi") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(categories.drop(1)) { cat ->
                        FilterChip(
                            selected = newCategory == cat,
                            onClick = { newCategory = cat },
                            shape = ChipShape,
                            label = { Text(cat) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = newContent,
                    onValueChange = { newContent = it },
                    label = { Text("Isi Diskusi / Pertanyaan") },
                    minLines = 2,
                    maxLines = 5,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = {
                        onCreatePost(newTitle, newCategory, newContent)
                        newTitle = ""
                        newContent = ""
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Kirim ke Forum")
                }
            }
        }

        item(key = "forum_filter") {
            LightSurfaceCard {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text("Cari topik atau nama anggota") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(categories) { cat ->
                        FilterChip(
                            selected = selectedFilter == cat,
                            onClick = { selectedFilter = cat },
                            shape = ChipShape,
                            label = { Text(cat) }
                        )
                    }
                }
            }
        }

        if (filteredPosts.isEmpty()) {
            item(key = "forum_empty") {
                LightSurfaceCard {
                    Text(
                        text = "Belum ada diskusi forum yang cocok.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(filteredPosts, key = { it.id }) { post ->
                val canDelete = post.authorUid == currentUser.uid ||
                    currentUser.role in listOf(UserRole.ADMIN_UTAMA, UserRole.KEPALA_SEKOLAH)
                val currentReply = replyDrafts[post.id].orEmpty()

                LightSurfaceCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                post.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                "${post.category} • ${post.authorName} (${post.authorRole})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (canDelete) {
                            TextButton(onClick = { onDeletePost(post.id) }) {
                                Text("Hapus")
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(post.content, style = MaterialTheme.typography.bodyMedium)

                    if (post.replies.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            "Balasan (${post.replies.size})",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        post.replies.forEach { reply ->
                            Card(
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                                ),
                                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        "${reply.authorName} • ${reply.authorRole}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(reply.content, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = currentReply,
                            onValueChange = { replyDrafts[post.id] = it },
                            label = { Text("Tulis balasan...") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                onReplyPost(post.id, currentReply)
                                replyDrafts[post.id] = ""
                            },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Balas")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PertemananScreenSection(
    currentUser: RegisteredUser,
    allUsers: List<RegisteredUser>,
    friends: List<FriendItem>,
    incomingRequests: List<FriendRequestItem>,
    outgoingRequests: List<FriendRequestItem>,
    onSendFriendRequest: (targetUser: RegisteredUser) -> Unit,
    onAcceptFriendRequest: (request: FriendRequestItem) -> Unit,
    onRejectFriendRequest: (request: FriendRequestItem) -> Unit,
    onAddFriendByQrPayload: (rawPayload: String) -> Unit
) {
    var subTab by remember { mutableIntStateOf(0) }
    var searchKeyword by remember { mutableStateOf("") }
    var qrScanInput by remember { mutableStateOf("") }

    val friendUidSet by remember(friends) {
        derivedStateOf { friends.map { it.uid }.toSet() }
    }
    val pendingTargetSet by remember(outgoingRequests) {
        derivedStateOf {
            outgoingRequests.filter { it.status == FriendRequestStatus.PENDING }.map { it.toUid }.toSet()
        }
    }

    val searchResults by remember(allUsers, searchKeyword, currentUser.uid) {
        derivedStateOf {
            val q = searchKeyword.trim().lowercase()
            if (q.isBlank()) {
                emptyList()
            } else {
                allUsers.filter { candidate ->
                    candidate.uid != currentUser.uid &&
                        candidate.isActive && (
                            candidate.fullName.lowercase().contains(q) ||
                                candidate.username.lowercase().contains(q) ||
                                candidate.email.lowercase().contains(q)
                            )
                }.take(20)
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ScrollableTabRow(
            selectedTabIndex = subTab,
            containerColor = Color.Transparent,
            edgePadding = 0.dp
        ) {
            Tab(selected = subTab == 0, onClick = { subTab = 0 }, text = { Text("Teman (${friends.size})") })
            Tab(selected = subTab == 1, onClick = { subTab = 1 }, text = { Text("Cari / QR") })
            Tab(
                selected = subTab == 2,
                onClick = { subTab = 2 },
                text = { Text("Permintaan (${incomingRequests.size})") }
            )
            Tab(selected = subTab == 3, onClick = { subTab = 3 }, text = { Text("QR Saya") })
        }

        Spacer(modifier = Modifier.height(10.dp))

        when (subTab) {
            0 -> {
                if (friends.isEmpty()) {
                    LightSurfaceCard {
                        Text(
                            text = "Belum ada teman terdaftar. Gunakan tab Cari / QR untuk menambah teman.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 16.dp)
                    ) {
                        items(friends, key = { it.uid }) { friend ->
                            LightSurfaceCard {
                                Text(
                                    friend.fullName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    "@${friend.username} • ${friend.role.label} • Kelas: ${friend.kelas.ifBlank { "-" }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(friend.email, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }

            1 -> {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    item(key = "qr_add_card") {
                        LightSurfaceCard {
                            Text(
                                "Tambah Teman via Kode QR",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "Masukkan atau tempel hasil scan kode QR teman (format: pancawati.sdn:user:<uid>).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = qrScanInput,
                                onValueChange = { qrScanInput = it },
                                label = { Text("Payload / Kode QR Teman") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(
                                onClick = {
                                    onAddFriendByQrPayload(qrScanInput)
                                    qrScanInput = ""
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Proses Kode QR Teman")
                            }
                        }
                    }

                    item(key = "search_user_card") {
                        LightSurfaceCard {
                            Text(
                                "Cari Nama, Username, atau Email",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedTextField(
                                value = searchKeyword,
                                onValueChange = { searchKeyword = it },
                                label = { Text("Ketik nama, username, atau email") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    if (searchKeyword.isNotBlank() && searchResults.isEmpty()) {
                        item(key = "search_empty") {
                            LightSurfaceCard {
                                Text(
                                    text = "Pengguna tidak ditemukan.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        items(searchResults, key = { it.uid }) { candidate ->
                            val isFriend = candidate.uid in friendUidSet
                            val isPending = candidate.uid in pendingTargetSet

                            LightSurfaceCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            candidate.fullName,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            "@${candidate.username} • ${candidate.role.label} • Kelas: ${candidate.kelas.ifBlank { "-" }}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(candidate.email, style = MaterialTheme.typography.bodySmall)
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    when {
                                        isFriend -> AssistChip(onClick = {}, shape = ChipShape, label = { Text("Teman") })
                                        isPending -> AssistChip(onClick = {}, shape = ChipShape, label = { Text("Diminta") })
                                        else -> Button(
                                            onClick = { onSendFriendRequest(candidate) },
                                            shape = ChipShape
                                        ) {
                                            Text("Tambah")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    item(key = "req_in_header") {
                        Text(
                            "Permintaan Masuk (${incomingRequests.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    if (incomingRequests.isEmpty()) {
                        item(key = "req_in_empty") {
                            LightSurfaceCard {
                                Text(
                                    text = "Tidak ada permintaan pertemanan masuk.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        items(incomingRequests, key = { it.id }) { req ->
                            LightSurfaceCard {
                                Text(
                                    req.fromName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    "@${req.fromUsername} • ${req.fromRole.label} • Kelas: ${req.fromKelas.ifBlank { "-" }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { onAcceptFriendRequest(req) },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Terima")
                                    }
                                    OutlinedButton(
                                        onClick = { onRejectFriendRequest(req) },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Tolak")
                                    }
                                }
                            }
                        }
                    }

                    item(key = "req_out_header") {
                        Text(
                            "Permintaan Terkirim (${outgoingRequests.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    items(outgoingRequests, key = { it.id }) { req ->
                        LightSurfaceCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(req.toName, style = MaterialTheme.typography.titleSmall)
                                    Text("@${req.toUsername}", style = MaterialTheme.typography.bodySmall)
                                }
                                AssistChip(onClick = {}, shape = ChipShape, label = { Text(req.status.label) })
                            }
                        }
                    }
                }
            }

            3 -> {
                val payload = currentUser.qrPayload()
                LightSurfaceCard {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            "Kode QR Profil Saya",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "${currentUser.fullName} (@${currentUser.username})",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        QrCodeMatrixView(
                            payload = payload,
                            modifier = Modifier.size(196.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = payload,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun QrCodeMatrixView(
    payload: String,
    modifier: Modifier = Modifier
) {
    val gridSize = 21
    val matrix = remember(payload) {
        buildDeterministicQrPattern(payload, gridSize)
    }

    Box(
        modifier = modifier
            .background(Color.White, RoundedCornerShape(14.dp))
            .padding(12.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cellSize = size.minDimension / gridSize
            for (row in 0 until gridSize) {
                for (col in 0 until gridSize) {
                    if (matrix[row][col]) {
                        drawRect(
                            color = Color.Black,
                            topLeft = Offset(col * cellSize, row * cellSize),
                            size = Size(cellSize, cellSize)
                        )
                    }
                }
            }
        }
    }
}

private fun buildDeterministicQrPattern(payload: String, size: Int): Array<BooleanArray> {
    val grid = Array(size) { BooleanArray(size) }

    fun drawFinderPattern(startRow: Int, startCol: Int) {
        for (r in 0 until 7) {
            for (c in 0 until 7) {
                val row = startRow + r
                val col = startCol + c
                if (row in 0 until size && col in 0 until size) {
                    val isBorder = r == 0 || r == 6 || c == 0 || c == 6
                    val isCenter = r in 2..4 && c in 2..4
                    grid[row][col] = isBorder || isCenter
                }
            }
        }
    }

    drawFinderPattern(0, 0)
    drawFinderPattern(0, size - 7)
    drawFinderPattern(size - 7, 0)

    var seed = 2166136261u
    for (ch in payload) {
        seed = (seed xor ch.code.toUInt()) * 16777619u
    }

    for (r in 0 until size) {
        for (c in 0 until size) {
            val inTopLeft = r < 8 && c < 8
            val inTopRight = r < 8 && c >= size - 8
            val inBottomLeft = r >= size - 8 && c < 8
            if (!inTopLeft && !inTopRight && !inBottomLeft) {
                seed = (seed xor ((r * 31 + c + 1).toUInt())) * 1664525u + 1013904223u
                grid[r][c] = ((seed shr 24) and 1u) == 1u
            }
        }
    }
    return grid
}
