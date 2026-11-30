package com.example.gameformywords.data.models

data class GameNavigationSettings(
    val autoCycleEnabled: Boolean = true,
    val customOrderEnabled: Boolean = false,
    val gameOrder: List<GameOrderItem> = emptyList()
)

data class GameOrderItem(
    val gameId: String,
    val title: String,
    val iconRes: Int,
    val enabled: Boolean = true,
    val order: Int
)
