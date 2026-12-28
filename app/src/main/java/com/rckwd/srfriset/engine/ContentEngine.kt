package com.rckwd.srfriset.engine

import com.rckwd.srfriset.data.ContentPack
import com.rckwd.srfriset.data.PainStat
import com.rckwd.srfriset.data.RisetItem
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

object ContentEngine {
    private val indoSymbols = DecimalFormatSymbols(Locale("id", "ID")).apply {
        groupingSeparator = '.'
        decimalSeparator = ','
    }
    private val rupiahFmt = DecimalFormat("#,###", indoSymbols)

    fun formatRp(value: Long): String = if (value <= 0L) "-" else "Rp${rupiahFmt.format(value)}"

    private val stopWords = setOf(
        "dan", "yang", "di", "ke", "dari", "untuk", "ini", "itu", "dengan", "nya",
        "rp", "size", "warna", "model", "bisa", "cod", "promo", "gratis", "ongkir",
        "murah", "terbaru", "ready", "stock", "stok", "ori", "original"
    )

    private data class PainRule(
        val key: String,
        val label: String,
        val words: List<String>,
        val angle: String,
        val buyerBenefit: String
    )

    private val painRules = listOf(
        PainRule(
            key = "ukuran",
            label = "Ukuran / Kekecilan",
            words = listOf("kecil", "kekecilan", "kekcilan", "besar", "sempit", "sesak", "ukuran", "size", "insole", "sol"),
            angle = "Slide foto ke-2 wajib tabel INSOLE DALAM (cm) + foto penggaris di dalam sandal.",
            buyerBenefit = "Silakan cek panduan ukuran atau chat admin jika ragu memilih size agar pas di kaki."
        ),
        PainRule(
            key = "licin",
            label = "Licin / Kurang Anti-Slip",
            words = listOf("licin", "slip", "kepleset", "jatuh"),
            angle = "Hook 3 detik: tes gesek sol bergerigi di lantai keramik basah.",
            buyerBenefit = "Sol bertekstur anti-slip, lebih nyaman dipakai di permukaan lantai licin maupun basah."
        ),
        PainRule(
            key = "lepas",
            label = "Charm / Tali Lepas",
            words = listOf("lepas", "copot", "putus", "patah", "rusak"),
            angle = "Close-up tangan tarik ringan charm & strap untuk membuktikan kuat.",
            buyerBenefit = "Konstruksi rapi & kokoh sehingga lebih awet untuk pemakaian harian."
        ),
        PainRule(
            key = "keras",
            label = "Keras / Kaku / Lecet",
            words = listOf("keras", "kaku", "sakit", "lecet", "tipis"),
            angle = "Mulai video dengan bend test (tekuk sandal sampai melengkung).",
            buyerBenefit = "Tekstur lentur & empuk, nyaman dipakai tanpa terasa kaku."
        ),
        PainRule(
            key = "bau",
            label = "Bau Karet Menyengat",
            words = listOf("bau", "menyengat"),
            angle = "Tekankan bahan EVA bersih & nyaman tanpa bau menyengat.",
            buyerBenefit = "Nyaman dipakai sehari-hari tanpa bau menyengat."
        )
    )

