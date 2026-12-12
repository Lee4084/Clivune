package com.example.clivune

import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URL
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory

/** Opt-in transport diagnostics; public fixed requests only, no journal access or network changes. */
@RunWith(AndroidJUnit4::class)
class NetworkDiagnosticsTest {
    private fun probe(name:String, block:()->String) {
        val start=System.nanoTime()
        try { val result=block();Log.i("ClivuneNetwork", "$name OK ${(System.nanoTime()-start)/1_000_000}ms $result") }
        catch(e:Exception) {
            val chain=generateSequence(e as Throwable?){it.cause}.take(5).joinToString(" <- "){"${it.javaClass.simpleName}: ${it.message}"}
            Log.i("ClivuneNetwork", "$name FAILED ${(System.nanoTime()-start)/1_000_000}ms $chain")
        }
    }
    @Test fun diagnoseCurrentNetwork() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("networkDiagnostics")=="true")
        for(host in listOf("example.com","www.wikidata.org","en.wikipedia.org","upload.wikimedia.org")) {
            probe("DNS $host"){InetAddress.getAllByName(host).joinToString{it.hostAddress.orEmpty()}}
        }
        probe("TCP wikidata:443") {
            Socket().use{it.connect(InetSocketAddress("www.wikidata.org",443),12000);"connected"}
        }
        probe("TLS wikidata:443") {
            Socket().use{plain->
                plain.connect(InetSocketAddress("www.wikidata.org",443),12000)
                (SSLSocketFactory.getDefault().let{it as SSLSocketFactory}.createSocket(plain,"www.wikidata.org",443,true) as SSLSocket).use{tls->
                    tls.soTimeout=15000;tls.startHandshake();"${tls.session.protocol} ${tls.session.cipherSuite}"
                }
            }
        }
        val paths=listOf(
            "https://example.com/",
            "https://www.wikidata.org/",
            "https://www.wikidata.org/w/api.php?action=wbsearchentities&search=Titanic&language=en&type=item&limit=1&format=json&maxlag=5",
            "https://en.wikipedia.org/api/rest_v1/page/summary/Titanic_(1997_film)"
        )
        for(path in paths)probe("HTTPS $path") {
            val c=URL(path).openConnection() as HttpsURLConnection
            try {
                c.connectTimeout=12000;c.readTimeout=15000;c.instanceFollowRedirects=false
                c.setRequestProperty("User-Agent","Clivune/1.0 (Android movie journal; mailto:clivuneapp@gmail.com)")
                val code=c.responseCode
                val stream=if(code<400)c.inputStream else c.errorStream
                val prefix=stream?.use{val bytes=ByteArray(600);val n=it.read(bytes);if(n>0)String(bytes,0,n,Charsets.UTF_8)else ""}.orEmpty().replace('\n',' ')
                "status=$code type=${c.contentType} retryAfter=${c.getHeaderField("Retry-After")} body=$prefix"
            }finally{c.disconnect()}
        }
    }
}
