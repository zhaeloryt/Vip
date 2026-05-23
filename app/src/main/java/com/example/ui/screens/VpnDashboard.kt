package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.VpnProtocol
import com.example.data.VpnServer
import com.example.ui.ConnectionState
import com.example.ui.ScanState
import com.example.ui.VpnUiState
import com.example.ui.ScanResultItem
import com.example.ui.VpnViewModel
import com.example.ui.theme.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VpnDashboard(
    viewModel: VpnViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    
    // Bottom Sheets states
    var showServerSheet by remember { mutableStateOf(false) }
    var showProtocolSheet by remember { mutableStateOf(false) }
    var showLogsDialog by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .background(SlateDarkBg),
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            SlateDarkBg,
                            SlateDarkBg,
                            Color(0xFF07090F) // slightly darker bottom
                        )
                    )
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Top Custom Header
                VpnHeader(connectionState = uiState.connectionState)

                Spacer(modifier = Modifier.height(20.dp))

                // The glowing shield & Main Switch circular container
                VpnPulseSwitch(
                    connectionState = uiState.connectionState,
                    durationSeconds = uiState.durationSeconds,
                    onToggle = { viewModel.toggleConnection() }
                )

                Spacer(modifier = Modifier.height(24.dp))

                // Secured Node IP panel
                IpAddressPanel(
                    connectionState = uiState.connectionState,
                    virtualIp = uiState.virtualIp,
                    realIp = uiState.realIp,
                    selectedServer = uiState.selectedServer
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Speed Metrics Graph/Metrics panel
                AnimatedVisibility(
                    visible = uiState.connectionState == ConnectionState.CONNECTED,
                    enter = expandVertically(animationSpec = spring(stiffness = Spring.StiffnessMedium)) + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    BandwidthStatsPanel(
                        downloadKb = uiState.downloadSpeedKb,
                        uploadKb = uiState.uploadSpeedKb,
                        totalDownMb = uiState.totalDownloadMb,
                        totalUpMb = uiState.totalUploadMb
                    )
                }

                if (uiState.connectionState == ConnectionState.CONNECTED) {
                    Spacer(modifier = Modifier.height(16.dp))
                }

                // Selected Server and Protocol configuration card
                ConfigSection(
                    selectedServer = uiState.selectedServer,
                    selectedProtocol = uiState.selectedProtocol,
                    killSwitchEnabled = uiState.killSwitchEnabled,
                    autoConnectEnabled = uiState.autoConnectEnabled,
                    onServerClick = { showServerSheet = true },
                    onProtocolClick = { showProtocolSheet = true },
                    onKillSwitchChange = { viewModel.setKillSwitch(it) },
                    onAutoConnectChange = { viewModel.setAutoConnect(it) }
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Security Diagnostics checklist card
                PrivacyScanCard(
                    scanState = uiState.scanState,
                    scanProgress = uiState.scanProgress,
                    scanItems = uiState.scanItems,
                    onScanClick = { viewModel.runPrivacyScan() }
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Interactive Logs Terminal Card
                ConsoleLogsCard(
                    logs = uiState.connectionLogs,
                    onExpandClick = { showLogsDialog = true }
                )

                Spacer(modifier = Modifier.height(24.dp))
            }

            // Server Selector Bottom Sheet Simulator (using a beautifully styled animated slide-up card)
            AnimatedVisibility(
                visible = showServerSheet,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                ServerSelectorCard(
                    servers = uistateServers(),
                    selectedServer = uiState.selectedServer,
                    onServerSelected = { server ->
                        viewModel.selectServer(server)
                        showServerSheet = false
                    },
                    onClose = { showServerSheet = false }
                )
            }

            // Protocol Selector Bottom Sheet Simulator
            AnimatedVisibility(
                visible = showProtocolSheet,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                ProtocolSelectorCard(
                    protocols = VpnProtocol.getAll(),
                    selectedProtocol = uiState.selectedProtocol,
                    onProtocolSelected = { protocol ->
                        viewModel.selectProtocol(protocol)
                        showProtocolSheet = false
                    },
                    onClose = { showProtocolSheet = false }
                )
            }

            // Expanded Console Logs dialog overlay
            if (showLogsDialog) {
                LogsOverlay(
                    logs = uiState.connectionLogs,
                    onDismiss = { showLogsDialog = false }
                )
            }
        }
    }
}

