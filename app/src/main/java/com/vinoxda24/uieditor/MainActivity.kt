package com.vinoxda24.uieditor

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject

enum class Jenis { TEKS, TOMBOL, GAMBAR, KARTU, DAFTAR, INPUT }

data class Komponen(
    val id: Long,
    val jenis: Jenis,
    val teks: String,
    val warnaLatar: Long,
    val warnaTeks: Long,
    val ukuranTeks: Float,
    val radius: Int,
    val padding: Int,
    val lebarPenuh: Boolean,
    val posX: Float = 0f,
    val posY: Float = 0f,
    val gradAwal: Long? = null,
    val gradAkhir: Long? = null,
    val gradArah: String = "vertikal",
    val borderLebar: Int = 0,
    val borderWarna: Long = 0xFF3A4358L
)

fun komponenContoh(): List<Komponen> = listOf(
    Komponen(1, Jenis.TEKS, "Judul Desain", 0xFF1E2433L, 0xFFFFFFFFL, 22f, 12, 8, true, 16f, 16f, gradAwal = 0xFF7C3AEDL, gradAkhir = 0xFF2563EBL, gradArah = "diagonal"),
    Komponen(2, Jenis.TOMBOL, "Tombol Contoh", 0xFF7C3AEDL, 0xFFFFFFFFL, 16f, 16, 8, true, 16f, 96f),
    Komponen(3, Jenis.KARTU, "Kartu Contoh", 0xFF1E2433L, 0xFFE9EDF5L, 16f, 16, 8, true, 16f, 176f)
)

val PALET = listOf(
    "Putih" to 0xFFFFFFFFL,
    "Hitam" to 0xFF12141AL,
    "Abu Gelap" to 0xFF1E2433L,
    "Abu" to 0xFF2A3145L,
    "Ungu" to 0xFF7C3AEDL,
    "Biru" to 0xFF2563EBL,
    "Teal" to 0xFF0D9488L,
    "Hijau" to 0xFF16A34AL,
    "Kuning" to 0xFFEAB308L,
    "Oranye" to 0xFFEA580CL,
    "Merah" to 0xFFDC2626L,
    "Pink" to 0xFFEC4899L,
    "Cyan" to 0xFF06B6D4L,
    "Emas" to 0xFFF6B531L
)

fun Long.keHex(): String = "#%06X".format((this and 0xFFFFFFL).toInt())

fun parseHex(s: String): Long? {
    val t = s.trim().removePrefix("#")
    return try {
        when (t.length) {
            3 -> {
                val r = t[0].toString().repeat(2)
                val g = t[1].toString().repeat(2)
                val b = t[2].toString().repeat(2)
                0xFF000000L or (r + g + b).toLong(16)
            }
            6 -> 0xFF000000L or t.toLong(16)
            8 -> t.toLong(16)
            else -> null
        }
    } catch (e: Exception) {
        null
    }
}

fun escapeXml(s: String): String = s
    .replace("&", "&amp;")
    .replace("<", "&lt;")
    .replace(">", "&gt;")
    .replace("\"", "&quot;")
    .replace("'", "&apos;")

fun unescapeHtml(s: String): String = s
    .replace("&quot;", "\"")
    .replace("&apos;", "'")
    .replace("&lt;", "<")
    .replace("&gt;", ">")
    .replace("&amp;", "&")

fun brushGradien(awal: Long, akhir: Long, arah: String): Brush {
    val warna = listOf(Color(awal), Color(akhir))
    return when (arah) {
        "horizontal" -> Brush.horizontalGradient(warna)
        "diagonal" -> Brush.linearGradient(warna, start = Offset.Zero, end = Offset.Infinite)
        else -> Brush.verticalGradient(warna)
    }
}

fun sudutGradien(arah: String): Int = when (arah) {
    "horizontal" -> 90
    "diagonal" -> 135
    else -> 180
}

// ---------- Variabel CSS ----------
// Kumpulkan --nama: nilai (first-wins, :root terang didahulukan) lalu
// ganti semua var(--nama) / var(--nama, fallback) dengan nilainya.
fun kumpulkanVariabelCss(teks: String): Map<String, String> {
    val peta = linkedMapOf<String, String>()
    val r = Regex("""--([a-zA-Z0-9-]+)\s*:\s*([^;}{]+);""")
    for (m in r.findAll(teks)) {
        val nama = m.groupValues[1]
        val nilai = m.groupValues[2].trim()
        if (nama.isNotEmpty() && nilai.isNotEmpty() && !peta.containsKey(nama)) peta[nama] = nilai
    }
    return peta
}

fun gantiVariabelCss(teks: String): String {
    val peta = kumpulkanVariabelCss(teks)
    if (peta.isEmpty()) return teks
    var hasil = teks
    for (ulang in 0 until 5) {
        var berubah = false
        for ((nama, nilai) in peta) {
            val r = Regex("""var\(\s*--""" + Regex.escape(nama) + """\s*(?:,\s*([^)]*))?\)""")
            val baru = r.replace(hasil) { mr ->
                val fb = mr.groupValues[1].trim()
                if (nilai.isNotEmpty()) nilai else if (fb.isNotEmpty()) fb else mr.value
            }
            if (baru != hasil) { hasil = baru; berubah = true }
        }
        if (!berubah) break
    }
    // Sisa var() yang tidak didefinisikan tapi punya fallback -> pakai fallback
    // (mis. var(--bottom-padding, 0px) di file Bos).
    val rFallback = Regex("""var\(\s*--[a-zA-Z0-9-]+\s*,\s*([^)]*)\)""")
    return rFallback.replace(hasil) { it.groupValues[1].trim() }
}

// ---------- Gradien & border CSS ----------
data class GradienCss(val awal: Long, val akhir: Long, val arah: String)

fun parseGradienCss(nilai: String?): GradienCss? {
    if (nilai == null) return null
    val t = nilai.trim().lowercase()
    if (!t.contains("gradient(")) return null
    val isi = t.substringAfter("gradient(", "").substringBeforeLast(")")
    if (isi.isEmpty()) return null
    val warna = mutableListOf<Long>()
    val tokenRegex = Regex("""#[0-9a-f]{3,8}|rgba?\([^)]*\)|[a-z]+""")
    val lewati = setOf("linear", "radial", "gradient", "to", "at", "circle", "ellipse", "closest", "farthest", "side", "corner", "top", "bottom", "left", "right", "center", "deg", "rem", "turn")
    for (m in tokenRegex.findAll(isi)) {
        val tok = m.value
        if (tok in lewati) continue
        if (tok[0].isDigit()) continue
        if (tok.endsWith("%") || tok.endsWith("px") || tok.endsWith("em")) continue
        val w = parseWarnaCss(tok) ?: continue
        if (w == 0x00000000L) continue
        warna.add(w)
        if (warna.size >= 2) break
    }
    val arah = when {
        t.startsWith("radial-gradient") -> "diagonal"
        t.contains("to right") || t.contains("to left") -> "horizontal"
        t.contains("to bottom") || t.contains("to top") -> "vertikal"
        else -> {
            val deg = Regex("""(\d+)deg""").find(t)?.groupValues?.get(1)?.toIntOrNull()
            when (deg) {
                null -> "vertikal"
                90, 270 -> "horizontal"
                0, 180, 360 -> "vertikal"
                else -> "diagonal"
            }
        }
    }
    if (warna.size >= 2) return GradienCss(warna[0], warna[1], arah)
    // Satu warna + transparent (mis. radial glow) -> gradien memudar ke transparan.
    if (warna.size == 1 && t.contains("transparent")) return GradienCss(warna[0], 0x00000000L, arah)
    return null
}

fun parseBorderCss(gaya: Map<String, String>): Pair<Int, Long>? {
    val b = gaya["border"] ?: gaya["border-width"]?.let { w ->
        "${w} solid ${gaya["border-color"] ?: ""}"
    } ?: return null
    val angka = Regex("""(\d+(?:\.\d+)?)\s*px""").find(b)?.groupValues?.get(1)?.toFloatOrNull()
    val lebar = angka?.toInt() ?: return null
    if (lebar <= 0) return null
    val warna = parseWarnaCss(b) ?: 0xFF3A4358L
    return lebar to warna
}

fun salin(context: Context, label: String, teks: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(label, teks))
    Toast.makeText(context, "$label disalin", Toast.LENGTH_SHORT).show()
}

fun bagikan(context: Context, judul: String, teks: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, judul)
        putExtra(Intent.EXTRA_TEXT, teks)
    }
    context.startActivity(Intent.createChooser(intent, judul))
}

fun komponenBaru(id: Long, jenis: Jenis, aksen: Long, posX: Float = 16f, posY: Float = 16f): Komponen = when (jenis) {
    Jenis.TEKS -> Komponen(id, jenis, "Teks baru", 0xFF1E2433L, 0xFFE9EDF5L, 16f, 12, 8, true, posX, posY)
    Jenis.TOMBOL -> Komponen(id, jenis, "Tombol", aksen, 0xFFFFFFFFL, 16f, 16, 8, true, posX, posY)
    Jenis.GAMBAR -> Komponen(id, jenis, "Gambar (placeholder)", 0xFF2A3145L, 0xFF8B96ABL, 14f, 12, 0, true, posX, posY)
    Jenis.KARTU -> Komponen(id, jenis, "Judul Kartu", 0xFF1E2433L, 0xFFE9EDF5L, 16f, 16, 8, true, posX, posY)
    Jenis.DAFTAR -> Komponen(id, jenis, "Daftar", 0xFF1E2433L, 0xFFE9EDF5L, 15f, 12, 8, true, posX, posY)
    Jenis.INPUT -> Komponen(id, jenis, "Tulis di sini...", 0xFF1E2433L, 0xFFE9EDF5L, 15f, 12, 8, true, posX, posY)
}

