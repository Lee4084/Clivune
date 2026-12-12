package com.example.clivune.catalog

import com.example.clivune.core.*
import kotlinx.coroutines.delay

enum class SearchOrigin { DEMO, LOCAL, ONLINE }

sealed interface SearchState {
    data object Idle: SearchState
    data object Loading: SearchState
    data class Content(val films: List<Film>,val origin:SearchOrigin=SearchOrigin.DEMO): SearchState
    data object Empty: SearchState
    data object Offline: SearchState
    data object Unavailable: SearchState
    data object RateLimited: SearchState
    data object PageError: SearchState
}
interface CatalogProvider { suspend fun search(query: String, year: Int?): SearchState }
class FictionalCatalog: CatalogProvider {
    override suspend fun search(query: String, year: Int?): SearchState {
        delay(250)
        val result=(DemoData.films+DemoData.alternate).filter{ it.title.contains(query,true) && (year==null || it.year==year) }
        return if(result.isEmpty()) SearchState.Empty else SearchState.Content(result)
    }
}