// Helper to retrieve servers list safely
private fun uistateServers(): List<VpnServer> {
    return VpnUiState.defaultServers
}

@Composable
fun VpnHeader(connectionState: ConnectionState) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Filled.Shield,
                contentDescription = "Shield Logo",
                tint = SapphirePrimary,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = "VPN PROTECT",
                    fontWeight = FontWeight.Black,
                    fontSize = 18.sp,
                    color = TextWhite,
                    letterSpacing = 1.5.sp
                )
                Text(
                    text = "SÉCURITÉ MILITAIRE",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = SapphirePrimary,
                    letterSpacing = 1.sp
                )
            }
        }

        // Animated Pill Badge
        val badgeBgColor = when (connectionState) {
            ConnectionState.CONNECTED -> CyberGreen.copy(alpha = 0.15f)
            ConnectionState.CONNECTING -> CyberBlue.copy(alpha = 0.15f)
            ConnectionState.DISCONNECTED -> CyberOrange.copy(alpha = 0.15f)
        }
        val badgeBorderColor = when (connectionState) {
            ConnectionState.CONNECTED -> CyberGreen.copy(alpha = 0.5f)
            ConnectionState.CONNECTING -> CyberBlue.copy(alpha = 0.5f)
            ConnectionState.DISCONNECTED -> CyberOrange.copy(alpha = 0.5f)
        }
        val badgeTextColor = when (connectionState) {
            ConnectionState.CONNECTED -> CyberGreen
            ConnectionState.CONNECTING -> CyberBlue
            ConnectionState.DISCONNECTED -> CyberOrange
        }
        val badgeText = when (connectionState) {
            ConnectionState.CONNECTED -> "SÉCURISÉ"
            ConnectionState.CONNECTING -> "CONNEXION..."
            ConnectionState.DISCONNECTED -> "NON PROTÉGÉ"
        }

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(badgeBgColor)
                .border(BorderStroke(1.dp, badgeBorderColor), RoundedCornerShape(50))
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                // Pulse dot
                if (connectionState == ConnectionState.CONNECTING) {
                    CircularProgressIndicator(
                        color = CyberBlue,
                        modifier = Modifier
                            .size(10.dp)
                            .padding(end = 4.dp),
                        strokeWidth = 1.5.dp
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(badgeTextColor)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                
                Text(
                    text = badgeText,
                    color = badgeTextColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.5.sp
                )
            }
        }
    }
}

