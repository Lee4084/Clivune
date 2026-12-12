package com.example.clivune.catalog

/** Only a genuine local miss crosses the network boundary; errors retain their meaning. */
class FallbackCatalog(private val local:CatalogProvider,private val online:CatalogProvider):CatalogProvider {
    override suspend fun search(query:String,year:Int?):SearchState {
        if(query.isBlank())return SearchState.Idle
        return when(val result=local.search(query,year)){
            is SearchState.Content->result.copy(origin=SearchOrigin.LOCAL)
            SearchState.Empty->when(val remote=online.search(query,year)){
                is SearchState.Content->remote.copy(origin=SearchOrigin.ONLINE)
                else->remote
            }
            else->result
        }
    }
}
