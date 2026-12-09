package com.welington.flow.data

import com.welington.flow.R

/**
 * Hero choice — APK ONLY (user decision, 2026-12-09).
 *
 * The web Flow has a single hero: Trickster, O Sábio. The native APK
 * offers 4 heroes; the choice is saved on the device (DataStore) and
 * the chosen hero becomes the hero of the Ficha and of the cards.
 * When the APK is later synced with the Flow, these extra heroes MUST
 * be preserved — never delete them in a sync.
 */
data class GameHero(
    val id: String,
    val name: String,
    val drawableRes: Int
)

object Heroes {
    val TRICKSTER = GameHero("trickster", "Trickster, O Sábio", R.drawable.hero_trickster)
    val SYLAS = GameHero("sylas", "Sylas, o velho sábio", R.drawable.hero_sylas)
    val LYRA = GameHero("lyra", "Lyra, a Arqueira", R.drawable.hero_lyra)
    val KAEL = GameHero("kael", "Kael, o Guardião", R.drawable.hero_kael)

    val ALL: List<GameHero> = listOf(TRICKSTER, SYLAS, LYRA, KAEL)

    fun byId(id: String): GameHero = ALL.firstOrNull { it.id == id } ?: TRICKSTER
}
