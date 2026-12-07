package com.example.archivadoresmuni

import android.content.ContentValues
import android.content.Context
import android.provider.MediaStore
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.Calendar
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object Repositorio {

    fun anioActual(): Int = Calendar.getInstance().get(Calendar.YEAR)

    private fun archivo(context: Context, anio: Int) =
        File(context.filesDir, "registros_$anio.txt")

    // Recupera los registros guardados antes de separar por año
    private fun migrarAntiguo(context: Context) {
        val viejo = File(context.filesDir, "registros.txt")
        val nuevo = archivo(context, anioActual())
        if (viejo.exists() && !nuevo.exists()) viejo.renameTo(nuevo)
    }

    fun leer(context: Context, anio: Int): MutableList<List<String>> {
        migrarAntiguo(context)
        val f = archivo(context, anio)
        if (!f.exists()) return mutableListOf()
        return f.readLines()
            .filter { it.isNotBlank() }
            .map { it.split("\t") }
            .filter { it.size == 8 }
            .toMutableList()
    }

    fun aniosDisponibles(context: Context): List<Int> {
        migrarAntiguo(context)
        val patron = Regex("registros_(\\d{4})\\.txt")
        return (context.filesDir.listFiles() ?: emptyArray())
            .mapNotNull { patron.matchEntire(it.name)?.groupValues?.get(1)?.toInt() }
            .filter { leer(context, it).isNotEmpty() }
            .sortedDescending()
    }

    // IP + SERENAZGO + AMBIENTE + BARRIDOS + PARQUES
    fun total(fila: List<String>): Double =
        fila.subList(3, 8).fold(0.0) { acc, s -> acc + (s.toDoubleOrNull() ?: 0.0) }

    fun agregar(context: Context, anio: Int, fila: List<String>) {
        val lista = leer(context, anio)
        lista.add(fila)
        guardarTodo(context, anio, lista)
    }

    fun actualizar(context: Context, anio: Int, indice: Int, fila: List<String>) {
        val lista = leer(context, anio)
        lista[indice] = fila
        guardarTodo(context, anio, lista)
    }

    fun eliminar(context: Context, anio: Int, indice: Int) {
        val lista = leer(context, anio)
        lista.removeAt(indice)
        guardarTodo(context, anio, lista)
    }

    private fun guardarTodo(context: Context, anio: Int, registros: List<List<String>>) {
        archivo(context, anio).writeText(
            registros.joinToString("") { it.joinToString("\t") + "\n" }
        )
        guardarEnDescargas(context, "data$anio.xlsx", generarXlsx(registros))
    }

    // ---------- Excel ----------

    private fun esc(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")

    private fun celdaTexto(ref: String, texto: String) =
        "<c r=\"$ref\" t=\"inlineStr\"><is><t>${esc(texto)}</t></is></c>"

    private fun celdaNumero(ref: String, valor: String): String {
        val n = valor.toDoubleOrNull() ?: return ""
        return "<c r=\"$ref\"><v>$n</v></c>"
    }

    private fun generarXlsx(registros: List<List<String>>): ByteArray {
        val encabezados = listOf(
            "N°", "ID", "NOMBRES", "COD. BOLETA", "IP",
            "SERENAZGO", "AMBIENTE", "BARRIDO", "PARQUES", "TOTAL"
        )
        val letras = "ABCDEFGHIJ"

        val hoja = StringBuilder()
        hoja.append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>")
        hoja.append("<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\"><sheetData>")
        hoja.append("<row r=\"1\">")
        encabezados.forEachIndexed { i, t -> hoja.append(celdaTexto("${letras[i]}1", t)) }
        hoja.append("</row>")

        registros.forEachIndexed { idx, f ->
            val r = idx + 2
            hoja.append("<row r=\"$r\">")
            hoja.append("<c r=\"A$r\"><v>${idx + 1}</v></c>")
            hoja.append(celdaTexto("B$r", f[0]))
            hoja.append(celdaTexto("C$r", f[1]))
            hoja.append(celdaTexto("D$r", f[2]))
            hoja.append(celdaNumero("E$r", f[3]))
            hoja.append(celdaNumero("F$r", f[4]))
            hoja.append(celdaNumero("G$r", f[5]))
            hoja.append(celdaNumero("H$r", f[6]))
            hoja.append(celdaNumero("I$r", f[7]))
            hoja.append("<c r=\"J$r\"><f>SUM(E$r:I$r)</f></c>")
            hoja.append("</row>")
        }
        hoja.append("</sheetData></worksheet>")

        val cabecera = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
        val contentTypes = cabecera +
                "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">" +
                "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>" +
                "<Default Extension=\"xml\" ContentType=\"application/xml\"/>" +
                "<Override PartName=\"/xl/workbook.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/>" +
                "<Override PartName=\"/xl/worksheets/sheet1.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>" +
                "</Types>"
        val rels = cabecera +
                "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">" +
                "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"xl/workbook.xml\"/>" +
                "</Relationships>"
        val workbook = cabecera +
                "<workbook xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\">" +
                "<sheets><sheet name=\"Hoja1\" sheetId=\"1\" r:id=\"rId1\"/></sheets><calcPr fullCalcOnLoad=\"1\"/></workbook>"
        val workbookRels = cabecera +
                "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">" +
                "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet1.xml\"/>" +
                "</Relationships>"

        val salida = ByteArrayOutputStream()
        ZipOutputStream(salida).use { zip ->
            fun agregar(nombre: String, contenido: String) {
                zip.putNextEntry(ZipEntry(nombre))
                zip.write(contenido.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
            agregar("[Content_Types].xml", contentTypes)
            agregar("_rels/.rels", rels)
            agregar("xl/workbook.xml", workbook)
            agregar("xl/_rels/workbook.xml.rels", workbookRels)
            agregar("xl/worksheets/sheet1.xml", hoja.toString())
        }
        return salida.toByteArray()
    }

    private fun guardarEnDescargas(context: Context, nombre: String, bytes: ByteArray) {
        val resolver = context.contentResolver
        resolver.delete(
            MediaStore.Downloads.EXTERNAL_CONTENT_URI,
            "${MediaStore.Downloads.DISPLAY_NAME} = ?",
            arrayOf(nombre)
        )
        val valores = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, nombre)
            put(MediaStore.Downloads.MIME_TYPE, "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
            put(MediaStore.Downloads.RELATIVE_PATH, "Download")
        }
        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, valores)
            ?: throw Exception("No se pudo crear el archivo")
        resolver.openOutputStream(uri)?.use { it.write(bytes) }
    }
}