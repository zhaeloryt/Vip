package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.VpnProtocol
import com.example.data.VpnServer
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

enum class ConnectionState {
    DISCONNECTED,
    CONNECTING,
    CONNECTED
}

enum class ScanState {
    IDLE,
    SCANNING,
    COMPLETED
}

data class ScanResultItem(
    val name: String,
    val isSecure: Boolean,
    val detail: String
)

data class VpnUiState(
    val connectionState: ConnectionState = ConnectionState.DISCONNECTED,
    val selectedServer: VpnServer = defaultServers.first(),
    val selectedProtocol: VpnProtocol = VpnProtocol.WireGuard,
    val virtualIp: String = "---.---.---.---",
    val realIp: String = "193.252.19.4", // Simulated public ISP IP
    val downloadSpeedKb: Float = 0f,
    val uploadSpeedKb: Float = 0f,
    val totalDownloadMb: Float = 0f,
    val totalUploadMb: Float = 0f,
    val durationSeconds: Long = 0L,
    val killSwitchEnabled: Boolean = false,
    val autoConnectEnabled: Boolean = false,
    val connectionLogs: List<String> = listOf("Écran de sécurité prêt. VPN inactif."),
    val scanState: ScanState = ScanState.IDLE,
    val scanProgress: Float = 0f,
    val scanItems: List<ScanResultItem> = emptyList()
) {
    companion object {
        val defaultServers = listOf(
            VpnServer("fr-01", "Paris", "FR", "🇫🇷", 12, 42, "185.220.101.5", "France"),
            VpnServer("de-01", "Frankfurt", "DE", "🇩🇪", 18, 56, "89.23.4.19", "Allemagne"),
            VpnServer("us-01", "New York", "US", "🇺🇸", 78, 68, "192.241.201.76", "États-Unis"),
            VpnServer("jp-01", "Tokyo", "JP", "🇯🇵", 142, 35, "210.140.10.33", "Japon"),
            VpnServer("uk-01", "London", "GB", "🇬🇧", 22, 51, "95.154.21.11", "Royaume-Uni"),
            VpnServer("ca-01", "Montreal", "CA", "🇨🇦", 85, 48, "198.50.155.8", "Canada")
        )
    }
}

class VpnViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(VpnUiState())
    val uiState: StateFlow<VpnUiState> = _uiState.asStateFlow()

    private var statsJob: Job? = null
    private var scanJob: Job? = null

    init {
        // Log initializing message
        addLog("[SYS] Initialisation de l'architecture d'anonymisation...")
        addLog("[SYS] Chiffrement local prêt : AES-GCM-256 bits configuré.")
    }

    fun toggleConnection() {
        val currentState = _uiState.value.connectionState
        if (currentState == ConnectionState.DISCONNECTED) {
            connectVpn()
        } else {
            disconnectVpn()
        }
    }

    fun selectServer(server: VpnServer) {
        if (_uiState.value.connectionState == ConnectionState.CONNECTED) {
            // Reconnect to the new server automatically if already connected
            addLog("[SYS] Switch instantané de serveur vers ${server.name}...")
            _uiState.update { it.copy(selectedServer = server) }
            reconnectVpn()
        } else {
            _uiState.update { it.copy(selectedServer = server) }
            addLog("[SYS] Ajustement de la route : Serveur cible -> ${server.name}")
        }
    }

    fun selectProtocol(protocol: VpnProtocol) {
        _uiState.update { it.copy(selectedProtocol = protocol) }
        addLog("[SYS] Protocole réseau modifié : ${protocol.name}")
    }

    fun setKillSwitch(enabled: Boolean) {
        _uiState.update { it.copy(killSwitchEnabled = enabled) }
        addLog("[OPTION] Kill Switch ${if (enabled) "ACTIVÉ" else "DÉSACTIVÉ"}")
    }

    fun setAutoConnect(enabled: Boolean) {
        _uiState.update { it.copy(autoConnectEnabled = enabled) }
        addLog("[OPTION] Connexion automatique ${if (enabled) "ACTIVÉE" else "DÉSACTIVÉE"}")
    }

    private fun connectVpn() {
        statsJob?.cancel()
        _uiState.update { 
            it.copy(
                connectionState = ConnectionState.CONNECTING,
                durationSeconds = 0L,
                downloadSpeedKb = 0f,
                uploadSpeedKb = 0f,
                totalDownloadMb = 0f,
                totalUploadMb = 0f
            ) 
        }

        viewModelScope.launch {
            addLog("[TUNNEL] Demande d'allocation de tunnel cryptographique...")
            delay(600)
            val server = _uiState.value.selectedServer
            val protocol = _uiState.value.selectedProtocol
            
            addLog("[TUNNEL] Établissement du contact avec l'hôte : ${server.ipAddress} (${server.city})")
            delay(500)
            addLog("[PROTOCOLE] Handshake cryptographique initié via ${protocol.name}...")
            delay(400)
            addLog("[MUTUAL-AUTH] Succès de l'évaluation des certificats asymétriques.")
            delay(400)
            addLog("[TUNNEL] Création de l'interface virtuelle sécurisée tun0...")
            delay(300)
            addLog("[FIREWALL] Injection des règles de routage anti-fuites DNS.")
            
            _uiState.update { 
                it.copy(
                    connectionState = ConnectionState.CONNECTED,
                    virtualIp = server.ipAddress
                )
            }
            addLog("[VIRTUAL-IP] Adresse sécurisée attribuée : ${server.ipAddress}")
            addLog("[SYS] CONNEXION VPN PROTECTION ACTIVE - Chiffrement ${protocol.securityLevel}")
            
            startStatsSimulation()
        }
    }

    private fun reconnectVpn() {
        disconnectVpn(isSwitching = true)
        connectVpn()
    }

    private fun disconnectVpn(isSwitching: Boolean = false) {
        statsJob?.cancel()
        _uiState.update { 
            it.copy(
                connectionState = ConnectionState.DISCONNECTED,
                virtualIp = "---.---.---.---",
                downloadSpeedKb = 0f,
                uploadSpeedKb = 0f
            )
        }
        if (!isSwitching) {
            addLog("[SYS] Tunnel coupé par l'utilisateur. Votre adresse IP publique est exposée.")
        }
    }

    private fun startStatsSimulation() {
        statsJob = viewModelScope.launch {
            var downloadSum = 0f
            var uploadSum = 0f
            var seconds = 0L
            while (true) {
                delay(1000)
                seconds++
                val sDown = Random.nextFloat() * 12000f + 3000f // 3MB/s to 15MB/s
                val sUp = Random.nextFloat() * 1500f + 200f // 200KB/s to 1.7MB/s
                
                downloadSum += (sDown / 1024f) // Collect MB
                uploadSum += (sUp / 1024f)

                _uiState.update { 
                    it.copy(
                        durationSeconds = seconds,
                        downloadSpeedKb = sDown,
                        uploadSpeedKb = sUp,
                        totalDownloadMb = downloadSum,
                        totalUploadMb = uploadSum
                    )
                }

                // Add random packet status logs occasionally
                if (seconds % 12L == 0L) {
                    addLog("[CRYPTO] Clé de session renouvelée (PFS - Perfect Forward Secrecy).")
                } else if (seconds % 25L == 0L) {
                    addLog("[OPTIMIZER] Compression du trafic optimisée (${_uiState.value.selectedProtocol.overhead} overhead).")
                }
            }
        }
    }

    fun runPrivacyScan() {
        if (scanJob?.isActive == true) return
        
        _uiState.update { 
            it.copy(
                scanState = ScanState.SCANNING,
                scanProgress = 0f,
                scanItems = emptyList()
            )
        }

        scanJob = viewModelScope.launch {
            val vpnActive = _uiState.value.connectionState == ConnectionState.CONNECTED
            val server = _uiState.value.selectedServer

            // Step 1: Scanning DNS Leak
            addLog("[VULN-CHECK] Lancement du diagnostique de vulnérabilités...")
            _uiState.update { it.copy(scanProgress = 0.2f) }
            delay(800)
            
            val dnsItem = ScanResultItem(
                name = "Tunnel DNS Chiffré",
                isSecure = vpnActive,
                detail = if (vpnActive) "Sécurisé (DNS Privé de ${_uiState.value.selectedServer.name})" else "VULNÉRABLE (DNS par défaut de votre FAI)"
            )
            _uiState.update { it.copy(scanProgress = 0.4f, scanItems = listOf(dnsItem)) }
            delay(700)

            // Step 2: WebRTC Check
            val webRtcItem = ScanResultItem(
                name = "Protection contre les fuites WebRTC",
                isSecure = _uiState.value.connectionState != ConnectionState.DISCONNECTED,
                detail = if (vpnActive) "Aucune fuite détectée" else "Exposition potentielle de l'adresse locale"
            )
            _uiState.update { it.copy(scanProgress = 0.6f, scanItems = listOf(dnsItem, webRtcItem)) }
            delay(800)

            // Step 3: IP Exposure Check
            val ipItem = ScanResultItem(
                name = "Masquage de l'adresse IP",
                isSecure = vpnActive,
                detail = if (vpnActive) "Protégé : IP Virtuel ${server.ipAddress} (${server.city})" else "EXPOSÉ : ${_uiState.value.realIp}"
            )
            _uiState.update { it.copy(scanProgress = 0.8f, scanItems = listOf(dnsItem, webRtcItem, ipItem)) }
            delay(500)

            // Step 4: Tracker blocking
            val trackerCount = if (vpnActive) Random.nextInt(12, 38) else 0
            val trackerItem = ScanResultItem(
                name = "Bloqueur de traqueurs réseau",
                isSecure = vpnActive,
                detail = if (vpnActive) "$trackerCount traqueurs publicitaires stoppés" else "Traqueurs actifs sur le réseau public"
            )
            _uiState.update { 
                it.copy(
                    scanProgress = 1.0f,
                    scanState = ScanState.COMPLETED,
                    scanItems = listOf(dnsItem, webRtcItem, ipItem, trackerItem)
                ) 
            }
            addLog("[VULN-CHECK] Diagnostique terminé. Niveau de protection : ${if (vpnActive) "100% MAXIMUM" else "FAIBLE (A risque)"}")
        }
    }

    private fun addLog(message: String) {
        val formatter = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault())
        val dateFormated = formatter.format(java.util.Date())
        _uiState.update { 
            val updatedLogs = it.connectionLogs.toMutableList()
            if (updatedLogs.size > 20) {
                updatedLogs.removeAt(0)
            }
            updatedLogs.add("[$dateFormated] $message")
            it.copy(connectionLogs = updatedLogs)
        }
    }

    override fun onCleared() {
        statsJob?.cancel()
        scanJob?.cancel()
        super.onCleared()
    }
}
