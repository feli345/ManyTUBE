package com.example.ui

import android.content.Intent
import android.net.Uri
import android.widget.VideoView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.Comment
import com.example.data.Playlist
import com.example.data.Video
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TubeLiteMainScreen(viewModel: VideoViewModel) {
    var currentTab by remember { mutableStateOf("home") }
    val currentVideo by viewModel.currentVideo.collectAsStateWithLifecycle()
    val context = LocalContext.current

    Scaffold(
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.background,
                tonalElevation = 8.dp,
                modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
            ) {
                NavigationBarItem(
                    selected = currentTab == "home",
                    onClick = { currentTab = "home" },
                    icon = {
                        Icon(
                            imageVector = if (currentTab == "home") Icons.Filled.Home else Icons.Outlined.Home,
                            contentDescription = "Inicio"
                        )
                    },
                    label = { Text("Inicio", fontSize = 10.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color.Red,
                        selectedTextColor = Color.Red,
                        indicatorColor = MaterialTheme.colorScheme.surface
                    ),
                    modifier = Modifier.testTag("nav_tab_home")
                )
                NavigationBarItem(
                    selected = currentTab == "upload",
                    onClick = { currentTab = "upload" },
                    icon = {
                        Icon(
                            imageVector = if (currentTab == "upload") Icons.Filled.AddBox else Icons.Outlined.AddBox,
                            contentDescription = "Subir"
                        )
                    },
                    label = { Text("Subir", fontSize = 10.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color.Red,
                        selectedTextColor = Color.Red,
                        indicatorColor = MaterialTheme.colorScheme.surface
                    ),
                    modifier = Modifier.testTag("nav_tab_upload")
                )
                NavigationBarItem(
                    selected = currentTab == "playlists",
                    onClick = { currentTab = "playlists" },
                    icon = {
                        Icon(
                            imageVector = if (currentTab == "playlists") Icons.Filled.VideoLibrary else Icons.Outlined.VideoLibrary,
                            contentDescription = "Listas"
                        )
                    },
                    label = { Text("Listas", fontSize = 10.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color.Red,
                        selectedTextColor = Color.Red,
                        indicatorColor = MaterialTheme.colorScheme.surface
                    ),
                    modifier = Modifier.testTag("nav_tab_playlists")
                )
            }
        }
    ) { paddingValues ->
        val showGoogleLoginDialog by viewModel.showGoogleLoginDialog.collectAsStateWithLifecycle()

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when (currentTab) {
                "home" -> FeedScreen(viewModel = viewModel)
                "upload" -> UploadScreen(viewModel = viewModel, onUploadSuccess = { currentTab = "home" })
                "playlists" -> PlaylistsScreen(viewModel = viewModel)
            }

            // Video Detail Sliding Layer
            AnimatedVisibility(
                visible = currentVideo != null,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
                modifier = Modifier.fillMaxSize()
            ) {
                currentVideo?.let { video ->
                    VideoDetailOverlay(
                        video = video,
                        viewModel = viewModel,
                        onClose = { viewModel.stopVideo() }
                    )
                }
            }

            if (showGoogleLoginDialog) {
                GoogleAccountDialog(viewModel = viewModel, onDismiss = { viewModel.setShowGoogleLoginDialog(false) })
            }
        }
    }
}

