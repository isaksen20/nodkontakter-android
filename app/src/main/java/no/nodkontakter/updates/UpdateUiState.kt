package no.nodkontakter.updates

data class UpdateUiState(
    val automatic: Boolean = true,
    val checking: Boolean = false,
    val update: AppUpdate? = null,
    val message: String = "Sjekker etter oppdateringer omtrent én gang per døgn.",
    val downloading: Boolean = false
)
