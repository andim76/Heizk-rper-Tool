package de.andim76.heizkortool

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import de.andim76.heizkortool.data.Heizkoerper
import java.io.ByteArrayOutputStream
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object HtmlExporter {

    fun generateHtml(context: Context, items: List<Heizkoerper>): String {
        val date = SimpleDateFormat("dd.MM.yyyy", Locale.GERMAN).format(Date())
        val grouped = items.groupBy { it.geschoss }

        return buildString {
            append(htmlHeader(date, items.size))

            for ((geschoss, list) in grouped.entries.sortedBy { geschossOrder(it.key) }) {
                append("<h2>$geschoss <span class=\"badge\">${list.size}</span></h2>")

                val byRoom = list.groupBy { it.raum }
                for ((raum, roomList) in byRoom) {
                    if (byRoom.size > 1 || roomList.first().raum != geschoss) {
                        append("<h3>$raum</h3>")
                    }
                    roomList.forEachIndexed { idx, hk ->
                        val num = if (roomList.size > 1) idx + 1 else null
                        append(renderCard(hk, num))
                    }
                }
            }

            append("</body></html>")
        }
    }

    private fun geschossOrder(g: String): Int = when (g) {
        "KG" -> 0; "EG" -> 1; "OG1" -> 2; "OG2" -> 3; "OG3" -> 4; "DG" -> 5; else -> 99
    }

    private fun renderCard(hk: Heizkoerper, number: Int?): String {
        val label = if (number != null) "Heizkörper $number" else "Heizkörper"
        val photoHtml = buildPhotoHtml(hk.bildPfad)
        val masz = if (hk.breite > 0 || hk.hoehe > 0 || hk.tiefe > 0)
            "B: ${hk.breite} cm &times; H: ${hk.hoehe} cm &times; T: ${hk.tiefe} cm"
        else "–"

        return """
            <div class="card">
              <div class="card-title">$label</div>
              <div class="card-inner">
                <div class="photo-col">$photoHtml</div>
                <div class="data-col">
                  <table>
                    <tr><th>Standort</th><td>${hk.geschoss}, ${hk.raum}</td></tr>
                    <tr><th>Maße (B×H×T)</th><td>$masz</td></tr>
                    <tr><th>Typ</th><td>${hk.typ.ifEmpty { "–" }}</td></tr>
                    <tr><th>Ventiltyp</th><td>${hk.ventilTyp.ifEmpty { "–" }}</td></tr>
                    <tr><th>Ventil DN</th><td>${hk.ventilDn.ifEmpty { "–" }}</td></tr>
                    ${if (hk.notizen.isNotEmpty()) "<tr><th>Notizen</th><td>${escapeHtml(hk.notizen)}</td></tr>" else ""}
                  </table>
                </div>
              </div>
            </div>
        """.trimIndent()
    }

    private fun buildPhotoHtml(path: String?): String {
        if (!path.isNullOrEmpty() && File(path).exists()) {
            val b64 = encodeToBase64(path)
            if (b64 != null) {
                return """<img src="data:image/jpeg;base64,$b64" alt="Foto">"""
            }
        }
        return """<div class="no-photo">Kein Foto</div>"""
    }

    private fun encodeToBase64(path: String): String? = try {
        val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
        val bmp = BitmapFactory.decodeFile(path, opts) ?: return null
        ByteArrayOutputStream().use { out ->
            bmp.compress(Bitmap.CompressFormat.JPEG, 75, out)
            bmp.recycle()
            Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
        }
    } catch (e: Exception) {
        null
    }

    private fun escapeHtml(s: String) = s
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\n", "<br>")

    private fun htmlHeader(date: String, count: Int) = """
        <!DOCTYPE html>
        <html lang="de">
        <head>
          <meta charset="UTF-8">
          <meta name="viewport" content="width=device-width, initial-scale=1.0">
          <title>Heizkörperliste</title>
          <style>
            * { box-sizing: border-box; margin: 0; padding: 0; }
            body { font-family: Arial, Helvetica, sans-serif; color: #333; background: #f4f6f8; }
            .header { background: #1565C0; color: white; padding: 24px 20px 16px; }
            .header h1 { font-size: 22px; margin-bottom: 6px; }
            .header p { font-size: 13px; opacity: .85; }
            h2 { font-size: 17px; color: #1565C0; background: #E3F2FD;
                 padding: 8px 16px; margin: 16px 12px 6px; border-radius: 6px;
                 display: flex; align-items: center; gap: 8px; }
            h3 { font-size: 15px; color: #555; margin: 10px 16px 4px; }
            .badge { background: #1565C0; color: white; border-radius: 12px;
                     font-size: 12px; padding: 2px 8px; }
            .card { background: white; border-radius: 8px; margin: 8px 12px;
                    padding: 14px; box-shadow: 0 1px 4px rgba(0,0,0,.12);
                    page-break-inside: avoid; }
            .card-title { font-weight: bold; font-size: 14px; color: #444;
                           margin-bottom: 10px; border-bottom: 1px solid #eee; padding-bottom: 6px; }
            .card-inner { display: flex; gap: 14px; }
            .photo-col { flex-shrink: 0; }
            .photo-col img { width: 180px; height: 135px; object-fit: cover;
                              border-radius: 5px; border: 1px solid #ddd; display: block; }
            .no-photo { width: 180px; height: 135px; background: #f0f0f0;
                         border: 1px dashed #bbb; border-radius: 5px;
                         display: flex; align-items: center; justify-content: center;
                         color: #aaa; font-size: 12px; }
            .data-col { flex: 1; }
            table { width: 100%; border-collapse: collapse; font-size: 13px; }
            th { text-align: left; color: #666; font-weight: bold;
                  width: 38%; padding: 4px 6px; border-bottom: 1px solid #f0f0f0; vertical-align: top; }
            td { padding: 4px 6px; border-bottom: 1px solid #f0f0f0; }
            @media print {
              body { background: white; }
              .card { box-shadow: none; border: 1px solid #ddd; break-inside: avoid; }
              h2 { background: #e8f0fe !important; -webkit-print-color-adjust: exact; print-color-adjust: exact; }
            }
            @media (max-width: 500px) {
              .card-inner { flex-direction: column; }
              .photo-col img, .no-photo { width: 100%; height: 180px; }
            }
          </style>
        </head>
        <body>
          <div class="header">
            <h1>Heizkörperliste</h1>
            <p>Datum: $date &nbsp;|&nbsp; Anzahl Heizkörper: <strong>$count</strong></p>
          </div>
    """.trimIndent()
}