fun eksporXml(daftar: List<Komponen>, aksen: Long, latar: Long): String {
    val sb = StringBuilder()
    sb.append("<?xml version=\"1.0\" encoding=\"utf-8\"?>\n")
    sb.append("<LinearLayout xmlns:android=\"http://schemas.android.com/apk/res/android\"\n")
    sb.append("    android:layout_width=\"match_parent\"\n")
    sb.append("    android:layout_height=\"match_parent\"\n")
    sb.append("    android:orientation=\"vertical\"\n")
    sb.append("    android:background=\"").append(latar.keHex()).append("\"\n")
    sb.append("    android:padding=\"16dp\">\n\n")
    for (k in daftar) {
        if (k.gradAwal != null && k.gradAkhir != null) {
            sb.append("    <!-- gradien_").append(k.id).append(": simpan sebagai res/drawable/gradien_").append(k.id).append(".xml: ")
            sb.append("<shape><gradient android:angle=\"").append(sudutGradien(k.gradArah)).append("\" android:startColor=\"").append(k.gradAwal.keHex()).append("\" android:endColor=\"").append(k.gradAkhir.keHex()).append("\" /></shape> -->\n")
        }
    }
    if (daftar.any { it.gradAwal != null }) sb.append("\n")
    for (k in daftar) {
        sb.append("    <!-- posisi: x=").append(k.posX.toInt()).append("dp, y=").append(k.posY.toInt()).append("dp")
        if (k.gradAwal != null && k.gradAkhir != null) {
            sb.append(" | gradien: ").append(sudutGradien(k.gradArah)).append("deg ").append(k.gradAwal.keHex()).append(" -> ").append(k.gradAkhir.keHex()).append(" (pakai @drawable/gradien_").append(k.id).append(")")
        }
        if (k.borderLebar > 0) {
            sb.append(" | border: ").append(k.borderLebar).append("dp ").append(k.borderWarna.keHex())
        }
        sb.append(" -->\n")
        val lebar = if (k.lebarPenuh) "match_parent" else "wrap_content"
        val pad = "        android:padding=\"${k.padding}dp\"\n"
        when (k.jenis) {
            Jenis.TEKS -> {
                sb.append("    <TextView\n")
                sb.append("        android:layout_width=\"$lebar\"\n")
                sb.append("        android:layout_height=\"wrap_content\"\n")
                sb.append("        android:text=\"").append(escapeXml(k.teks)).append("\"\n")
                sb.append("        android:textColor=\"").append(k.warnaTeks.keHex()).append("\"\n")
                sb.append("        android:textSize=\"").append(k.ukuranTeks.toInt()).append("sp\"\n")
                sb.append("        android:background=\"").append(k.warnaLatar.keHex()).append("\"\n")
                sb.append(pad)
                sb.append("        android:layout_marginBottom=\"12dp\" />\n\n")
            }
            Jenis.TOMBOL -> {
                sb.append("    <Button\n")
                sb.append("        android:layout_width=\"$lebar\"\n")
                sb.append("        android:layout_height=\"wrap_content\"\n")
                sb.append("        android:text=\"").append(escapeXml(k.teks)).append("\"\n")
                sb.append("        android:textColor=\"").append(k.warnaTeks.keHex()).append("\"\n")
                sb.append("        android:textSize=\"").append(k.ukuranTeks.toInt()).append("sp\"\n")
                sb.append("        android:backgroundTint=\"").append(k.warnaLatar.keHex()).append("\"\n")
                sb.append("        android:layout_marginBottom=\"12dp\" />\n\n")
            }
            Jenis.GAMBAR -> {
                sb.append("    <ImageView\n")
                sb.append("        android:layout_width=\"$lebar\"\n")
                sb.append("        android:layout_height=\"140dp\"\n")
                sb.append("        android:src=\"@drawable/placeholder\"\n")
                sb.append("        android:scaleType=\"centerCrop\"\n")
                sb.append("        android:background=\"").append(k.warnaLatar.keHex()).append("\"\n")
                sb.append("        android:contentDescription=\"").append(escapeXml(k.teks)).append("\"\n")
                sb.append("        android:layout_marginBottom=\"12dp\" />\n\n")
            }
            Jenis.KARTU -> {
                sb.append("    <LinearLayout\n")
                sb.append("        android:layout_width=\"$lebar\"\n")
                sb.append("        android:layout_height=\"wrap_content\"\n")
                sb.append("        android:orientation=\"vertical\"\n")
                sb.append("        android:background=\"").append(k.warnaLatar.keHex()).append("\"\n")
                sb.append(pad)
                sb.append("        android:layout_marginBottom=\"12dp\">\n")
                sb.append("        <TextView\n")
                sb.append("            android:layout_width=\"wrap_content\"\n")
                sb.append("            android:layout_height=\"wrap_content\"\n")
                sb.append("            android:text=\"").append(escapeXml(k.teks)).append("\"\n")
                sb.append("            android:textColor=\"").append(k.warnaTeks.keHex()).append("\"\n")
                sb.append("            android:textSize=\"").append(k.ukuranTeks.toInt()).append("sp\"\n")
                sb.append("            android:textStyle=\"bold\" />\n")
                sb.append("        <TextView\n")
                sb.append("            android:layout_width=\"wrap_content\"\n")
                sb.append("            android:layout_height=\"wrap_content\"\n")
                sb.append("            android:text=\"• Item 1\"\n")
                sb.append("            android:textColor=\"").append(k.warnaTeks.keHex()).append("\"\n")
                sb.append("            android:textSize=\"14sp\" />\n")
                sb.append("        <TextView\n")
                sb.append("            android:layout_width=\"wrap_content\"\n")
                sb.append("            android:layout_height=\"wrap_content\"\n")
                sb.append("            android:text=\"• Item 2\"\n")
                sb.append("            android:textColor=\"").append(k.warnaTeks.keHex()).append("\"\n")
                sb.append("            android:textSize=\"14sp\" />\n")
                sb.append("        <TextView\n")
                sb.append("            android:layout_width=\"wrap_content\"\n")
                sb.append("            android:layout_height=\"wrap_content\"\n")
                sb.append("            android:text=\"• Item 3\"\n")
                sb.append("            android:textColor=\"").append(k.warnaTeks.keHex()).append("\"\n")
                sb.append("            android:textSize=\"14sp\" />\n")
                sb.append("    </LinearLayout>\n\n")
            }
            Jenis.DAFTAR -> {
                sb.append("    <LinearLayout\n")
                sb.append("        android:layout_width=\"$lebar\"\n")
                sb.append("        android:layout_height=\"wrap_content\"\n")
                sb.append("        android:orientation=\"vertical\"\n")
                sb.append("        android:background=\"").append(k.warnaLatar.keHex()).append("\"\n")
                sb.append(pad)
                sb.append("        android:layout_marginBottom=\"12dp\">\n")
                sb.append("        <TextView\n")
                sb.append("            android:layout_width=\"wrap_content\"\n")
                sb.append("            android:layout_height=\"wrap_content\"\n")
                sb.append("            android:text=\"").append(escapeXml(k.teks)).append("\"\n")
                sb.append("            android:textColor=\"").append(k.warnaTeks.keHex()).append("\"\n")
                sb.append("            android:textSize=\"").append(k.ukuranTeks.toInt()).append("sp\"\n")
                sb.append("            android:textStyle=\"bold\" />\n")
                for (i in 1..3) {
                    sb.append("        <TextView\n")
                    sb.append("            android:layout_width=\"wrap_content\"\n")
                    sb.append("            android:layout_height=\"wrap_content\"\n")
                    sb.append("            android:text=\"Item $i\"\n")
                    sb.append("            android:textColor=\"").append(k.warnaTeks.keHex()).append("\"\n")
                    sb.append("            android:textSize=\"14sp\" />\n")
                }
                sb.append("    </LinearLayout>\n\n")
            }
            Jenis.INPUT -> {
                sb.append("    <EditText\n")
                sb.append("        android:layout_width=\"$lebar\"\n")
                sb.append("        android:layout_height=\"wrap_content\"\n")
                sb.append("        android:hint=\"").append(escapeXml(k.teks)).append("\"\n")
                sb.append("        android:textColor=\"").append(k.warnaTeks.keHex()).append("\"\n")
                sb.append("        android:textColorHint=\"#8B96AB\"\n")
                sb.append("        android:textSize=\"").append(k.ukuranTeks.toInt()).append("sp\"\n")
                sb.append("        android:background=\"").append(k.warnaLatar.keHex()).append("\"\n")
                sb.append(pad)
                sb.append("        android:layout_marginBottom=\"12dp\" />\n\n")
            }
        }
    }
    sb.append("</LinearLayout>\n")
    return sb.toString()
}

