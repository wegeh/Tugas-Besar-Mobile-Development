package com.example.purritify.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [SongEntity::class, ListeningEventEntity::class, ServerSongEntity::class, LikedSongEntity::class, RecentSongEntity::class],
    version = 6,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun songDao(): SongDao
    abstract fun analyticsDao(): AnalyticsDao
    abstract fun serverSongDao(): ServerSongDao
    abstract fun likedSongDao(): LikedSongDao
    abstract fun recentPlayDao(): RecentPlayDao
}
