package com.rckwd.srfriset.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class RisetPayload(
    val activeTab: String,
    val tabs: List<String>,
    val items: List<RisetItem>
)

object RisetApi {
    private val client = OkHttpClient.Builder()
        .followRedirects(true)
        .followSslRedirects(true)
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    fun parsePrice(raw: String): Long {
        val cleaned = raw.trim()
            .replace(Regex("(?i)rp"), "")
            .replace(" ", "")
            .replace(Regex("[.,]\\d{1,2}$"), "")
        val digits = cleaned.filter { it.isDigit() }
        val num = digits.toLongOrNull() ?: 0L
        return if (num in 1000L..50_000_000L) num else 0L
    }

    suspend fun fetchRiset(
        urlExec: String,
        apiKey: String,
        tabName: String = "RISET"
    ): ApiResult<RisetPayload> = withContext(Dispatchers.IO) {
        val base = urlExec.trim()
        if (base.isEmpty()) {
            return@withContext ApiResult.Error("URL /exec belum diisi. Buka tab Setting dulu.")
        }
        val parsed = base.toHttpUrlOrNull()
            ?: return@withContext ApiResult.Error("Format URL /exec tidak valid.")

        val urlBuilder = parsed.newBuilder()
        if (apiKey.trim().isNotEmpty()) {
            urlBuilder.addQueryParameter("key", apiKey.trim())
        }
        urlBuilder.addQueryParameter("action", "riset")
        urlBuilder.addQueryParameter("tab", tabName.ifBlank { "RISET" })

        try {
            val req = Request.Builder().url(urlBuilder.build()).get().build()
            client.newCall(req).execute().use { res ->
                val body = res.body?.string().orEmpty().trim()
                if (!res.isSuccessful) {
                    return@withContext ApiResult.Error("HTTP ${res.code}: gagal menarik data RISET.")
                }
                if (body.startsWith("<")) {
                    return@withContext ApiResult.Error(
                        "Server mengembalikan HTML. Pastikan GAS_Code_v2.6.gs sudah di-Deploy New version."
                    )
                }
                val json = JSONObject(body)
                if (json.has("ok") && !json.optBoolean("ok", true)) {
                    return@withContext ApiResult.Error(json.optString("error", "Gagal memuat data."))
                }
                if (json.has("error") && !json.isNull("error")) {
                    val err = json.optString("error").trim()
                    if (err.isNotEmpty()) return@withContext ApiResult.Error(err)
                }

                val tabsArr = json.optJSONArray("tabs") ?: JSONArray()
                val tabs = mutableListOf<String>()
                for (i in 0 until tabsArr.length()) {
                    val t = tabsArr.optString(i).trim()
                    if (t.isNotEmpty()) tabs.add(t)
                }
                if (tabs.isEmpty()) tabs.add("RISET")

                val resolvedTab = json.optString("tab", tabName).ifBlank { "RISET" }
                val arr = json.optJSONArray("items") ?: json.optJSONArray("rows") ?: JSONArray()
                val list = mutableListOf<RisetItem>()
                for (i in 0 until arr.length()) {
                    val el = arr.opt(i)
                    when (el) {
                        is JSONObject -> {
                            val title = el.optString("title", "").trim()
                            if (title.isEmpty()) continue
                            val priceRaw = el.optString("price", "")
                            list.add(
                                RisetItem(
                                    tanggal = el.optString("tanggal", ""),
                                    platform = el.optString("platform", ""),
                                    store = el.optString("store", ""),
                                    title = title,
                                    priceRaw = priceRaw,
                                    priceNum = parsePrice(priceRaw),
                                    sold = el.optString("sold", ""),
                                    rating = el.optString("rating", ""),
                                    description = el.optString("description", ""),
                                    reviews = el.optString("reviews", ""),
                                    notes = el.optString("notes", ""),
                                    url = el.optString("url", "")
                                )
                            )
                        }
                        is JSONArray -> {
                            val title = el.optString(3, "").trim()
                            if (title.isEmpty()) continue
                            val priceRaw = el.optString(4, "")
                            list.add(
                                RisetItem(
                                    tanggal = el.optString(0, ""),
                                    platform = el.optString(1, ""),
                                    store = el.optString(2, ""),
                                    title = title,
                                    priceRaw = priceRaw,
                                    priceNum = parsePrice(priceRaw),
                                    sold = el.optString(5, ""),
                                    rating = el.optString(6, ""),
                                    description = el.optString(7, ""),
                                    reviews = el.optString(8, ""),
                                    notes = el.optString(9, ""),
                                    url = el.optString(10, "")
                                )
                            )
                        }
                    }
                }
                ApiResult.Success(RisetPayload(resolvedTab, tabs, list.reversed()))
            }
        } catch (e: Exception) {
            ApiResult.Error("Gagal konek: ${e.message ?: "kesalahan jaringan"}")
        }
    }