fun eksporCompose(daftar: List<Komponen>, aksen: Long, latar: Long): String {
    val sb = StringBuilder()
    sb.append("@Composable\nfun LayoutHasil() {\n")
    for (k in daftar) {
        if (k.gradAwal != null && k.gradAkhir != null) {
            val aHex = k.gradAwal.keHex().removePrefix("#")
            val bHex = k.gradAkhir.keHex().removePrefix("#")
            sb.append("    val brush").append(k.id).append(" = ")
            when (k.gradArah) {
                "horizontal" -> sb.append("Brush.horizontalGradient(listOf(Color(0xFF").append(aHex).append("), Color(0xFF").append(bHex).append(")))\n")
                "diagonal" -> sb.append("Brush.linearGradient(listOf(Color(0xFF").append(aHex).append("), Color(0xFF").append(bHex).append(")), start = Offset.Zero, end = Offset.Infinite)\n")
                else -> sb.append("Brush.verticalGradient(listOf(Color(0xFF").append(aHex).append("), Color(0xFF").append(bHex).append(")))\n")
            }
        }
    }
    sb.append("    Column(\n")
    sb.append("        modifier = Modifier.fillMaxSize()\n")
    sb.append("            .background(Color(0xFF").append(latar.keHex().removePrefix("#")).append("))\n")
    sb.append("            .padding(16.dp),\n")
    sb.append("        verticalArrangement = Arrangement.spacedBy(12.dp)\n")
    sb.append("    ) {\n")
    for (k in daftar) {
        sb.append("        // posisi: x=").append(k.posX.toInt()).append("dp, y=").append(k.posY.toInt()).append("dp\n")
        val lebar = if (k.lebarPenuh) "fillMaxWidth()" else "fillMaxWidth(0.5f)"
        val latarHex = k.warnaLatar.keHex().removePrefix("#")
        val teksHex = k.warnaTeks.keHex().removePrefix("#")
        val latarBrush = if (k.gradAwal != null && k.gradAkhir != null) "brush" + k.id else "Color(0xFF" + latarHex + ")"
        val tombolWarna = if (k.gradAwal != null) k.gradAwal.keHex().removePrefix("#") else latarHex
        when (k.jenis) {
            Jenis.TEKS -> {
                sb.append("        Text(\n")
                sb.append("            text = \"").append(k.teks.replace("\"", "\\\"")).append("\",\n")
                sb.append("            color = Color(0xFF").append(teksHex).append("),\n")
                sb.append("            fontSize = ").append(k.ukuranTeks.toInt()).append(".sp,\n")
                sb.append("            modifier = Modifier.").append(lebar).append("\n")
                sb.append("                .clip(RoundedCornerShape(").append(k.radius).append(".dp))\n")
            if (k.borderLebar > 0) sb.append("                .border(").append(k.borderLebar).append(".dp, Color(0xFF").append(k.borderWarna.keHex().removePrefix("#")).append("), RoundedCornerShape(").append(k.radius).append(".dp))\n")
                sb.append("                .background(").append(latarBrush).append(")\n")
                sb.append("                .padding(").append(k.padding).append(".dp)\n")
                sb.append("        )\n")
            }
            Jenis.TOMBOL -> {
                sb.append("        Button(\n")
                sb.append("            onClick = {},\n")
                sb.append("            modifier = Modifier.").append(lebar)
            if (k.borderLebar > 0) sb.append("\n                .border(").append(k.borderLebar).append(".dp, Color(0xFF").append(k.borderWarna.keHex().removePrefix("#")).append("), RoundedCornerShape(").append(k.radius).append(".dp))")
            sb.append(",\n")
                sb.append("            shape = RoundedCornerShape(").append(k.radius).append(".dp),\n")
                sb.append("            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF").append(tombolWarna).append("))\n")
                sb.append("        ) {\n")
                sb.append("            Text(\"").append(k.teks.replace("\"", "\\\"")).append("\", color = Color(0xFF").append(teksHex).append("), fontSize = ").append(k.ukuranTeks.toInt()).append(".sp)\n")
                sb.append("        }\n")
            }
            Jenis.GAMBAR -> {
                sb.append("        Box(\n")
                sb.append("            modifier = Modifier.").append(lebar).append("\n")
                sb.append("                .height(140.dp)\n")
                sb.append("                .clip(RoundedCornerShape(").append(k.radius).append(".dp))\n")
            if (k.borderLebar > 0) sb.append("                .border(").append(k.borderLebar).append(".dp, Color(0xFF").append(k.borderWarna.keHex().removePrefix("#")).append("), RoundedCornerShape(").append(k.radius).append(".dp))\n")
                sb.append("                .background(").append(latarBrush).append("),\n")
                sb.append("            contentAlignment = Alignment.Center\n")
                sb.append("        ) {\n")
                sb.append("            Text(\"").append(k.teks.replace("\"", "\\\"")).append("\", color = Color(0xFF").append(teksHex).append("))\n")
                sb.append("        }\n")
            }
            Jenis.KARTU -> {
                sb.append("        Column(\n")
                sb.append("            modifier = Modifier.").append(lebar).append("\n")
                sb.append("                .clip(RoundedCornerShape(").append(k.radius).append(".dp))\n")
            if (k.borderLebar > 0) sb.append("                .border(").append(k.borderLebar).append(".dp, Color(0xFF").append(k.borderWarna.keHex().removePrefix("#")).append("), RoundedCornerShape(").append(k.radius).append(".dp))\n")
                sb.append("                .background(").append(latarBrush).append(")\n")
                sb.append("                .padding(").append(k.padding).append(".dp)\n")
                sb.append("        ) {\n")
                sb.append("            Text(\"").append(k.teks.replace("\"", "\\\"")).append("\", color = Color(0xFF").append(teksHex).append("), fontSize = ").append(k.ukuranTeks.toInt()).append(".sp, fontWeight = FontWeight.Bold)\n")
                sb.append("            Text(\"• Item 1\", color = Color(0xFF").append(teksHex).append("), fontSize = 14.sp)\n")
                sb.append("            Text(\"• Item 2\", color = Color(0xFF").append(teksHex).append("), fontSize = 14.sp)\n")
                sb.append("            Text(\"• Item 3\", color = Color(0xFF").append(teksHex).append("), fontSize = 14.sp)\n")
                sb.append("        }\n")
            }
            Jenis.DAFTAR -> {
                sb.append("        Column(\n")
                sb.append("            modifier = Modifier.").append(lebar).append("\n")
                sb.append("                .clip(RoundedCornerShape(").append(k.radius).append(".dp))\n")
            if (k.borderLebar > 0) sb.append("                .border(").append(k.borderLebar).append(".dp, Color(0xFF").append(k.borderWarna.keHex().removePrefix("#")).append("), RoundedCornerShape(").append(k.radius).append(".dp))\n")
                sb.append("                .background(").append(latarBrush).append(")\n")
                sb.append("                .padding(").append(k.padding).append(".dp)\n")
                sb.append("        ) {\n")
                sb.append("            Text(\"").append(k.teks.replace("\"", "\\\"")).append("\", color = Color(0xFF").append(teksHex).append("), fontSize = ").append(k.ukuranTeks.toInt()).append(".sp, fontWeight = FontWeight.Bold)\n")
                for (i in 1..3) {
                    sb.append("            Text(\"Item $i\", color = Color(0xFF").append(teksHex).append("), fontSize = 14.sp)\n")
                }
                sb.append("        }\n")
            }
            Jenis.INPUT -> {
                sb.append("        OutlinedTextField(\n")
                sb.append("            value = \"\",\n")
                sb.append("            onValueChange = {},\n")
                sb.append("            placeholder = { Text(\"").append(k.teks.replace("\"", "\\\"")).append("\") },\n")
                sb.append("            modifier = Modifier.").append(lebar).append("\n")
                sb.append("                .clip(RoundedCornerShape(").append(k.radius).append(".dp))\n")
            if (k.borderLebar > 0) sb.append("                .border(").append(k.borderLebar).append(".dp, Color(0xFF").append(k.borderWarna.keHex().removePrefix("#")).append("), RoundedCornerShape(").append(k.radius).append(".dp))\n")
                sb.append("                .background(").append(latarBrush).append(")\n")
                sb.append("        )\n")
            }
        }
    }
    sb.append("    }\n}\n")
    return sb.toString()
}

fun eksporJson(daftar: List<Komponen>, aksen: Long, latar: Long): String {
    val root = JSONObject()
    root.put("versi", 1)
    root.put("aksen", aksen.keHex())
    root.put("latarKanvas", latar.keHex())
    val arr = JSONArray()
    for (k in daftar) {
        val o = JSONObject()
        o.put("jenis", k.jenis.name)
        o.put("teks", k.teks)
        o.put("warnaLatar", k.warnaLatar.keHex())
        o.put("warnaTeks", k.warnaTeks.keHex())
        o.put("ukuranTeks", k.ukuranTeks.toDouble())
        o.put("radius", k.radius)
        o.put("padding", k.padding)
        o.put("lebarPenuh", k.lebarPenuh)
        o.put("posX", k.posX.toDouble())
        o.put("posY", k.posY.toDouble())
        if (k.gradAwal != null) o.put("gradAwal", k.gradAwal.keHex())
        if (k.gradAkhir != null) o.put("gradAkhir", k.gradAkhir.keHex())
        o.put("gradArah", k.gradArah)
        o.put("borderLebar", k.borderLebar)
        o.put("borderWarna", k.borderWarna.keHex())
        arr.put(o)
    }
    root.put("komponen", arr)
    return root.toString(2)
}

