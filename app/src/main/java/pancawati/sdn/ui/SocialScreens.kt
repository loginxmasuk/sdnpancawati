package pancawati.sdn.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import pancawati.sdn.model.ForumPostItem
import pancawati.sdn.model.FriendItem
import pancawati.sdn.model.FriendRequestItem
import pancawati.sdn.model.RegisteredUser
import pancawati.sdn.model.UserRole

@Composable
fun ForumSection(
    currentUser: RegisteredUser,
    forumPosts: List<ForumPostItem>,
    onCreateForumPost: (String, String, String) -> Unit,
    onReplyForumPost: (String, String) -> Unit,
    onDeleteForumPost: (String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Umum") }
    var content by remember { mutableStateOf("") }
    val replyDrafts = remember { mutableMapOf<String, String>() }
    var draftTick by remember { mutableStateOf(0) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Buat Topik Forum Diskusi",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Umum", "Pembelajaran", "Kegiatan").forEach { kat ->
                        FilterChip(
                            selected = category == kat,
                            onClick = { category = kat },
                            label = { Text(kat) }
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Judul Topik") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("Isi Diskusi") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2
                )
                Button(
                    onClick = {
                        onCreateForumPost(title, category, content)
                        title = ""
                        content = ""
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Kirim ke Forum")
                }
            }
        }

        forumPosts.forEach { post ->
            val canDelete = currentUser.role in listOf(UserRole.ADMIN_UTAMA, UserRole.KEPALA_SEKOLAH) ||
                post.authorUid == currentUser.uid
            val currentReplyText = replyDrafts[post.id].orEmpty()

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = post.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${post.authorName} (${post.authorRole}) • ${post.category}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (canDelete) {
                            IconButton(onClick = { onDeleteForumPost(post.id) }) {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = "Hapus Topik",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }

                    Text(post.content, style = MaterialTheme.typography.bodyMedium)

                    post.replies.forEach { reply ->
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            )
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Text(
                                    text = "${reply.authorName} (${reply.authorRole})",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(reply.content, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }

                    val keyObserver = draftTick
                    if (keyObserver >= 0) {
                        OutlinedTextField(
                            value = currentReplyText,
                            onValueChange = { text ->
                                replyDrafts[post.id] = text
                                draftTick++
                            },
                            label = { Text("Balas diskusi...") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                        OutlinedButton(
                            onClick = {
                                onReplyForumPost(post.id, currentReplyText)
                                replyDrafts[post.id] = ""
                                draftTick++
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Kirim Balasan")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PertemananSection(
    currentUser: RegisteredUser,
    directoryUsers: List<RegisteredUser>,
    friendsList: List<FriendItem>,
    incomingFriendRequests: List<FriendRequestItem>,
    outgoingFriendRequests: List<FriendRequestItem>,
    onSendFriendRequest: (RegisteredUser) -> Unit,
    onAcceptFriendRequest: (FriendRequestItem) -> Unit,
    onRejectFriendRequest: (FriendRequestItem) -> Unit,
    onAddFriendByQrPayload: (String) -> Unit
) {
    var qrInput by remember { mutableStateOf("") }
    var searchQuery by remember { mutableStateOf("") }

    val filteredUsers = remember(directoryUsers, searchQuery, currentUser.uid) {
        val q = searchQuery.trim().lowercase().removePrefix("@")
        directoryUsers
            .filter { it.uid != currentUser.uid }
            .filter { u ->
                q.isBlank() ||
                    u.fullName.lowercase().contains(q) ||
                    u.username.lowercase().contains(q) ||
                    u.email.lowercase().contains(q) ||
                    u.kelas.lowercase().contains(q) ||
                    u.role.label.lowercase().contains(q)
            }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "QR ID Saya",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = currentUser.qrPayload(),
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = qrInput,
                    onValueChange = { qrInput = it },
                    label = { Text("Tempel / Masukkan Kode QR Teman") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Button(
                    onClick = {
                        onAddFriendByQrPayload(qrInput)
                        qrInput = ""
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Tambah Teman dari QR")
                }
            }
        }

        if (incomingFriendRequests.isNotEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Permintaan Pertemanan Masuk (${incomingFriendRequests.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    incomingFriendRequests.forEach { req ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${req.fromName} (${req.fromRole.label})",
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Button(onClick = { onAcceptFriendRequest(req) }) {
                                    Text("Terima")
                                }
                                OutlinedButton(onClick = { onRejectFriendRequest(req) }) {
                                    Text("Tolak")
                                }
                            }
                        }
                    }
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Daftar Teman (${friendsList.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                if (friendsList.isEmpty()) {
                    Text(
                        text = "Belum ada teman yang terhubung.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    friendsList.forEach { friend ->
                        Text(
                            text = "${friend.fullName} (@${friend.username}) • ${friend.role.label}${if (friend.kelas.isNotBlank()) " • ${friend.kelas}" else ""}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

                Text(
                    text = "Cari & Tambah Warga Sekolah",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text("Cari nama, username, email, atau kelas") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                filteredUsers.take(20).forEach { user ->
                    val alreadyFriend = friendsList.any { it.uid == user.uid }
                    val pendingOut = outgoingFriendRequests.any { it.toUid == user.uid }
                    val statusLabel = when {
                        alreadyFriend -> "Berteman"
                        pendingOut -> "Dikirim"
                        else -> "Tambah"
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${user.fullName} (@${user.username})",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "${user.role.label}${if (user.kelas.isNotBlank()) " • ${user.kelas}" else ""}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedButton(
                            onClick = { onSendFriendRequest(user) },
                            enabled = !alreadyFriend && !pendingOut
                        ) {
                            Text(statusLabel)
                        }
                    }
                }
            }
        }
    }
}
