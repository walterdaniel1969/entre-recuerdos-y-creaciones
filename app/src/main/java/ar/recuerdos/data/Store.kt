package ar.recuerdos.data

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.util.Base64
import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.security.SecureRandom
import java.text.DateFormat
import java.util.Date
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/** Preferencias de lectura que se aplican a toda la app. */
data class Ajustes(
    val escalaTexto: Float = 1.15f,
    val altoContraste: Boolean = false,
    val lecturaAutomatica: Boolean = false,
)

/** Resultado de un intento de PIN. */
sealed interface PinResultado {
    data object Correcto : PinResultado
    data class Incorrecto(val restantes: Int) : PinResultado
    data class Bloqueado(val segundos: Int) : PinResultado
}

class Store(context: Context) {
    private val context = context.applicationContext
    private val db = Base.get(this.context)
    val dao = db.dao()
    // Mismo archivo de preferencias que la v2.0: el PIN existente sigue funcionando.
    private val prefs = this.context.getSharedPreferences("config_v2", Context.MODE_PRIVATE)

    // ---------- Ajustes de accesibilidad ----------

    private val _ajustes = MutableStateFlow(
        Ajustes(
            escalaTexto = prefs.getFloat("escala", 1.15f),
            altoContraste = prefs.getBoolean("contraste", false),
            lecturaAutomatica = prefs.getBoolean("lectura_auto", false),
        )
    )
    val ajustes: StateFlow<Ajustes> = _ajustes.asStateFlow()

    fun actualizar(a: Ajustes) {
        _ajustes.value = a
        prefs.edit()
            .putFloat("escala", a.escalaTexto)
            .putBoolean("contraste", a.altoContraste)
            .putBoolean("lectura_auto", a.lecturaAutomatica)
            .apply()
    }

    // ---------- Bienvenida ----------

    fun introVista() = prefs.getBoolean("intro_vista", false)
    fun marcarIntro() = prefs.edit().putBoolean("intro_vista", true).apply()

    // ---------- PIN del coordinador ----------

    fun hasPin(): Boolean = prefs.contains("hash")

    fun createPin(pin: String) {
        require(pin.length in 4..8 && pin.all(Char::isDigit))
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        prefs.edit()
            .putString("salt", Base64.encodeToString(salt, Base64.NO_WRAP))
            .putString("hash", hash(pin, salt))
            .putInt("fallos", 0).putLong("bloqueo", 0)
            .apply()
    }

    /**
     * Verifica el PIN. A diferencia de la v2.0, el bloqueo se guarda en disco
     * (cerrar la app no lo reinicia) y la espera crece con cada serie de fallos.
     */
    fun checkPin(pin: String, ahora: Long = System.currentTimeMillis()): PinResultado {
        val hasta = prefs.getLong("bloqueo", 0)
        if (ahora < hasta) return PinResultado.Bloqueado(((hasta - ahora) / 1000 + 1).toInt())
        val ok = runCatching {
            val salt = Base64.decode(prefs.getString("salt", ""), Base64.NO_WRAP)
            MessageDigest.isEqual(
                hash(pin, salt).toByteArray(),
                prefs.getString("hash", "").orEmpty().toByteArray(),
            )
        }.getOrDefault(false)
        if (ok) {
            prefs.edit().putInt("fallos", 0).putInt("series", 0).apply()
            return PinResultado.Correcto
        }
        val fallos = prefs.getInt("fallos", 0) + 1
        if (fallos >= INTENTOS) {
            val series = prefs.getInt("series", 0) + 1
            val espera = 30 * (1 shl (series - 1).coerceAtMost(5)) // 30 s, 1 min, 2 min… hasta 16 min
            prefs.edit().putInt("fallos", 0).putInt("series", series)
                .putLong("bloqueo", ahora + espera * 1000L).apply()
            return PinResultado.Bloqueado(espera)
        }
        prefs.edit().putInt("fallos", fallos).apply()
        return PinResultado.Incorrecto(INTENTOS - fallos)
    }

    private fun hash(pin: String, salt: ByteArray): String {
        val spec = PBEKeySpec(pin.toCharArray(), salt, 120_000, 256)
        return try {
            Base64.encodeToString(
                SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1").generateSecret(spec).encoded,
                Base64.NO_WRAP,
            )
        } finally {
            spec.clearPassword()
        }
    }

    // ---------- Copias de seguridad (formato v1, compatible con la v2.0) ----------

    suspend fun backup(uri: Uri) = withContext(Dispatchers.IO) {
        val json = db.withTransaction {
            JSONObject()
                .put("version", 1)
                .put("perfiles", JSONArray().apply { dao.allProfiles().forEach { put(it.toJson()) } })
                .put("registros", JSONArray().apply { dao.allRecords().forEach { put(it.toJson()) } })
                .toString(2)
        }
        val out = context.contentResolver.openOutputStream(uri, "wt")
            ?: error("No se pudo abrir el archivo de destino")
        out.bufferedWriter().use { it.write(json) }
    }

