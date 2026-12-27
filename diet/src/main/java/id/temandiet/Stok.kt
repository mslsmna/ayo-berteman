package id.temandiet

/** Kata yang cuma menjelaskan barang, bukan namanya: "Yogurt plain tawar" cukup dicari sebagai "yogurt". */
private val KATA_SIFAT = setOf("plain", "tawar", "murni", "segar", "kering", "kemasan")

/** Kata kunci barang: "Kopi dan teh celup" jadi "kopi" dan "teh celup", "Kotak bekal kaca 2 buah" jadi "kotak bekal". */
private fun kunciBarang(nama: String) = nama.lowercase().replace(Regex("\\(.*?\\)"), "").split(Regex(",| dan "))
    .map { bagian -> bagian.trim().split(Regex("\\s+")).filter { w -> w.isNotEmpty() && w.none { it.isDigit() } } }.filter { it.isNotEmpty() }
    .map { w -> if (w.size >= 2 && w[1] !in KATA_SIFAT) "${w[0]} ${w[1]}" else w[0] }

private fun polosBahan(b: String) = b.lowercase().replace(Regex("^\\+ \\d+ \\S+ "), "")

/** Nomor resep (urutan semuaResep) yang memakai barang ini. Dicari di daftar bahan dulu, lalu di langkah masaknya. */
fun Program.dipakaiDi(nama: String): List<Int> { val k = kunciBarang(nama); if (k.isEmpty()) return emptyList(); val semua = semuaResep
    val dariBahan = semua.indices.filter { i -> semua[i].bahan.any { b -> k.any { polosBahan(b).startsWith(it) } } }
    if (dariBahan.isNotEmpty()) return dariBahan
    return semua.indices.filter { i -> semua[i].langkah.any { l -> k.any { Regex("(^|[^a-z])${Regex.escape(it)}([^a-z]|$)").containsMatchIn(l.lowercase()) } } } }
