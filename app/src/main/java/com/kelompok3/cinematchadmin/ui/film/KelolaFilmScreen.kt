package com.kelompok3.cinematchadmin.ui.film

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.Timestamp
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Sort
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ArrowDropUp
import android.util.Log

data class Movie(
    val id: String = "",
    val title: String = "",
    val category: String = "",
    val description: String = "",
    val trailerUrl: String = "",
    val imageUrl: String = "",
    val rating: Double = 0.0,
    val createdAt: Timestamp? = null
)

val MOVIE_CATEGORIES = listOf(
    "Action", "Animasi", "Drama", "Fiksi Ilmiah (Sci-Fi)", "Fantasi",
    "Horor", "Komedi", "Misteri (Thriller)", "Petualangan", "Romantis",
    "Sejarah", "Teka-teki (Mystery)"
)

@Composable
fun KelolaFilmScreen(navController: NavController) {

    val db = FirebaseFirestore.getInstance()
    var movies by remember { mutableStateOf<List<Movie>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var showAddEditDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var selectedMovie by remember { mutableStateOf<Movie?>(null) }
    var sortOption by remember { mutableStateOf("Terbaru") }
    var filterCategory by remember { mutableStateOf("Semua") }
    var showSortMenu by remember { mutableStateOf(false) }
    var showFilterMenu by remember { mutableStateOf(false) }

    val sortOptions = listOf("Terbaru", "Terlama", "A-Z", "Z-A", "Rating Tertinggi", "Rating Terendah")

    val categories = remember(movies) {
        listOf("Semua") + MOVIE_CATEGORIES
    }

    val filteredMovies = remember(movies, sortOption, filterCategory) {
        var result = if (filterCategory == "Semua") movies
        else movies.filter { it.category == filterCategory }

        result = when (sortOption) {
            "Terbaru" -> result.sortedByDescending { it.createdAt?.seconds ?: 0 }
            "Terlama" -> result.sortedBy { it.createdAt?.seconds ?: 0 }
            "A-Z" -> result.sortedBy { it.title }
            "Z-A" -> result.sortedByDescending { it.title }
            "Rating Tertinggi" -> result.sortedByDescending { it.rating }
            "Rating Terendah" -> result.sortedBy { it.rating }
            else -> result
        }
        result
    }

    LaunchedEffect(Unit) {
        db.collection("movies")
            .addSnapshotListener { snapshot, _ ->
                if (snapshot != null) {
                    movies = snapshot.documents.map { doc ->
                        Movie(
                            id = doc.id,
                            title = doc.getString("title") ?: "",
                            category = doc.getString("category") ?: "",
                            description = doc.getString("description") ?: "",
                            trailerUrl = doc.getString("trailerUrl") ?: "",
                            imageUrl = doc.getString("imageUrl") ?: "",
                            rating = doc.getDouble("rating") ?: 0.0,
                            createdAt = doc.getTimestamp("createdAt")
                        )
                    }
                    isLoading = false
                }
            }
    }

    if (showAddEditDialog) {
        AddEditFilmDialog(
            movie = selectedMovie,
            onDismiss = {
                showAddEditDialog = false
                selectedMovie = null
            },
            onSave = { movie ->
                if (movie.id.isEmpty()) {

                    val movieData = hashMapOf(
                        "title" to movie.title,
                        "category" to movie.category,
                        "description" to movie.description,
                        "trailerUrl" to movie.trailerUrl,
                        "imageUrl" to movie.imageUrl,
                        "rating" to movie.rating,
                        "createdAt" to Timestamp.now()
                    )

                    db.collection("movies")
                        .add(movieData)
                        .addOnSuccessListener { documentReference ->

                            Log.d(
                                "ADMIN_NOTIF",
                                "FILM BERHASIL DITAMBAHKAN: ${movie.title}"
                            )

                            val notificationData = hashMapOf(
                                "title" to "Film Baru 🎬",
                                "message" to "${movie.title} sekarang tersedia di CineMatch",
                                "movieId" to documentReference.id,
                                "movieTitle" to movie.title,
                                "imageUrl" to movie.imageUrl,
                                "category" to movie.category,
                                "type" to "new_movie",
                                "timestamp" to Timestamp.now(),
                                "isRead" to false
                            )

                            db.collection("notifications")
                                .add(notificationData)
                                .addOnSuccessListener {

                                    Log.d(
                                        "ADMIN_NOTIF",
                                        "NOTIFIKASI BERHASIL DISIMPAN"
                                    )
                                }
                                .addOnFailureListener {

                                    Log.e(
                                        "ADMIN_NOTIF",
                                        "GAGAL MENYIMPAN NOTIFIKASI: ${it.message}"
                                    )
                                }
                        }
                        .addOnFailureListener {

                            Log.e(
                                "ADMIN_NOTIF",
                                "GAGAL MENAMBAHKAN FILM: ${it.message}"
                            )
                        }

                } else {

                    db.collection("movies")
                        .document(movie.id)
                        .update(
                            mapOf(
                                "title" to movie.title,
                                "category" to movie.category,
                                "description" to movie.description,
                                "trailerUrl" to movie.trailerUrl,
                                "imageUrl" to movie.imageUrl,
                                "rating" to movie.rating
                            )
                        )
                }
                showAddEditDialog = false
                selectedMovie = null
            }
        )
    }

    if (showDeleteDialog && selectedMovie != null) {
        AlertDialog(
            onDismissRequest = {
                showDeleteDialog = false
                selectedMovie = null
            },
            containerColor = Color(0xFF1E1E1E),
            title = {
                Text("Hapus Film", color = Color.White, fontWeight = FontWeight.Bold)
            },
            text = {
                Text(
                    "Apakah kamu yakin ingin menghapus \"${selectedMovie!!.title}\"?",
                    color = Color(0xFF888888)
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    db.collection("movies").document(selectedMovie!!.id).delete()
                    showDeleteDialog = false
                    selectedMovie = null
                }) {
                    Text("Hapus", color = Color(0xFFE91E63), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showDeleteDialog = false
                    selectedMovie = null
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Kelola Film",
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${filteredMovies.size} film ditampilkan",
                        color = Color(0xFF888888),
                        fontSize = 12.sp
                    )
                }

                // Tombol Filter
                Box {
                    IconButton(onClick = { showFilterMenu = true }) {
                        Icon(
                            imageVector = Icons.Filled.FilterList,
                            contentDescription = "Filter",
                            tint = if (filterCategory != "Semua") Color(0xFFE91E63) else Color.White
                        )
                    }
                    DropdownMenu(
                        expanded = showFilterMenu,
                        onDismissRequest = { showFilterMenu = false },
                        modifier = Modifier.background(Color(0xFF1E1E1E))
                    ) {
                        Text(
                            text = "Filter Kategori",
                            color = Color(0xFF888888),
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                        )
                        categories.forEach { category ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = category,
                                        color = if (filterCategory == category)
                                            Color(0xFFE91E63) else Color.White,
                                        fontWeight = if (filterCategory == category)
                                            FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                onClick = {
                                    filterCategory = category
                                    showFilterMenu = false
                                }
                            )
                        }
                    }
                }

                // Tombol Sort
                Box {
                    IconButton(onClick = { showSortMenu = true }) {
                        Icon(
                            imageVector = Icons.Filled.Sort,
                            contentDescription = "Urutkan",
                            tint = if (sortOption != "Terbaru") Color(0xFFE91E63) else Color.White
                        )
                    }
                    DropdownMenu(
                        expanded = showSortMenu,
                        onDismissRequest = { showSortMenu = false },
                        modifier = Modifier.background(Color(0xFF1E1E1E))
                    ) {
                        Text(
                            text = "Urutkan",
                            color = Color(0xFF888888),
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                        )
                        sortOptions.forEach { option ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = option,
                                        color = if (sortOption == option)
                                            Color(0xFFE91E63) else Color.White,
                                        fontWeight = if (sortOption == option)
                                            FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                onClick = {
                                    sortOption = option
                                    showSortMenu = false
                                }
                            )
                        }
                    }
                }
            }

            // Tab Kategori Scrollable
            ScrollableTabRow(
                selectedTabIndex = categories.indexOf(filterCategory).takeIf { it >= 0 } ?: 0,
                modifier = Modifier.fillMaxWidth(),
                containerColor = Color(0xFF121212),
                contentColor = Color(0xFFE91E63),
                edgePadding = 16.dp,
                indicator = { tabPositions ->
                    val index = categories.indexOf(filterCategory).takeIf { it >= 0 } ?: 0
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[index]),
                        color = Color(0xFFE91E63)
                    )
                },
                divider = { HorizontalDivider(color = Color(0xFF2A2A2A)) }
            ) {
                categories.forEach { category ->
                    Tab(
                        selected = filterCategory == category,
                        onClick = { filterCategory = category },
                        text = {
                            Text(
                                text = category,
                                fontSize = 12.sp,
                                fontWeight = if (filterCategory == category)
                                    FontWeight.Bold else FontWeight.Normal,
                                color = if (filterCategory == category)
                                    Color(0xFFE91E63) else Color(0xFF888888)
                            )
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = Color(0xFFE91E63))
                }
            } else if (movies.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Filled.Movie,
                            contentDescription = null,
                            tint = Color(0xFF888888),
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Belum ada film",
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Tambahkan film baru dengan tombol +",
                            color = Color(0xFF888888),
                            fontSize = 13.sp
                        )
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 8.dp,
                        bottom = 80.dp
                    ),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filteredMovies) { movie ->
                        MovieGridCard(
                            movie = movie,
                            onEdit = {
                                selectedMovie = movie
                                showAddEditDialog = true
                            },
                            onDelete = {
                                selectedMovie = movie
                                showDeleteDialog = true
                            }
                        )
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = {
                selectedMovie = null
                showAddEditDialog = true
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(24.dp),
            containerColor = Color(0xFFE91E63),
            shape = RoundedCornerShape(16.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = "Tambah Film",
                tint = Color.White
            )
        }
    }
}