@Composable
fun VpnPulseSwitch(
    connectionState: ConnectionState,
    durationSeconds: Long,
    onToggle: () -> Unit
) {
    // Pulse animation logic for the glowing background circle when connected
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.45f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "scale"
    )
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 0.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "alpha"
    )

    // Pulsing circle scale for connecting
    val connectingScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "connectingScale"
    )

    val activeColor = when (connectionState) {
        ConnectionState.CONNECTED -> CyberGreen
        ConnectionState.CONNECTING -> CyberBlue
        ConnectionState.DISCONNECTED -> SapphirePrimary
    }

    val hrsStr = (durationSeconds / 3600).toString().padStart(2, '0')
    val minsStr = ((durationSeconds % 3600) / 60).toString().padStart(2, '0')
    val secsStr = (durationSeconds % 60).toString().padStart(2, '0')
    val formattedDuration = "$hrsStr:$minsStr:$secsStr"

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(vertical = 16.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(240.dp)
                .drawBehind {
                    // Draw outer pulsing ripple circles when active/connecting
                    if (connectionState == ConnectionState.CONNECTED) {
                        drawCircle(
                            color = CyberGreen,
                            radius = (95.dp.toPx() * pulseScale),
                            alpha = pulseAlpha,
                            style = Stroke(width = 2.dp.toPx())
                        )
                        drawCircle(
                            color = CyberGreen.copy(alpha = 0.15f),
                            radius = (95.dp.toPx() * (pulseScale + 0.2f).coerceAtMost(2.0f)),
                            alpha = (pulseAlpha * 0.5f),
                        )
                    }
                }
        ) {
            // Semi transparent card halo
            Box(
                modifier = Modifier
                    .size(200.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                activeColor.copy(alpha = 0.18f),
                                Color.Transparent
                            )
                        )
                    )
            )

            // Inner button shadow & glow
            Button(
                onClick = onToggle,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = SlateSurface,
                    contentColor = TextWhite
                ),
                border = BorderStroke(
                    width = 4.dp,
                    color = if (connectionState == ConnectionState.CONNECTING) {
                        CyberBlue
                    } else {
                        activeColor.copy(alpha = 0.7f)
                    }
                ),
                modifier = Modifier
                    .size(160.dp)
                    .graphicsLayer {
                        val s = if (connectionState == ConnectionState.CONNECTING) connectingScale else 1.0f
                        scaleX = s
                        scaleY = s
                    }
                    .testTag("vpn_toggle_button")
                    .border(
                        BorderStroke(12.dp, SlateSurfaceAccent.copy(alpha = 0.25f)),
                        CircleShape
                    )
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    val iconVector = when (connectionState) {
                        ConnectionState.CONNECTED -> Icons.Filled.Lock
                        ConnectionState.CONNECTING -> Icons.Filled.Security
                        ConnectionState.DISCONNECTED -> Icons.Outlined.LockOpen
                    }
                    val iconColor = when (connectionState) {
                        ConnectionState.CONNECTED -> CyberGreen
                        ConnectionState.CONNECTING -> CyberBlue
                        ConnectionState.DISCONNECTED -> TextMuted
                    }

                    Icon(
                        imageVector = iconVector,
                        contentDescription = "Lock state Status",
                        tint = iconColor,
                        modifier = Modifier
                            .size(46.dp)
                            .padding(bottom = 4.dp)
                    )

                    Text(
                        text = when (connectionState) {
                            ConnectionState.CONNECTED -> "DÉCONNECTER"
                            ConnectionState.CONNECTING -> "CREATION..."
                            ConnectionState.DISCONNECTED -> "CONNECTER"
                        },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                        letterSpacing = 1.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Time ticker below
        if (connectionState == ConnectionState.CONNECTED) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Timer,
                    contentDescription = "Timer Icon",
                    tint = CyberGreen,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = formattedDuration,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = CyberGreen,
                    letterSpacing = 1.sp
                )
            }
        } else {
            Text(
                text = "APPUYER SUR LE BOUCLIER",
                fontSize = 11.sp,
                color = TextMuted,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
        }
    }
}

@Composable
fun IpAddressPanel(
    connectionState: ConnectionState,
    virtualIp: String,
    realIp: String,
    selectedServer: VpnServer
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp)),
        colors = CardDefaults.cardColors(containerColor = SlateSurface),
        border = BorderStroke(1.dp, SlateSurfaceAccent)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "ADRESSE IP EXPÉDITRICE",
                        fontSize = 10.sp,
                        color = TextMuted,
                        letterSpacing = 0.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = realIp,
                        fontSize = 14.sp,
                        color = if (connectionState == ConnectionState.CONNECTED) TextMuted else CyberOrange,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }

                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(SlateSurfaceAccent),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (connectionState == ConnectionState.CONNECTED) Icons.Filled.VerifiedUser else Icons.Filled.Warning,
                        contentDescription = "Shield Guard Indicator",
                        tint = if (connectionState == ConnectionState.CONNECTED) CyberGreen else CyberOrange,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 16.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = "ADRESSE IP VPN PROTÉGÉE",
                        fontSize = 10.sp,
                        color = TextMuted,
                        letterSpacing = 0.5.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.End
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = virtualIp,
                        fontSize = 14.sp,
                        color = if (connectionState == ConnectionState.CONNECTED) CyberGreen else TextMuted,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        textAlign = TextAlign.End
                    )
                }
            }

            if (connectionState == ConnectionState.CONNECTED) {
                Divider(
                    color = SlateSurfaceAccent,
                    thickness = 1.dp,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.SafetyCheck,
                        contentDescription = "Verified Icon",
                        tint = CyberGreen,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Trafic chiffré via l'adresse ${selectedServer.name} (${selectedServer.ipAddress})",
                        fontSize = 12.sp,
                        color = TextWhite,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
fun BandwidthStatsPanel(
    downloadKb: Float,
    uploadKb: Float,
    totalDownMb: Float,
    totalUpMb: Float
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp)),
        colors = CardDefaults.cardColors(containerColor = SlateSurface),
        border = BorderStroke(1.dp, SlateSurfaceAccent)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "TRAFIC VPN EN DIRECT",
                fontSize = 10.sp,
                color = TextMuted,
                letterSpacing = 0.5.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            Row(modifier = Modifier.fillMaxWidth()) {
                // Download Speed
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.ArrowDownward,
                            contentDescription = "Download Arrow",
                            tint = CyberGreen,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "DÉBIT DESCENDANT",
                            fontSize = 10.sp,
                            color = TextMuted,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = formatBandwidth(downloadKb),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        color = TextWhite,
                        fontFamily = FontFamily.Monospace
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Tot : " + String.format("%.1f", totalDownMb) + " Mo",
                        fontSize = 11.sp,
                        color = TextMuted
                    )
                }

                // Splitter lines
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(60.dp)
                        .background(SlateSurfaceAccent)
                        .align(Alignment.CenterVertically)
                )

                // Upload Speed
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.ArrowUpward,
                            contentDescription = "Upload Arrow",
                            tint = CyberBlue,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "DÉBIT MONTANT",
                            fontSize = 10.sp,
                            color = TextMuted,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = formatBandwidth(uploadKb),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        color = TextWhite,
                        fontFamily = FontFamily.Monospace
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Tot : " + String.format("%.1f", totalUpMb) + " Mo",
                        fontSize = 11.sp,
                        color = TextMuted
                    )
                }
            }
        }
    }
}

