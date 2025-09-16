package com.example.purritify.data.remote

import retrofit2.http.GET
import retrofit2.http.Path

interface SongService {
    @GET("/api/song/{id}")
    suspend fun getSongById(@Path("id") id: Int): SongGlobal
}