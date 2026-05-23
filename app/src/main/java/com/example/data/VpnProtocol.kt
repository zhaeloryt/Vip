package com.example.data

sealed class VpnProtocol(
    val name: String,
    val description: String,
    val securityLevel: String,
    val overhead: String
) {
    object WireGuard : VpnProtocol(
        name = "WireGuard",
        description = "Protocole moderne ultra-rapide et économe en batterie.",
        securityLevel = "Excellent (ChaCha20)",
        overhead = "Très faible"
    )

    object OpenVpnUdp : VpnProtocol(
        name = "OpenVPN (UDP)",
        description = "Standard mondial éprouvé, optimal pour le streaming.",
        securityLevel = "Robuste (AES-256)",
        overhead = "Moyen"
    )

    object OpenVpnTcp : VpnProtocol(
        name = "OpenVPN (TCP)",
        description = "Sécurité maximale avec vérification de paquets.",
        securityLevel = "Maximum (AES-256)",
        overhead = "Moyen-Élevé"
    )

    object Stealth : VpnProtocol(
        name = "Stealth Mode",
        description = "Obscurcit le trafic VPN pour contourner les pare-feux stricts.",
        securityLevel = "Maximum + Obfuscation",
        overhead = "Élevé"
    )

    companion object {
        fun getAll(): List<VpnProtocol> = listOf(WireGuard, OpenVpnUdp, OpenVpnTcp, Stealth)
    }
}