fun eksporHtml(daftar: List<Komponen>, aksen: Long, latar: Long): String {
    val sb = StringBuilder()
    val tinggiBungkus = ((daftar.maxOfOrNull { it.posY } ?: 0f) + 300f).toInt().coerceAtLeast(360)
    sb.append("<!DOCTYPE html>\n<html lang=\"id\">\n<head>\n<meta charset=\"utf-8\">\n")
    sb.append("<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\">\n")
    sb.append("<title>Desain UI Editor</title>\n<style>\n")
    sb.append("body{margin:0;background:").append(latar.keHex()).append(";font-family:system-ui,-apple-system,sans-serif}\n")
    sb.append(".wrap{max-width:480px;margin:0 auto;padding:16px;box-sizing:border-box;position:relative;min-height:${tinggiBungkus}px}\n")
    sb.append(".el{box-sizing:border-box}\n")
    sb.append("</style>\n</head>\n<body>\n")
    sb.append("<div class=\"wrap\" data-aksen=\"").append(aksen.keHex())
        .append("\" data-latar=\"").append(latar.keHex()).append("\">\n")
    for (k in daftar) {
        val lebar = if (k.lebarPenuh) "penuh" else "setengah"
        val lebarCss = if (k.lebarPenuh) "calc(100% - ${k.posX.toInt()}px)" else "calc(50% - ${(k.posX / 2).toInt()}px)"
        val latarCss = if (k.gradAwal != null && k.gradAkhir != null)
            "linear-gradient(${sudutGradien(k.gradArah)}deg, ${k.gradAwal.keHex()}, ${k.gradAkhir.keHex()})"
        else k.warnaLatar.keHex()
        val borderCss = if (k.borderLebar > 0) "border:${k.borderLebar}px solid ${k.borderWarna.keHex()};" else ""
        val gaya = "position:absolute;left:${k.posX.toInt()}px;top:${k.posY.toInt()}px;" +
            "background:$latarCss;color:${k.warnaTeks.keHex()};" +
            "font-size:${k.ukuranTeks.toInt()}px;border-radius:${k.radius}px;" +
            "padding:${k.padding}px;width:$lebarCss;$borderCss"
        val atribut = " data-jenis=\"${k.jenis.name}\"" +
            " data-teks=\"${escapeXml(k.teks)}\"" +
            " data-warna-latar=\"${k.warnaLatar.keHex()}\"" +
            " data-warna-teks=\"${k.warnaTeks.keHex()}\"" +
            " data-warna=\"${k.warnaLatar.keHex()}\"" +
            " data-ukuran=\"${k.ukuranTeks.toInt()}\"" +
            " data-radius=\"${k.radius}\"" +
            " data-padding=\"${k.padding}\"" +
            " data-lebar=\"$lebar\"" +
            " data-pos-x=\"${k.posX.toInt()}\"" +
            " data-pos-y=\"${k.posY.toInt()}\"" +
            " data-grad-awal=\"${k.gradAwal?.keHex() ?: ""}\"" +
            " data-grad-akhir=\"${k.gradAkhir?.keHex() ?: ""}\"" +
            " data-grad-arah=\"${k.gradArah}\"" +
            " data-border-lebar=\"${k.borderLebar}\"" +
            " data-border-warna=\"${k.borderWarna.keHex()}\""
        when (k.jenis) {
            Jenis.TEKS -> {
                sb.append("<div class=\"el\"$atribut style=\"$gaya\">${escapeXml(k.teks)}</div>\n")
            }
            Jenis.TOMBOL -> {
                sb.append("<button class=\"el\"$atribut style=\"$gaya;border:0;text-align:center;font-weight:bold;cursor:pointer\">${escapeXml(k.teks)}</button>\n")
            }
            Jenis.GAMBAR -> {
                sb.append("<div class=\"el\"$atribut style=\"$gaya;height:140px;display:flex;align-items:center;justify-content:center;text-align:center\">${escapeXml(k.teks)}</div>\n")
            }
            Jenis.KARTU -> {
                sb.append("<div class=\"el\"$atribut style=\"$gaya\">")
                sb.append("<div style=\"font-weight:bold\">${escapeXml(k.teks)}</div>")
                sb.append("<div style=\"font-size:14px;margin-top:6px\">• Item 1</div>")
                sb.append("<div style=\"font-size:14px;margin-top:6px\">• Item 2</div>")
                sb.append("<div style=\"font-size:14px;margin-top:6px\">• Item 3</div></div>\n")
            }
            Jenis.DAFTAR -> {
                sb.append("<div class=\"el\"$atribut style=\"$gaya\">")
                sb.append("<div style=\"font-weight:bold\">${escapeXml(k.teks)}</div>")
                for (i in 1..3) {
                    sb.append("<div style=\"margin-top:8px\">Item $i<br><span style=\"opacity:.7;font-size:12px\">Deskripsi item $i</span></div>")
                }
                sb.append("</div>\n")
            }
            Jenis.INPUT -> {
                sb.append("<input class=\"el\" type=\"text\" placeholder=\"${escapeXml(k.teks)}\"$atribut style=\"$gaya;border:1px solid #3A4358\">\n")
            }
        }
    }
    sb.append("</div>\n</body>\n</html>\n")
    return sb.toString()
}

// ---------- Impor HTML ----------
// Jalur cepat: HTML hasil ekspor app ini (punya data-jenis).
// Fallback generik: HTML biasa apa pun dipetakan elemennya ke komponen.

fun imporHtml(teks: String, idAwal: Long): DesainImpor? {
    return try {
        if (teks.contains("data-jenis")) imporHtmlCepat(teks, idAwal)
        else imporHtmlGenerik(teks, idAwal)
    } catch (e: Exception) {
        null
    }
}

private val WARNA_NAMA = mapOf(
    "black" to 0xFF000000L, "white" to 0xFFFFFFFFL, "red" to 0xFFDC2626L,
    "green" to 0xFF16A34AL, "blue" to 0xFF2563EBL, "yellow" to 0xFFEAB308L,
    "orange" to 0xFFEA580CL, "purple" to 0xFF7C3AEDL, "pink" to 0xFFEC4899L,
    "gray" to 0xFF808080L, "grey" to 0xFF808080L, "cyan" to 0xFF06B6D4L,
    "teal" to 0xFF0D9488L, "transparent" to 0x00000000L
)

fun parseWarnaCss(nilai: String?): Long? {
    if (nilai == null) return null
    val t = nilai.trim().lowercase()
    if (t.isEmpty() || t == "none" || t == "inherit") return null
    if (t.startsWith("#")) {
        if (t.length == 4) {
            val r = t[1]; val g = t[2]; val b = t[3]
            return parseHex("#$r$r$g$g$b$b")
        }
        return parseHex(t)
    }
    WARNA_NAMA[t]?.let { return it }
    val rgb = Regex("""rgba?\(([^)]+)\)""").find(t)
    if (rgb != null) {
        val bagian = rgb.groupValues[1].split(",").map { it.trim() }
        if (bagian.size >= 3) {
            val r = bagian[0].toIntOrNull() ?: return null
            val g = bagian[1].toIntOrNull() ?: return null
            val b = bagian[2].toIntOrNull() ?: return null
            return 0xFF000000L or (r.toLong() shl 16) or (g.toLong() shl 8) or b.toLong()
        }
    }
    val tokenHex = Regex("""#[0-9a-f]{3,8}""").find(t)?.value
    if (tokenHex != null) return parseWarnaCss(tokenHex)
    return null
}

fun parsePxCss(nilai: String?): Int? {
    if (nilai == null) return null
    val t = nilai.trim().lowercase().removeSuffix("px").trim()
    return t.toFloatOrNull()?.toInt()
}

fun parseGayaCss(style: String?): Map<String, String> {
    val hasil = mutableMapOf<String, String>()
    if (style == null) return hasil
    for (bagian in style.split(";")) {
        val i = bagian.indexOf(":")
        if (i > 0) {
            val kunci = bagian.substring(0, i).trim().lowercase()
            val nilai = bagian.substring(i + 1).trim()
            if (kunci.isNotEmpty() && nilai.isNotEmpty()) hasil[kunci] = nilai
        }
    }
    return hasil
}

fun attrTag(tagHtml: String, nama: String): String? {
    val r = Regex("""$nama\s*=\s*"([^"]*)"|$nama\s*=\s*'([^']*)'""").find(tagHtml) ?: return null
    val v = r.groupValues[1].ifEmpty { r.groupValues[2] }
    return v.ifEmpty { null }
}

