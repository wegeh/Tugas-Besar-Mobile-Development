package com.example.purritify.util

import android.media.MediaMetadataRetriever

fun retrieveMetadata(filePath: String): Pair<String?, String?> {
    val retriever = MediaMetadataRetriever()
    return try {
        retriever.setDataSource(filePath)
        val title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
        val artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
        Pair(title, artist)
    } catch (e: Exception) {
        e.printStackTrace()
        Pair(null, null)
    } finally {
        retriever.release()
    }
}