@Composable
fun FeedScreen(viewModel: VideoViewModel) {
    val videos by viewModel.videos.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    var isSearchExpanded by remember { mutableStateOf(false) }
    val googleUser by viewModel.googleUser.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // TubeLite Branding Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (!isSearchExpanded) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .width(32.dp)
                            .height(24.dp)
                            .background(Color(0xFFDC2626), RoundedCornerShape(6.dp))
                            .padding(horizontal = 2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Logo TubeLite",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "TubeLite",
                        color = Color(0xFFF1F1F1),
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-1).sp
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFDC2626).copy(alpha = 0.15f)),
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = "K4 Lite",
                            color = Color(0xFFDC2626),
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(
                        onClick = { isSearchExpanded = true },
                        modifier = Modifier.testTag("search_expand_button")
                    ) {
                        Icon(imageVector = Icons.Default.Search, tint = Color(0xFFF1F1F1), contentDescription = "Buscar")
                    }
                    val userAvatarChar = googleUser?.name?.firstOrNull()?.uppercase() ?: "G"
                    val userAvatarColor = if (googleUser != null) Color(0xFF1E88E5) else Color(0xFF555555)
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .background(userAvatarColor, CircleShape)
                            .clickable { viewModel.setShowGoogleLoginDialog(true) }
                            .testTag("google_profile_avatar"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (googleUser != null) {
                            Text(
                                text = userAvatarChar,
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = "Iniciar sesión",
                                tint = Color.LightGray,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextField(
                        value = searchQuery,
                        onValueChange = { viewModel.setSearchQuery(it) },
                        placeholder = { Text("Buscar en TubeLite...", fontSize = 14.sp, color = Color(0xFFAAAAAA)) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Color(0xFFAAAAAA)) },
                        trailingIcon = {
                            IconButton(onClick = {
                                if (searchQuery.isNotEmpty()) {
                                    viewModel.setSearchQuery("")
                                } else {
                                    isSearchExpanded = false
                                }
                            }) {
                                Icon(Icons.Default.Clear, contentDescription = "Cerrar", tint = Color(0xFFF1F1F1))
                            }
                        },
                        singleLine = true,
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color(0xFF272727),
                            unfocusedContainerColor = Color(0xFF272727),
                            focusedIndicatorColor = Color(0xFFDC2626),
                            unfocusedIndicatorColor = Color.Transparent,
                            focusedTextColor = Color(0xFFF1F1F1),
                            unfocusedTextColor = Color(0xFFF1F1F1)
                        ),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("search_input_field")
                    )
                }
            }
        }

        // Horizontal Category Filter List
        val categories = listOf("Todos", "✨ Para Ti", "Música", "Tecnología", "Videojuegos", "Otros")
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            categories.forEach { category ->
                val isSelected = selectedCategory == category
                Box(
                    modifier = Modifier
                        .background(
                            color = if (isSelected) Color(0xFFF1F1F1) else Color(0xFF272727),
                            shape = RoundedCornerShape(8.dp)
                        )
                        .clickable { viewModel.selectCategory(category) }
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                        .testTag("chip_$category")
                ) {
                    Text(
                        text = category,
                        color = if (isSelected) Color.Black else Color(0xFFF1F1F1),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Video Feed List
        if (videos.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Default.SearchOff,
                    contentDescription = null,
                    tint = Color.Gray,
                    modifier = Modifier.size(64.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "No se encontraron videos",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Prueba con otra búsqueda o sube tu propio video en la pestaña 'Subir'",
                    color = Color.LightGray,
                    fontSize = 12.sp,
                    modifier = Modifier.fillMaxWidth(),
                    lineHeight = 18.sp
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(videos, key = { it.id }) { video ->
                    val reason = if (selectedCategory == "✨ Para Ti") viewModel.getRecommendationReason(video) else null
                    VideoFeedItem(
                        video = video,
                        recommendationReason = reason,
                        onClick = { viewModel.playVideo(video) }
                    )
                }
            }
        }
    }
}

@Composable
fun VideoFeedItem(video: Video, recommendationReason: String? = null, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(bottom = 12.dp)
    ) {
        // Thumbnail & Duration Badge
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp)
                .background(Color(0xFF1C1C1E))
        ) {
            Image(
                painter = painterResource(id = video.thumbnailResId),
                contentDescription = video.title,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
            // Duration overlay
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp)
                    .background(Color.Black.copy(alpha = 0.8f), RoundedCornerShape(4.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = video.duration,
                    color = Color(0xFFF1F1F1),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            if (video.isCustom) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                        .background(Color(0xFFDC2626), RoundedCornerShape(4.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "Subido",
                        color = Color.White,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Details Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.Top
        ) {
            // Circular Channel Avatar representation
            val avatarChar = video.uploader.firstOrNull()?.uppercase() ?: "U"
            val avatarColor = remember(video.uploader) {
                val colors = listOf(Color(0xFFE53935), Color(0xFF1E88E5), Color(0xFF43A047), Color(0xFFFDD835), Color(0xFF8E24AA))
                colors[video.uploader.length % colors.size]
            }

            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(avatarColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = avatarChar,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = video.title,
                    color = Color(0xFFF1F1F1),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 18.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${video.uploader} • ${formatViews(video.views)} de vistas • ${getRelativeTime(video.uploadTime)}",
                    color = Color(0xFFAAAAAA),
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (recommendationReason != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .background(Color(0xFFFBBC05).copy(alpha = 0.15f), RoundedCornerShape(4.dp))
                            .border(0.5.dp, Color(0xFFFBBC05).copy(alpha = 0.3f), RoundedCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "Algoritmo",
                            tint = Color(0xFFFBBC05),
                            modifier = Modifier.size(11.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = recommendationReason,
                            color = Color(0xFFFBBC05),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun VideoDetailOverlay(
    video: Video,
    viewModel: VideoViewModel,
    onClose: () -> Unit
) {
    val comments by viewModel.currentComments.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val googleUser by viewModel.googleUser.collectAsStateWithLifecycle()
    var commentText by remember { mutableStateOf("") }
    var userText by remember { mutableStateOf("") }
    
    LaunchedEffect(googleUser) {
        userText = googleUser?.name ?: ""
    }

    val likedVideoIds by viewModel.likedVideoIds.collectAsStateWithLifecycle()
    val dislikedVideoIds by viewModel.dislikedVideoIds.collectAsStateWithLifecycle()
    val isLikeActive = likedVideoIds.contains(video.id)
    val isDislikeActive = dislikedVideoIds.contains(video.id)
    var likesCount by remember(video.id) { mutableIntStateOf((50..5000).random()) }
    var showAddToPlaylistDialog by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0F0F0F))
    ) {
        // 1. Playback Section (Includes VideoView + Simulator fallback)
        VideoPlayerSection(
            video = video,
            onClose = onClose
        )

        // 2. Video details & Comments Scroll area
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            item {
                Spacer(modifier = Modifier.height(14.dp))
                // Title
                Text(
                    text = video.title,
                    color = Color(0xFFF1F1F1),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 22.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                // View and Time count
                Text(
                    text = "${formatViews(video.views + if (isLikeActive) 1 else 0)} vistas • ${getRelativeTime(video.uploadTime)}",
                    color = Color(0xFFAAAAAA),
                    fontSize = 12.sp
                )
                Spacer(modifier = Modifier.height(14.dp))

                // Interactive actions row (Like, Dislike, Share, Add to playlist)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Like button pill (Like & Dislike grouped or individual rounded pills)
                    Button(
                        onClick = {
                            viewModel.toggleLike(video.id)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isLikeActive) Color(0xFF3F3F3F) else Color(0xFF272727)
                        ),
                        shape = RoundedCornerShape(50.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        modifier = Modifier.height(38.dp).testTag("like_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ThumbUp,
                            contentDescription = "Me gusta",
                            modifier = Modifier.size(16.dp),
                            tint = if (isLikeActive) Color(0xFFDC2626) else Color(0xFFF1F1F1)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = (likesCount + (if (isLikeActive) 1 else 0)).toString(),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFF1F1F1)
                        )
                    }

                    // Dislike button
                    Button(
                        onClick = {
                            viewModel.toggleDislike(video.id)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isDislikeActive) Color(0xFF3F3F3F) else Color(0xFF272727)
                        ),
                        shape = RoundedCornerShape(50.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.height(38.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ThumbDown,
                            contentDescription = "No me gusta",
                            modifier = Modifier.size(16.dp),
                            tint = if (isDislikeActive) Color(0xFFDC2626) else Color(0xFFF1F1F1)
                        )
                    }

                    // Share button
                    Button(
                        onClick = {
                            val sendIntent = Intent().apply {
                                action = Intent.ACTION_SEND
                                putExtra(Intent.EXTRA_TEXT, "¡Mira este genial video en TubeLite!: ${video.title} \nReproducir: ${video.videoUrl}")
                                type = "text/plain"
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Compartir video"))
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF272727)),
                        shape = RoundedCornerShape(50.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier.height(38.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Compartir",
                            modifier = Modifier.size(16.dp),
                            tint = Color(0xFFF1F1F1)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Compartir", fontSize = 12.sp, color = Color(0xFFF1F1F1), fontWeight = FontWeight.Bold)
                    }

                    // Playlist button
                    Button(
                        onClick = { showAddToPlaylistDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF272727)),
                        shape = RoundedCornerShape(50.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier.height(38.dp).testTag("add_to_playlist_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlaylistAdd,
                            contentDescription = "Añadir a lista",
                            modifier = Modifier.size(18.dp),
                            tint = Color(0xFFF1F1F1)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Guardar", fontSize = 12.sp, color = Color(0xFFF1F1F1), fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = Color.White.copy(alpha = 0.08f), thickness = 1.dp)
                Spacer(modifier = Modifier.height(12.dp))

                // Channel Info Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val avatarChar = video.uploader.firstOrNull()?.uppercase() ?: "U"
                    val avatarColor = remember(video.uploader) {
                        val colors = listOf(Color(0xFFE53935), Color(0xFF1E88E5), Color(0xFF43A047), Color(0xFFFDD835), Color(0xFF8E24AA))
                        colors[video.uploader.length % colors.size]
                    }
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .background(avatarColor, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(avatarChar, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(video.uploader, color = Color(0xFFF1F1F1), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Text("1.2 M de suscriptores", color = Color(0xFFAAAAAA), fontSize = 11.sp)
                    }
                    Button(
                        onClick = {},
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                        shape = RoundedCornerShape(20.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        modifier = Modifier.height(36.dp)
                    ) {
                        Text("Suscribirse", color = Color.Black, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                // Description block
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF272727), RoundedCornerShape(12.dp))
                        .padding(12.dp)
                ) {
                    Text(
                        text = video.description,
                        color = Color(0xFFF1F1F1),
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = Color.White.copy(alpha = 0.08f), thickness = 1.dp)
                Spacer(modifier = Modifier.height(14.dp))

                // Unified comments input card container styled in #272727
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF272727)),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Comentarios",
                                    color = Color(0xFFF1F1F1),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = comments.size.toString(),
                                    color = Color(0xFFAAAAAA),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Normal
                                )
                            }
                            Icon(
                                imageVector = Icons.Default.UnfoldMore,
                                contentDescription = null,
                                tint = Color(0xFFAAAAAA),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))

                        // Comment input
                        if (googleUser != null) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFF0F0F0F), RoundedCornerShape(8.dp))
                                    .border(1.dp, Color(0xFF4285F4).copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .background(Color(0xFF1E88E5), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = googleUser?.name?.firstOrNull()?.uppercase() ?: "FA",
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Comentando como ${googleUser?.name}",
                                    color = Color(0xFFF1F1F1),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = "Cuenta de Google",
                                    tint = Color(0xFF4285F4),
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = commentText,
                                    onValueChange = { commentText = it },
                                    placeholder = { Text("Añade un comentario...", fontSize = 12.sp, color = Color(0xFFAAAAAA)) },
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = Color(0xFFF1F1F1),
                                        unfocusedTextColor = Color(0xFFF1F1F1),
                                        focusedContainerColor = Color(0xFF0F0F0F),
                                        unfocusedContainerColor = Color(0xFF0F0F0F),
                                        focusedBorderColor = Color(0xFFDC2626),
                                        unfocusedBorderColor = Color.Transparent
                                    ),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("comment_text_input")
                                )
                                IconButton(
                                    onClick = {
                                        if (commentText.isNotBlank()) {
                                            viewModel.addComment(
                                                videoId = video.id,
                                                username = googleUser?.name ?: "Usuario de Google",
                                                content = commentText
                                            )
                                            commentText = ""
                                        }
                                    },
                                    modifier = Modifier
                                        .background(Color(0xFFDC2626), RoundedCornerShape(8.dp))
                                        .size(40.dp)
                                        .testTag("comment_submit_button")
                                ) {
                                    Icon(Icons.Default.Send, contentDescription = "Enviar", tint = Color.White, modifier = Modifier.size(16.dp))
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFF4285F4).copy(alpha = 0.08f), RoundedCornerShape(8.dp))
                                    .border(1.dp, Color(0xFF4285F4).copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                                    .clickable { viewModel.setShowGoogleLoginDialog(true) }
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(
                                        imageVector = Icons.Default.AccountCircle,
                                        contentDescription = null,
                                        tint = Color(0xFF4285F4),
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = "Inicia sesión para comentar",
                                            color = Color.White,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Debes conectar tu Google Account",
                                            color = Color.LightGray,
                                            fontSize = 10.sp
                                        )
                                    }
                                }
                                Button(
                                    onClick = { viewModel.setShowGoogleLoginDialog(true) },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4285F4)),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                    modifier = Modifier.height(28.dp)
                                ) {
                                    Text("Conectar", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }

            // Comments List inside LazyColumn
            if (comments.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Sé el primero en comentar este video.",
                            color = Color(0xFFAAAAAA),
                            fontSize = 12.sp
                        )
                    }
                }
            } else {
                items(comments, key = { it.id }) { comment ->
                    CommentItem(
                        comment = comment,
                        onDelete = { viewModel.deleteComment(comment.id) }
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }
        }
    }

    // Playlist Selection Dialog
    if (showAddToPlaylistDialog) {
        AlertDialog(
            onDismissRequest = { showAddToPlaylistDialog = false },
            title = { Text("Guardar video en...", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (playlists.isEmpty()) {
                        Text("No tienes ninguna lista de reproducción creada.", color = Color.LightGray, fontSize = 12.sp)
                    } else {
                        playlists.forEach { playlist ->
                            // We can check if the video is in playlist or simply let user click to toggle
                            var inList by remember { mutableStateOf(false) }
                            // Fetch if video exists in this playlist
                            LaunchedEffect(playlist.id) {
                                viewModel.getPlaylistVideos(playlist.id).collect { list ->
                                    inList = list.any { it.id == video.id }
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        inList = !inList
                                        if (inList) {
                                            viewModel.addVideoToPlaylist(playlist.id, video.id)
                                        } else {
                                            viewModel.removeVideoFromPlaylist(playlist.id, video.id)
                                        }
                                    }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = inList,
                                    onCheckedChange = { checked ->
                                        inList = checked
                                        if (checked) {
                                            viewModel.addVideoToPlaylist(playlist.id, video.id)
                                        } else {
                                            viewModel.removeVideoFromPlaylist(playlist.id, video.id)
                                        }
                                    },
                                    colors = CheckboxDefaults.colors(checkedColor = Color.Red)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(playlist.name, color = Color.White, fontSize = 13.sp)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { showAddToPlaylistDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Red)
                ) {
                    Text("Listo")
                }
            },
            containerColor = MaterialTheme.colorScheme.surface
        )
    }
}

@Composable
fun CommentItem(comment: Comment, onDelete: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF272727), RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        val avatarChar = comment.username.firstOrNull()?.uppercase() ?: "U"
        val avatarColor = remember(comment.username) {
            val colors = listOf(Color(0xFFE53935), Color(0xFF1E88E5), Color(0xFF43A047), Color(0xFFFDD835), Color(0xFF8E24AA))
            colors[comment.username.length % colors.size]
        }
        Box(
            modifier = Modifier
                .size(30.dp)
                .background(avatarColor, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(avatarChar, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }

        Spacer(modifier = Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = comment.username,
                    color = Color(0xFFF1F1F1),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = getRelativeTime(comment.timestamp),
                    color = Color(0xFFAAAAAA),
                    fontSize = 10.sp
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = comment.content,
                color = Color(0xFFF1F1F1),
                fontSize = 12.sp,
                lineHeight = 16.sp
            )
        }

        IconButton(
            onClick = onDelete,
            modifier = Modifier.size(24.dp).testTag("delete_comment_button")
        ) {
            Icon(
                imageVector = Icons.Default.Delete,
                contentDescription = "Borrar comentario",
                tint = Color(0xFFAAAAAA),
                modifier = Modifier.size(15.dp)
            )
        }
    }
}

@Composable
fun VideoPlayerSection(
    video: Video,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val videoUrl = video.videoUrl
    var isSimulating by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(true) }
    var progress by remember { mutableFloatStateOf(0.15f) }
    var isMuted by remember { mutableStateOf(false) }
    val context = LocalContext.current

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(210.dp)
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        if (isSimulating || videoUrl.isBlank()) {
            // Elegant Simulated Player Canvas
            Box(modifier = Modifier.fillMaxSize()) {
                // Background visual overlay utilizing video thumbnail with opacity
                Image(
                    painter = painterResource(id = video.thumbnailResId),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                // Dark semi-transparent color mask
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.6f))
                )

                // Simulating scanning bar or loading graphic if playing
                if (isPlaying) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = Color(0xFFDC2626), strokeWidth = 2.dp, modifier = Modifier.size(36.dp))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Simulando Reproducción...", color = Color(0xFFF1F1F1), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.PauseCircle, contentDescription = null, tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(48.dp))
                    }
                }

                // Custom control widgets overlay
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFDC2626)),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = "MOCK PLAYER",
                                color = Color.White,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        IconButton(onClick = { isSimulating = false }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Default.Refresh, contentDescription = "Cambiar a real", tint = Color.White, modifier = Modifier.size(16.dp))
                        }
                    }

                    // Seeker Slider controls
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.Black.copy(alpha = 0.75f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { isPlaying = !isPlaying },
                            modifier = Modifier.size(24.dp).testTag("sim_player_play_pause")
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        Slider(
                            value = progress,
                            onValueChange = { progress = it },
                            modifier = Modifier.weight(1f).height(12.dp),
                            colors = SliderDefaults.colors(
                                thumbColor = Color(0xFFDC2626),
                                activeTrackColor = Color(0xFFDC2626),
                                inactiveTrackColor = Color.DarkGray
                            )
                        )

                        Spacer(modifier = Modifier.width(6.dp))

                        IconButton(
                            onClick = { isMuted = !isMuted },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = if (isMuted) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        } else {
            // Real Player utilizing Native Android VideoView
            var hasError by remember { mutableStateOf(false) }

            if (hasError) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxSize().padding(16.dp)
                ) {
                    Icon(Icons.Default.CloudOff, contentDescription = null, tint = Color(0xFFDC2626), modifier = Modifier.size(40.dp))
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Error de red o reproducción lenta", color = Color(0xFFF1F1F1), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(6.dp))
                    Button(
                        onClick = { isSimulating = true },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                        shape = RoundedCornerShape(4.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.height(30.dp)
                    ) {
                        Text("Usar Reproductor Local", fontSize = 10.sp)
                    }
                }
            } else {
                Box(modifier = Modifier.fillMaxSize()) {
                    AndroidView(
                        factory = { ctx ->
                            VideoView(ctx).apply {
                                setVideoURI(Uri.parse(videoUrl))
                                setOnPreparedListener { mp ->
                                    mp.isLooping = true
                                    start()
                                }
                                setOnErrorListener { _, _, _ ->
                                    hasError = true
                                    true
                                }
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )

                    // Minimal header overlay to return/close
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Button(
                            onClick = { isSimulating = true },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Black.copy(alpha = 0.5f)),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.height(26.dp)
                        ) {
                            Text("Simulador", fontSize = 9.sp, color = Color.White)
                        }
                    }
                }
            }
        }

        // Close/Minimize Floating button (Always present at top-left)
        IconButton(
            onClick = onClose,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp)
                .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                .size(32.dp)
                .testTag("close_player_overlay")
        ) {
            Icon(Icons.Default.ArrowBack, contentDescription = "Cerrar", tint = Color.White, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
fun UploadScreen(viewModel: VideoViewModel, onUploadSuccess: () -> Unit) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var videoUrl by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Otros") }
    var uploadStatus by remember { mutableStateOf("") } // "", "coding", "uploading", "done"
    var uploadProgress by remember { mutableFloatStateOf(0f) }
    val googleUser by viewModel.googleUser.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    // High fidelity preset thumbnails selection row
    val presetThumbnails = listOf(
        R.drawable.img_thumb_music_1783182826970 to "Música",
        R.drawable.img_thumb_tech_1783182837075 to "Tecnología",
        R.drawable.img_thumb_gaming_1783182849720 to "Videojuegos",
        R.drawable.img_thumb_cooking_1783182860838 to "Otros"
    )
    var selectedThumbResId by remember { mutableIntStateOf(R.drawable.img_thumb_music_1783182826970) }

    if (googleUser == null) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0F0F0F))
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.CloudUpload,
                contentDescription = null,
                tint = Color(0xFF4285F4),
                modifier = Modifier.size(80.dp)
            )
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = "Sube Videos a TubeLite",
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Conecta tu cuenta de Google para alojar tus videos de forma segura en tu propio almacenamiento de Google Drive.",
                color = Color.LightGray,
                fontSize = 13.sp,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                lineHeight = 20.sp
            )
            Spacer(modifier = Modifier.height(32.dp))
            Button(
                onClick = { viewModel.setShowGoogleLoginDialog(true) },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4285F4)),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("upload_screen_login_button"),
                contentPadding = PaddingValues(horizontal = 24.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.AccountCircle,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Iniciar Sesión con Google Accounts",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = Color.White
                    )
                }
            }
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0F0F0F))
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            if (uploadStatus.isNotEmpty()) {
            // Upload animation panel
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 48.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = if (uploadStatus == "done") Icons.Default.CheckCircle else Icons.Default.CloudUpload,
                    contentDescription = null,
                    tint = if (uploadStatus == "done") Color.Green else Color(0xFFDC2626),
                    modifier = Modifier.size(72.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = when (uploadStatus) {
                        "coding" -> "Transcodificando Video..."
                        "uploading" -> "Publicando en el Servidor de TubeLite..."
                        else -> "¡Publicado con Éxito!"
                    },
                    color = Color(0xFFF1F1F1),
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
                Spacer(modifier = Modifier.height(12.dp))
                LinearProgressIndicator(
                    progress = { uploadProgress },
                    color = Color(0xFFDC2626),
                    trackColor = Color.DarkGray,
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "${(uploadProgress * 100).toInt()}% completado",
                    color = Color(0xFFAAAAAA),
                    fontSize = 12.sp
                )
            }
        } else {
            // Standard Upload Form UI
            Text("Sube un nuevo video", color = Color(0xFFF1F1F1), fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(4.dp))
            Text("Completa la información para publicar en la comunidad.", color = Color(0xFFAAAAAA), fontSize = 11.sp)
            googleUser?.let { user ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp)
                        .background(Color(0xFF4285F4).copy(alpha = 0.08f), RoundedCornerShape(8.dp))
                        .border(1.dp, Color(0xFF4285F4).copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.CloudQueue,
                        contentDescription = null,
                        tint = Color(0xFF4285F4),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Alojando video en la cuenta de Google: ${user.email}",
                        color = Color(0xFF4285F4),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Título del Video (obligatorio)", color = Color(0xFFAAAAAA)) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color(0xFFF1F1F1),
                    unfocusedTextColor = Color(0xFFF1F1F1),
                    focusedBorderColor = Color(0xFFDC2626),
                    unfocusedBorderColor = Color.DarkGray,
                    focusedLabelColor = Color(0xFFDC2626),
                    unfocusedLabelColor = Color(0xFFAAAAAA)
                ),
                modifier = Modifier.fillMaxWidth().testTag("upload_title_input")
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Descripción del Video", color = Color(0xFFAAAAAA)) },
                maxLines = 4,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color(0xFFF1F1F1),
                    unfocusedTextColor = Color(0xFFF1F1F1),
                    focusedBorderColor = Color(0xFFDC2626),
                    unfocusedBorderColor = Color.DarkGray,
                    focusedLabelColor = Color(0xFFDC2626),
                    unfocusedLabelColor = Color(0xFFAAAAAA)
                ),
                modifier = Modifier.fillMaxWidth().testTag("upload_description_input")
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = videoUrl,
                onValueChange = { videoUrl = it },
                label = { Text("Enlace de Video MP4 (Opcional)", color = Color(0xFFAAAAAA)) },
                placeholder = { Text("Dejar vacío para simular reproducción", color = Color(0xFFAAAAAA)) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color(0xFFF1F1F1),
                    unfocusedTextColor = Color(0xFFF1F1F1),
                    focusedBorderColor = Color(0xFFDC2626),
                    unfocusedBorderColor = Color.DarkGray,
                    focusedLabelColor = Color(0xFFDC2626),
                    unfocusedLabelColor = Color(0xFFAAAAAA)
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Category Selection Row
            Text("Selecciona una Categoría:", color = Color(0xFFF1F1F1), fontSize = 12.sp, fontWeight = FontWeight.Bold)
            val categories = listOf("Música", "Tecnología", "Videojuegos", "Otros")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categories.forEach { cat ->
                    val isSelected = category == cat
                    Box(
                        modifier = Modifier
                            .background(
                                color = if (isSelected) Color(0xFFDC2626) else Color(0xFF272727),
                                shape = RoundedCornerShape(8.dp)
                            )
                            .clickable { category = cat }
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = cat,
                            color = Color(0xFFF1F1F1),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Choose Miniature Row
            Text("Elige una miniatura de portada:", color = Color(0xFFF1F1F1), fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                presetThumbnails.forEach { (resId, name) ->
                    val isSelected = selectedThumbResId == resId
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(80.dp)
                            .clickable { selectedThumbResId = resId }
                    ) {
                        Image(
                            painter = painterResource(id = resId),
                            contentDescription = name,
                            modifier = Modifier
                                .height(60.dp)
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .border(
                                    width = 2.dp,
                                    color = if (isSelected) Color(0xFFDC2626) else Color.Transparent,
                                    shape = RoundedCornerShape(6.dp)
                                ),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = name,
                            color = if (isSelected) Color(0xFFDC2626) else Color(0xFFAAAAAA),
                            fontSize = 10.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = {
                    if (title.isBlank()) return@Button
                    scope.launch {
                        // Phase 1: Transcoding
                        uploadStatus = "coding"
                        uploadProgress = 0f
                        while (uploadProgress < 1.0f) {
                            delay(100)
                            uploadProgress += 0.08f
                        }

                        // Phase 2: Uploading
                        uploadStatus = "uploading"
                        uploadProgress = 0f
                        while (uploadProgress < 1.0f) {
                            delay(100)
                            uploadProgress += 0.12f
                        }

                        // Phase 3: Done
                        uploadStatus = "done"
                        uploadProgress = 1.0f
                        delay(600)

                        // Insert Video and callback
                        viewModel.uploadVideo(
                            title = title,
                            description = description,
                            category = category,
                            videoUrl = videoUrl,
                            thumbnailResId = selectedThumbResId
                        )

                        // Reset form
                        title = ""
                        description = ""
                        videoUrl = ""
                        category = "Otros"
                        uploadStatus = ""
                        onUploadSuccess()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("submit_upload_button"),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                shape = RoundedCornerShape(10.dp),
                enabled = title.isNotBlank()
            ) {
                Text("Publicar Video", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
        }
    }
}
}

@Composable
fun PlaylistsScreen(viewModel: VideoViewModel) {
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    var showCreateDialog by remember { mutableStateOf(false) }
    var playlistName by remember { mutableStateOf("") }
    var playlistDesc by remember { mutableStateOf("") }
    var selectedPlaylist by remember { mutableStateOf<Playlist?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0F0F0F))
    ) {
        if (selectedPlaylist != null) {
            // Render detailed playlist videos view
            PlaylistDetailScreen(
                playlist = selectedPlaylist!!,
                viewModel = viewModel,
                onBack = { selectedPlaylist = null }
            )
        } else {
            // General Playlist List
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Mis Listas de Reproducción", color = Color(0xFFF1F1F1), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    IconButton(
                        onClick = { showCreateDialog = true },
                        modifier = Modifier
                            .background(Color(0xFFDC2626), RoundedCornerShape(8.dp))
                            .size(36.dp)
                            .testTag("create_playlist_fab")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Crear lista", tint = Color.White)
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))

                if (playlists.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Outlined.VideoLibrary, contentDescription = null, tint = Color(0xFFAAAAAA), modifier = Modifier.size(56.dp))
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("No tienes ninguna lista", color = Color(0xFFF1F1F1), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Crea una lista para guardar y agrupar tus videos favoritos.", color = Color(0xFFAAAAAA), fontSize = 11.sp)
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(playlists, key = { it.id }) { playlist ->
                            PlaylistItemCard(
                                playlist = playlist,
                                viewModel = viewModel,
                                onClick = { selectedPlaylist = playlist },
                                onDelete = { viewModel.deletePlaylist(playlist.id) }
                            )
                        }
                    }
                }
            }
        }

        // Create Playlist Dialog
        if (showCreateDialog) {
            AlertDialog(
                onDismissRequest = { showCreateDialog = false },
                title = { Text("Crear Lista de Reproducción", fontSize = 16.sp, color = Color(0xFFF1F1F1), fontWeight = FontWeight.Bold) },
                text = {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = playlistName,
                            onValueChange = { playlistName = it },
                            label = { Text("Nombre de la Lista", color = Color(0xFFAAAAAA)) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color(0xFFF1F1F1),
                                unfocusedTextColor = Color(0xFFF1F1F1),
                                focusedBorderColor = Color(0xFFDC2626),
                                unfocusedBorderColor = Color.DarkGray,
                                focusedLabelColor = Color(0xFFDC2626),
                                unfocusedLabelColor = Color(0xFFAAAAAA)
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("playlist_name_input")
                        )

                        OutlinedTextField(
                            value = playlistDesc,
                            onValueChange = { playlistDesc = it },
                            label = { Text("Descripción (Opcional)", color = Color(0xFFAAAAAA)) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color(0xFFF1F1F1),
                                unfocusedTextColor = Color(0xFFF1F1F1),
                                focusedBorderColor = Color(0xFFDC2626),
                                unfocusedBorderColor = Color.DarkGray,
                                focusedLabelColor = Color(0xFFDC2626),
                                unfocusedLabelColor = Color(0xFFAAAAAA)
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("playlist_desc_input")
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (playlistName.isNotBlank()) {
                                viewModel.createPlaylist(playlistName, playlistDesc)
                                playlistName = ""
                                playlistDesc = ""
                                showCreateDialog = false
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.testTag("submit_playlist_button")
                    ) {
                        Text("Crear", color = Color.White)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showCreateDialog = false }) {
                        Text("Cancelar", color = Color(0xFFAAAAAA))
                    }
                },
                containerColor = Color(0xFF272727)
            )
        }
    }
}

