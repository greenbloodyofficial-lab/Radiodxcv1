package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class RadioBrowserStationDto(
    @Json(name = "stationuuid") val stationUuid: String = "",
    @Json(name = "name") val name: String = "",
    @Json(name = "url_resolved") val urlResolved: String = "",
    @Json(name = "url") val url: String = "",
    @Json(name = "favicon") val favicon: String? = null,
    @Json(name = "tags") val tags: String = "",
    @Json(name = "language") val language: String = "",
    @Json(name = "codec") val codec: String = "MP3",
    @Json(name = "bitrate") val bitrate: Int = 128,
    @Json(name = "lastcheckok") val lastCheckOk: Int = 1
)

interface RadioBrowserApi {
    @GET("json/stations/bycountrycodeexact/LK")
    suspend fun getSriLankaStations(
        @Query("hidebroken") hideBroken: Boolean = true,
        @Query("order") order: String = "votes",
        @Query("reverse") reverse: Boolean = true,
        @Query("limit") limit: Int = 80
    ): List<RadioBrowserStationDto>

    companion object {
        fun create(): RadioBrowserApi {
            val client = OkHttpClient.Builder()
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(12, TimeUnit.SECONDS)
                .addInterceptor { chain ->
                    val request = chain.request().newBuilder()
                        .header("User-Agent", "HelaWaveFM-Android/1.0")
                        .build()
                    chain.proceed(request)
                }
                .build()

            return Retrofit.Builder()
                .baseUrl("https://de1.api.radio-browser.info/")
                .client(client)
                .addConverterFactory(MoshiConverterFactory.create())
                .build()
                .create(RadioBrowserApi::class.java)
        }
    }
}
