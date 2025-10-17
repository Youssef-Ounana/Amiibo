package fr.ceri.amiibo.data

data class AmiiboQuestion(
    val imageUrl: String,            // URL de l'image de l'amiibo
    val propositions: List<String>,  // Liste des propositions de réponses
    val bonneRéponse: String,        // La bonne réponse
    val typeQuestion: TypeQuestion   // Le type de la question (nom ou série)
)

enum class TypeQuestion {
    NOM,
    GAMESERIE
}
