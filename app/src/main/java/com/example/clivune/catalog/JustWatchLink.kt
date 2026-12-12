package com.example.clivune.catalog

import java.net.URLEncoder

/** External link helper. No partner credential is embedded here. */
object JustWatchLink {
    val countries=linkedMapOf("us" to "United States","gb" to "United Kingdom","ca" to "Canada","au" to "Australia")
    fun search(title:String,country:String):String {
        require(country in countries)
        require(title.isNotBlank() && title.length<=1000)
        return "https://www.justwatch.com/$country/search?q=${URLEncoder.encode(title,"UTF-8")}"
    }
}

/** Future authorized integration is injected behind this boundary, never an undocumented endpoint. */
interface PartnerFilmDetails {
    suspend fun details(providerId:String,country:String):PartnerDetailsResult
}
sealed interface PartnerDetailsResult {
    data object NotConfigured:PartnerDetailsResult
    data object Unavailable:PartnerDetailsResult
    data class Available(val title:String,val year:Int?,val director:String?,val sourcePage:String):PartnerDetailsResult
}
class UnconfiguredJustWatch:PartnerFilmDetails {
    override suspend fun details(providerId:String,country:String)=PartnerDetailsResult.NotConfigured
}