@Composable
fun MovieGridCard(
    movie: Movie,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.65f),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E1E))
    ) {
        Box(modifier = Modifier.fillMaxSize()) {

            if (movie.imageUrl.isNotEmpty()) {
                AsyncImage(
                    model = movie.imageUrl,
                    contentDescription = movie.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(0.75f)
                        .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(0.75f)
                        .background(Color(0xFF2A2A2A)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Movie,
                        contentDescription = null,
                        tint = Color(0xFF444444),
                        modifier = Modifier.size(48.dp)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.75f)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color(0xFF1E1E1E)),
                            startY = 200f
                        )
                    )
            )

            Box(
                modifier = Modifier
                    .padding(8.dp)
                    .align(Alignment.TopStart)
                    .background(
                        color = Color(0xFFE91E63).copy(alpha = 0.85f),
                        shape = RoundedCornerShape(8.dp)
                    )
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = movie.category,
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(10.dp)
            ) {
                Text(
                    text = movie.title,
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "⭐ ${movie.rating}",
                    color = Color(0xFFFFD700),
                    fontSize = 11.sp
                )
                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedButton(
                        onClick = onEdit,
                        modifier = Modifier
                            .weight(1f)
                            .height(32.dp),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(0.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF888888))
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = "Edit",
                            tint = Color(0xFF888888),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = "Edit", color = Color(0xFF888888), fontSize = 11.sp)
                    }

                    Button(
                        onClick = onDelete,
                        modifier = Modifier
                            .weight(1f)
                            .height(32.dp),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(0.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFE91E63).copy(alpha = 0.15f)
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = "Hapus",
                            tint = Color(0xFFE91E63),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = "Hapus", color = Color(0xFFE91E63), fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditFilmDialog(
    movie: Movie?,
    onDismiss: () -> Unit,
    onSave: (Movie) -> Unit
) {
    var title by remember { mutableStateOf(movie?.title ?: "") }
    var category by remember { mutableStateOf(movie?.category ?: "") }
    var expandedCategoryDropdown by remember { mutableStateOf(false) }
    var description by remember { mutableStateOf(movie?.description ?: "") }
    var trailerUrl by remember { mutableStateOf(movie?.trailerUrl ?: "") }
    var imageUrl by remember { mutableStateOf(movie?.imageUrl ?: "") }
    var rating by remember { mutableStateOf(movie?.rating?.toString() ?: "") }

    val isEdit = movie != null

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF1E1E1E),
        title = {
            Text(
                text = if (isEdit) "Edit Film" else "Tambah Film",
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {

                // Judul Film
                DialogTextField(
                    value = title,
                    label = "Judul Film",
                    onValueChange = { title = it }
                )

                // Dropdown Category
                ExposedDropdownMenuBox(
                    expanded = expandedCategoryDropdown,
                    onExpandedChange = { expandedCategoryDropdown = !expandedCategoryDropdown }
                ) {
                    OutlinedTextField(
                        value = category,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Category") },
                        trailingIcon = {
                            Icon(
                                imageVector = if (expandedCategoryDropdown)
                                    Icons.Filled.ArrowDropUp
                                else
                                    Icons.Filled.ArrowDropDown,
                                contentDescription = null,
                                tint = Color(0xFF888888)
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFFE91E63),
                            unfocusedBorderColor = Color(0xFF888888),
                            focusedLabelColor = Color(0xFFE91E63),
                            unfocusedLabelColor = Color(0xFF888888),
                            cursorColor = Color(0xFFE91E63),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        )
                    )
                    ExposedDropdownMenu(
                        expanded = expandedCategoryDropdown,
                        onDismissRequest = { expandedCategoryDropdown = false },
                        modifier = Modifier.background(Color(0xFF1E1E1E))
                    ) {
                        MOVIE_CATEGORIES.forEach { cat ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = cat,
                                        color = if (category == cat)
                                            Color(0xFFE91E63) else Color.White,
                                        fontWeight = if (category == cat)
                                            FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                onClick = {
                                    category = cat
                                    expandedCategoryDropdown = false
                                }
                            )
                        }
                    }
                }

                // Description
                DialogTextField(
                    value = description,
                    label = "Description",
                    onValueChange = { description = it },
                    singleLine = false
                )

                // URL Trailer
                DialogTextField(
                    value = trailerUrl,
                    label = "URL Trailer (YouTube)",
                    onValueChange = { trailerUrl = it }
                )

                // URL Poster
                DialogTextField(
                    value = imageUrl,
                    label = "URL Poster",
                    onValueChange = { imageUrl = it }
                )

                // Rating
                DialogTextField(
                    value = rating,
                    label = "Rating (1.0 - 5.0)",
                    onValueChange = { rating = it }
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (title.isNotEmpty() && category.isNotEmpty()) {
                        onSave(
                            Movie(
                                id = movie?.id ?: "",
                                title = title,
                                category = category,
                                description = description,
                                trailerUrl = trailerUrl,
                                imageUrl = imageUrl,
                                rating = rating.toDoubleOrNull() ?: 0.0
                            )
                        )
                    }
                }
            ) {
                Text("Simpan", color = Color(0xFFE91E63), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal", color = Color(0xFF888888))
            }
        }
    )
}

@Composable
fun DialogTextField(
    value: String,
    label: String,
    onValueChange: (String) -> Unit,
    singleLine: Boolean = true
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = singleLine,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Color(0xFFE91E63),
            unfocusedBorderColor = Color(0xFF888888),
            focusedLabelColor = Color(0xFFE91E63),
            unfocusedLabelColor = Color(0xFF888888),
            cursorColor = Color(0xFFE91E63),
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White
        )
    )
}