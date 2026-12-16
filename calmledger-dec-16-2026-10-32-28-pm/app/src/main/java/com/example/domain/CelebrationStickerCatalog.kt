package com.example.domain

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.ui.graphics.vector.ImageVector
import kotlin.random.Random

enum class StickerBadgeShape {
  CIRCLE_HALO,
  SQUIRCLE_CREST,
  SCALLOP_BURST,
  SHIELD_BADGE,
  HEXAGON_SEAL,
  DIAMOND_PILL,
  CLOVER_MEDAL,
  ARCH_RIBBON,
  DOUBLE_RING,
  STAR_MEDALLION,
}

enum class StickerPaletteSlot {
  PRIMARY_EMERALD,
  SECONDARY_TEAL,
  TERTIARY_GOLD,
  POSITIVE_MINT,
  WARM_AMBER,
}

data class CelebrationSticker(
  val index: Int,
  val shape: StickerBadgeShape,
  val icon: ImageVector,
  val iconName: String,
  val emoji: String,
  val paletteSlot: StickerPaletteSlot,
  val headline: String,
)

/**
 * Lightweight deterministic catalog of 1,000 unique celebratory sticker combinations
 * built from 10 badge shapes × 10 vector icons × 10 emojis, styled with theme-aware slots.
 * Zero heavy raster image files are stored.
 */
object CelebrationStickerCatalog {

  const val CATALOG_SIZE = 1000

  private val shapes: List<StickerBadgeShape> = StickerBadgeShape.entries

  private val icons: List<Pair<String, ImageVector>> =
    listOf(
      "Star" to Icons.Rounded.Star,
      "Trophy" to Icons.Rounded.EmojiEvents,
      "Sparkle" to Icons.Rounded.AutoAwesome,
      "Celebration" to Icons.Rounded.Celebration,
      "Verified" to Icons.Rounded.CheckCircle,
      "Premium" to Icons.Rounded.WorkspacePremium,
      "Heart" to Icons.Rounded.Favorite,
      "Bolt" to Icons.Rounded.Bolt,
      "CalmLeaf" to Icons.Rounded.Spa,
      "ThumbsUp" to Icons.Rounded.ThumbUp,
    )

  private val emojis: List<String> =
    listOf("🎉", "🌟", "✨", "🏆", "💚", "🪙", "🎯", "🌈", "🙌", "💫")

  private val headlines: List<String> =
    listOf(
      "Wonderful momentum!",
      "Every rupee counts!",
      "Calm & steady progress!",
      "Another milestone closer!",
      "Great financial discipline!",
      "Balance lowered smoothly!",
      "Keep that calm streak going!",
      "Thoughtful step forward!",
      "Your ledger appreciates you!",
      "One step lighter today!",
    )

  private val paletteSlots: List<StickerPaletteSlot> = StickerPaletteSlot.entries

  /**
   * Maps any index in `0 until 1000` to a unique (shape, icon, emoji) combination.
   * Since 10 * 10 * 10 = 1000, every index in 0..999 produces a distinct triple.
   */
  fun stickerAt(rawIndex: Int): CelebrationSticker {
    val index = ((rawIndex % CATALOG_SIZE) + CATALOG_SIZE) % CATALOG_SIZE
    val shapeIdx = index / 100 // 0..9
    val iconIdx = (index / 10) % 10 // 0..9
    val emojiIdx = index % 10 // 0..9
    val paletteIdx = (shapeIdx + iconIdx + emojiIdx) % paletteSlots.size
    val headlineIdx = (index * 7 + iconIdx) % headlines.size
    val (iconName, iconVector) = icons[iconIdx]

    return CelebrationSticker(
      index = index,
      shape = shapes[shapeIdx],
      icon = iconVector,
      iconName = iconName,
      emoji = emojis[emojiIdx],
      paletteSlot = paletteSlots[paletteIdx],
      headline = headlines[headlineIdx],
    )
  }

  /**
   * Selects a fresh sticker index from the 1,000-entry catalog that avoids immediate repeats
   * in index, emoji, and icon relative to [lastStickerIndex].
   */
  fun nextNonRepeatingSticker(
    lastStickerIndex: Int?,
    random: Random = Random.Default,
  ): CelebrationSticker {
    val previous = lastStickerIndex?.takeIf { it in 0 until CATALOG_SIZE }?.let { stickerAt(it) }
    var candidateIndex = random.nextInt(CATALOG_SIZE)
    if (previous != null) {
      var attempts = 0
      while (attempts < 24) {
        val candidate = stickerAt(candidateIndex)
        if (
          candidate.index != previous.index &&
            candidate.emoji != previous.emoji &&
            candidate.iconName != previous.iconName
        ) {
          return candidate
        }
        candidateIndex = (candidateIndex + 137 + random.nextInt(31)) % CATALOG_SIZE
        attempts++
      }
      if (candidateIndex == previous.index) {
        candidateIndex = (candidateIndex + 111) % CATALOG_SIZE
      }
    }
    return stickerAt(candidateIndex)
  }

  fun encouragingMessage(isFullyPaid: Boolean, overpaidMinor: Long): String =
    when {
      overpaidMinor > 0L -> "Fully settled with extra credit saved safely!"
      isFullyPaid -> "Completely paid off! Enjoy the peace of mind."
      else -> "Your obligation is lighter now — keep moving forward steadily."
    }
}