    /** Devuelve la cantidad de perfiles y registros restaurados. */
    suspend fun restore(uri: Uri): Pair<Int, Int> = withContext(Dispatchers.IO) {
        val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
            val buffer = java.io.ByteArrayOutputStream()
            val chunk = ByteArray(8192)
            while (true) {
                val n = input.read(chunk)
                if (n < 0) break
                if (buffer.size() + n > MAX_COPIA) error("Copia demasiado grande")
                buffer.write(chunk, 0, n)
            }
            buffer.toByteArray()
        } ?: error("No se pudo abrir el archivo")
        val (perfiles, registros) = parseCopia(String(bytes, Charsets.UTF_8))
        db.withTransaction {
            dao.clearRecords()
            dao.clearProfiles()
            dao.guardarPerfiles(perfiles)
            dao.guardarRegistros(registros)
        }
        perfiles.size to registros.size
    }

    // ---------- Informe PDF ----------

    suspend fun pdf(uri: Uri, p: Perfil, registros: List<Registro>) = withContext(Dispatchers.IO) {
        val doc = PdfDocument()
        val titulo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 18f; color = Color.rgb(0x26, 0x5B, 0x50); typeface = Typeface.DEFAULT_BOLD
        }
        val subtitulo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 13f; color = Color.BLACK; typeface = Typeface.DEFAULT_BOLD
        }
        val texto = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 12f; color = Color.DKGRAY }
        var numero = 1
        var pagina = doc.startPage(PdfDocument.PageInfo.Builder(595, 842, numero).create())
        var y = 56f

        fun linea(s: String, paint: Paint = texto, espacio: Float = 18f) {
            for (parrafo in s.split("\n")) {
                var resto = parrafo
                do {
                    val n = paint.breakText(resto, true, 515f, null).coerceIn(1, resto.length.coerceAtLeast(1))
                    // Cortar en el último espacio para no partir palabras.
                    val corte = if (n < resto.length) resto.lastIndexOf(' ', n).takeIf { it > 0 } ?: n else n
                    if (y > 790f) {
                        doc.finishPage(pagina)
                        pagina = doc.startPage(PdfDocument.PageInfo.Builder(595, 842, ++numero).create())
                        y = 56f
                    }
                    pagina.canvas.drawText(resto.take(corte), 40f, y, paint)
                    y += espacio
                    resto = resto.drop(corte).trimStart()
                } while (resto.isNotEmpty())
            }
        }

        try {
            val propios = registros.filter { it.perfil == p.id }.sortedBy { it.fecha }
            linea("Entre recuerdos y creaciones — Informe individual", titulo, 26f)
            linea(p.nombre, subtitulo, 22f)
            if (p.intereses.isNotBlank()) linea("Intereses: ${p.intereses}")
            if (p.apoyo.isNotBlank()) linea("Adaptaciones: ${p.apoyo}")
            linea("Nivel sugerido: ${nombreNivel(p.nivel)}")
            linea("Actividades registradas: ${propios.size}")
            resumenEstados(propios).forEach { (estado, n) -> linea("  • $estado: $n") }
            linea("Registro recreativo, no diagnóstico.", texto, 26f)
            val formato = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
            for (r in propios) {
                linea("${formato.format(Date(r.fecha))} · ${r.actividad}", subtitulo)
                linea(r.estado)
                val nota = notaLegible(r.nota)
                if (nota.isNotBlank()) linea(nota)
                y += 8f
            }
            doc.finishPage(pagina)
            val out = context.contentResolver.openOutputStream(uri, "wt") ?: error("No se pudo abrir el archivo")
            out.use { doc.writeTo(it) }
        } finally {
            doc.close()
        }
    }

    companion object {
        const val INTENTOS = 5
        const val MAX_COPIA = 8_000_000
    }
}

// ---------- Utilidades puras (probadas en tests) ----------

fun Perfil.toJson(): JSONObject = JSONObject()
    .put("id", id).put("nombre", nombre).put("intereses", intereses).put("apoyo", apoyo).put("nivel", nivel)

fun Registro.toJson(): JSONObject = JSONObject()
    .put("id", id).put("perfil", perfil).put("actividad", actividad)
    .put("fecha", fecha).put("estado", estado).put("nota", nota)

/** Valida y convierte una copia JSON. Lanza IllegalArgumentException con un mensaje legible. */
fun parseCopia(texto: String): Pair<List<Perfil>, List<Registro>> {
    val json = runCatching { JSONObject(texto) }.getOrElse { throw IllegalArgumentException("el archivo no es una copia válida") }
    require(json.optInt("version", -1) == 1) { "versión de copia no reconocida" }
    val perfiles = json.getJSONArray("perfiles").let { a ->
        (0 until a.length()).map { i ->
            val o = a.getJSONObject(i)
            Perfil(o.getString("id"), o.getString("nombre"), o.optString("intereses"), o.optString("apoyo"), o.optInt("nivel", 1).coerceIn(1, 3))
        }
    }
    val ids = perfiles.map { it.id }.toSet()
    require(ids.size == perfiles.size) { "hay perfiles repetidos" }
    val registros = json.getJSONArray("registros").let { a ->
        (0 until a.length()).map { i ->
            val o = a.getJSONObject(i)
            Registro(o.getString("id"), o.getString("perfil"), o.getString("actividad"), o.getLong("fecha"), o.getString("estado"), o.optString("nota"))
        }
    }.filter { it.perfil in ids } // descarta registros huérfanos en lugar de fallar
    return perfiles to registros
}

fun nombreNivel(nivel: Int) = when (nivel) { 1 -> "Inicial"; 2 -> "Intermedio"; else -> "Avanzado" }

fun resumenEstados(registros: List<Registro>): List<Pair<String, Int>> =
    registros.groupingBy { it.estado }.eachCount().toList().sortedByDescending { it.second }

/** Las creaciones de mandala se guardan como datos; en pantalla y PDF se muestran legibles. */
fun notaLegible(nota: String): String =
    if (nota.startsWith(MANDALA_PREFIJO)) "Creación digital de mandala guardada" else nota

const val MANDALA_PREFIJO = "MANDALA:"
