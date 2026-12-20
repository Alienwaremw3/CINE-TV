package com.cinetv.app.core

/** Archivo publicado en un ítem de Internet Archive. */
data class ArchiveFile(
    val name: String,
    val format: String,
    val sizeBytes: Long,
    val seconds: Double,
    val height: Int,
    val isPrivate: Boolean = false
)

/** Lógica sin dependencias de Android, cubierta por pruebas unitarias. */
object VideoSelector {

    private const val MAX_HEIGHT = 1080
    private const val MAX_BITS_PER_SECOND = 12_000_000.0

    /**
     * Devuelve los MP4 reproducibles, del más al menos recomendable.
     * El reproductor prueba el siguiente si uno falla.
     */
    fun rank(files: List<ArchiveFile>): List<ArchiveFile> {
        val videos = files.filter {
            !it.isPrivate && it.name.endsWith(".mp4", ignoreCase = true)
        }
        // Descarta avances y fragmentos: deben durar casi como el video más largo.
        val longest = videos.maxOfOrNull { it.seconds } ?: 0.0
        val complete = videos.filter { it.seconds <= 0.0 || it.seconds >= longest * 0.9 }

        return complete.sortedWith(
            compareBy<ArchiveFile> { if (isTooHeavy(it)) 1 else 0 }
                .thenBy { if (it.seconds > 0.0) 0 else 1 }
                .thenBy { formatPriority(it.format) }
                .thenByDescending { it.height }
                .thenBy { it.sizeBytes }
        )
    }

    private fun isTooHeavy(file: ArchiveFile): Boolean {
        if (file.height > MAX_HEIGHT) return true
        if (file.seconds <= 0.0) return false
        return file.sizeBytes * 8.0 / file.seconds > MAX_BITS_PER_SECOND
    }

    private fun formatPriority(format: String): Int = when (format.lowercase()) {
        "h.264", "h.264 ia" -> 0     // H.264 generado para streaming
        "mpeg4" -> 1
        "512kb mpeg4" -> 3           // calidad baja: último recurso conocido
        else -> 2
    }

    /** "length" puede venir como segundos ("888.5") o como reloj ("14:48"). */
    fun parseSeconds(value: String): Double {
        if (value.isBlank()) return 0.0
        var total = 0.0
        for (part in value.trim().split(":")) {
            val number = part.toDoubleOrNull() ?: return 0.0
            total = total * 60 + number
        }
        return total
    }

    /** Posición a recordar: ignora los primeros segundos y los créditos finales. */
    fun resumePosition(positionMs: Long, durationMs: Long): Long = when {
        positionMs < 10_000 -> 0
        durationMs > 0 && positionMs > durationMs * 0.95 -> 0
        else -> positionMs
    }
}