@Composable
fun PlaylistItemCard(
    playlist: Playlist,
    viewModel: VideoViewModel,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val videos by viewModel.getPlaylistVideos(playlist.id).collectAsStateWithLifecycle(initialValue = emptyList())

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .testTag("playlist_card_${playlist.id}"),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF272727)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(85.dp)
                    .background(Color(0xFF1C1C1E), RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                // If there are videos in the playlist, display first video thumbnail
                if (videos.isNotEmpty()) {
                    Image(
                        painter = painterResource(id = videos[0].thumbnailResId),
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp)),
                        contentScale = ContentScale.Crop
                    )
                    // Semi-transparent indicator overlay
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.4f))
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Default.VideoLibrary, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("${videos.size} videos", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = playlist.name,
                        color = Color(0xFFF1F1F1),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = playlist.description.ifBlank { "Sin descripción" },
                        color = Color(0xFFAAAAAA),
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(Icons.Default.Delete, contentDescription = "Borrar lista", tint = Color(0xFFAAAAAA), modifier = Modifier.size(15.dp))
                }
            }
        }
    }
}

@Composable
fun PlaylistDetailScreen(
    playlist: Playlist,
    viewModel: VideoViewModel,
    onBack: () -> Unit
) {
    val videos by viewModel.getPlaylistVideos(playlist.id).collectAsStateWithLifecycle(initialValue = emptyList())

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0F0F0F))
    ) {
        // Back Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp, horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("playlist_back_button")) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Atrás", tint = Color(0xFFF1F1F1))
            }
            Spacer(modifier = Modifier.width(6.dp))
            Column {
                Text(playlist.name, color = Color(0xFFF1F1F1), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text(playlist.description.ifBlank { "Lista de reproducción" }, color = Color(0xFFAAAAAA), fontSize = 11.sp)
            }
        }
        HorizontalDivider(color = Color.White.copy(alpha = 0.08f), thickness = 1.dp)

        if (videos.isEmpty()) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Default.FolderOpen, contentDescription = null, tint = Color(0xFFAAAAAA), modifier = Modifier.size(48.dp))
                Spacer(modifier = Modifier.height(12.dp))
                Text("Esta lista está vacía", color = Color(0xFFF1F1F1), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Spacer(modifier = Modifier.height(4.dp))
                Text("Sálvate videos dándoles click a 'Guardar' en el reproductor.", color = Color(0xFFAAAAAA), fontSize = 11.sp, modifier = Modifier.padding(horizontal = 24.dp))
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(top = 8.dp, bottom = 16.dp)
            ) {
                items(videos) { video ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.playVideo(video) }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(id = video.thumbnailResId),
                            contentDescription = video.title,
                            modifier = Modifier
                                .width(110.dp)
                                .height(65.dp)
                                .clip(RoundedCornerShape(6.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = video.title,
                                color = Color(0xFFF1F1F1),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${video.uploader} • ${video.duration}",
                                color = Color(0xFFAAAAAA),
                                fontSize = 11.sp
                            )
                        }

                        IconButton(
                            onClick = { viewModel.removeVideoFromPlaylist(playlist.id, video.id) }
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Quitar de la lista", tint = Color(0xFFAAAAAA), modifier = Modifier.size(16.dp))
                        }
                    }
                    HorizontalDivider(color = Color.White.copy(alpha = 0.05f), thickness = 0.8.dp, modifier = Modifier.padding(horizontal = 16.dp))
                }
            }
        }
    }
}

