package com.posely.data.templates.data

import com.posely.core.error.NetworkException
import org.koin.core.annotation.Single
import java.io.IOException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import javax.net.ssl.SSLException

internal class HttpResult(val code: Int, val body: String)

/** One JSON POST to Runware with the platform HTTP stack. Transport failures become [NetworkException]. */
@Single
internal class RunwareClient {

    fun post(apiKey: String, json: String): HttpResult {
        val connection = try {
            (URL(API).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Authorization", "Bearer $apiKey")
            }
        } catch (e: IOException) {
            throw NetworkException.Connection(e)
        }
        try {
            connection.outputStream.use { it.write(json.toByteArray(Charsets.UTF_8)) }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            return HttpResult(code, stream?.use { it.readBytes().decodeToString() }.orEmpty())
        } catch (e: SocketTimeoutException) {
            throw NetworkException.Timeout(e)
        } catch (e: SSLException) {
            throw NetworkException.SslHandshake(e)
        } catch (e: IOException) {
            throw NetworkException.Connection(e)
        } finally {
            connection.disconnect()
        }
    }

    private companion object {
        const val API = "https://api.runware.ai/v1"
        const val CONNECT_TIMEOUT_MS = 15_000
        const val READ_TIMEOUT_MS = 120_000
    }
}
