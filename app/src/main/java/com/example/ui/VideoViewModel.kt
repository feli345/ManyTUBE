package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.Comment
import com.example.data.Playlist
import com.example.data.Video
import com.example.data.VideoRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class VideoViewModel(application: Application) : AndroidViewModel(application) {
    private val database = AppDatabase.getDatabase(application)
    private val repository = VideoRepository(
        database.videoDao(),
        database.commentDao(),
        database.playlistDao()
    )

    // Filters
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow("Todos")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    // YouTube Algorithm user preference tracking state
    private val _watchedVideoIds = MutableStateFlow<Set<Int>>(emptySet())
    val watchedVideoIds: StateFlow<Set<Int>> = _watchedVideoIds.asStateFlow()

    private val _likedVideoIds = MutableStateFlow<Set<Int>>(emptySet())
    val likedVideoIds: StateFlow<Set<Int>> = _likedVideoIds.asStateFlow()

    private val _dislikedVideoIds = MutableStateFlow<Set<Int>>(emptySet())
    val dislikedVideoIds: StateFlow<Set<Int>> = _dislikedVideoIds.asStateFlow()

    private val _categoryViews = MutableStateFlow<Map<String, Int>>(emptyMap())
    val categoryViews: StateFlow<Map<String, Int>> = _categoryViews.asStateFlow()

    private val _uploaderViews = MutableStateFlow<Map<String, Int>>(emptyMap())
    val uploaderViews: StateFlow<Map<String, Int>> = _uploaderViews.asStateFlow()

    // Global Google Accounts modal control state
    private val _showGoogleLoginDialog = MutableStateFlow(false)
    val showGoogleLoginDialog: StateFlow<Boolean> = _showGoogleLoginDialog.asStateFlow()

    // Dynamic Video Feed Filtering with YouTube Recommendation Algorithm Sorting
    val videos: StateFlow<List<Video>> = combine(
        repository.allVideos,
        _searchQuery,
        _selectedCategory,
        combine(_likedVideoIds, _watchedVideoIds, _categoryViews, _uploaderViews) { l, w, c, u ->
            UserPreferences(l, w, c, u)
        }
    ) { videoList, query, category, prefs ->
        val filtered = videoList.filter { video ->
            val matchesQuery = video.title.contains(query, ignoreCase = true) ||
                    video.description.contains(query, ignoreCase = true) ||
                    video.uploader.contains(query, ignoreCase = true)
            val matchesCategory = category == "Todos" || category == "✨ Para Ti" || video.category.equals(category, ignoreCase = true)
            matchesQuery && matchesCategory
        }

        if (category == "✨ Para Ti") {
            filtered.sortedByDescending { video ->
                calculateRecommendationScore(video, prefs.liked, prefs.watched, prefs.catViews, prefs.upViews)
            }
        } else {
            filtered
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Playlists Flow
    val playlists: StateFlow<List<Playlist>> = repository.allPlaylists.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Current Playing Video
    private val _currentVideoId = MutableStateFlow<Int?>(null)
    val currentVideo: StateFlow<Video?> = _currentVideoId
        .flatMapLatest { id ->
            if (id == null) flowOf(null)
            else repository.getVideoById(id)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    // Current Video Comments
    val currentComments: StateFlow<List<Comment>> = _currentVideoId
        .flatMapLatest { id ->
            if (id == null) flowOf(emptyList())
            else repository.getCommentsForVideo(id)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    init {
        viewModelScope.launch {
            repository.seedDatabaseIfEmpty()
        }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectCategory(category: String) {
        _selectedCategory.value = category
    }

    fun setShowGoogleLoginDialog(show: Boolean) {
        _showGoogleLoginDialog.value = show
    }

    fun playVideo(video: Video) {
        _currentVideoId.value = video.id
        viewModelScope.launch {
            repository.incrementViews(video.id)
        }
        // Update YouTube recommendation parameters in real-time
        _watchedVideoIds.value = _watchedVideoIds.value + video.id
        
        val cat = video.category
        val currentCatViews = _categoryViews.value.getOrDefault(cat, 0)
        _categoryViews.value = _categoryViews.value + (cat to (currentCatViews + 1))
        
        val up = video.uploader
        val currentUpViews = _uploaderViews.value.getOrDefault(up, 0)
        _uploaderViews.value = _uploaderViews.value + (up to (currentUpViews + 1))
    }

    fun toggleLike(videoId: Int) {
        if (_likedVideoIds.value.contains(videoId)) {
            _likedVideoIds.value = _likedVideoIds.value - videoId
        } else {
            _likedVideoIds.value = _likedVideoIds.value + videoId
            _dislikedVideoIds.value = _dislikedVideoIds.value - videoId
            
            // Boost preference for the liked category and uploader
            viewModelScope.launch {
                videos.value.find { it.id == videoId }?.let { video ->
                    val cat = video.category
                    _categoryViews.value = _categoryViews.value + (cat to (_categoryViews.value.getOrDefault(cat, 0) + 3))
                    val up = video.uploader
                    _uploaderViews.value = _uploaderViews.value + (up to (_uploaderViews.value.getOrDefault(up, 0) + 4))
                }
            }
        }
    }

    fun toggleDislike(videoId: Int) {
        if (_dislikedVideoIds.value.contains(videoId)) {
            _dislikedVideoIds.value = _dislikedVideoIds.value - videoId
        } else {
            _dislikedVideoIds.value = _dislikedVideoIds.value + videoId
            _likedVideoIds.value = _likedVideoIds.value - videoId
            
            // Penalize slightly so it's recommended less
            viewModelScope.launch {
                videos.value.find { it.id == videoId }?.let { video ->
                    val cat = video.category
                    _categoryViews.value = _categoryViews.value + (cat to (_categoryViews.value.getOrDefault(cat, 0) - 2).coerceAtLeast(0))
                }
            }
        }
    }

    fun calculateRecommendationScore(
        video: Video,
        liked: Set<Int>,
        watched: Set<Int>,
        catViews: Map<String, Int>,
        upViews: Map<String, Int>
    ): Double {
        var score = 100.0 // Base scoring starting point
        
        // 1. Popularity Signal (logarithmic views boost to prevent infinite spamming of small videos, but giving them a baseline chance)
        score += kotlin.math.ln(video.views.toDouble() + 1.0) * 15.0
        
        // 2. Category Interaction Affinity Signal
        val categoryCount = catViews.getOrDefault(video.category, 0)
        score += categoryCount * 60.0
        
        // 3. Channel / Uploader Interaction Affinity Signal
        val uploaderCount = upViews.getOrDefault(video.uploader, 0)
        score += uploaderCount * 80.0
        
        // 4. Strong Positive Interaction Signal (Liked Videos)
        if (liked.contains(video.id)) {
            score += 250.0
        }
        
        // 5. Watch Recency and Content Freshness Signals
        if (watched.contains(video.id)) {
            score -= 50.0 // Penalty to promote exploration of unseen content
        } else {
            score += 35.0 // Discovery boost for fresh recommended content
        }
        
        // 6. Recency Signal (New video published in the last 24 hours gets a boost)
        val hoursSinceUpload = (System.currentTimeMillis() - video.uploadTime) / (1000 * 60 * 60)
        if (hoursSinceUpload < 24) {
            score += (24 - hoursSinceUpload) * 2.5
        }
        
        return score
    }

    fun getRecommendationReason(video: Video): String {
        val isLiked = _likedVideoIds.value.contains(video.id)
        val catViews = _categoryViews.value.getOrDefault(video.category, 0)
        val upViews = _uploaderViews.value.getOrDefault(video.uploader, 0)
        val isWatched = _watchedVideoIds.value.contains(video.id)
        
        return when {
            isLiked -> "Te gustó este video"
            upViews > 1 -> "De tu creador preferido: ${video.uploader}"
            catViews > 1 -> "Recomendado por tu interés en ${video.category}"
            !isWatched && video.views > 70000 -> "Tendencia popular"
            !isWatched -> "Nuevo recomendado para ti"
            else -> "Volver a ver"
        }
    }

    fun stopVideo() {
        _currentVideoId.value = null
    }

    fun addComment(videoId: Int, username: String, content: String) {
        if (content.isBlank()) return
        viewModelScope.launch {
            repository.insertComment(
                Comment(
                    videoId = videoId,
                    username = username.ifBlank { "Usuario Anónimo" },
                    content = content
                )
            )
            // Also boost interest in the category of this video when a user comments!
            videos.value.find { it.id == videoId }?.let { video ->
                val cat = video.category
                _categoryViews.value = _categoryViews.value + (cat to (_categoryViews.value.getOrDefault(cat, 0) + 2))
            }
        }
    }

    fun deleteComment(commentId: Int) {
        viewModelScope.launch {
            repository.deleteComment(commentId)
        }
    }

    fun createPlaylist(name: String, description: String, onComplete: (Int) -> Unit = {}) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val id = repository.insertPlaylist(
                Playlist(
                    name = name,
                    description = description
                )
            )
            onComplete(id.toInt())
        }
    }

    fun deletePlaylist(playlistId: Int) {
        viewModelScope.launch {
            repository.deletePlaylist(playlistId)
        }
    }

    fun addVideoToPlaylist(playlistId: Int, videoId: Int) {
        viewModelScope.launch {
            repository.addVideoToPlaylist(playlistId, videoId)
        }
    }

    private val _googleUser = MutableStateFlow<GoogleUser?>(null)
    val googleUser: StateFlow<GoogleUser?> = _googleUser.asStateFlow()

    fun loginWithGoogle(email: String, name: String) {
        _googleUser.value = GoogleUser(
            name = name,
            email = email,
            driveUsedBytes = (5L..11L).random() * 1024 * 1024 * 1024 + (100L..900L).random() * 1024 * 1024
        )
    }

    fun logout() {
        _googleUser.value = null
    }

    fun simulateVideoUploadStorageIncrease() {
        _googleUser.value?.let { user ->
            // Increase by around 45MB
            val newUsed = (user.driveUsedBytes + 45L * 1024 * 1024).coerceAtMost(user.driveTotalBytes)
            _googleUser.value = user.copy(driveUsedBytes = newUsed)
        }
    }

    fun removeVideoFromPlaylist(playlistId: Int, videoId: Int) {
        viewModelScope.launch {
            repository.removeVideoFromPlaylist(playlistId, videoId)
        }
    }

    fun getPlaylistVideos(playlistId: Int): Flow<List<Video>> {
        return repository.getVideosForPlaylist(playlistId)
    }

    fun uploadVideo(title: String, description: String, category: String, videoUrl: String, thumbnailResId: Int) {
        val uploaderName = _googleUser.value?.name ?: "Mi Canal"
        viewModelScope.launch {
            repository.insertVideo(
                Video(
                    title = title,
                    description = description,
                    videoUrl = videoUrl.ifBlank { "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4" },
                    thumbnailResId = thumbnailResId,
                    duration = "03:15",
                    uploader = uploaderName,
                    isCustom = true,
                    category = category
                )
            )
            simulateVideoUploadStorageIncrease()
        }
    }
}

data class GoogleUser(
    val name: String,
    val email: String,
    val driveUsedBytes: Long = 12L * 1024 * 1024 * 1024 + 400L * 1024 * 1024, // 12.4 GB default
    val driveTotalBytes: Long = 15L * 1024 * 1024 * 1024 // 15 GB default
)

data class UserPreferences(
    val liked: Set<Int>,
    val watched: Set<Int>,
    val catViews: Map<String, Int>,
    val upViews: Map<String, Int>
)

