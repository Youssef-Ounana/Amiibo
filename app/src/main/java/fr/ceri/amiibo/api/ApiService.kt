package fr.ceri.amiibo.api

import fr.ceri.amiibo.data.Amiibo
import fr.ceri.amiibo.data.AmiiboListHeader
import fr.ceri.amiibo.data.GameSeriesHeader
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Query

interface ApiService {

    @GET("api/gameseries")
    suspend fun getGameseries(): Response<GameSeriesHeader>

    @GET("api/amiibo")
    suspend fun getAmiibosBySeries(
        @Query("gameseries") series: String
    ): Response<AmiiboListHeader>

}