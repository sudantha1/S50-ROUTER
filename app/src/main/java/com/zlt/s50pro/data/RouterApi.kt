package com.zlt.s50pro.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

class RouterApi {
    companion object {
        const val ROUTER_CGI_URL = "http://192.168.8.1/cgi-bin/http.cgi"
        const val V2RAY_CONTROL_URL = "http://192.168.8.1:90/cgi-bin/control"
        const val V2RAY_TOKEN = "s50"
    }

    private val cookieStore = ConcurrentHashMap<String, List<Cookie>>()

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.SECONDS)
        .cookieJar(object : CookieJar {
            override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
                cookieStore[url.host] = cookies
            }

            override fun loadForRequest(url: HttpUrl): List<Cookie> {
                return cookieStore[url.host] ?: emptyList()
            }
        })
        .build()

    private val cgiMediaType = "application/x-www-form-urlencoded; charset=UTF-8".toMediaType()
    private val plainMediaType = "text/plain; charset=UTF-8".toMediaType()

    private fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun enc(value: String): String =
        URLEncoder.encode(value, "UTF-8").replace("+", "%20")

    suspend fun postCgi(payload: JSONObject): JSONObject = withContext(Dispatchers.IO) {
        val body = payload.toString().toRequestBody(cgiMediaType)
        val req = Request.Builder()
            .url(ROUTER_CGI_URL)
            .header("X-Requested-With", "XMLHttpRequest")
            .post(body)
            .build()

        client.newCall(req).execute().use { res ->
            if (!res.isSuccessful) throw Exception("HTTP ${res.code}")
            val text = res.body?.string()?.trim().orEmpty()
            if (text.isEmpty()) JSONObject() else JSONObject(text)
        }
    }

    suspend fun performLogin(username: String, password: String, currentSid: String): String {
        if (username.isBlank() || password.isBlank()) {
            throw Exception("Missing router credentials")
        }

        val tokenRes = postCgi(
            JSONObject()
                .put("cmd", 232)
                .put("method", "GET")
                .put("language", "EN")
                .put("sessionId", currentSid)
        )
        val token = tokenRes.optString("token", "")
        if (token.isEmpty()) throw Exception("Failed to get login token")

        val hashedPass = sha256Hex(token + password)
        val loginRes = postCgi(
            JSONObject()
                .put("cmd", 100)
                .put("method", "POST")
                .put("sessionId", currentSid)
                .put("username", username)
                .put("passwd", hashedPass)
                .put("isAutoUpgrade", "0")
                .put("subcmd", 0)
                .put("language", "EN")
        )

        val newSid = loginRes.optString("sessionId", "")
        if (!loginRes.optBoolean("success", false) || newSid.isEmpty()) {
            throw Exception(loginRes.optString("message", "Login failed"))
        }
        return newSid
    }

    suspend fun v2rayGetJson(action: String, extraParams: Map<String, String> = emptyMap()): JSONObject =
        withContext(Dispatchers.IO) {
            val query = buildList {
                add("action=${enc(action)}")
                extraParams.forEach { (k, v) -> add("${enc(k)}=${enc(v)}") }
            }.joinToString("&")

            val req = Request.Builder()
                .url("$V2RAY_CONTROL_URL?$query")
                .header("Cache-Control", "no-cache")
                .get()
                .build()

            client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) throw Exception("HTTP ${res.code}")
                val text = res.body?.string()?.trim().orEmpty()
                if (text.isEmpty()) JSONObject() else JSONObject(text)
            }
        }

    suspend fun v2rayGetText(action: String, extraParams: Map<String, String> = emptyMap()): String =
        withContext(Dispatchers.IO) {
            val query = buildList {
                add("action=${enc(action)}")
                add("token=${enc(V2RAY_TOKEN)}")
                extraParams.forEach { (k, v) -> add("${enc(k)}=${enc(v)}") }
            }.joinToString("&")

            val req = Request.Builder()
                .url("$V2RAY_CONTROL_URL?$query")
                .header("Cache-Control", "no-cache")
                .get()
                .build()

            client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) throw Exception("HTTP ${res.code}")
                res.body?.string()?.trim().orEmpty()
            }
        }

    suspend fun v2rayApplyLink(name: String, link: String): String = withContext(Dispatchers.IO) {
        val url = "$V2RAY_CONTROL_URL?action=apply&token=${enc(V2RAY_TOKEN)}&name=${enc(name)}"
        val req = Request.Builder()
            .url(url)
            .post(link.toRequestBody(plainMediaType))
            .build()

        client.newCall(req).execute().use { res ->
            if (!res.isSuccessful) throw Exception("HTTP ${res.code}")
            res.body?.string()?.trim().orEmpty()
        }
    }
}
