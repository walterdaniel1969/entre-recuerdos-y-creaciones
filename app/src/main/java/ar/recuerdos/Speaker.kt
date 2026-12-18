package ar.recuerdos

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

/**
 * Lectura en voz alta. Prefiere una voz en español local (sin conexión, para privacidad),
 * idealmente de Argentina, y expone si está hablando para que la UI muestre "Detener".
 */
class Speaker(context: Context) : TextToSpeech.OnInitListener {
    private val tts = TextToSpeech(context.applicationContext, this)
    private var listo = false
    private val _hablando = MutableStateFlow(false)
    val hablando: StateFlow<Boolean> = _hablando.asStateFlow()

    /** Mensaje para el usuario si la voz no está disponible, o null si todo anda. */
    var problema: String? = "La voz todavía no está disponible."
        private set

    override fun onInit(status: Int) {
        if (status != TextToSpeech.SUCCESS) {
            problema = "Lectura no disponible en este dispositivo."
            return
        }
        val voz = runCatching {
            tts.voices.orEmpty()
                .filter { it.locale.language == "es" && !it.isNetworkConnectionRequired }
                .sortedWith(compareByDescending<android.speech.tts.Voice> { it.locale.country == "AR" }.thenByDescending { it.quality })
                .firstOrNull()
        }.getOrNull()
        problema = when {
            voz != null && tts.setVoice(voz) == TextToSpeech.SUCCESS -> null
            tts.setLanguage(Locale("es", "AR")) >= TextToSpeech.LANG_AVAILABLE -> null
            else -> "Instalá una voz en español sin conexión en los ajustes de Android."
        }
        tts.setSpeechRate(0.85f) // un poco más lento: más fácil de seguir
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String?) { _hablando.value = true }
            override fun onDone(id: String?) { _hablando.value = false }
            @Deprecated("Requerido por API < 21") override fun onError(id: String?) { _hablando.value = false }
        })
        listo = true
    }

    /** Lee el texto. Devuelve un mensaje de error para mostrar, o null. */
    fun speak(text: String): String? {
        if (!listo || problema != null) return problema
        val r = tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "consigna")
        return if (r == TextToSpeech.SUCCESS) null else "No se pudo leer en voz alta."
    }

    fun stop() {
        tts.stop()
        _hablando.value = false
    }

    fun shutdown() = tts.shutdown()
}
