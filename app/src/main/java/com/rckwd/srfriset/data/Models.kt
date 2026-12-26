package com.rckwd.srfriset.data

data class RisetItem(
    val tanggal: String,
    val platform: String,
    val store: String,
    val title: String,
    val priceRaw: String,
    val priceNum: Long,
    val sold: String,
    val rating: String,
    val description: String,
    val reviews: String,
    val notes: String,
    val url: String
)

data class PainStat(
    val key: String,
    val label: String,
    val count: Int,
    val angle: String
)

data class ContentPack(
    val totalProducts: Int,
    val minPrice: Long,
    val maxPrice: Long,
    val avgPrice: Long,
    val recommendedPrice: Long,
    val topKeywords: List<Pair<String, Int>>,
    val painStats: List<PainStat>,
    val titleSeo: String,
    val titleAntiKomplain: String,
    val titlePendek: String,
    val descriptionReady: String,
    val photoPromptMuji: String,
    val ugcScripts: List<Pair<String, String>>,
    val hashtags: String
)

enum class ThemeMode(val label: String) {
    DARK("Gelap"),
    LIGHT("Terang"),
    SYSTEM("Sistem")
}

sealed class ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>()
    data class Error(val message: String) : ApiResult<Nothing>()
}