fun bersihTeksHtml(s: String): String {
    var t = s.replace(Regex("""<!--.*?-->""", RegexOption.DOT_MATCHES_ALL), " ")
    t = t.replace(Regex("""<[^>]+>"""), " ")
    t = unescapeHtml(t)
    t = Regex("""&#x([0-9a-fA-F]+);""").replace(t) {
        val kode = it.groupValues[1].toIntOrNull(16) ?: return@replace it.value
        try { kode.toChar().toString() } catch (e: Exception) { "" }
    }
    t = Regex("""&#([0-9]+);""").replace(t) {
        val kode = it.groupValues[1].toIntOrNull() ?: return@replace it.value
        try { kode.toChar().toString() } catch (e: Exception) { "" }
    }
    return t.replace(Regex("""\s+"""), " ").trim()
}

fun komponenDariGaya(id: Long, jenis: Jenis, teks: String, gaya: Map<String, String>): Komponen {
    val latarCss = gaya["background"] ?: gaya["background-color"]
    val gradien = parseGradienCss(latarCss) ?: parseGradienCss(gaya["background-image"])
    val latar = if (gradien != null) gradien.awal
        else parseWarnaCss(gaya["background-color"]) ?: parseWarnaCss(latarCss) ?: 0xFF1E2433L
    val warnaTeks = parseWarnaCss(gaya["color"]) ?: 0xFFE9EDF5L
    val ukuran = (parsePxCss(gaya["font-size"])?.toFloat() ?: 16f).coerceIn(10f, 28f)
    val radius = (parsePxCss(gaya["border-radius"]) ?: 12).coerceIn(0, 28)
    val padding = (parsePxCss(gaya["padding"]) ?: 12).coerceIn(0, 24)
    val lebar = gaya["width"]?.trim()?.lowercase()
    val penuh = lebar == null || lebar == "100%" || lebar == "auto"
    val posX = (parsePxCss(gaya["left"])?.toFloat() ?: 0f).coerceAtLeast(0f)
    val posY = (parsePxCss(gaya["top"])?.toFloat() ?: 0f).coerceAtLeast(0f)
    val border = parseBorderCss(gaya)
    return Komponen(
        id, jenis, teks, latar, warnaTeks, ukuran, radius, padding, penuh, posX, posY,
        gradAwal = gradien?.awal, gradAkhir = gradien?.akhir, gradArah = gradien?.arah ?: "vertikal",
        borderLebar = border?.first ?: 0, borderWarna = border?.second ?: 0xFF3A4358L
    )
}

// Aturan gaya dari blok <style>: selektor kelas sederhana (.nama) dan
// selektor elemen (body, button). Kunci: nama kelas, atau "tag:body".
fun kumpulkanAturanGaya(html: String): Map<String, Map<String, String>> {
    val peta = mutableMapOf<String, MutableMap<String, String>>()
    val blokRegex = Regex("""<style[^>]*>(.*?)</style>""", RegexOption.DOT_MATCHES_ALL)
    val aturanRegex = Regex("""([^{}]+)\{([^}]*)\}""")
    for (blok in blokRegex.findAll(html)) {
        val isiStyle = blok.groupValues[1]
        for (a in aturanRegex.findAll(isiStyle)) {
            val selektor = a.groupValues[1]
            if (selektor.contains("@")) continue
            val props = parseGayaCss(a.groupValues[2])
            if (props.isEmpty()) continue
            val kelas = Regex("""\.([a-zA-Z0-9_-]+)""").findAll(selektor).map { it.groupValues[1] }.toList()
            val kunci = if (kelas.isNotEmpty()) listOf(kelas.last())
                else listOf("tag:" + selektor.trim().split(Regex("""[\s>+~]""")).last().lowercase())
            for (k in kunci) {
                val gabung = peta.getOrPut(k) { mutableMapOf() }
                gabung.putAll(props)
            }
        }
    }
    return peta
}

fun imporHtmlGenerik(teks: String, idAwal: Long): DesainImpor? {
    // Ganti var(--nama) dengan nilai :root dulu, lalu baca aturan kelas
    // dari <style> (mis. .fill / .cb di file Bos) sebelum blok itu dibuang.
    var html = gantiVariabelCss(teks)
    val aturanGaya = kumpulkanAturanGaya(html)
    html = html.replace(Regex("""<head[\s>].*?</head>""", RegexOption.DOT_MATCHES_ALL), " ")
    html = html.replace(Regex("""<style[\s>].*?</style>""", RegexOption.DOT_MATCHES_ALL), " ")
    html = html.replace(Regex("""<script[\s>].*?</script>""", RegexOption.DOT_MATCHES_ALL), " ")
    html = html.replace(Regex("""<!--.*?-->""", RegexOption.DOT_MATCHES_ALL), " ")

    val lewatiTag = setOf("html", "body", "head", "style", "script", "meta", "link", "title", "svg", "noscript", "template")
    val voidTag = setOf("img", "input", "br", "hr", "meta", "link", "area", "base", "col", "embed", "source", "track", "wbr")
    val teksTag = setOf("h1", "h2", "h3", "h4", "h5", "h6", "p", "span", "div", "a", "label", "td", "th", "blockquote", "figcaption", "small", "strong", "em", "b", "i")

    class Frame(val tag: String, val gaya: Map<String, String>, val lewati: Boolean) {
        val teks = StringBuilder()
        val itemDaftar = mutableListOf<String>()
    }

    val list = mutableListOf<Komponen>()
    var id = idAwal
    var terpotong = false
    var latarGlobal = 0xFF11141BL
    var aksenGlobal: Long? = null

    fun tambah(jenis: Jenis, teksKomponen: String, gaya: Map<String, String>) {
        if (list.size >= 40) { terpotong = true; return }
        val t = teksKomponen.trim()
        val punyaGradien = gaya["background"]?.contains("gradient(") == true ||
            gaya["background-image"]?.contains("gradient(") == true
        if (t.isEmpty() && jenis != Jenis.GAMBAR && !punyaGradien) return
        var k = komponenDariGaya(id++, jenis, t, gaya)
        if (k.posX == 0f && k.posY == 0f) {
            k = k.copy(posX = 16f + (list.size % 4) * 24f, posY = 16f + (list.size % 5) * 32f)
        }
        list.add(k)
        if (jenis == Jenis.TOMBOL && aksenGlobal == null) aksenGlobal = k.warnaLatar
    }

    run {
        val gayaBody = mutableMapOf<String, String>()
        aturanGaya["tag:body"]?.let { gayaBody.putAll(it) }
        Regex("""<body[^>]*>""").find(html)?.value?.let { tagBody ->
            gayaBody.putAll(parseGayaCss(attrTag(tagBody, "style")))
        }
        val latarBody = parseWarnaCss(gayaBody["background-color"]) ?: parseWarnaCss(gayaBody["background"])
        if (latarBody != null) latarGlobal = latarBody
    }

    val tokenRegex = Regex("""<[^>]*>|[^<]+""")
    val stack = ArrayDeque<Frame>()
    for (tok in tokenRegex.findAll(html)) {
        if (terpotong) break
        val s = tok.value
        if (s.startsWith("<")) {
            if (s.startsWith("</")) {
                val nama = Regex("""</\s*([a-zA-Z][a-zA-Z0-9]*)""").find(s)?.groupValues?.get(1)?.lowercase() ?: continue
                var frame: Frame? = null
                while (stack.isNotEmpty()) {
                    val f = stack.removeLast()
                    if (f.tag == nama) { frame = f; break }
                }
                if (frame == null || frame.lewati) continue
                val teksLangsung = bersihTeksHtml(frame.teks.toString())
                when (frame.tag) {
                    "ul", "ol" -> {
                        if (frame.itemDaftar.isNotEmpty()) {
                            tambah(Jenis.DAFTAR, frame.itemDaftar.first(), frame.gaya)
                        }
                    }
                    "li" -> {
                        val induk = stack.lastOrNull { it.tag == "ul" || it.tag == "ol" }
                        if (induk != null) {
                            if (teksLangsung.isNotEmpty()) induk.itemDaftar.add(teksLangsung)
                        } else if (teksLangsung.isNotEmpty()) {
                            tambah(Jenis.TEKS, teksLangsung, frame.gaya)
                        }
                    }
                    "button" -> {
                        if (teksLangsung.isNotEmpty()) tambah(Jenis.TOMBOL, teksLangsung, frame.gaya)
                    }
                    in teksTag -> {
                        if (teksLangsung.isNotEmpty()) tambah(Jenis.TEKS, teksLangsung, frame.gaya)
                    }
                }
            } else if (s.startsWith("<!") || s.startsWith("<?")) {
                continue
            } else {
                val mNama = Regex("""<\s*([a-zA-Z][a-zA-Z0-9]*)""").find(s) ?: continue
                val nama = mNama.groupValues[1].lowercase()
                val selfClose = s.trimEnd().endsWith("/>") || nama in voidTag
                val gayaGabung = mutableMapOf<String, String>()
                aturanGaya["tag:$nama"]?.let { gayaGabung.putAll(it) }
                val kelasElemen = attrTag(s, "class")?.split(Regex("""\s+""")) ?: emptyList()
                for (kl in kelasElemen) aturanGaya[kl]?.let { gayaGabung.putAll(it) }
                gayaGabung.putAll(parseGayaCss(attrTag(s, "style")))
                val gaya = gayaGabung
                val sembunyi = gaya["display"] == "none" || gaya["visibility"] == "hidden"
                val lewatiEfektif = nama in lewatiTag || sembunyi || stack.any { it.lewati }
                when (nama) {
                    "img" -> {
                        if (!lewatiEfektif) {
                            val alt = attrTag(s, "alt")
                                ?: attrTag(s, "src")?.substringAfterLast("/")?.takeIf { it.isNotEmpty() }
                                ?: "Gambar"
                            tambah(Jenis.GAMBAR, alt, gaya)
                        }
                    }
                    "input", "textarea", "select" -> {
                        if (!lewatiEfektif) {
                            val teksIn = attrTag(s, "placeholder") ?: attrTag(s, "value") ?: "Input"
                            tambah(Jenis.INPUT, teksIn, gaya)
                        }
                    }
                    else -> {
                        if (!selfClose) stack.addLast(Frame(nama, gaya, lewatiEfektif))
                    }
                }
            }
        } else {
            val atas = stack.lastOrNull() ?: continue
            if (atas.lewati) continue
            atas.teks.append(s)
        }
    }
    if (list.isEmpty()) return null
    return DesainImpor(list, aksenGlobal ?: 0xFF7C3AEDL, latarGlobal, terpotong)
}

