package com.example.model

import androidx.compose.ui.graphics.Color

enum class DiceType(
  val sides: Int,
  val label: String,
  val description: String,
) {
  D4(4, "D4", "Dört Yüzlü"),
  D6(6, "D6", "Klasik Küp"),
  D8(8, "D8", "Sekiz Yüzlü"),
  D10(10, "D10", "On Yüzlü"),
  D12(12, "D12", "On İki Yüzlü"),
  D20(20, "D20", "Yirmi Yüzlü"),
}

enum class DiceMaterial(
  val displayName: String,
  val bodyLight: Color,
  val bodyMid: Color,
  val bodyDark: Color,
  val edgeHighlight: Color,
  val pipOrTextColor: Color,
  val accentPipColor: Color,
  val restitution: Float,
  val massFactor: Float,
) {
  IVORY(
    displayName = "Fildişi",
    bodyLight = Color(0xFFFFFBF2),
    bodyMid = Color(0xFFF3E7D3),
    bodyDark = Color(0xFFD6C2A3),
    edgeHighlight = Color(0xFFFFFDF9),
    pipOrTextColor = Color(0xFF1D1A16),
    accentPipColor = Color(0xFFB3261E),
    restitution = 0.56f,
    massFactor = 1.0f,
  ),
  CRIMSON_RUBY(
    displayName = "Yakut",
    bodyLight = Color(0xFFC93B4B),
    bodyMid = Color(0xFF931A29),
    bodyDark = Color(0xFF5D0C17),
    edgeHighlight = Color(0xFFFF9AA4),
    pipOrTextColor = Color(0xFFFFF3DC),
    accentPipColor = Color(0xFFFFD57A),
    restitution = 0.62f,
    massFactor = 0.94f,
  ),
  CRYSTAL_EMERALD(
    displayName = "Zümrüt",
    bodyLight = Color(0xFF34A87E),
    bodyMid = Color(0xFF187A56),
    bodyDark = Color(0xFF0B4A33),
    edgeHighlight = Color(0xFFA2F5D4),
    pipOrTextColor = Color(0xFFF4FFF9),
    accentPipColor = Color(0xFFFFD770),
    restitution = 0.64f,
    massFactor = 0.90f,
  ),
  BRASS(
    displayName = "Pirinç",
    bodyLight = Color(0xFFF4CF7E),
    bodyMid = Color(0xFFC8983C),
    bodyDark = Color(0xFF7D5714),
    edgeHighlight = Color(0xFFFFF0C2),
    pipOrTextColor = Color(0xFF231704),
    accentPipColor = Color(0xFF6B1414),
    restitution = 0.42f,
    massFactor = 1.38f,
  ),
  OBSIDIAN(
    displayName = "Obsidyen",
    bodyLight = Color(0xFF3E454C),
    bodyMid = Color(0xFF202529),
    bodyDark = Color(0xFF0E1113),
    edgeHighlight = Color(0xFF83919E),
    pipOrTextColor = Color(0xFFE7C271),
    accentPipColor = Color(0xFFFF7A6B),
    restitution = 0.50f,
    massFactor = 1.15f,
  ),
  WOOD(
    displayName = "Ceviz",
    bodyLight = Color(0xFFB57C4C),
    bodyMid = Color(0xFF83512B),
    bodyDark = Color(0xFF4C2B14),
    edgeHighlight = Color(0xFFE0A978),
    pipOrTextColor = Color(0xFFFFF2DC),
    accentPipColor = Color(0xFFFFC86B),
    restitution = 0.52f,
    massFactor = 0.85f,
  ),
}

enum class RollPreset(
  val title: String,
  val subtitle: String,
  val diceType: DiceType,
  val diceCount: Int,
) {
  TAVLA("Tavla", "2 × D6", DiceType.D6, 2),
  SINGLE("Tek Zar", "1 × D6", DiceType.D6, 1),
  YAHTZEE("Beşli", "5 × D6", DiceType.D6, 5),
  D20_CRIT("RPG D20", "1 × D20", DiceType.D20, 1),
  DAMAGE("Hasar", "2 × D8", DiceType.D8, 2),
  D10_PAIR("Yüzde", "2 × D10", DiceType.D10, 2),
}

data class RollRecord(
  val id: Long,
  val diceType: DiceType,
  val values: List<Int>,
  val total: Int,
  val timestampMillis: Long,
  val callout: String? = null,
)

data class UserSettings(
  val soundEnabled: Boolean = true,
  val hapticsEnabled: Boolean = true,
  val shakeEnabled: Boolean = true,
  val selectedType: DiceType = DiceType.D6,
  val selectedCount: Int = 2,
  val selectedMaterial: DiceMaterial = DiceMaterial.IVORY,
)
