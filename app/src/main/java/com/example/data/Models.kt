package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "videos")
data class Video(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val description: String,
    val videoUrl: String, // MP4 URL or local path
    val thumbnailResId: Int, // Resource drawable ID (e.g., img_thumb_music_...)
    val duration: String, // Display duration (e.g., "03:45")
    val uploader: String,
    val views: Int = 0,
    val uploadTime: Long = System.currentTimeMillis(),
    val category: String,
    val isCustom: Boolean = false
)

@Entity(tableName = "comments")
data class Comment(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val videoId: Int,
    val username: String,
    val content: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "playlists")
data class Playlist(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val description: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "playlist_video_cross_ref", primaryKeys = ["playlistId", "videoId"])
data class PlaylistVideoCrossRef(
    val playlistId: Int,
    val videoId: Int
)