fun imporHtmlCepat(teks: String, idAwal: Long): DesainImpor? {
    return try {
        val aksen = Regex("data-aksen=\"([^\"]*)\"").find(teks)?.groupValues?.get(1)
            ?.let { parseHex(it) } ?: 0xFF7C3AEDL
        val latar = Regex("data-latar=\"([^\"]*)\"").find(teks)?.groupValues?.get(1)
            ?.let { parseHex(it) } ?: 0xFF11141BL
        val tagRegex = Regex("<\\w+[^>]*data-jenis=\"([^\"]+)\"[^>]*>")
        val list = mutableListOf<Komponen>()
        var id = idAwal
        for (m in tagRegex.findAll(teks)) {
            val tag = m.value
            fun attr(nama: String): String? {
                val r = Regex("$nama=\"([^\"]*)\"").find(tag)
                return r?.groupValues?.get(1)
            }
            val jenis = try {
                Jenis.valueOf(attr("data-jenis") ?: "TEKS")
            } catch (e: Exception) {
                Jenis.TEKS
            }
            val warnaLatar = attr("data-warna-latar")?.let { parseHex(it) }
                ?: attr("data-warna")?.let { parseHex(it) }
                ?: 0xFF1E2433L
            list.add(
                Komponen(
                    id = id++,
                    jenis = jenis,
                    teks = unescapeHtml(attr("data-teks") ?: ""),
                    warnaLatar = warnaLatar,
                    warnaTeks = attr("data-warna-teks")?.let { parseHex(it) } ?: 0xFFE9EDF5L,
                    ukuranTeks = attr("data-ukuran")?.toFloatOrNull() ?: 16f,
                    radius = attr("data-radius")?.toIntOrNull() ?: 12,
                    padding = attr("data-padding")?.toIntOrNull() ?: 12,
                    lebarPenuh = (attr("data-lebar") ?: "penuh") != "setengah",
                    posX = attr("data-pos-x")?.toFloatOrNull() ?: 0f,
                    posY = attr("data-pos-y")?.toFloatOrNull() ?: 0f,
                    gradAwal = attr("data-grad-awal")?.takeIf { it.isNotEmpty() }?.let { parseHex(it) },
                    gradAkhir = attr("data-grad-akhir")?.takeIf { it.isNotEmpty() }?.let { parseHex(it) },
                    gradArah = attr("data-grad-arah") ?: "vertikal",
                    borderLebar = attr("data-border-lebar")?.toIntOrNull() ?: 0,
                    borderWarna = attr("data-border-warna")?.let { parseHex(it) } ?: 0xFF3A4358L
                )
            )
        }
        if (list.isEmpty()) null else DesainImpor(list, aksen, latar)
    } catch (e: Exception) {
        null
    }
}

data class DesainImpor(val komponen: List<Komponen>, val aksen: Long, val latar: Long, val terpotong: Boolean = false)

fun imporJson(teks: String, idAwal: Long): DesainImpor? {
    return try {
        val root = JSONObject(teks)
        val aksen = parseHex(root.optString("aksen", "#7C3AED")) ?: 0xFF7C3AEDL
        val latar = parseHex(root.optString("latarKanvas", "#11141B")) ?: 0xFF11141BL
        val arr = root.getJSONArray("komponen")
        val list = mutableListOf<Komponen>()
        var id = idAwal
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val jenis = try {
                Jenis.valueOf(o.optString("jenis", "TEKS"))
            } catch (e: Exception) {
                Jenis.TEKS
            }
            list.add(
                Komponen(
                    id = id++,
                    jenis = jenis,
                    teks = o.optString("teks", ""),
                    warnaLatar = parseHex(o.optString("warnaLatar", "#1E2433")) ?: 0xFF1E2433L,
                    warnaTeks = parseHex(o.optString("warnaTeks", "#E9EDF5")) ?: 0xFFE9EDF5L,
                    ukuranTeks = o.optDouble("ukuranTeks", 16.0).toFloat(),
                    radius = o.optInt("radius", 12),
                    padding = o.optInt("padding", 12),
                    lebarPenuh = o.optBoolean("lebarPenuh", true),
                    posX = o.optDouble("posX", 0.0).toFloat(),
                    posY = o.optDouble("posY", 0.0).toFloat(),
                    gradAwal = o.optString("gradAwal", "").let { if (it.isEmpty()) null else parseHex(it) },
                    gradAkhir = o.optString("gradAkhir", "").let { if (it.isEmpty()) null else parseHex(it) },
                    gradArah = o.optString("gradArah", "vertikal"),
                    borderLebar = o.optInt("borderLebar", 0),
                    borderWarna = parseHex(o.optString("borderWarna", "#3A4358")) ?: 0xFF3A4358L
                )
            )
        }
        DesainImpor(list, aksen, latar)
    } catch (e: Exception) {
        null
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { UIEditorApp() }
    }
}

