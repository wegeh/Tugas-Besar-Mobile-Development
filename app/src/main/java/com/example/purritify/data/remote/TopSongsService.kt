package com.example.purritify.data.remote

import com.example.purritify.data.models.TopSongResponse
import retrofit2.http.GET
import retrofit2.http.Path

interface TopSongsService {
    @GET("api/top-songs/global")
    suspend fun getGlobalTopSongs(): List<TopSongResponse>

    @GET("api/songs/{song_id}")
    suspend fun getSongById(
        @Path("song_id") songId: String
    ): TopSongResponse
    @GET("api/top-songs/{country_code}")
    suspend fun getCountryTopSongs(
        @Path("country_code") countryCode: String
    ): List<TopSongResponse>
}