// Helpers for formatted values
private fun formatViews(views: Int): String {
    return when {
        views >= 1_000_000 -> String.format(Locale.getDefault(), "%.1f M", views / 1_000_000.0)
        views >= 1_000 -> String.format(Locale.getDefault(), "%.1f K", views / 1_000.0)
        else -> views.toString()
    }
}

private fun getRelativeTime(timestamp: Long): String {
    val diff = System.currentTimeMillis() - timestamp
    return when {
        diff < 60_000 -> "Hace un momento"
        diff < 3600_000 -> "Hace ${diff / 60_000} minutos"
        diff < 86400_000 -> "Hace ${diff / 3600_000} horas"
        else -> "Hace ${diff / 86400_000} días"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoogleAccountDialog(
    viewModel: VideoViewModel,
    onDismiss: () -> Unit
) {
    val googleUser by viewModel.googleUser.collectAsStateWithLifecycle()
    var currentFlowStep by remember { mutableStateOf("PROMO") } // PROMO, REDIRECTING, CHOOSE_ACCOUNT, ENTER_EMAIL, ENTER_NAME, SIGNING_IN, SUCCESS
    
    // Form inputs
    var emailInput by remember { mutableStateOf("") }
    var nameInput by remember { mutableStateOf("") }
    var emailError by remember { mutableStateOf(false) }
    var nameError by remember { mutableStateOf(false) }
    
    val coroutineScope = rememberCoroutineScope()
    
    // Redirecting auto-transition
    if (currentFlowStep == "REDIRECTING") {
        LaunchedEffect(Unit) {
            delay(1500)
            currentFlowStep = "CHOOSE_ACCOUNT"
        }
    }

    // Success auto-dismiss
    if (currentFlowStep == "SUCCESS") {
        LaunchedEffect(Unit) {
            delay(1500)
            onDismiss()
        }
    }
    
    val isLightWebTheme = googleUser == null && currentFlowStep in listOf("REDIRECTING", "CHOOSE_ACCOUNT", "ENTER_EMAIL", "ENTER_NAME", "SIGNING_IN", "SUCCESS")

    AlertDialog(
        onDismissRequest = {
            if (currentFlowStep != "REDIRECTING" && currentFlowStep != "SIGNING_IN" && currentFlowStep != "SUCCESS") {
                onDismiss()
            }
        },
        title = {
            if (googleUser != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(bottom = 8.dp)) {
                        Text("G", color = Color(0xFF4285F4), fontWeight = FontWeight.Bold, fontSize = 20.sp)
                        Text("o", color = Color(0xFFEA4335), fontWeight = FontWeight.Bold, fontSize = 20.sp)
                        Text("o", color = Color(0xFFFBBC05), fontWeight = FontWeight.Bold, fontSize = 20.sp)
                        Text("g", color = Color(0xFF4285F4), fontWeight = FontWeight.Bold, fontSize = 20.sp)
                        Text("l", color = Color(0xFF34A853), fontWeight = FontWeight.Bold, fontSize = 20.sp)
                        Text("e", color = Color(0xFFEA4335), fontWeight = FontWeight.Bold, fontSize = 20.sp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Account", color = Color(0xFFAAAAAA), fontSize = 18.sp, fontWeight = FontWeight.Normal)
                    }
                }
            } else if (isLightWebTheme) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFF1F3F4)),
                    shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 0.dp, bottomEnd = 0.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = "Seguro",
                                tint = Color(0xFF137333),
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "accounts.google.com",
                                color = Color(0xFF3C4043),
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Recargar",
                                tint = Color(0xFF5F6368),
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Cerrar",
                                tint = Color(0xFF5F6368),
                                modifier = Modifier
                                    .size(14.dp)
                                    .clickable { onDismiss() }
                            )
                        }
                    }
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(bottom = 8.dp)) {
                        Text("G", color = Color(0xFF4285F4), fontWeight = FontWeight.Bold, fontSize = 20.sp)
                        Text("o", color = Color(0xFFEA4335), fontWeight = FontWeight.Bold, fontSize = 20.sp)
                        Text("o", color = Color(0xFFFBBC05), fontWeight = FontWeight.Bold, fontSize = 20.sp)
                        Text("g", color = Color(0xFF4285F4), fontWeight = FontWeight.Bold, fontSize = 20.sp)
                        Text("l", color = Color(0xFF34A853), fontWeight = FontWeight.Bold, fontSize = 20.sp)
                        Text("e", color = Color(0xFFEA4335), fontWeight = FontWeight.Bold, fontSize = 20.sp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Hosting", color = Color(0xFFAAAAAA), fontSize = 18.sp, fontWeight = FontWeight.Normal)
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                googleUser?.let { user ->
                    val avatarColor = Color(0xFF1E88E5)
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .background(avatarColor, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = user.name.firstOrNull()?.uppercase() ?: "U",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 28.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = user.name,
                        color = Color(0xFFF1F1F1),
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                    Text(
                        text = user.email,
                        color = Color(0xFFAAAAAA),
                        fontSize = 12.sp
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF1F1F1F)),
                        shape = RoundedCornerShape(12.dp),
                        border = CardDefaults.outlinedCardBorder()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.CloudQueue,
                                    contentDescription = null,
                                    tint = Color(0xFF4285F4),
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Almacenamiento del Canal (Drive)",
                                    color = Color(0xFFF1F1F1),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))

                            val usedGB = String.format(Locale.US, "%.2f", user.driveUsedBytes.toDouble() / (1024 * 1024 * 1024))
                            val totalGB = String.format(Locale.US, "%.1f", user.driveTotalBytes.toDouble() / (1024 * 1024 * 1024))
                            val percentage = user.driveUsedBytes.toFloat() / user.driveTotalBytes.toFloat()

                            LinearProgressIndicator(
                                progress = { percentage },
                                color = Color(0xFF4285F4),
                                trackColor = Color(0xFF333333),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "$usedGB GB de $totalGB GB utilizados",
                                    color = Color(0xFFAAAAAA),
                                    fontSize = 10.sp
                                )
                                Text(
                                    text = "${(percentage * 100).toInt()}%",
                                    color = Color(0xFFAAAAAA),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Tus videos se alojan y respaldan directamente en tu cuenta de Google para garantizar máxima velocidad.",
                                color = Color(0xFFAAAAAA),
                                fontSize = 10.sp,
                                lineHeight = 14.sp
                            )
                        }
                    }
                } ?: run {
                    when (currentFlowStep) {
                        "PROMO" -> {
                            Icon(
                                imageVector = Icons.Outlined.CloudOff,
                                contentDescription = null,
                                tint = Color(0xFFDC2626),
                                modifier = Modifier.size(56.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Hosting de Google Desconectado",
                                color = Color(0xFFF1F1F1),
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Inicia sesión con tu cuenta de Google para respaldar tus videos subidos en la nube y usar tu avatar al comentar.",
                                color = Color(0xFFAAAAAA),
                                fontSize = 11.sp,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                lineHeight = 15.sp
                            )

                            Spacer(modifier = Modifier.height(20.dp))

                            Button(
                                onClick = { currentFlowStep = "REDIRECTING" },
                                colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color.LightGray.copy(alpha = 0.2f)),
                                shape = RoundedCornerShape(24.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                                    .testTag("google_login_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Text("G", color = Color(0xFF4285F4), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Text("o", color = Color(0xFFEA4335), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Text("o", color = Color(0xFFFBBC05), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Text("g", color = Color(0xFF4285F4), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Text("l", color = Color(0xFF34A853), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Text("e", color = Color(0xFFEA4335), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        "Iniciar sesión con Google",
                                        color = Color.Black,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                        
                        "REDIRECTING" -> {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 24.dp)
                            ) {
                                CircularProgressIndicator(color = Color(0xFF1A73E8), modifier = Modifier.size(44.dp))
                                Spacer(modifier = Modifier.height(20.dp))
                                Text(
                                    "Redirigiendo de forma segura a Google Accounts...",
                                    color = Color(0xFF3C4043),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    "accounts.google.com",
                                    color = Color(0xFF1A73E8),
                                    fontSize = 11.sp
                                )
                            }
                        }
                        
                        "CHOOSE_ACCOUNT" -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp)
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("G", color = Color(0xFF4285F4), fontWeight = FontWeight.Bold, fontSize = 20.sp)
                                    Text("o", color = Color(0xFFEA4335), fontWeight = FontWeight.Bold, fontSize = 20.sp)
                                    Text("o", color = Color(0xFFFBBC05), fontWeight = FontWeight.Bold, fontSize = 20.sp)
                                    Text("g", color = Color(0xFF4285F4), fontWeight = FontWeight.Bold, fontSize = 20.sp)
                                    Text("l", color = Color(0xFF34A853), fontWeight = FontWeight.Bold, fontSize = 20.sp)
                                    Text("e", color = Color(0xFFEA4335), fontWeight = FontWeight.Bold, fontSize = 20.sp)
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "Elegir una cuenta",
                                    color = Color(0xFF202124),
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.align(Alignment.CenterHorizontally)
                                )
                                Text(
                                    text = "para ir a VideoApp Community",
                                    color = Color(0xFF5F6368),
                                    fontSize = 12.sp,
                                    modifier = Modifier
                                        .align(Alignment.CenterHorizontally)
                                        .padding(bottom = 16.dp)
                                )

                                val accounts = listOf(
                                    Pair("Felipe Arduino", "feli345arduino@gmail.com"),
                                    Pair("Canal Tech Pro", "canaltechpro@gmail.com"),
                                    Pair("Estudiante Google", "estudiante.g@gmail.com")
                                )

                                accounts.forEach { (name, email) ->
                                    val initLetter = name.firstOrNull()?.uppercase() ?: "G"
                                    val randomColor = when(initLetter) {
                                        "F" -> Color(0xFF1E88E5)
                                        "C" -> Color(0xFF8E24AA)
                                        else -> Color(0xFF43A047)
                                    }
                                    
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                coroutineScope.launch {
                                                    currentFlowStep = "SIGNING_IN"
                                                    delay(1200)
                                                    viewModel.loginWithGoogle(email, name)
                                                    currentFlowStep = "SUCCESS"
                                                }
                                            }
                                            .padding(vertical = 12.dp, horizontal = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .background(randomColor, CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(initLetter, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Text(name, color = Color(0xFF3C4043), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                            Text(email, color = Color(0xFF5F6368), fontSize = 11.sp)
                                        }
                                    }
                                    HorizontalDivider(color = Color.LightGray.copy(alpha = 0.5f))
                                }

                                // Use another account
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            currentFlowStep = "ENTER_EMAIL"
                                        }
                                        .padding(vertical = 14.dp, horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PersonAdd,
                                        contentDescription = null,
                                        tint = Color(0xFF1A73E8),
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Spacer(modifier = Modifier.width(18.dp))
                                    Text(
                                        "Usar otra cuenta",
                                        color = Color(0xFF1A73E8),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = "Para continuar, Google compartirá tu nombre, correo electrónico y foto de perfil con VideoApp Community.",
                                    color = Color(0xFF5F6368),
                                    fontSize = 10.sp,
                                    lineHeight = 14.sp
                                )
                            }
                        }
                        
                        "ENTER_EMAIL" -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp)
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("G", color = Color(0xFF4285F4), fontWeight = FontWeight.Bold, fontSize = 20.sp)
                                    Text("o", color = Color(0xFFEA4335), fontWeight = FontWeight.Bold, fontSize = 20.sp)
                                    Text("o", color = Color(0xFFFBBC05), fontWeight = FontWeight.Bold, fontSize = 20.sp)
                                    Text("g", color = Color(0xFF4285F4), fontWeight = FontWeight.Bold, fontSize = 20.sp)
                                    Text("l", color = Color(0xFF34A853), fontWeight = FontWeight.Bold, fontSize = 20.sp)
                                    Text("e", color = Color(0xFFEA4335), fontWeight = FontWeight.Bold, fontSize = 20.sp)
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "Iniciar sesión",
                                    color = Color(0xFF202124),
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.align(Alignment.CenterHorizontally)
                                )
                                Text(
                                    text = "Usa tu cuenta de Google",
                                    color = Color(0xFF5F6368),
                                    fontSize = 12.sp,
                                    modifier = Modifier
                                        .align(Alignment.CenterHorizontally)
                                        .padding(bottom = 20.dp)
                                )

                                OutlinedTextField(
                                    value = emailInput,
                                    onValueChange = {
                                        emailInput = it
                                        emailError = false
                                    },
                                    label = { Text("Correo electrónico o teléfono") },
                                    isError = emailError,
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = Color.Black,
                                        unfocusedTextColor = Color.Black,
                                        focusedContainerColor = Color.White,
                                        unfocusedContainerColor = Color.White,
                                        focusedBorderColor = Color(0xFF1A73E8),
                                        unfocusedBorderColor = Color.LightGray,
                                        focusedLabelColor = Color(0xFF1A73E8),
                                        unfocusedLabelColor = Color.Gray,
                                        cursorColor = Color(0xFF1A73E8)
                                    ),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth().testTag("google_email_input")
                                )
                                
                                if (emailError) {
                                    Text(
                                        text = "Introduce un correo electrónico válido",
                                        color = Color(0xFFD93025),
                                        fontSize = 11.sp,
                                        modifier = Modifier.padding(top = 4.dp, start = 4.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.height(28.dp))

                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TextButton(
                                        onClick = { currentFlowStep = "CHOOSE_ACCOUNT" }
                                    ) {
                                        Text("Atrás", color = Color(0xFF1A73E8), fontWeight = FontWeight.Bold)
                                    }
                                    
                                    Button(
                                        onClick = {
                                            if (emailInput.isBlank() || !emailInput.contains("@")) {
                                                emailError = true
                                            } else {
                                                currentFlowStep = "ENTER_NAME"
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1A73E8)),
                                        shape = RoundedCornerShape(4.dp)
                                    ) {
                                        Text("Siguiente", color = Color.White, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                        
                        "ENTER_NAME" -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp)
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("G", color = Color(0xFF4285F4), fontWeight = FontWeight.Bold, fontSize = 20.sp)
                                    Text("o", color = Color(0xFFEA4335), fontWeight = FontWeight.Bold, fontSize = 20.sp)
                                    Text("o", color = Color(0xFFFBBC05), fontWeight = FontWeight.Bold, fontSize = 20.sp)
                                    Text("g", color = Color(0xFF4285F4), fontWeight = FontWeight.Bold, fontSize = 20.sp)
                                    Text("l", color = Color(0xFF34A853), fontWeight = FontWeight.Bold, fontSize = 20.sp)
                                    Text("e", color = Color(0xFFEA4335), fontWeight = FontWeight.Bold, fontSize = 20.sp)
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                
                                Row(
                                    modifier = Modifier
                                        .align(Alignment.CenterHorizontally)
                                        .background(Color.LightGray.copy(alpha = 0.2f), CircleShape)
                                        .border(1.dp, Color.LightGray.copy(alpha = 0.5f), CircleShape)
                                        .padding(horizontal = 12.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Person, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(emailInput, color = Color(0xFF3C4043), fontSize = 11.sp, fontWeight = FontWeight.Medium)
                                }
                                
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "Te damos la bienvenida",
                                    color = Color(0xFF202124),
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.align(Alignment.CenterHorizontally)
                                )
                                Text(
                                    text = "Introduce tu nombre completo o nombre de canal para tus publicaciones",
                                    color = Color(0xFF5F6368),
                                    fontSize = 11.sp,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    modifier = Modifier
                                        .align(Alignment.CenterHorizontally)
                                        .padding(bottom = 20.dp)
                                )

                                OutlinedTextField(
                                    value = nameInput,
                                    onValueChange = {
                                        nameInput = it
                                        nameError = false
                                    },
                                    label = { Text("Nombre o Canal") },
                                    isError = nameError,
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = Color.Black,
                                        unfocusedTextColor = Color.Black,
                                        focusedContainerColor = Color.White,
                                        unfocusedContainerColor = Color.White,
                                        focusedBorderColor = Color(0xFF1A73E8),
                                        unfocusedBorderColor = Color.LightGray,
                                        focusedLabelColor = Color(0xFF1A73E8),
                                        unfocusedLabelColor = Color.Gray,
                                        cursorColor = Color(0xFF1A73E8)
                                    ),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth().testTag("google_name_input")
                                )
                                
                                if (nameError) {
                                    Text(
                                        text = "El nombre no puede estar vacío",
                                        color = Color(0xFFD93025),
                                        fontSize = 11.sp,
                                        modifier = Modifier.padding(top = 4.dp, start = 4.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.height(28.dp))

                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TextButton(
                                        onClick = { currentFlowStep = "ENTER_EMAIL" }
                                    ) {
                                        Text("Atrás", color = Color(0xFF1A73E8), fontWeight = FontWeight.Bold)
                                    }
                                    
                                    Button(
                                        onClick = {
                                            if (nameInput.isBlank()) {
                                                nameError = true
                                            } else {
                                                coroutineScope.launch {
                                                    currentFlowStep = "SIGNING_IN"
                                                    delay(1500)
                                                    viewModel.loginWithGoogle(emailInput, nameInput)
                                                    currentFlowStep = "SUCCESS"
                                                }
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1A73E8)),
                                        shape = RoundedCornerShape(4.dp)
                                    ) {
                                        Text("Siguiente", color = Color.White, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                        
                        "SIGNING_IN" -> {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 24.dp)
                            ) {
                                CircularProgressIndicator(color = Color(0xFF1A73E8), modifier = Modifier.size(44.dp))
                                Spacer(modifier = Modifier.height(20.dp))
                                Text(
                                    "Iniciando sesión de forma segura...",
                                    color = Color(0xFF3C4043),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    "Sincronizando almacenamiento en Drive...",
                                    color = Color(0xFF5F6368),
                                    fontSize = 11.sp,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                        }
                        
                        "SUCCESS" -> {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = Color(0xFF137333),
                                    modifier = Modifier.size(56.dp)
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    "Sesión iniciada correctamente",
                                    color = Color(0xFF137333),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (googleUser != null) {
                Button(
                    onClick = {
                        viewModel.logout()
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.testTag("google_logout_button")
                ) {
                    Text("Cerrar sesión", color = Color.Black)
                }
            } else {
                if (currentFlowStep == "PROMO") {
                    TextButton(onClick = onDismiss) {
                        Text("Cerrar", color = Color(0xFFAAAAAA))
                    }
                }
            }
        },
        dismissButton = {
            if (googleUser != null) {
                TextButton(onClick = onDismiss) {
                    Text("Cerrar", color = Color(0xFFAAAAAA))
                }
            }
        },
        containerColor = if (isLightWebTheme) Color.White else Color(0xFF272727)
    )
}

