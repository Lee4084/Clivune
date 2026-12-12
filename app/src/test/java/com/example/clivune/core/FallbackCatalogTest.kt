package com.example.clivune.core

import com.example.clivune.catalog.*
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Test

class FallbackCatalogTest {
    private fun provider(action:suspend(String,Int?)->SearchState)=object:CatalogProvider{override suspend fun search(query:String,year:Int?)=action(query,year)}
    @Test fun localHitNeverMakesAnOnlineRequest()=runBlocking {
        var remoteCalls=0
        val c=FallbackCatalog(provider{_,_->SearchState.Content(listOf(Film(title="Inception")))},provider{_,_->remoteCalls++;SearchState.Offline})
        val state=c.search("Inception",2010) as SearchState.Content
        assertEquals(SearchOrigin.LOCAL,state.origin);assertEquals(0,remoteCalls)
    }
    @Test fun localMissUsesTheRealRemoteBoundaryAndPreservesYear()=runBlocking {
        val c=FallbackCatalog(provider{_,_->SearchState.Empty},provider{q,y->assertEquals("Titanic",q);assertEquals(1997,y);SearchState.Content(listOf(Film(title="Titanic")))})
        assertEquals(SearchOrigin.ONLINE,(c.search("Titanic",1997) as SearchState.Content).origin)
    }
    @Test fun remoteFailuresAreNotReportedAsEmptyOrSuccessful()=runBlocking {
        for(state in listOf(SearchState.Offline,SearchState.RateLimited,SearchState.Unavailable,SearchState.PageError,SearchState.Empty)){
            assertEquals(state,FallbackCatalog(provider{_,_->SearchState.Empty},provider{_,_->state}).search("Unknown",null))
        }
    }
    @Test fun blankInputDoesNotQueryEitherSourceAndCancellationPropagates()=runBlocking {
        val c=FallbackCatalog(provider{_,_->error("Unexpected local request")},provider{_,_->error("Unexpected network request")})
        assertEquals(SearchState.Idle,c.search(" ",null))
        try{FallbackCatalog(provider{_,_->SearchState.Empty},provider{_,_->throw CancellationException()}).search("Titanic",null);fail("Cancellation required")}catch(expected:CancellationException){}
    }
}
