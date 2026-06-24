package com.zaaam.Ztube.data

import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.MediaType.Companion.toMediaType
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Request
import org.schabi.newpipe.extractor.downloader.Response
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Downloader OkHttp untuk NewPipe. Pakai newBuilder() dari shared client agar
 * connection pool tetap sama, tapi timeout dinaikkan (chain request YouTube bisa
 * 2-3 fetch berurutan + parsing JS player yang berat di jaringan lambat).
 */
@Singleton
class NewPipeDownloader @Inject constructor(
    sharedClient: OkHttpClient
) : Downloader() {

    private val client = sharedClient.newBuilder()
        .readTimeout(60, TimeUnit.SECONDS)
        .callTimeout(90, TimeUnit.SECONDS)
        .build()

    override fun execute(request: Request): Response {
        val requestBuilder = okhttp3.Request.Builder().url(request.url())

        request.headers().forEach { (key, values) ->
            values.forEach { value ->
                requestBuilder.addHeader(key, value)
            }
        }

        val body = request.dataToSend()?.let {
            it.toRequestBody("application/json".toMediaType())
        }

        requestBuilder.method(request.httpMethod(), body)

        val response = client.newCall(requestBuilder.build()).execute()
        return response.use { resp ->
            Response(
                resp.code,
                resp.message,
                resp.headers.toMultimap(),
                resp.body?.string() ?: "",
                resp.request.url.toString()
            )
        }
    }
}
