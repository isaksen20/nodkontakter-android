package no.nodkontakter.updates

data class UpdateUiState(
    val automatic: Boolean = true,
    val checking: Boolean = false,
    val update: AppUpdate? = null,
    val message: String = "Sjekker ikke etter oppdateringer i bakgrunnen.",
    val downloadEnqueued: Boolean = false,
    val downloading: Boolean = false
)
