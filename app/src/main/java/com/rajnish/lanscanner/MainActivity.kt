package com.rajnish.lanscanner

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.NetworkPing
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// Warm smoked-glass palette
private val GlassSurface = Color(0xDC1B1815)
private val GlassSurfaceDeep = Color(0xEC161311)
private val GlassBorder = Color(0x22FFFFFF)
private val HairlineDivider = Color(0x12FFFFFF)
private val PillSurface = Color(0x14FFFFFF)
private val IconCircleBg = Color(0xFF2B2521)
private val AccentCoral = Color(0xFFE0825B)
private val AccentAmber = Color(0xFFD99A3B)
private val AccentBlue = Color(0xFF3B82F6)
private val AccentGreen = Color(0xFF56C271)
private val TextPrimary = Color(0xFFF3EFEA)
private val TextSecondary = Color(0xFF968E86)
private val TextMuted = Color(0xFF6E6760)

// Bundled Anthropic Sans & Anthropic Mono from user's workstation
private val AnthropicSans = FontFamily(
    Font(R.font.anthropic_sans, FontWeight.Normal),
    Font(R.font.anthropic_sans, FontWeight.Medium),
    Font(R.font.anthropic_sans, FontWeight.SemiBold),
    Font(R.font.anthropic_sans, FontWeight.Bold)
)
private val AnthropicMono = FontFamily(
    Font(R.font.anthropic_mono, FontWeight.Normal),
    Font(R.font.anthropic_mono, FontWeight.Medium)
)

private val RScannerTypography = Typography(
    displayLarge = TextStyle(fontFamily = AnthropicSans),
    displayMedium = TextStyle(fontFamily = AnthropicSans),
    displaySmall = TextStyle(fontFamily = AnthropicSans),
    headlineLarge = TextStyle(fontFamily = AnthropicSans),
    headlineMedium = TextStyle(fontFamily = AnthropicSans),
    headlineSmall = TextStyle(fontFamily = AnthropicSans),
    titleLarge = TextStyle(fontFamily = AnthropicSans, fontWeight = FontWeight.Medium, fontSize = 20.sp),
    titleMedium = TextStyle(fontFamily = AnthropicSans, fontWeight = FontWeight.Medium, fontSize = 16.sp),
    titleSmall = TextStyle(fontFamily = AnthropicSans, fontWeight = FontWeight.Medium, fontSize = 14.sp),
    bodyLarge = TextStyle(fontFamily = AnthropicSans, fontWeight = FontWeight.Normal, fontSize = 15.sp),
    bodyMedium = TextStyle(fontFamily = AnthropicSans, fontWeight = FontWeight.Normal, fontSize = 13.sp),
    bodySmall = TextStyle(fontFamily = AnthropicSans, fontWeight = FontWeight.Normal, fontSize = 12.sp),
    labelLarge = TextStyle(fontFamily = AnthropicSans, fontWeight = FontWeight.Medium, fontSize = 13.sp),
    labelMedium = TextStyle(fontFamily = AnthropicSans, fontWeight = FontWeight.Medium, fontSize = 11.sp),
    labelSmall = TextStyle(fontFamily = AnthropicSans, fontWeight = FontWeight.Normal, fontSize = 10.sp)
)

private enum class DeviceFilter(val label: String) {
    ALL("All"),
    PHONES("Phones"),
    COMPUTERS("Computers"),
    OTHER("Other")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        val scanner = NetworkScanner(applicationContext)
        val notesStore = NotesStore(applicationContext)
        val cacheStore = ScanCacheStore(applicationContext)

        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = AccentCoral,
                    background = Color(0xFF1A140E),
                    surface = GlassSurface,
                    onBackground = TextPrimary,
                    onSurface = TextPrimary
                ),
                typography = RScannerTypography
            ) {
                RScannerScreen(
                    scanner = scanner,
                    notesStore = notesStore,
                    cacheStore = cacheStore
                )
            }
        }
    }
}