    fun buildPack(
        items: List<RisetItem>,
        customProductName: String,
        insoleTable: String
    ): ContentPack {
        val prices = items.map { it.priceNum }.filter { it > 0L }.sorted()
        val minP = prices.firstOrNull() ?: 0L
        val maxP = prices.lastOrNull() ?: 0L
        val avgP = if (prices.isNotEmpty()) prices.sum() / prices.size else 0L
        val recommendedP = if (avgP > 0L) ((avgP - 500L) / 100L) * 100L else 0L

        // Keyword frequency (deduplicated per title)
        val wordCount = mutableMapOf<String, Int>()
        items.forEach { item ->
            val uniqueWords = item.title.lowercase(Locale("id", "ID"))
                .replace(Regex("[^a-z0-9\\s]"), " ")
                .split(Regex("\\s+"))
                .filter { w -> w.length >= 3 && w !in stopWords && !w.all { it.isDigit() } }
                .toSet()
            uniqueWords.forEach { w ->
                wordCount[w] = (wordCount[w] ?: 0) + 1
            }
        }
        val topKeywords = wordCount.entries
            .sortedByDescending { it.value }
            .take(12)
            .map { it.key to it.value }

        // Complaint detector
        val painStats = painRules.map { rule ->
            val cnt = items.count { item ->
                val text = (item.description + " " + item.reviews + " " + item.notes)
                    .lowercase(Locale("id", "ID"))
                rule.words.any { text.contains(it) }
            }
            PainStat(rule.key, rule.label, cnt, rule.angle)
        }.sortedByDescending { it.count }

        val topPain = painStats.firstOrNull()
        val secondPain = painStats.getOrNull(1)

        val baseKeywords = topKeywords.take(8).map { (w, _) ->
            w.replaceFirstChar { it.uppercaseChar() }
        }
        val cleanCustom = customProductName.trim()
        val dedupTitleWords = linkedSetOf<String>()
        if (cleanCustom.isNotEmpty()) {
            cleanCustom.split(Regex("\\s+")).filter { it.isNotBlank() }.forEach { dedupTitleWords.add(it) }
        }
        baseKeywords.forEach { w ->
            if (dedupTitleWords.none { it.equals(w, ignoreCase = true) }) {
                dedupTitleWords.add(w)
            }
        }

        val titleSeo = dedupTitleWords.take(10).joinToString(" ")
            .ifEmpty { "Sandal Empuk Tebal Anti Slip Nyaman Harian" }

        val antiBadge = if (topPain != null && topPain.key == "licin") "Anti Slip" else "Cek Insole cm"
        val titleAntiKomplain = "$titleSeo $antiBadge".trim()
        val titlePendek = dedupTitleWords.take(6).joinToString(" ")
            .ifEmpty { "Sandal Empuk Anti Slip" }

        val ruleByKey = painRules.associateBy { it.key }
        val buyerPoints = painStats.filter { it.count > 0 }.take(3).mapNotNull { stat ->
            ruleByKey[stat.key]?.buyerBenefit?.let { "• $it" }
        }.joinToString("\n")

        // Detect size range from actual researched titles/descriptions (never invent kids size!)
        val detectedSizes = linkedSetOf<String>()
        val sizeRegex = Regex("\\b([2-5]\\d\\s*[-/]\\s*[2-5]\\d)\\b")
        items.forEach { item ->
            sizeRegex.findAll(item.title + " " + item.description).forEach { m ->
                detectedSizes.add(m.value.replace(" ", ""))
            }
        }
        val cleanInsole = insoleTable.trim().takeIf {
            it.isNotEmpty() && !it.contains("Size 24-25 : Insole 15,0 cm")
        }
        val keywordLine = baseKeywords.joinToString(", ")

        val descriptionReady = buildString {
            appendLine(titleSeo)
            appendLine()
            if (keywordLine.isNotEmpty()) {
                appendLine("Pilihan produk harian dengan fokus: $keywordLine.")
                appendLine()
            }
            if (buyerPoints.isNotEmpty()) {
                appendLine("KEUNGGULAN PRODUK:")
                appendLine(buyerPoints)
                appendLine()
            }
            if (cleanInsole != null) {
                appendLine("PANDUAN UKURAN:")
                appendLine(cleanInsole)
                appendLine()
            } else if (detectedSizes.isNotEmpty()) {
                appendLine("Info ukuran terdeteksi dari riset: ${detectedSizes.take(6).joinToString(", ")}")
                appendLine("(Pastikan kembali ketersediaan size pada varian toko)")
                appendLine()
            }
            appendLine("Jika ada kendala ukuran atau pesanan, silakan hubungi admin melalui chat sebelum memberikan ulasan.")
        }.trim()

        val visualSubject = cleanCustom.ifEmpty {
            baseKeywords.take(5).joinToString(" ").ifEmpty { "cute thick EVA flip-flop sandals" }
        }
        val photoPromptMuji = "Minimalist MUJI-style studio product photography of $visualSubject, " +
            "placed on warm off-white matte concrete plinth, soft diffused morning sunlight from the side, " +
            "subtle natural shadow, crisp focus showing soft thick EVA cushion texture and deep non-slip outsole grooves, " +
            "clean composition, no text, no watermark, commercial e-commerce 1:1 shot."

        val hook1 = if (topPain != null && topPain.count > 0) {
            "Jangan checkout dulu kalau masih sering kecewa soal ${topPain.label.lowercase()}!"
        } else {
            "Stop! Lihat dulu lenturnya sol ini sebelum kamu beli!"
        }
        val hook2 = if (secondPain != null && secondPain.count > 0) {
            "Ini alasan kenapa banyak yang pindah dari yang lama (${secondPain.label.lowercase()}) ke model ini!"
        } else {
            "Tes tekuk & tes anti-slip langsung di lantai basah!"
        }

        val ugcScripts = listOf(
            "Skrip 1 · Attack Komplain #1" to buildString {
                appendLine("[0-3s HOOK] $hook1")
                appendLine("[3-10s DEMO] ${topPain?.angle ?: "Tunjukkan bend test & detail sol bergerigi."}")
                appendLine("[10-18s BUKTI] Close-up penggaris di dalam insole cm + tes jalan santai.")
                appendLine("[18-22s CTA] Cek tabel ukuran di slide ke-2, amankan ukuranmu di keranjang kuning!")
            }.trim(),
            "Skrip 2 · Tes Fisik & Anti-Slip" to buildString {
                appendLine("[0-3s HOOK] $hook2")
                appendLine("[3-12s DEMO] Tekuk sandal 180°, balikkan kamera tunjukkan grip sol bawah.")
                appendLine("[12-18s VALUE] Ringan banget, empuk dipakai seharian tanpa bikin lecet.")
                appendLine("[18-22s CTA] Stok ukuran favorit cepat habis — checkout sekarang!")
            }.trim(),
            "Skrip 3 · Unboxing & Panduan Size" to buildString {
                appendLine("[0-3s HOOK] Baru datang nih — sekalian gw spill ukuran biar gak salah pilih!")
                appendLine("[3-10s DETAIL] Tunjukkan bahan bersih, warna asli di cahaya natural, detail rapi.")
                appendLine("[10-17s SIZE] Ukur telapak kaki +0,5 s/d 1 cm, cocokin ke tabel insole.")
                appendLine("[17-22s CTA] Klik keranjang sebelum promo harga terbaiknya lewat!")
            }.trim()
        )

        val hashSet = linkedSetOf<String>()
        topKeywords.take(8).forEach { (w, _) -> hashSet.add("#${w.filter { it.isLetterOrDigit() }}") }
        hashSet.addAll(listOf("#rekomendasishopee", "#tiktokshopid", "#antisalahukuran", "#racunbelanja"))
        val hashtags = hashSet.take(10).joinToString(" ")

        return ContentPack(
            totalProducts = items.size,
            minPrice = minP,
            maxPrice = maxP,
            avgPrice = avgP,
            recommendedPrice = recommendedP,
            topKeywords = topKeywords,
            painStats = painStats,
            titleSeo = titleSeo,
            titleAntiKomplain = titleAntiKomplain,
            titlePendek = titlePendek,
            descriptionReady = descriptionReady,
            photoPromptMuji = photoPromptMuji,
            ugcScripts = ugcScripts,
            hashtags = hashtags
        )
    }
}