private fun formatBandwidth(kb: Float): String {
    return if (kb > 1024f) {
        String.format("%.1f Mb/s", kb / 1024f)
    } else {
        String.format("%.0f Kb/s", kb)
    }
}

@Composable
fun ConfigSection(
    selectedServer: VpnServer,
    selectedProtocol: VpnProtocol,
    killSwitchEnabled: Boolean,
    autoConnectEnabled: Boolean,
    onServerClick: () -> Unit,
    onProtocolClick: () -> Unit,
    onKillSwitchChange: (Boolean) -> Unit,
    onAutoConnectChange: (Boolean) -> Unit
) {
    Column {
        Text(
            text = "CONFIGURATION DU RÉSEAU",
            fontSize = 11.sp,
            fontWeight = FontWeight.Black,
            color = TextMuted,
            letterSpacing = 1.sp,
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
        )

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp)),
            colors = CardDefaults.cardColors(containerColor = SlateSurface),
            border = BorderStroke(1.dp, SlateSurfaceAccent)
        ) {
            Column {
                // Server click button
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onServerClick() }
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(SlateSurfaceAccent),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = selectedServer.flagEmoji, fontSize = 20.sp)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Serveur d'accélération",
                                fontSize = 11.sp,
                                color = TextMuted,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${selectedServer.city}, ${selectedServer.name}",
                                fontSize = 14.sp,
                                color = TextWhite,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "${selectedServer.latencyMs} ms",
                            color = if (selectedServer.latencyMs < 30) CyberGreen else CyberBlue,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        Icon(
                            imageVector = Icons.Filled.ArrowDropDown,
                            contentDescription = "Expand Server List",
                            tint = TextMuted
                        )
                    }
                }

                Divider(color = SlateSurfaceAccent, thickness = 1.dp)

                // Protocol selector click button
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onProtocolClick() }
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(SlateSurfaceAccent),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Settings,
                                contentDescription = "Protocol Icon",
                                tint = SapphirePrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Protocole Tunnel VPN",
                                fontSize = 11.sp,
                                color = TextMuted,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = selectedProtocol.name,
                                fontSize = 14.sp,
                                color = TextWhite,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(SapphirePrimary.copy(alpha = 0.2f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = selectedProtocol.overhead,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black,
                                color = SapphirePrimary
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.Filled.ArrowDropDown,
                            contentDescription = "Expand Protocol List",
                            tint = TextMuted
                        )
                    }
                }

                Divider(color = SlateSurfaceAccent, thickness = 1.dp)

                // Kill Switch Switch Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = "Kill switch",
                            tint = if (killSwitchEnabled) CyberOrange else TextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Kill Switch de Sécurité",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextWhite
                            )
                            Text(
                                text = "Coupe internet si le VPN se déconnecte.",
                                fontSize = 10.sp,
                                color = TextMuted
                            )
                        }
                    }
                    Switch(
                        checked = killSwitchEnabled,
                        onCheckedChange = onKillSwitchChange,
                        modifier = Modifier.testTag("kill_switch_toggle"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = CyberOrange,
                            uncheckedThumbColor = TextMuted,
                            uncheckedTrackColor = SlateSurfaceAccent
                        )
                    )
                }

                Divider(color = SlateSurfaceAccent, thickness = 1.dp)

                // Auto Connect Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PowerSettingsNew,
                            contentDescription = "Auto connect",
                            tint = if (autoConnectEnabled) CyberBlue else TextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Connexion Automatique",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextWhite
                            )
                            Text(
                                text = "Sécurise automatiquement au démarrage.",
                                fontSize = 10.sp,
                                color = TextMuted
                            )
                        }
                    }
                    Switch(
                        checked = autoConnectEnabled,
                        onCheckedChange = onAutoConnectChange,
                        modifier = Modifier.testTag("auto_connect_toggle"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = CyberBlue,
                            uncheckedThumbColor = TextMuted,
                            uncheckedTrackColor = SlateSurfaceAccent
                        )
                    )
                }
            }
        }
    }
}