@Composable
fun WarmAmbientBackdrop(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color(0xFFB88E5E),
                    Color(0xFF8C643C),
                    Color(0xFF3A2413),
                    Color(0xFF140D08)
                ),
                start = Offset(0f, 0f),
                end = Offset(w * 0.85f, h)
            )
        )
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFE6DFD2).copy(alpha = 0.88f),
                    Color(0xFFCBBBA3).copy(alpha = 0.45f),
                    Color.Transparent
                ),
                center = Offset(w * 0.92f, h * 0.14f),
                radius = w * 1.05f
            )
        )
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFC88B42).copy(alpha = 0.55f),
                    Color(0xFF7B4A1B).copy(alpha = 0.25f),
                    Color.Transparent
                ),
                center = Offset(w * 0.08f, h * 0.46f),
                radius = w * 0.9f
            )
        )
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFA76A2E).copy(alpha = 0.52f),
                    Color.Transparent
                ),
                center = Offset(w * 0.95f, h * 0.72f),
                radius = w * 0.75f
            )
        )
    }
}

@Composable
fun RScannerScreen(
    scanner: NetworkScanner,
    notesStore: NotesStore,
    cacheStore: ScanCacheStore
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    // Instant load from Android app data directory cache (NO auto-scan on launch!)
    val initialCache = remember { cacheStore.load(notesStore) }
    val initialLiveInfo = remember { scanner.getNetworkInfo() }

    var networkInfo by remember { mutableStateOf(initialLiveInfo ?: initialCache?.networkInfo) }
    var devices by remember { mutableStateOf(initialCache?.devices ?: emptyList()) }
    var lastScanMs by remember { mutableLongStateOf(initialCache?.timestampMs ?: 0L) }
    var isFromCache by remember { mutableStateOf(initialCache != null && initialCache.devices.isNotEmpty()) }

    var isScanning by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf(ScanProgress(0, 254, "Ready")) }
    var showSearch by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf(DeviceFilter.ALL) }
    var selectedDevice by remember { mutableStateOf<LanDevice?>(null) }
    var nowTick by remember { mutableLongStateOf(System.currentTimeMillis()) }

    // Keep relative "Last scanned Xm ago" label fresh every 30s
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            nowTick = System.currentTimeMillis()
        }
    }

    fun triggerScan() {
        if (isScanning) return
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        isScanning = true
        progress = ScanProgress(0, 254, "Sweeping local network…")
        scope.launch {
            val (info, list) = scanner.scanNetwork(notesStore) { p ->
                progress = p
            }
            val ts = System.currentTimeMillis()
            networkInfo = info ?: scanner.getNetworkInfo()
            devices = list
            lastScanMs = ts
            nowTick = ts
            isFromCache = false
            isScanning = false
            cacheStore.save(networkInfo, list, ts)
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    fun shareScanReport() {
        if (devices.isEmpty()) return
        val header = buildString {
            appendLine("RScanner Report — ${networkInfo?.subnetCidr ?: "Local Network"}")
            appendLine("Devices found: ${devices.size}")
            appendLine()
            devices.forEach { d ->
                val note = d.customNote.ifBlank { d.autoNote }
                val rtt = if (d.isSelf) "SELF" else d.latencyMs?.let { "${it}ms" } ?: "—"
                appendLine("• ${d.hostname} (${d.ip}) [$rtt] — $note")
            }
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "RScanner Network Report")
            putExtra(Intent.EXTRA_TEXT, header)
        }
        context.startActivity(Intent.createChooser(intent, "Share RScanner Report"))
    }

    val filteredDevices = remember(devices, query, activeFilter) {
        devices.filter { d ->
            val matchesFilter = when (activeFilter) {
                DeviceFilter.ALL -> true
                DeviceFilter.PHONES -> d.isSelf ||
                    d.autoNote.contains("phone", ignoreCase = true) ||
                    d.autoNote.contains("Android", ignoreCase = true) ||
                    d.autoNote.contains("Apple", ignoreCase = true)
                DeviceFilter.COMPUTERS -> d.autoNote.contains("Linux", ignoreCase = true) ||
                    d.autoNote.contains("PC", ignoreCase = true) ||
                    d.autoNote.contains("SSH", ignoreCase = true)
                DeviceFilter.OTHER -> d.isGateway ||
                    (!d.isSelf &&
                        !d.autoNote.contains("phone", ignoreCase = true) &&
                        !d.autoNote.contains("Android", ignoreCase = true) &&
                        !d.autoNote.contains("Apple", ignoreCase = true) &&
                        !d.autoNote.contains("Linux", ignoreCase = true) &&
                        !d.autoNote.contains("PC", ignoreCase = true))
            }
            val matchesQuery = if (query.isBlank()) true else {
                val q = query.trim().lowercase()
                d.ip.lowercase().contains(q) ||
                    d.hostname.lowercase().contains(q) ||
                    d.mac.lowercase().contains(q) ||
                    d.autoNote.lowercase().contains(q) ||
                    d.customNote.lowercase().contains(q)
            }
            matchesFilter && matchesQuery
        }
    }

    // Subtle infinite animations for scanning radar + rotating refresh icon
    val infiniteTransition = rememberInfiniteTransition(label = "scanAnim")
    val spinAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "spin"
    )
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.45f,
        animationSpec = infiniteRepeatable(
            animation = tween(1300, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulseScale"
    )
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1300, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulseAlpha"
    )

    Box(modifier = Modifier.fillMaxSize()) {
        WarmAmbientBackdrop()

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // PANEL 1: RScanner Network Panel
            item(key = "network_panel") {
                GlassCard {
                    // Header row: RScanner branding + Animated device count circle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "RScanner",
                                color = TextPrimary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Medium,
                                letterSpacing = (-0.3).sp
                            )
                            if (lastScanMs > 0L && !isScanning) {
                                Spacer(Modifier.width(8.dp))
                                Surface(
                                    color = PillSurface,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = if (isFromCache) {
                                            "Cached • ${formatRelativeTime(lastScanMs, nowTick)}"
                                        } else {
                                            formatRelativeTime(lastScanMs, nowTick)
                                        },
                                        color = TextSecondary,
                                        fontSize = 11.sp,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(PillSurface),
                            contentAlignment = Alignment.Center
                        ) {
                            AnimatedContent(
                                targetState = devices.size,
                                transitionSpec = {
                                    (slideInVertically { -it } + fadeIn()) togetherWith
                                        (slideOutVertically { it } + fadeOut())
                                },
                                label = "countAnim"
                            ) { count ->
                                Text(
                                    text = "$count",
                                    color = TextPrimary.copy(alpha = 0.9f),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    // Row 1: Current Wi-Fi subnet + animated radar emblem
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { triggerScan() }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier.size(40.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isScanning) {
                                Canvas(modifier = Modifier.size(40.dp).scale(pulseScale)) {
                                    drawCircle(
                                        color = AccentCoral.copy(alpha = pulseAlpha),
                                        style = Stroke(width = 2.dp.toPx())
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(IconCircleBg)
                                    .border(1.dp, Color.White.copy(alpha = 0.08f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isScanning) Icons.Rounded.Radar else Icons.Rounded.Wifi,
                                    contentDescription = null,
                                    tint = AccentCoral,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .rotate(if (isScanning) spinAngle else 0f)
                                )
                            }
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = networkInfo?.subnetCidr ?: "No Wi-Fi detected",
                                color = TextPrimary,
                                fontSize = 15.sp,
                                fontFamily = AnthropicMono,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = if (networkInfo != null) {
                                    "Phone ${networkInfo!!.localIp} • GW ${networkInfo!!.gatewayIp}"
                                } else {
                                    "Connect to Wi-Fi to scan local devices"
                                },
                                color = TextSecondary,
                                fontSize = 12.sp,
                                fontFamily = AnthropicMono,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    // Row 2: Manual Scan trigger bar (never auto-runs on launch!)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (isScanning) AccentCoral.copy(alpha = 0.14f)
                                else Color.White.copy(alpha = 0.05f)
                            )
                            .border(
                                1.dp,
                                if (isScanning) AccentCoral.copy(alpha = 0.35f)
                                else Color.White.copy(alpha = 0.08f),
                                RoundedCornerShape(14.dp)
                            )
                            .clickable(enabled = !isScanning) { triggerScan() }
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(AccentCoral.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isScanning) Icons.Rounded.Hub else Icons.Rounded.Refresh,
                                contentDescription = "Scan Network",
                                tint = AccentCoral,
                                modifier = Modifier
                                    .size(16.dp)
                                    .rotate(if (isScanning) spinAngle else 0f)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isScanning) "Scanning network…" else "Scan network now",
                                color = TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = if (isScanning) {
                                    progress.phase
                                } else if (devices.isEmpty()) {
                                    "Tap to discover devices on your Wi-Fi"
                                } else {
                                    "ICMP • TCP • Router DNS • mDNS"
                                },
                                color = TextSecondary,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (isScanning) {
                            Text(
                                text = "${(progress.completed * 100 / progress.total.coerceAtLeast(1))}%",
                                color = AccentCoral,
                                fontSize = 12.sp,
                                fontFamily = AnthropicMono,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = isScanning,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column {
                            Spacer(Modifier.height(12.dp))
                            val frac = (progress.completed.toFloat() / progress.total.coerceAtLeast(1)).coerceIn(0f, 1f)
                            LinearProgressIndicator(
                                progress = { frac },
                                color = AccentCoral,
                                trackColor = Color.White.copy(alpha = 0.08f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(3.dp))
                            )
                        }
                    }
                }
            }

            // PANEL 2: Connected devices
            item(key = "devices_panel") {
                GlassCard(contentPadding = PaddingValues(vertical = 18.dp)) {
                    // Header row: title + search, share, clear cache buttons
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Connected devices",
                            color = TextPrimary,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = (-0.2).sp
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SmallGlassCircleButton(
                                icon = if (showSearch) Icons.Rounded.Close else Icons.Rounded.Search,
                                contentDescription = "Search",
                                active = showSearch,
                                onClick = {
                                    showSearch = !showSearch
                                    if (!showSearch) query = ""
                                }
                            )
                            if (devices.isNotEmpty()) {
                                SmallGlassCircleButton(
                                    icon = Icons.Rounded.Share,
                                    contentDescription = "Share Report",
                                    onClick = { shareScanReport() }
                                )
                                SmallGlassCircleButton(
                                    icon = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Clear Cache",
                                    onClick = {
                                        cacheStore.clear()
                                        devices = emptyList()
                                        lastScanMs = 0L
                                        isFromCache = false
                                        Toast.makeText(context, "Cleared cached scan", Toast.LENGTH_SHORT).show()
                                    }
                                )
                            }
                        }
                    }

                    // Expandable minimal search input
                    AnimatedVisibility(
                        visible = showSearch,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 20.dp, end = 20.dp, top = 14.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White.copy(alpha = 0.06f))
                                .border(1.dp, Color.White.copy(alpha = 0.09f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            if (query.isEmpty()) {
                                Text(
                                    text = "Filter by hostname, IP, or note…",
                                    color = TextMuted,
                                    fontSize = 13.sp
                                )
                            }
                            BasicTextField(
                                value = query,
                                onValueChange = { query = it },
                                singleLine = true,
                                textStyle = TextStyle(
                                    color = TextPrimary,
                                    fontSize = 14.sp,
                                    fontFamily = AnthropicSans
                                ),
                                cursorBrush = SolidColor(AccentCoral),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    // Subtle category filter chips when devices exist
                    if (devices.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DeviceFilter.entries.forEach { filter ->
                                val selected = activeFilter == filter
                                Surface(
                                    color = if (selected) AccentCoral.copy(alpha = 0.22f) else PillSurface,
                                    shape = RoundedCornerShape(10.dp),
                                    border = if (selected) BorderStroke(1.dp, AccentCoral.copy(alpha = 0.45f)) else null,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { activeFilter = filter }
                                ) {
                                    Text(
                                        text = filter.label,
                                        color = if (selected) AccentCoral else TextSecondary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    if (!isScanning && filteredDevices.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = if (devices.isEmpty()) {
                                    "No cached scan yet"
                                } else {
                                    "No devices match this filter"
                                },
                                color = TextPrimary.copy(alpha = 0.85f),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = if (devices.isEmpty()) {
                                    "Tap \"Scan network now\" above to discover devices on your Wi-Fi."
                                } else {
                                    "Try switching the filter or clearing your search."
                                },
                                color = TextSecondary,
                                fontSize = 13.sp
                            )
                        }
                    } else {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            filteredDevices.forEachIndexed { idx, device ->
                                DeviceGlassRow(
                                    device = device,
                                    onClick = { selectedDevice = device }
                                )
                                if (idx < filteredDevices.lastIndex) {
                                    HorizontalDivider(
                                        color = HairlineDivider,
                                        thickness = 0.8.dp,
                                        modifier = Modifier.padding(horizontal = 20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    selectedDevice?.let { dev ->
        DeviceDetailDialog(
            device = dev,
            scanner = scanner,
            onDismiss = { selectedDevice = null },
            onUpdateLatency = { newMs ->
                devices = devices.map { if (it.ip == dev.ip) it.copy(latencyMs = newMs) else it }
                cacheStore.save(networkInfo, devices, lastScanMs.takeIf { it > 0L } ?: System.currentTimeMillis())
            },
            onSaveNote = { newNote ->
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                notesStore.saveNote(dev.ip, dev.hostname, dev.mac, newNote)
                val updated = devices.map {
                    if (it.ip == dev.ip) it.copy(customNote = newNote.trim()) else it
                }
                devices = updated
                cacheStore.save(networkInfo, updated, lastScanMs.takeIf { it > 0L } ?: System.currentTimeMillis())
                selectedDevice = null
            },
            onCopy = { label, value ->
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                clipboard.setPrimaryClip(ClipData.newPlainText(label, value))
                Toast.makeText(context, "Copied $label: $value", Toast.LENGTH_SHORT).show()
            }
        )
    }
}

@Composable
private fun SmallGlassCircleButton(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean = false,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(if (active) AccentCoral.copy(alpha = 0.25f) else PillSurface)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (active) AccentCoral else TextPrimary.copy(alpha = 0.82f),
            modifier = Modifier.size(15.dp)
        )
    }
}

@Composable
private fun GlassCard(
    contentPadding: PaddingValues = PaddingValues(20.dp),
    content: @Composable () -> Unit
) {
    Surface(
        color = GlassSurface,
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, GlassBorder),
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
    ) {
        Column(modifier = Modifier.padding(contentPadding)) {
            content()
        }
    }
}

@Composable
private fun DeviceGlassRow(
    device: LanDevice,
    onClick: () -> Unit
) {
    val icon: ImageVector = when {
        device.isGateway -> Icons.Rounded.Router
        device.autoNote.contains("TV", ignoreCase = true) ||
            device.customNote.contains("tv", ignoreCase = true) -> Icons.Rounded.Tv
        device.isSelf || device.autoNote.contains("phone", ignoreCase = true) ||
            device.autoNote.contains("Android", ignoreCase = true) ||
            device.autoNote.contains("Apple", ignoreCase = true) -> Icons.Rounded.Smartphone
        device.autoNote.contains("Linux", ignoreCase = true) ||
            device.autoNote.contains("PC", ignoreCase = true) -> Icons.Rounded.Computer
        else -> Icons.Rounded.Devices
    }

    val accentColor = when {
        device.isSelf -> AccentBlue
        device.isGateway -> AccentAmber
        else -> AccentCoral
    }

    val subtitle = buildString {
        append(device.ip)
        val note = device.customNote.ifBlank { device.autoNote }
        if (note.isNotBlank()) {
            append("  •  ")
            append(note)
        }
    }

    val hasRealMac = !device.mac.startsWith("Restricted") && device.mac != "Unavailable"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(if (device.isSelf) AccentBlue else Color.White.copy(alpha = 0.06f))
                .border(
                    width = 1.dp,
                    color = if (device.isSelf) AccentBlue else Color.White.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(8.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (device.isSelf) Color.White else TextSecondary,
                modifier = Modifier.size(16.dp)
            )
        }

        Spacer(Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = device.hostname,
                color = TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                color = TextSecondary,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (hasRealMac) {
                Spacer(Modifier.height(1.dp))
                Text(
                    text = device.mac,
                    color = TextMuted,
                    fontSize = 11.sp,
                    fontFamily = AnthropicMono,
                    maxLines = 1
                )
            }
        }

        Spacer(Modifier.width(10.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val badgeText = when {
                device.isSelf -> "Self"
                device.latencyMs != null -> "${device.latencyMs} ms"
                else -> null
            }
            if (badgeText != null) {
                Surface(
                    color = PillSurface,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = badgeText,
                        color = TextSecondary,
                        fontSize = 11.sp,
                        fontFamily = AnthropicMono,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            if (device.openPorts.isNotEmpty() || device.isGateway || device.customNote.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(accentColor)
                    )
                }
            }
        }
    }
}

@Composable
private fun DeviceDetailDialog(
    device: LanDevice,
    scanner: NetworkScanner,
    onDismiss: () -> Unit,
    onUpdateLatency: (Long) -> Unit,
    onSaveNote: (String) -> Unit,
    onCopy: (String, String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var noteText by remember { mutableStateOf(device.customNote) }
    var isPinging by remember { mutableStateOf(false) }
    var livePingResult by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GlassSurfaceDeep,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = device.hostname,
                    color = TextPrimary,
                    fontWeight = FontWeight.Medium,
                    fontSize = 18.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (!device.isSelf) {
                    Surface(
                        color = PillSurface,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(enabled = !isPinging) {
                                isPinging = true
                                livePingResult = null
                                scope.launch {
                                    val ms = scanner.pingDevice(device.ip)
                                    isPinging = false
                                    if (ms != null) {
                                        livePingResult = "$ms ms"
                                        onUpdateLatency(ms)
                                    } else {
                                        livePingResult = "No reply"
                                    }
                                }
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isPinging) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(12.dp),
                                    strokeWidth = 1.5.dp,
                                    color = AccentCoral
                                )
                            } else {
                                Icon(
                                    Icons.Rounded.NetworkPing,
                                    contentDescription = "Ping",
                                    tint = AccentCoral,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = livePingResult ?: "Ping",
                                color = if (livePingResult == "No reply") TextSecondary else AccentGreen,
                                fontSize = 11.sp,
                                fontFamily = AnthropicMono
                            )
                        }
                    }
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                CopyableRow("IP Address", device.ip) { onCopy("IP", device.ip) }
                CopyableRow("Hostname", device.hostname) { onCopy("Hostname", device.hostname) }
                if (!device.mac.startsWith("Restricted") && device.mac != "Unavailable") {
                    CopyableRow("MAC", device.mac) { onCopy("MAC", device.mac) }
                }
                if (device.mdnsName.isNotBlank()) {
                    CopyableRow("mDNS", device.mdnsName) { onCopy("mDNS", device.mdnsName) }
                }
                if (device.openPorts.isNotEmpty()) {
                    Text(
                        text = "Open ports: ${device.openPorts.joinToString(", ")}",
                        color = AccentAmber,
                        fontSize = 12.sp,
                        fontFamily = AnthropicMono
                    )
                }
                Text(
                    text = "Detected: ${device.autoNote}",
                    color = TextSecondary,
                    fontSize = 12.sp
                )
                Spacer(Modifier.height(2.dp))
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("Custom Note (e.g. TV, Mom's Phone)", color = TextSecondary) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AccentCoral,
                        unfocusedBorderColor = GlassBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        cursorColor = AccentCoral
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSaveNote(noteText) },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AccentCoral, contentColor = Color(0xFF1A120C))
            ) {
                Text("Save Note", fontWeight = FontWeight.Medium)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = TextSecondary)
            }
        }
    )
}

@Composable
private fun CopyableRow(label: String, value: String, onCopy: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, color = TextMuted, fontSize = 11.sp)
            Text(value, color = TextPrimary, fontSize = 13.sp, fontFamily = AnthropicMono)
        }
        IconButton(onClick = onCopy, modifier = Modifier.size(32.dp)) {
            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy $label", tint = AccentCoral, modifier = Modifier.size(16.dp))
        }
    }
}

private fun formatRelativeTime(timestampMs: Long, nowMs: Long): String {
    val diffSec = ((nowMs - timestampMs) / 1000L).coerceAtLeast(0L)
    return when {
        diffSec < 60 -> "just now"
        diffSec < 3600 -> "${diffSec / 60}m ago"
        diffSec < 86400 -> "${diffSec / 3600}h ago"
        else -> "${diffSec / 86400}d ago"
    }
}
