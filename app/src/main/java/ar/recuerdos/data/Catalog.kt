package ar.recuerdos.data

import org.json.JSONArray
import org.json.JSONObject

data class Question(val text: String, val options: List<String>, val answer: Int, val level: Int)
/** [credito]: autor y licencia de la foto cuando no es propia (p. ej. Wikimedia Commons). */
data class MemoryObject(val name: String, val prompt: String, val image: String, val credito: String = "")
data class Craft(val title: String, val materials: String, val steps: List<String>)
data class Story(val title: String, val body: String, val questions: List<Question>)
data class Design(val name: String, val petals: Int, val rings: Int)

/** Tipo de actividad que abre cada taller. */
enum class Modulo { OBJETOS, PALABRAS, MANUALIDADES, CUENTOS, LIBRO, MANDALAS, DESAFIOS }

data class Workshop(
    val name: String,
    val goal: String,
    val materials: String,
    val duration: Int,
    val guide: String,
    val emoji: String,
    val modulo: Modulo,
    /** Foto del taller (assets). */
    val imagen: String = "",
    /** Capacidades que se ejercitan, en palabras simples. */
    val ejercita: List<String> = emptyList(),
    /** Por qué le hace bien a quien participa: el "para qué" del taller. */
    val porque: String = "",
)

val workshops = listOf(
    Workshop("La valija de los recuerdos", "Memoria autobiográfica y conversación", "Objetos, fotos, cartas", 40,
        "Invitá a observar y describir un objeto. Escuchá sin corregir; permití pasar si el recuerdo incomoda.", "🧳", Modulo.OBJETOS, "objects/04.jpg", listOf("Memoria", "Conversación"),
        "Los objetos de antes despiertan historias. Contarlas fortalece la memoria y nos acerca a los demás."),
    Workshop("Palabras que nos unen", "Lenguaje, atención y asociaciones", "Tarjetas, pizarrón", 35,
        "Leé cada consigna en voz alta si hace falta. Ofrecé pistas; evitá comparaciones.", "💬", Modulo.PALABRAS, "ui/eje1.webp", listOf("Lenguaje", "Atención"),
        "Refranes y palabras de siempre mantienen ágil la mente y sacan más de una sonrisa."),
    Workshop("Manos que crean", "Creatividad y coordinación", "Papel, cartulina, pegamento", 45,
        "Prepará recortes grandes; ofrecé ayuda con tijeras y permití elegir materiales.", "✂️", Modulo.MANUALIDADES, "ui/eje2.webp", listOf("Motricidad fina", "Creatividad"),
        "Recortar, plegar y pegar mantiene las manos hábiles. Y lo creado se puede regalar."),
    Workshop("Un cuento, muchas historias", "Comprensión e imaginación", "Textos en letra grande", 40,
        "Leé el cuento pausadamente. Conversá sobre las emociones y proponé otro final.", "📖", Modulo.CUENTOS, "ui/eje4.webp", listOf("Comprensión", "Imaginación"),
        "Escuchar un cuento y conversarlo ejercita la comprensión y despierta emociones compartidas."),
    Workshop("Nuestro libro", "Identidad y expresión personal", "Cuaderno, fotos", 45,
        "Ofrecé escritura, dictado al coordinador o relato oral. Compartí solo con autorización.", "📝", Modulo.LIBRO, "ui/eje5.webp", listOf("Identidad", "Expresión"),
        "Cada vida es una historia que vale la pena contar. Juntas, forman el libro del grupo."),
    Workshop("Mandalas y obsequios", "Expresión, concentración y disfrute", "Lápices, cartulinas", 40,
        "Elegí colores libremente. Transformá el diseño en tarjeta o señalador; no hay respuesta correcta.", "🌸", Modulo.MANDALAS, "ui/eje3.webp", listOf("Concentración", "Calma"),
        "Colorear sin apuro relaja, enfoca la atención y no tiene respuestas incorrectas."),
    Workshop("Desafíos para la mente", "Razonamiento y atención", "Dominó, tarjetas, juegos", 35,
        "Proponé un desafío acorde a la preferencia. Permití descansar o cambiar de actividad.", "🧩", Modulo.DESAFIOS, "objects/23.jpg", listOf("Razonamiento", "Memoria"),
        "Memotest, sopa de letras, laberintos y series: gimnasia mental a tu ritmo, sin puntajes."),
)

class Catalog(
    val objects: List<MemoryObject>,
    val language: List<Question>,
    val logic: List<Question>,
    val crafts: List<Craft>,
    val stories: List<Story>,
    val bio: List<String>,
    val mandalas: List<Design>,
) {
    companion object {
        fun parse(text: String): Catalog {
            val j = JSONObject(text)
            return Catalog(
                objects = j.getJSONArray("objects").map { MemoryObject(it.getString("name"), it.getString("prompt"), it.getString("image"), it.optString("credito")) },
                language = j.getJSONArray("language").map(::question),
                logic = j.getJSONArray("logic").map(::question),
                crafts = j.getJSONArray("crafts").map { Craft(it.getString("title"), it.getString("materials"), it.getJSONArray("steps").strings()) },
                stories = j.getJSONArray("stories").map { Story(it.getString("title"), it.getString("body"), it.getJSONArray("questions").map(::question)) },
                bio = j.getJSONArray("bio").strings(),
                mandalas = j.getJSONArray("mandalas").map { Design(it.getString("name"), it.getInt("petals"), it.getInt("rings")) },
            )
        }

        private fun question(o: JSONObject) =
            Question(o.getString("text"), o.getJSONArray("options").strings(), o.getInt("answer"), o.getInt("level"))

        private fun <T> JSONArray.map(fn: (JSONObject) -> T): List<T> = (0 until length()).map { fn(getJSONObject(it)) }
        private fun JSONArray.strings(): List<String> = (0 until length()).map { getString(it) }
    }
}

/** Taller destacado del día: cambia cada día para invitar a probar algo distinto. */
fun propuestaDelDia(diaDelAnio: Int) = workshops[diaDelAnio % workshops.size]

/**
 * Elige las preguntas para una sesión: las del nivel pedido primero y, si no alcanzan,
 * completa con niveles cercanos. Siempre mezcla para que cada encuentro sea distinto.
 */
fun seleccionar(preguntas: List<Question>, nivel: Int, cantidad: Int = 8, random: kotlin.random.Random = kotlin.random.Random): List<Question> {
    val porCercania = preguntas.shuffled(random).sortedBy { kotlin.math.abs(it.level - nivel) }
    return porCercania.take(cantidad)
}