@Composable
fun PrivacyScanCard(
    scanState: ScanState,
    scanProgress: Float,
    scanItems: List<ScanResultItem>,
    onScanClick: () -> Unit
) {
    Column {
        Text(
            text = "AUDIT ANTI-ESPIONNAGE INTERNET",
            fontSize = 11.sp,
            fontWeight = FontWeight.Black,
            color = TextMuted,
            letterSpacing = 1.sp,
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
        )

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp)),
            colors = CardDefaults.cardColors(containerColor = SlateSurface),
            border = BorderStroke(1.dp, SlateSurfaceAccent)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Security,
                            contentDescription = "Threat Scan",
                            tint = CyberBlue,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Contrôle anti-fuites de vie privée",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextWhite
                        )
                    }

                    if (scanState != ScanState.SCANNING) {
                        Button(
                            onClick = onScanClick,
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = SapphirePrimary),
                            modifier = Modifier.testTag("run_scan_button")
                        ) {
                            Text(text = "Scanner", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Progress Bar or scanned results
                if (scanState == ScanState.SCANNING) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(text = "Analyse en cours...", fontSize = 11.sp, color = TextMuted)
                            Text(
                                text = "${(scanProgress * 100).toInt()}%",
                                fontSize = 11.sp,
                                color = CyberBlue,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { scanProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp)),
                            color = CyberBlue,
                            trackColor = SlateSurfaceAccent
                        )
                    }
                }

                if (scanItems.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        scanItems.forEach { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(SlateDarkBg.copy(alpha = 0.5f))
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (item.isSecure) Icons.Filled.CheckCircle else Icons.Filled.Cancel,
                                    contentDescription = "Status check icon",
                                    tint = if (item.isSecure) CyberGreen else CyberOrange,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = item.name,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextWhite
                                    )
                                    Text(
                                        text = item.detail,
                                        fontSize = 10.sp,
                                        color = if (item.isSecure) TextMuted else CyberOrange.copy(alpha = 0.85f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                } else if (scanState == ScanState.IDLE) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Vérifiez en 1 clic s’il y a des fuites DNS, d’adresse IP ou des traceurs de serveurs tiers actifs.",
                        fontSize = 11.sp,
                        color = TextMuted,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun ConsoleLogsCard(
    logs: List<String>,
    onExpandClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp)),
        colors = CardDefaults.cardColors(containerColor = CodeConsoleBg),
        border = BorderStroke(1.dp, SlateSurfaceAccent)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Terminal,
                        contentDescription = "Console Logs",
                        tint = CyberGreen,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "CONSOLE DE CONNEXION SÉCURISÉE",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = CyberGreen
                    )
                }

                Text(
                    text = "AFFICHER",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    color = TextMuted,
                    modifier = Modifier
                        .clickable { onExpandClick() }
                        .padding(4.dp)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Box matching an actual developer terminal log output!
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.Black.copy(alpha = 0.4f))
                    .padding(8.dp)
            ) {
                Column {
                    logs.takeLast(2).forEach { log ->
                        Text(
                            text = log,
                            color = if (log.contains("ACTIVE") || log.contains("Succès")) CyberGreen else if (log.contains("VULN") || log.contains("coupé")) CyberOrange else TextMuted,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ServerSelectorCard(
    servers: List<VpnServer>,
    selectedServer: VpnServer,
    onServerSelected: (VpnServer) -> Unit,
    onClose: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.65f))
            .clickable { onClose() }
    ) {
        Card(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding() // Edge-to-edge guideline support!
                .clickable(enabled = false) {} // block click propagation
                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)),
            colors = CardDefaults.cardColors(containerColor = SlateSurface),
            border = BorderStroke(1.dp, SlateSurfaceAccent)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "SÉLECTIONNER UN SERVEUR",
                        fontWeight = FontWeight.Black,
                        fontSize = 14.sp,
                        color = TextWhite,
                        letterSpacing = 1.sp
                    )

                    IconButton(onClick = onClose) {
                        Icon(imageVector = Icons.Filled.Close, contentDescription = "Close Picker", tint = TextWhite)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.heightIn(max = 350.dp)
                ) {
                    items(servers) { server ->
                        val isSelected = server.id == selectedServer.id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isSelected) SapphirePrimary.copy(alpha = 0.15f) else SlateSurfaceAccent.copy(alpha = 0.5f))
                                .border(
                                    BorderStroke(1.dp, if (isSelected) SapphirePrimary else SlateSurfaceAccent),
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable { onServerSelected(server) }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(text = server.flagEmoji, fontSize = 24.sp)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "${server.city}, ${server.name}",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = TextWhite
                                    )
                                    Text(
                                        text = "IP: ${server.ipAddress}",
                                        fontSize = 10.sp,
                                        color = TextMuted,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                // Latency Ping indicator
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "${server.latencyMs} ms",
                                    fontSize = 12.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    color = if (server.latencyMs < 30) CyberGreen else CyberBlue
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(if (server.loadPercentage < 50) CyberGreen else CyberBlue)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ProtocolSelectorCard(
    protocols: List<VpnProtocol>,
    selectedProtocol: VpnProtocol,
    onProtocolSelected: (VpnProtocol) -> Unit,
    onClose: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.65f))
            .clickable { onClose() }
    ) {
        Card(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding() // Edge-to-edge guideline support!
                .clickable(enabled = false) {}
                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)),
            colors = CardDefaults.cardColors(containerColor = SlateSurface),
            border = BorderStroke(1.dp, SlateSurfaceAccent)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "SÉLECTIONNER LE PROTOCOLE",
                        fontWeight = FontWeight.Black,
                        fontSize = 14.sp,
                        color = TextWhite,
                        letterSpacing = 1.sp
                    )

                    IconButton(onClick = onClose) {
                        Icon(imageVector = Icons.Filled.Close, contentDescription = "Close Picker", tint = TextWhite)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    protocols.forEach { protocol ->
                        val isSelected = protocol.name == selectedProtocol.name
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isSelected) SapphirePrimary.copy(alpha = 0.15f) else SlateSurfaceAccent.copy(alpha = 0.5f))
                                .border(
                                    BorderStroke(1.dp, if (isSelected) SapphirePrimary else SlateSurfaceAccent),
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable { onProtocolSelected(protocol) }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = protocol.name,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = TextWhite
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(SapphirePrimary.copy(alpha = 0.2f))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = protocol.overhead,
                                            fontSize = 8.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = SapphirePrimary
                                        )
                                    }
                                }
                                Text(
                                    text = protocol.description,
                                    fontSize = 11.sp,
                                    color = TextMuted
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = protocol.securityLevel.split(" ").first(),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CyberGreen
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LogsOverlay(
    logs: List<String>,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("FERMER LES LOGS", color = CyberGreen, fontWeight = FontWeight.Black)
            }
        },
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(imageVector = Icons.Filled.Terminal, contentDescription = "Terminal", tint = CyberGreen)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "LOGS DU TUNNEL",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Black,
                    color = TextWhite,
                    letterSpacing = 1.sp
                )
            }
        },
        text = {
            val listState = rememberLazyListState()
            LaunchedEffect(logs.size) {
                if (logs.isNotEmpty()) {
                    listState.animateScrollToItem(logs.size - 1)
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .border(BorderStroke(1.dp, SlateSurfaceAccent), RoundedCornerShape(10.dp))
                    .background(Color.Black)
                    .padding(8.dp)
            ) {
                LazyColumn(state = listState) {
                    items(logs) { log ->
                        val isSuccess = log.contains("ACTIVE") || log.contains("Succès")
                        val isWarning = log.contains("coupé") || log.contains("VULN")
                        Text(
                            text = log,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            color = if (isSuccess) CyberGreen else if (isWarning) CyberOrange else TextMuted,
                            modifier = Modifier.padding(bottom = 2.dp)
                        )
                    }
                }
            }
        },
        containerColor = SlateSurface
    )
}
