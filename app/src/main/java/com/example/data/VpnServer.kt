package com.example.data

data class VpnServer(
    val id: String,
    val name: String,
    val countryCode: String,
    val flagEmoji: String,
    val latencyMs: Int,
    val loadPercentage: Int,
    val ipAddress: String,
    val city: String
)
