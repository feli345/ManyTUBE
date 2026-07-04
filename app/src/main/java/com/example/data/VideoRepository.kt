package com.example.data

import com.example.R
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class VideoRepository(
    private val videoDao: VideoDao,
    private val commentDao: CommentDao,
    private val playlistDao: PlaylistDao
) {
    val allVideos: Flow<List<Video>> = videoDao.getAllVideos()
    val allPlaylists: Flow<List<Playlist>> = playlistDao.getAllPlaylists()

    fun getVideoById(id: Int): Flow<Video?> = videoDao.getVideoById(id)

    suspend fun insertVideo(video: Video): Long = withContext(Dispatchers.IO) {
        videoDao.insertVideo(video)
    }

    suspend fun incrementViews(id: Int) = withContext(Dispatchers.IO) {
        videoDao.incrementViews(id)
    }

    suspend fun deleteVideo(id: Int) = withContext(Dispatchers.IO) {
        videoDao.deleteVideoById(id)
    }

    fun getCommentsForVideo(videoId: Int): Flow<List<Comment>> = commentDao.getCommentsForVideo(videoId)

    suspend fun insertComment(comment: Comment) = withContext(Dispatchers.IO) {
        commentDao.insertComment(comment)
    }

    suspend fun deleteComment(commentId: Int) = withContext(Dispatchers.IO) {
        commentDao.deleteCommentById(commentId)
    }

    fun getPlaylistById(id: Int): Flow<Playlist?> = playlistDao.getPlaylistById(id)

    suspend fun insertPlaylist(playlist: Playlist): Long = withContext(Dispatchers.IO) {
        playlistDao.insertPlaylist(playlist)
    }

    suspend fun deletePlaylist(id: Int) = withContext(Dispatchers.IO) {
        playlistDao.deletePlaylistById(id)
    }

    suspend fun addVideoToPlaylist(playlistId: Int, videoId: Int) = withContext(Dispatchers.IO) {
        playlistDao.addVideoToPlaylist(PlaylistVideoCrossRef(playlistId, videoId))
    }

    suspend fun removeVideoFromPlaylist(playlistId: Int, videoId: Int) = withContext(Dispatchers.IO) {
        playlistDao.removeVideoFromPlaylist(playlistId, videoId)
    }

    fun getVideosForPlaylist(playlistId: Int): Flow<List<Video>> = playlistDao.getVideosForPlaylist(playlistId)

    suspend fun seedDatabaseIfEmpty() = withContext(Dispatchers.IO) {
        if (videoDao.getVideoCount() == 0) {
            val preloadedVideos = listOf(
                Video(
                    title = "Lo-Fi Beats 🎧 Música para Estudiar y Relajarse",
                    description = "Sumérgete en este directo de ritmos lo-fi relajantes ideales para estudiar, concentrarte o simplemente descansar después de un largo día.",
                    videoUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4",
                    thumbnailResId = R.drawable.img_thumb_music_1783182826970,
                    duration = "10:00",
                    uploader = "Estudio Lofi",
                    views = 125430,
                    category = "Música",
                    isCustom = false
                ),
                Video(
                    title = "Revisión del Futuro: Gadgets Tecnológicos",
                    description = "Analizamos los gadgets de escritorio que definirán la productividad este año. Un repaso detallado de la tecnología que de verdad necesitas en tu día a día.",
                    videoUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ElephantsDream.mp4",
                    thumbnailResId = R.drawable.img_thumb_tech_1783182837075,
                    duration = "08:15",
                    uploader = "TecnoMente",
                    views = 45200,
                    category = "Tecnología",
                    isCustom = false
                ),
                Video(
                    title = "La Evolución del Gaming: Análisis de Controles",
                    description = "Comparamos la ergonomía, latencia y respuesta táctil de los mandos más populares para juegos competitivos. ¿Cuál es el verdadero ganador?",
                    videoUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4",
                    thumbnailResId = R.drawable.img_thumb_gaming_1783182849720,
                    duration = "12:40",
                    uploader = "PixelGamer",
                    views = 89610,
                    category = "Videojuegos",
                    isCustom = false
                ),
                Video(
                    title = "Receta de Pasta Italiana Gourmet en 15 Minutos",
                    description = "Prepara una deliciosa pasta italiana tradicional desde cero en tiempo récord. Pocos ingredientes, máximo sabor para deleitar a tus comensales.",
                    videoUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerEscapes.mp4",
                    thumbnailResId = R.drawable.img_thumb_cooking_1783182860838,
                    duration = "06:30",
                    uploader = "Cocina Con Estilo",
                    views = 34100,
                    category = "Otros",
                    isCustom = false
                )
            )
            for (video in preloadedVideos) {
                videoDao.insertVideo(video)
            }

            // Let's seed a default playlist as well!
            val defaultPlaylistId = playlistDao.insertPlaylist(
                Playlist(
                    name = "Favoritos",
                    description = "Mis videos favoritos de TubeLite"
                )
            ).toInt()

            // Let's add the study and tech video to favourites
            playlistDao.addVideoToPlaylist(PlaylistVideoCrossRef(defaultPlaylistId, 1))
            playlistDao.addVideoToPlaylist(PlaylistVideoCrossRef(defaultPlaylistId, 2))
        }
    }
}
