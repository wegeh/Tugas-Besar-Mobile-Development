package com.example.purritify.di

import android.content.Context
import androidx.room.Room
import com.example.purritify.data.local.AppDatabase
import com.example.purritify.data.local.SongDao
import com.example.purritify.data.local.AnalyticsDao
import com.example.purritify.data.local.SecureStorage
import com.example.purritify.data.local.ServerSongDao
import com.example.purritify.data.remote.ApiService
import com.example.purritify.data.remote.ProfileService
import com.example.purritify.data.remote.SongService
import com.example.purritify.data.remote.TopSongsService
import com.example.purritify.data.repository.TopSongsRepository
import com.example.purritify.data.repository.PurritifyRepository
import com.example.purritify.data.repository.SongRepository
import com.example.purritify.data.repository.AnalyticsRepository
import com.example.purritify.network.AuthInterceptor
import androidx.media3.exoplayer.ExoPlayer
import com.example.purritify.data.local.LikedSongDao
import com.example.purritify.data.local.RecentPlayDao
import com.example.purritify.data.repository.LikedSongRepository
import com.example.purritify.data.repository.RecentPlayRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import javax.inject.Named
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideSecureStorage(@ApplicationContext context: Context): SecureStorage =
        SecureStorage(context)

    @Provides
    @Singleton
    fun provideAuthInterceptor(
        secureStorage: SecureStorage,
        @Named("authApiService") authApiService: ApiService
    ): AuthInterceptor = AuthInterceptor(secureStorage, authApiService)

    @Provides
    @Singleton
    fun provideOkHttpClient(authInterceptor: AuthInterceptor): OkHttpClient =
        OkHttpClient.Builder()
            .addInterceptor(authInterceptor)
            .build()

    @Provides
    @Singleton
    fun provideRetrofit(okHttpClient: OkHttpClient): Retrofit =
        Retrofit.Builder()
            .baseUrl("http://34.101.226.132:3000/")
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

    @Provides
    @Singleton
    fun provideApiService(retrofit: Retrofit): ApiService =
        retrofit.create(ApiService::class.java)

    @Provides
    @Singleton
    @Named("authOkHttpClient")
    fun provideAuthOkHttpClient(): OkHttpClient =
        OkHttpClient.Builder().build()

    @Provides
    @Singleton
    @Named("authRetrofit")
    fun provideAuthRetrofit(@Named("authOkHttpClient") authOkHttpClient: OkHttpClient): Retrofit =
        Retrofit.Builder()
            .baseUrl("http://34.101.226.132:3000/")
            .client(authOkHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

    @Provides
    @Singleton
    @Named("authApiService")
    fun provideAuthApiService(@Named("authRetrofit") retrofit: Retrofit): ApiService =
        retrofit.create(ApiService::class.java)

    @Provides
    @Singleton
    fun provideProfileService(retrofit: Retrofit): ProfileService =
        retrofit.create(ProfileService::class.java)

    @Provides
    @Singleton
    fun provideSongService(retrofit: Retrofit): SongService =
        retrofit.create(SongService::class.java)

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, "purritify_db")
            .fallbackToDestructiveMigration()
            .build()

    @Provides
    fun provideSongDao(database: AppDatabase): SongDao = database.songDao()

    @Provides
    fun provideSongServerDao(database: AppDatabase): ServerSongDao = database.serverSongDao()

    @Provides
    fun provideLikedSongDao(database: AppDatabase): LikedSongDao = database.likedSongDao()

    @Provides
    fun provideRecentPlayDao(database: AppDatabase): RecentPlayDao = database.recentPlayDao()

    @Provides @Singleton
    fun provideExoPlayer(@ApplicationContext ctx: Context): ExoPlayer =
        ExoPlayer.Builder(ctx).build()

    @Provides
    @Singleton
    fun provideSongRepository(songDao: SongDao, songService: SongService, likedSongDao: LikedSongDao, recentPlayDao: RecentPlayDao): SongRepository =
        SongRepository(songDao, songService, likedSongDao, recentPlayDao)

    @Provides
    fun provideAnalyticsDao(db: AppDatabase): AnalyticsDao = db.analyticsDao()

    @Provides
    @Singleton
    fun provideAnalyticsRepository(
        analyticsDao: AnalyticsDao,
        secureStorage: SecureStorage,
        songRepository: SongRepository,
        topSongsRepository: TopSongsRepository
    ): AnalyticsRepository = AnalyticsRepository(analyticsDao, secureStorage, songRepository, topSongsRepository)

    @Provides
    @Singleton
    fun providePurritifyRepository(
        apiService: ApiService
    ) = PurritifyRepository(apiService)

    @Provides
    @Singleton
    fun provideLikedSongRepository(
        likedSongDao: LikedSongDao,
        serverSongDao: ServerSongDao,
        songDao: SongDao
    ) = LikedSongRepository(likedSongDao,songDao, serverSongDao)

    @Provides
    @Singleton
    fun provideRecentSongRepository(
        recentPlayDao: RecentPlayDao,
        serverSongDao: ServerSongDao,
        songDao: SongDao
    ) = RecentPlayRepository(recentPlayDao, songDao, serverSongDao)

    @Provides
    @Singleton
    fun provideTopSongsService(retrofit: Retrofit): TopSongsService =
        retrofit.create(TopSongsService::class.java)

    @Provides
    @Singleton
    fun provideTopSongsRepository(topSongsService: TopSongsService, serverSongDao: ServerSongDao, likedSongDao: LikedSongDao): TopSongsRepository =
        TopSongsRepository(topSongsService, serverSongDao, likedSongDao)
}
