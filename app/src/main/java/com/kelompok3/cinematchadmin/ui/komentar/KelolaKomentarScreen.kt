package com.kelompok3.cinematchadmin.ui.komentar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Comment
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.*

data class Comment(
    val id: String = "",
    val movieId: String = "",
    val movieTitle: String = "",
    val commentText: String = "",
    val userName: String = "",
    val userId: String = "",
    val timestamp: Timestamp? = null
)

data class MovieWithComments(
    val movieId: String = "",
    val movieTitle: String = "",
    val comments: List<Comment> = emptyList()
)

@Composable
fun KelolaKomentarScreen(navController: NavController) {

    val db = FirebaseFirestore.getInstance()
    var movieWithCommentsList by remember { mutableStateOf<List<MovieWithComments>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var selectedComment by remember { mutableStateOf<Comment?>(null) }
    var totalComments by remember { mutableStateOf(0) }

    // Ambil semua film lalu ambil komentar tiap film
    LaunchedEffect(Unit) {
        db.collection("movies")
            .addSnapshotListener { movieSnapshot, _ ->
                if (movieSnapshot != null) {
                    val movies = movieSnapshot.documents
                    val result = mutableListOf<MovieWithComments>()

                    if (movies.isEmpty()) {
                        movieWithCommentsList = emptyList()
                        isLoading = false
                        return@addSnapshotListener
                    }

                    movies.forEach { movieDoc ->
                        val movieId = movieDoc.id
                        val movieTitle = movieDoc.getString("title") ?: ""

                        db.collection("movies")
                            .document(movieId)
                            .collection("comments")
                            .addSnapshotListener { commentSnapshot, _ ->
                                val commentDocs = commentSnapshot?.documents ?: emptyList()

                                // Jika di dalam film ini tidak ada komentar sama sekali
                                if (commentDocs.isEmpty()) {
                                    val existing = result.indexOfFirst { it.movieId == movieId }
                                    if (existing >= 0) {
                                        result[existing] = MovieWithComments(movieId, movieTitle, emptyList())
                                    }

                                    // Refresh data tampilan list
                                    movieWithCommentsList = result.filter { it.comments.isNotEmpty() }.sortedByDescending { it.comments.size }
                                    totalComments = movieWithCommentsList.sumOf { it.comments.size }
                                    if (result.size == movies.size || movieWithCommentsList.isEmpty()) {
                                        isLoading = false
                                    }
                                    return@addSnapshotListener
                                }

                                val commentsList = mutableListOf<Comment>()
                                var fetchedUserCount = 0

                                commentDocs.forEach { doc ->
                                    val userId = doc.getString("userId") ?: ""

                                    // FIX LOGIKA: Lompati query ke root collection "users" berdasarkan userId komentar
                                    db.collection("users").document(userId).get()
                                        .addOnSuccessListener { userDoc ->
                                            // Mengambil field 'name' dari user, kalau tidak ada barulah fallback ke Anonim
                                            val realUserName = userDoc.getString("name") ?: "Anonim"

                                            commentsList.add(
                                                Comment(
                                                    id = doc.id,
                                                    movieId = movieId,
                                                    movieTitle = movieTitle,
                                                    commentText = doc.getString("commentText") ?: "",
                                                    userName = realUserName, // Menggunakan nama asli dari DB Users
                                                    userId = userId,
                                                    timestamp = doc.getTimestamp("timestamp")
                                                )
                                            )

                                            fetchedUserCount++

                                            // Jika seluruh dokumen komentar pada film ini sudah selesai dipasangkan dengan nama usernya
                                            if (fetchedUserCount == commentDocs.size) {
                                                val existing = result.indexOfFirst { it.movieId == movieId }
                                                if (existing >= 0) {
                                                    result[existing] = MovieWithComments(movieId, movieTitle, commentsList)
                                                } else {
                                                    result.add(MovieWithComments(movieId, movieTitle, commentsList))
                                                }

                                                // Menyaring hanya film yang memiliki komentar dan diurutkan dari yang paling banyak
                                                movieWithCommentsList = result
                                                    .filter { it.comments.isNotEmpty() }
                                                    .sortedByDescending { it.comments.size }

                                                totalComments = movieWithCommentsList.sumOf { it.comments.size }
                                                isLoading = false
                                            }
                                        }
                                        .addOnFailureListener {
                                            // Penanganan jika request gagal agar loading tidak menggantung
                                            fetchedUserCount++
                                            if (fetchedUserCount == commentDocs.size) {
                                                isLoading = false
                                            }
                                        }
                                }
                            }
                    }
                }
            }
    }

    // Dialog konfirmasi hapus
    if (showDeleteDialog && selectedComment != null) {
        AlertDialog(
            onDismissRequest = {
                showDeleteDialog = false
                selectedComment = null
            },
            containerColor = Color(0xFF1E1E1E),
            title = {
                Text("Hapus Komentar", color = Color.White, fontWeight = FontWeight.Bold)
            },
            text = {
                Column {
                    Text(
                        text = "Hapus komentar dari \"${selectedComment!!.userName}\"?",
                        color = Color.White,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "\"${selectedComment!!.commentText}\"",
                        color = Color(0xFF888888),
                        fontSize = 13.sp
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    db.collection("movies")
                        .document(selectedComment!!.movieId)
                        .collection("comments")
                        .document(selectedComment!!.id)
                        .delete()
                    showDeleteDialog = false
                    selectedComment = null
                }) {
                    Text("Hapus", color = Color(0xFFE91E63), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showDeleteDialog = false
                    selectedComment = null
                }) {
                    Text("Batal", color = Color(0xFF888888))
                }
            }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF121212))
    ) {
        Column(modifier = Modifier.fillMaxSize()) {

            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { navController.popBackStack() }) {
                    Icon(
                        imageVector = Icons.Filled.ArrowBack,
                        contentDescription = "Kembali",
                        tint = Color.White
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Kelola Komentar",
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "$totalComments komentar dari ${movieWithCommentsList.size} film",
                        color = Color(0xFF888888),
                        fontSize = 12.sp
                    )
                }
            }

            if (isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = Color(0xFFE91E63))
                }
            } else if (movieWithCommentsList.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Filled.Comment,
                            contentDescription = null,
                            tint = Color(0xFF888888),
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Belum ada komentar",
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Komentar dari pengguna akan muncul di sini",
                            color = Color(0xFF888888),
                            fontSize = 13.sp
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 8.dp,
                        bottom = 24.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(movieWithCommentsList) { movieWithComments ->
                        MovieCommentSection(
                            movieWithComments = movieWithComments,
                            onDeleteComment = { comment ->
                                selectedComment = comment
                                showDeleteDialog = true
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MovieCommentSection(
    movieWithComments: MovieWithComments,
    onDeleteComment: (Comment) -> Unit
) {
    var isExpanded by remember { mutableStateOf(true) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E1E))
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {

            // Header film
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = movieWithComments.movieTitle,
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${movieWithComments.comments.size} komentar",
                        color = Color(0xFFE91E63),
                        fontSize = 12.sp
                    )
                }
                IconButton(onClick = { isExpanded = !isExpanded }) {
                    Icon(
                        imageVector = if (isExpanded)
                            Icons.Filled.KeyboardArrowUp
                        else
                            Icons.Filled.KeyboardArrowDown,
                        contentDescription = if (isExpanded) "Sembunyikan" else "Tampilkan",
                        tint = Color(0xFF888888)
                    )
                }
            }

            // List komentar (collapsible)
            if (isExpanded) {
                HorizontalDivider(color = Color(0xFF2A2A2A))

                movieWithComments.comments.forEachIndexed { index, comment ->
                    CommentItem(
                        comment = comment,
                        onDelete = { onDeleteComment(comment) }
                    )
                    if (index < movieWithComments.comments.size - 1) {
                        HorizontalDivider(
                            color = Color(0xFF2A2A2A),
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CommentItem(
    comment: Comment,
    onDelete: () -> Unit
) {
    val dateFormat = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("id", "ID"))
    val formattedDate = comment.timestamp?.toDate()?.let { dateFormat.format(it) } ?: "-"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.Top
    ) {
        // Avatar lingkaran dengan inisial nama asli
        Box(
            modifier = Modifier
                .size(36.dp)
                .background(
                    color = Color(0xFFE91E63).copy(alpha = 0.2f),
                    shape = RoundedCornerShape(50)
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = comment.userName.firstOrNull()?.uppercaseChar()?.toString() ?: "?",
                color = Color(0xFFE91E63),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = comment.userName,
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = formattedDate,
                    color = Color(0xFF555555),
                    fontSize = 11.sp
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = comment.commentText,
                color = Color(0xFFCCCCCC),
                fontSize = 13.sp
            )
        }

        Spacer(modifier = Modifier.width(4.dp))

        IconButton(
            onClick = onDelete,
            modifier = Modifier.size(32.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Delete,
                contentDescription = "Hapus Komentar",
                tint = Color(0xFFE91E63),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}