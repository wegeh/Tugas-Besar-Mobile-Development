package com.example.purritify.util

import android.content.Context
import android.os.Environment
import com.example.purritify.data.local.SongEntity
import com.example.purritify.data.models.TopSongResponse
import com.example.purritify.data.local.SongDao
import com.example.purritify.data.local.parseDurationToMillis
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.net.URL

suspend fun downloadFileToMusicDir(context: Context, fileUrl: String, fileName: String): String? {
    return withContext(Dispatchers.IO) {
        try {
            val url = URL(fileUrl)
            val connection = url.openConnection()
            connection.connect()
            val input = BufferedInputStream(url.openStream())
            val file = File(context.getExternalFilesDir(Environment.DIRECTORY_MUSIC), fileName)
            val output = FileOutputStream(file)
            val data = ByteArray(1024)
            var count: Int
            while (input.read(data).also { count = it } != -1) {
                output.write(data, 0, count)
            }
            output.flush()
            output.close()
            input.close()
            file.absolutePath
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}

suspend fun downloadAndSaveSong(
    context: Context,
    song: TopSongResponse,
    userId: String,
    songDao: SongDao 
): Boolean {
    val fileName = "${song.title}_${song.artist}.mp3".replace(" ", "_")
    val localFilePath = downloadFileToMusicDir(context, song.url, fileName) ?: return false

    val artworkPath = song.artwork
    val artworkFileName = "${song.title}_${song.artist}_artwork.jpg".replace(" ", "_")
    val artworkLocalPath = downloadFileToMusicDir(context, song.artwork, artworkFileName) ?: artworkPath

    val now = System.currentTimeMillis()
    val songEntity = SongEntity(
        title = song.title,
        artist = song.artist,
        filePath = localFilePath,
        artworkPath = artworkLocalPath,
        createdAt = now,
        updatedAt = now,
        userId = userId,
        listened = false,
        downloaded = true,
        durationMs = parseDurationToMillis(song.duration)
    )
    songDao.insertSong(songEntity)
    return true
}
