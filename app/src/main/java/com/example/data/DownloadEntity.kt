package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "downloads")
data class DownloadEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val url: String,
    val title: String,
    val format: String,
    val quality: String,
    val status: String, // PENDING, DOWNLOADING, COMPLETED, FAILED
    val progress: Float,
    val filePath: String,
    val timestamp: Long,
    val fileSize: Long
)