    suspend fun archiveRiset(
        urlExec: String,
        apiKey: String,
        archiveName: String
    ): ApiResult<String> = withContext(Dispatchers.IO) {
        val base = urlExec.trim()
        val parsed = base.toHttpUrlOrNull()
            ?: return@withContext ApiResult.Error("URL /exec belum valid.")

        val urlBuilder = parsed.newBuilder()
            .addQueryParameter("action", "archive")
            .addQueryParameter("name", archiveName.trim())
        if (apiKey.trim().isNotEmpty()) {
            urlBuilder.addQueryParameter("key", apiKey.trim())
        }

        try {
            val req = Request.Builder().url(urlBuilder.build()).get().build()
            client.newCall(req).execute().use { res ->
                val body = res.body?.string().orEmpty().trim()
                if (!res.isSuccessful || body.startsWith("<")) {
                    return@withContext ApiResult.Error("Gagal arsipkan (cek GAS_Code_v2.6.gs & Deploy New version).")
                }
                val json = JSONObject(body)
                if (json.optBoolean("ok", false)) {
                    ApiResult.Success(json.optString("tab", "ARSIP"))
                } else {
                    ApiResult.Error(json.optString("error", "Gagal mengarsipkan."))
                }
            }
        } catch (e: Exception) {
            ApiResult.Error("Gagal arsipkan: ${e.message ?: "kesalahan jaringan"}")
        }
    }

    suspend fun addToQueue(
        urlExec: String,
        apiKey: String,
        productUrl: String,
        folder: String,
        note: String = ""
    ): ApiResult<String> = withContext(Dispatchers.IO) {
        val base = urlExec.trim()
        if (base.isEmpty()) {
            return@withContext ApiResult.Error("URL /exec belum diisi di tab Setting.")
        }
        val parsed = base.toHttpUrlOrNull()
            ?: return@withContext ApiResult.Error("Format URL /exec tidak valid.")

        val urlBuilder = parsed.newBuilder()
            .addQueryParameter("action", "add_antrean")
            .addQueryParameter("url", productUrl.trim())
            .addQueryParameter("folder", folder.trim().ifBlank { "RISET" })
        if (note.trim().isNotEmpty()) {
            urlBuilder.addQueryParameter("catatan", note.trim())
        }
        if (apiKey.trim().isNotEmpty()) {
            urlBuilder.addQueryParameter("key", apiKey.trim())
        }

        try {
            val req = Request.Builder().url(urlBuilder.build()).get().build()
            client.newCall(req).execute().use { res ->
                val body = res.body?.string().orEmpty().trim()
                if (!res.isSuccessful || body.startsWith("<")) {
                    return@withContext ApiResult.Error("Gagal simpan ke antrean (cek GAS_Code_v2.9.gs & Deploy New version).")
                }
                val json = JSONObject(body)
                if (json.optBoolean("ok", false)) {
                    val dup = json.optBoolean("duplicate", false)
                    val targetFolder = json.optString("folder", folder.ifBlank { "RISET" })
                    val count = json.optInt("count", 0)
                    val msg = if (dup) {
                        "Link sudah ada di Antrean ($targetFolder)"
                    } else {
                        "Masuk Antrean → $targetFolder ($count link menunggu)"
                    }
                    ApiResult.Success(msg)
                } else {
                    ApiResult.Error(json.optString("error", "Gagal menyimpan ke antrean."))
                }
            }
        } catch (e: Exception) {
            ApiResult.Error("Gagal kirim antrean: ${e.message ?: "kesalahan jaringan"}")
        }
    }
}