@Composable
fun UIEditorApp() {
    val context = LocalContext.current
    val daftar = remember { mutableStateListOf<Komponen>() }
    // Komponen contoh hanya sekali: saat pertama dibuka dan daftar masih kosong.
    // Setelah Bos menghapus semuanya dengan sengaja, contoh tidak muncul lagi.
    LaunchedEffect(Unit) {
        val prefs = context.getSharedPreferences("ui_editor", Context.MODE_PRIVATE)
        if (!prefs.getBoolean("contoh_sudah_ditampilkan", false) && daftar.isEmpty()) {
            daftar.addAll(komponenContoh())
            prefs.edit().putBoolean("contoh_sudah_ditampilkan", true).apply()
        }
    }
    var terpilih by remember { mutableStateOf<Long?>(null) }
    var aksen by remember { mutableStateOf(0xFF7C3AEDL) }
    var latarKanvas by remember { mutableStateOf(0xFF11141BL) }
    var idBerikutnya by remember { mutableStateOf(100L) }
    var tampilEkspor by remember { mutableStateOf(false) }
    var tampilImpor by remember { mutableStateOf(false) }
    var tampilEdit by remember { mutableStateOf(false) }
    var ukuranKanvas by remember { mutableStateOf(IntSize.Zero) }
    var teksImpor by remember { mutableStateOf("") }

    fun perbarui(id: Long, ubah: (Komponen) -> Komponen) {
        val i = daftar.indexOfFirst { it.id == id }
        if (i >= 0) daftar[i] = ubah(daftar[i])
    }

    fun pindah(id: Long, arah: Int) {
        val i = daftar.indexOfFirst { it.id == id }
        val j = i + arah
        if (i < 0 || j < 0 || j >= daftar.size) return
        val tmp = daftar[i]
        daftar[i] = daftar[j]
        daftar[j] = tmp
    }

    val terpilihKomponen = daftar.firstOrNull { it.id == terpilih }

    fun jalankanImpor(teks: String) {
        val tempel = teks.trim()
        if (tempel.isEmpty()) {
            Toast.makeText(context, "Tempel dulu isi file atau pilih file", Toast.LENGTH_SHORT).show()
            return
        }
        val hasil: DesainImpor?
        val pesanGagal: String
        if (tempel.startsWith("<")) {
            hasil = imporHtml(tempel, idBerikutnya)
            pesanGagal = "Tidak ada elemen yang bisa dibaca \u2014 tempel file HTML lengkapnya atau pakai Pilih file"
        } else if (tempel.startsWith("{")) {
            hasil = imporJson(tempel, idBerikutnya)
            pesanGagal = "JSON tidak valid"
        } else {
            hasil = null
            pesanGagal = "Tidak ada elemen yang bisa dibaca \u2014 tempel file HTML lengkapnya atau pakai Pilih file"
        }
        if (hasil == null) {
            Toast.makeText(context, pesanGagal, Toast.LENGTH_SHORT).show()
        } else {
            daftar.clear()
            daftar.addAll(hasil.komponen)
            idBerikutnya += hasil.komponen.size + 1
            aksen = hasil.aksen
            latarKanvas = hasil.latar
            terpilih = null
            teksImpor = ""
            tampilImpor = false
            val pesanSukses = if (tempel.startsWith("<")) {
                if (hasil.terpotong) "Dimuat 40 komponen pertama"
                else "HTML dimuat: ${hasil.komponen.size} komponen"
            } else {
                "Desain dimuat"
            }
            Toast.makeText(context, pesanSukses, Toast.LENGTH_SHORT).show()
        }
    }

    val pilihFile = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        try {
            val isi = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: ""
            if (isi.isBlank()) {
                Toast.makeText(context, "File kosong", Toast.LENGTH_SHORT).show()
            } else {
                jalankanImpor(isi)
            }
        } catch (e: Exception) {
            Toast.makeText(context, "Gagal membaca file", Toast.LENGTH_SHORT).show()
        }
    }

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Color(aksen),
            secondary = Color(aksen),
            background = Color(0xFF0B0E13),
            surface = Color(0xFF171C28),
            onBackground = Color(0xFFE9EDF5),
            onSurface = Color(0xFFE9EDF5)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0B0E13))
        ) {
            // Kanvas preview — posisi bebas, komponen bisa digeser seperti bubble chat
            val densityKanvas = LocalDensity.current
            val lebarKanvasDp = with(densityKanvas) { ukuranKanvas.width.toDp().value }
            val tinggiKanvasDp = with(densityKanvas) { ukuranKanvas.height.toDp().value }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(Color(latarKanvas))
                    .onSizeChanged { ukuranKanvas = it }
            ) {
                if (daftar.isEmpty()) {
                    Text(
                        "Kanvas kosong. Tambah komponen dari panel di bawah.",
                        color = Color(0xFF8B96AB),
                        fontSize = 14.sp,
                        modifier = Modifier.padding(16.dp)
                    )
                }
                for (k in daftar) {
                    TampilKomponen(
                        k = k,
                        dipilih = k.id == terpilih,
                        aksen = aksen,
                        onPilih = { terpilih = k.id; tampilEdit = true },
                        onGeser = { dx, dy ->
                            perbarui(k.id) { komp ->
                                komp.copy(
                                    posX = (komp.posX + dx).coerceIn(0f, (lebarKanvasDp - 48f).coerceAtLeast(0f)),
                                    posY = (komp.posY + dy).coerceIn(0f, (tinggiKanvasDp - 48f).coerceAtLeast(0f))
                                )
                            }
                        }
                    )
                }
            }

            // Panel bawah: pil tambah komponen + warna global
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF171C28))
                    .padding(12.dp)
            ) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (jenis in Jenis.values()) {
                        Button(
                            onClick = {
                                val posXBaru = 16f + (daftar.size % 4) * 24f
                                val posYBaru = 16f + (daftar.size % 5) * 32f
                                val baru = komponenBaru(idBerikutnya, jenis, aksen, posXBaru, posYBaru)
                                idBerikutnya += 1
                                daftar.add(baru)
                                terpilih = baru.id
                            },
                            modifier = Modifier.height(32.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
                        ) {
                            Text(
                                when (jenis) {
                                    Jenis.TEKS -> "Teks"
                                    Jenis.TOMBOL -> "Tombol"
                                    Jenis.GAMBAR -> "Gambar"
                                    Jenis.KARTU -> "Kartu"
                                    Jenis.DAFTAR -> "Daftar"
                                    Jenis.INPUT -> "Input"
                                },
                                fontSize = 12.sp
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                Text("Aksen", color = Color(0xFF8B96AB), fontSize = 12.sp)
                BarisWarna(aksen) { aksen = it }
                Spacer(Modifier.height(6.dp))
                Text("Latar kanvas", color = Color(0xFF8B96AB), fontSize = 12.sp)
                BarisWarna(latarKanvas) { latarKanvas = it }
            }

            // Bar aksi bawah — selalu terlihat, di luar scroll panel editor
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF171C28))
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { tampilEkspor = true },
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                ) { Text("Ekspor", fontWeight = FontWeight.Bold, fontSize = 16.sp) }
                Button(
                    onClick = { tampilImpor = true },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2A3145)),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                ) { Text("Impor", fontWeight = FontWeight.Bold, fontSize = 16.sp) }
            }

            // Dialog Edit komponen (dibuka dengan ketuk komponen di kanvas)
            if (tampilEdit && terpilihKomponen != null) {
                val k = terpilihKomponen
                AlertDialog(
                    onDismissRequest = { tampilEdit = false; terpilih = null },
                    title = { Text("Edit komponen") },
                    text = {
                        Column(
                            modifier = Modifier.verticalScroll(rememberScrollState())
                        ) {
                            OutlinedTextField(
                                value = k.teks,
                                onValueChange = { baru -> perbarui(k.id) { komp -> komp.copy(teks = baru) } },
                                label = { Text("Teks") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(8.dp))
                            Text("Warna latar", color = Color(0xFF8B96AB), fontSize = 12.sp)
                            BarisWarna(k.warnaLatar) { warnaBaru -> perbarui(k.id) { it.copy(warnaLatar = warnaBaru) } }
                            KolomHex("Hex warna latar", k.warnaLatar) { warnaBaru -> perbarui(k.id) { it.copy(warnaLatar = warnaBaru) } }
                            Spacer(Modifier.height(6.dp))
                            Text("Warna teks", color = Color(0xFF8B96AB), fontSize = 12.sp)
                            BarisWarna(k.warnaTeks) { warnaBaru -> perbarui(k.id) { it.copy(warnaTeks = warnaBaru) } }
                            KolomHex("Hex warna teks", k.warnaTeks) { warnaBaru -> perbarui(k.id) { it.copy(warnaTeks = warnaBaru) } }
                            Spacer(Modifier.height(8.dp))
                            BarisSlider("Ukuran teks", k.ukuranTeks, 10f, 28f, "sp") { nilai ->
                                perbarui(k.id) { it.copy(ukuranTeks = nilai) }
                            }
                            BarisSlider("Radius sudut", k.radius.toFloat(), 0f, 28f, "dp") { nilai ->
                                perbarui(k.id) { it.copy(radius = nilai.toInt()) }
                            }
                            BarisSlider("Padding", k.padding.toFloat(), 0f, 24f, "dp") { nilai ->
                                perbarui(k.id) { it.copy(padding = nilai.toInt()) }
                            }
                            Spacer(Modifier.height(8.dp))
                            Text("Lebar", color = Color(0xFF8B96AB), fontSize = 12.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { perbarui(k.id) { it.copy(lebarPenuh = true) } },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (k.lebarPenuh) Color(aksen) else Color(0xFF2A3145)
                                    )
                                ) { Text("Penuh") }
                                Button(
                                    onClick = { perbarui(k.id) { it.copy(lebarPenuh = false) } },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (!k.lebarPenuh) Color(aksen) else Color(0xFF2A3145)
                                    )
                                ) { Text("Setengah") }
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("Pakai gradien", color = Color.White, fontSize = 13.sp, modifier = Modifier.weight(1f))
                                Switch(
                                    checked = k.gradAwal != null && k.gradAkhir != null,
                                    onCheckedChange = { nyala ->
                                        if (nyala) perbarui(k.id) {
                                            it.copy(
                                                gradAwal = it.gradAwal ?: aksen,
                                                gradAkhir = it.gradAkhir ?: it.warnaLatar,
                                                gradArah = it.gradArah
                                            )
                                        } else perbarui(k.id) { it.copy(gradAwal = null, gradAkhir = null) }
                                    }
                                )
                            }
                            if (k.gradAwal != null && k.gradAkhir != null) {
                                Spacer(Modifier.height(6.dp))
                                Text("Warna awal gradien", color = Color(0xFF8B96AB), fontSize = 12.sp)
                                BarisWarna(k.gradAwal) { warnaBaru -> perbarui(k.id) { it.copy(gradAwal = warnaBaru) } }
                                KolomHex("Hex warna awal", k.gradAwal) { warnaBaru -> perbarui(k.id) { it.copy(gradAwal = warnaBaru) } }
                                Spacer(Modifier.height(6.dp))
                                Text("Warna akhir gradien", color = Color(0xFF8B96AB), fontSize = 12.sp)
                                BarisWarna(k.gradAkhir) { warnaBaru -> perbarui(k.id) { it.copy(gradAkhir = warnaBaru) } }
                                KolomHex("Hex warna akhir", k.gradAkhir) { warnaBaru -> perbarui(k.id) { it.copy(gradAkhir = warnaBaru) } }
                                Spacer(Modifier.height(6.dp))
                                Text("Arah gradien", color = Color(0xFF8B96AB), fontSize = 12.sp)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { perbarui(k.id) { it.copy(gradArah = "vertikal") } },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (k.gradArah == "vertikal") Color(aksen) else Color(0xFF2A3145)
                                        )
                                    ) { Text("Atas-Bawah", fontSize = 12.sp) }
                                    Button(
                                        onClick = { perbarui(k.id) { it.copy(gradArah = "horizontal") } },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (k.gradArah == "horizontal") Color(aksen) else Color(0xFF2A3145)
                                        )
                                    ) { Text("Kiri-Kanan", fontSize = 12.sp) }
                                    Button(
                                        onClick = { perbarui(k.id) { it.copy(gradArah = "diagonal") } },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (k.gradArah == "diagonal") Color(aksen) else Color(0xFF2A3145)
                                        )
                                    ) { Text("Diagonal", fontSize = 12.sp) }
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Text("Border", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            BarisSlider("Lebar border", k.borderLebar.toFloat(), 0f, 8f, "dp") { nilai ->
                                perbarui(k.id) { it.copy(borderLebar = nilai.toInt()) }
                            }
                            if (k.borderLebar > 0) {
                                Text("Warna border", color = Color(0xFF8B96AB), fontSize = 12.sp)
                                BarisWarna(k.borderWarna) { warnaBaru -> perbarui(k.id) { it.copy(borderWarna = warnaBaru) } }
                                KolomHex("Hex warna border", k.borderWarna) { warnaBaru -> perbarui(k.id) { it.copy(borderWarna = warnaBaru) } }
                            }
                            Spacer(Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { pindah(k.id, -1) }, modifier = Modifier.weight(1f)) { Text("Naik") }
                                Button(onClick = { pindah(k.id, 1) }, modifier = Modifier.weight(1f)) { Text("Turun") }
                                Button(
                                    onClick = {
                                        daftar.remove(k)
                                        terpilih = null
                                        tampilEdit = false
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                                    modifier = Modifier.weight(1f)
                                ) { Text("Hapus") }
                            }
                        }
                    },
                    confirmButton = {},
                    dismissButton = {
                        TextButton(onClick = { tampilEdit = false; terpilih = null }) { Text("Tutup") }
                    }
                )
            }

            // Dialog Ekspor
            if (tampilEkspor) {
                AlertDialog(
                    onDismissRequest = { tampilEkspor = false },
                    title = { Text("Ekspor desain") },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    salin(context, "XML layout", eksporXml(daftar, aksen, latarKanvas))
                                    tampilEkspor = false
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Salin XML") }
                            Button(
                                onClick = {
                                    bagikan(context, "Layout XML — UI Editor", eksporXml(daftar, aksen, latarKanvas))
                                    tampilEkspor = false
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Bagikan XML") }
                            Button(
                                onClick = {
                                    salin(context, "Kode Compose", eksporCompose(daftar, aksen, latarKanvas))
                                    tampilEkspor = false
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Salin Compose") }
                            Button(
                                onClick = {
                                    bagikan(context, "Kode Compose — UI Editor", eksporCompose(daftar, aksen, latarKanvas))
                                    tampilEkspor = false
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Bagikan Compose") }
                            Button(
                                onClick = {
                                    salin(context, "JSON desain", eksporJson(daftar, aksen, latarKanvas))
                                    tampilEkspor = false
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Salin JSON") }
                            Button(
                                onClick = {
                                    salin(context, "HTML desain", eksporHtml(daftar, aksen, latarKanvas))
                                    tampilEkspor = false
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Salin HTML") }
                            Button(
                                onClick = {
                                    bagikan(context, "Desain HTML — UI Editor", eksporHtml(daftar, aksen, latarKanvas))
                                    tampilEkspor = false
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Bagikan HTML") }
                        }
                    },
                    confirmButton = {},
                    dismissButton = {
                        TextButton(onClick = { tampilEkspor = false }) { Text("Tutup") }
                    }
                )
            }

            // Dialog Impor
            if (tampilImpor) {
                AlertDialog(
                    onDismissRequest = { tampilImpor = false },
                    title = { Text("Impor desain") },
                    text = {
                        Column {
                            Text(
                                "Tempel JSON desain, HTML hasil ekspor, atau HTML apa pun. Terdeteksi otomatis.",
                                color = Color(0xFF8B96AB),
                                fontSize = 12.sp
                            )
                            Spacer(Modifier.height(8.dp))
                            Button(
                                onClick = { pilihFile.launch("*/*") },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Pilih file") }
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                value = teksImpor,
                                onValueChange = { teksImpor = it },
                                placeholder = { Text("{\"versi\": 1, ...} atau <!DOCTYPE html>...") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(180.dp),
                                minLines = 6
                            )
                        }
                    },
                    confirmButton = {
                        TextButton(
                            onClick = { jalankanImpor(teksImpor) }
                        ) { Text("Muat") }
                    },
                    dismissButton = {
                        TextButton(onClick = { tampilImpor = false }) { Text("Batal") }
                    }
                )
            }
        }
    }
}

@Composable
fun TampilKomponen(k: Komponen, dipilih: Boolean, aksen: Long, onPilih: () -> Unit, onGeser: (Float, Float) -> Unit) {
    val bentuk = RoundedCornerShape(k.radius.dp)
    val lebar = if (k.lebarPenuh) Modifier.fillMaxWidth() else Modifier.fillMaxWidth(0.5f)
    val density = LocalDensity.current
    val dasar = lebar
        .clip(bentuk)
        .then(
            if (k.gradAwal != null && k.gradAkhir != null)
                Modifier.background(brushGradien(k.gradAwal, k.gradAkhir, k.gradArah), bentuk)
            else
                Modifier.background(Color(k.warnaLatar))
        )
        .offset { IntOffset(k.posX.dp.roundToPx(), k.posY.dp.roundToPx()) }
        .pointerInput(k.id) {
            awaitEachGesture {
                val down = awaitFirstDown()
                val mulaiDrag = awaitTouchSlopOrCancellation(down.id) { change, _ ->
                    change.consume()
                }
                if (mulaiDrag != null) {
                    drag(mulaiDrag.id) { change ->
                        val delta = change.positionChange()
                        change.consume()
                        with(density) {
                            onGeser(delta.x.toDp().value, delta.y.toDp().value)
                        }
                    }
                } else {
                    onPilih()
                }
            }
        }
        .then(
            when {
                dipilih -> Modifier.border(2.dp, Color(aksen), bentuk)
                k.borderLebar > 0 -> Modifier.border(k.borderLebar.dp, Color(k.borderWarna), bentuk)
                else -> Modifier
            }
        )
    when (k.jenis) {
        Jenis.TEKS -> {
            Box(dasar.padding(k.padding.dp)) {
                Text(k.teks, color = Color(k.warnaTeks), fontSize = k.ukuranTeks.sp)
            }
        }
        Jenis.TOMBOL -> {
            Box(dasar.padding(k.padding.dp), contentAlignment = Alignment.Center) {
                Text(k.teks, color = Color(k.warnaTeks), fontSize = k.ukuranTeks.sp, fontWeight = FontWeight.Bold)
            }
        }
        Jenis.GAMBAR -> {
            Box(dasar.height(96.dp), contentAlignment = Alignment.Center) {
                Text(k.teks, color = Color(k.warnaTeks), fontSize = k.ukuranTeks.sp)
            }
        }
        Jenis.KARTU -> {
            Column(dasar.padding(k.padding.dp)) {
                Text(k.teks, color = Color(k.warnaTeks), fontSize = k.ukuranTeks.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                for (i in 1..3) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(Color(aksen))
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Item $i", color = Color(k.warnaTeks), fontSize = 14.sp)
                    }
                    if (i < 3) Spacer(Modifier.height(6.dp))
                }
            }
        }
        Jenis.DAFTAR -> {
            Column(dasar.padding(k.padding.dp)) {
                Text(k.teks, color = Color(k.warnaTeks), fontSize = k.ukuranTeks.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                for (i in 1..3) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF2A3145))
                        )
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text("Item $i", color = Color(k.warnaTeks), fontSize = 14.sp)
                            Text("Deskripsi item $i", color = Color(k.warnaTeks).copy(alpha = 0.7f), fontSize = 12.sp)
                        }
                    }
                    if (i < 3) Spacer(Modifier.height(6.dp))
                }
            }
        }
        Jenis.INPUT -> {
            Box(
                dasar
                    .border(1.dp, Color(0xFF3A4358), bentuk)
                    .padding(k.padding.dp)
            ) {
                Text(k.teks, color = Color(k.warnaTeks).copy(alpha = 0.6f), fontSize = k.ukuranTeks.sp)
            }
        }
    }
}

@Composable
fun BarisWarna(pilihan: Long, onPilih: (Long) -> Unit) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        for ((_, hex) in PALET) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color(hex))
                    .border(
                        if (pilihan == hex) 2.dp else 1.dp,
                        if (pilihan == hex) Color.White else Color(0xFF3A4358),
                        CircleShape
                    )
                    .clickable { onPilih(hex) }
            )
        }
    }
}

@Composable
fun KolomHex(label: String, nilai: Long, onTerapkan: (Long) -> Unit) {
    var teks by remember(nilai) { mutableStateOf(nilai.keHex()) }
    val context = LocalContext.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(top = 6.dp)
    ) {
        OutlinedTextField(
            value = teks,
            onValueChange = { teks = it },
            label = { Text(label) },
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
        Button(
            onClick = {
                val parsed = parseHex(teks)
                if (parsed != null) {
                    onTerapkan(parsed)
                } else {
                    Toast.makeText(context, "Format hex salah, contoh #7C3AED", Toast.LENGTH_SHORT).show()
                }
            }
        ) { Text("OK") }
    }
}

@Composable
fun BarisSlider(label: String, nilai: Float, min: Float, max: Float, satuan: String, onUbah: (Float) -> Unit) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, color = Color(0xFF8B96AB), fontSize = 12.sp)
            Text("${nilai.toInt()}$satuan", color = Color.White, fontSize = 12.sp)
        }
        Slider(
            value = nilai,
            onValueChange = onUbah,
            valueRange = min..max
        )
    }
}
