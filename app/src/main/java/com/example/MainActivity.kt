package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.GameHistory
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.MainViewModel
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = Color(0xFF0C0A1A) // Premium deep obsidian background
                ) { innerPadding ->
                    KahootBotSpawnerApp(
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KahootBotSpawnerApp(
    modifier: Modifier = Modifier,
    viewModel: MainViewModel = viewModel()
) {
    val isSpawning by viewModel.isSpawning.collectAsStateWithLifecycle()
    val historyList by viewModel.historyList.collectAsStateWithLifecycle()
    val botStates = viewModel.botStates
    val consoleLogs = viewModel.consoleLogs

    var gamePin by remember { mutableStateOf("") }
    var botPrefix by remember { mutableStateOf("Bot") }
    var botCount by remember { mutableStateOf(15f) } // Float for Slider

    // Error states
    var pinError by remember { mutableStateOf<String?>(null) }
    var prefixError by remember { mutableStateOf<String?>(null) }

    // Scrollable layout containing all custom visual panels
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp)
    ) {
        // 1. HERO HEADER BANNER
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .border(
                        width = 1.5.dp,
                        brush = Brush.horizontalGradient(
                            listOf(Color(0xFF9D4EDD), Color(0xFF00F5FF))
                        ),
                        shape = RoundedCornerShape(20.dp)
                    )
            ) {
                // Banner graphic background
                Image(
                    painter = painterResource(id = R.drawable.img_hero_banner_1783772853016),
                    contentDescription = "Futuristic neon robot hacking hero art",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )

                // Semi-transparent gradient overlay for readability
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color(0xCC000000)),
                                startY = 100f
                            )
                        )
                )

                // Header Texts
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.Bottom
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .background(Color(0xFFFF1493), RoundedCornerShape(6.dp))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "LIVE ENGINE",
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                        Text(
                            text = "v2.8.1",
                            color = Color(0xFF00F5FF),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = "Kahoot! Bot Spawner",
                        color = Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.5.sp
                    )

                    Text(
                        text = "Spawn en beheer honderden bots tegelijkertijd",
                        color = Color(0xFFCCC2DC),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        // 2. CONFIGURATION PANEL CARD
        item {
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.elevatedCardColors(
                    containerColor = Color(0xFF141226) // Deep card purple-black
                ),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.elevatedCardElevation(defaultElevation = 4.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = null,
                            tint = Color(0xFF00F5FF)
                        )
                        Text(
                            text = "Configuratie",
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    HorizontalDivider(color = Color(0xFF262240))

                    // Row for inputs
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Game PIN Input
                        OutlinedTextField(
                            value = gamePin,
                            onValueChange = {
                                if (it.length <= 10 && it.all { char -> char.isDigit() }) {
                                    gamePin = it
                                    pinError = null
                                }
                            },
                            label = { Text("Game PIN") },
                            placeholder = { Text("Bijv. 123456") },
                            isError = pinError != null,
                            enabled = !isSpawning,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFF00F5FF),
                                unfocusedBorderColor = Color(0xFF262240),
                                focusedLabelColor = Color(0xFF00F5FF),
                                unfocusedLabelColor = Color(0xFF8B8A9D),
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("game_pin_input")
                        )

                        // Bot Name Prefix Input
                        OutlinedTextField(
                            value = botPrefix,
                            onValueChange = {
                                if (it.length <= 15) {
                                    botPrefix = it
                                    prefixError = null
                                }
                            },
                            label = { Text("Bot Prefix") },
                            placeholder = { Text("Bijv. Bot") },
                            isError = prefixError != null,
                            enabled = !isSpawning,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFF9D4EDD),
                                unfocusedBorderColor = Color(0xFF262240),
                                focusedLabelColor = Color(0xFF9D4EDD),
                                unfocusedLabelColor = Color(0xFF8B8A9D),
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1.2f)
                                .testTag("bot_prefix_input")
                        )
                    }

                    // Display validation errors if any
                    if (pinError != null || prefixError != null) {
                        Text(
                            text = pinError ?: prefixError ?: "",
                            color = Color(0xFFFF453A),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Bot Count Slider
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Aantal bots",
                                color = Color(0xFFCCC2DC),
                                fontSize = 14.sp
                            )
                            Text(
                                text = "${botCount.toInt()} bots",
                                color = Color(0xFF00F5FF),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }

                        Slider(
                            value = botCount,
                            onValueChange = { if (!isSpawning) botCount = it },
                            valueRange = 1f..50f,
                            steps = 48,
                            enabled = !isSpawning,
                            colors = SliderDefaults.colors(
                                thumbColor = Color(0xFF00F5FF),
                                activeTrackColor = Color(0xFF00F5FF),
                                inactiveTrackColor = Color(0xFF262240)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("bot_count_slider")
                        )
                    }

                    // SPAM/STOP PRIMARY ACTION BUTTON
                    Button(
                        onClick = {
                            if (isSpawning) {
                                viewModel.stopSpawning(gamePin, botPrefix, botCount.toInt())
                            } else {
                                // Validate
                                if (gamePin.isBlank()) {
                                    pinError = "Game PIN mag niet leeg zijn"
                                } else if (botPrefix.isBlank()) {
                                    prefixError = "Prefix mag niet leeg zijn"
                                } else {
                                    viewModel.spawnBots(gamePin, botPrefix, botCount.toInt())
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isSpawning) Color(0xFFFF1493) else Color(0xFF9D4EDD)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("spawn_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (isSpawning) Icons.Default.Stop else Icons.Default.PlayArrow,
                                contentDescription = null,
                                tint = Color.White
                            )
                            Text(
                                text = if (isSpawning) "STOP BOT ATTACK" else "LAUNCH BOT FLOOD",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }

        // 3. LIVE BOT WORKERS STATE GRID
        if (botStates.isNotEmpty()) {
            item {
                ElevatedCard(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.elevatedCardColors(
                        containerColor = Color(0xFF141226)
                    ),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.GridOn,
                                    contentDescription = null,
                                    tint = Color(0xFF9D4EDD)
                                )
                                Text(
                                    text = "Bot Cluster Status",
                                    color = Color.White,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            // Summary counters
                            val joinedCount = botStates.values.count { it == "Joined" }
                            Text(
                                text = "$joinedCount / ${botStates.size} ACTIEF",
                                color = if (joinedCount > 0) Color(0xFF39FF14) else Color(0xFFFF1493),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }

                        HorizontalDivider(color = Color(0xFF262240))

                        // Custom wrapping flow-row grid to display bot grid securely without collapsing nested scrolls
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            botStates.entries.sortedBy { it.key }.forEach { entry ->
                                val name = entry.key
                                val state = entry.value

                                val (bgColor, fgColor) = when (state) {
                                    "Joined" -> Color(0x3339FF14) to Color(0xFF39FF14)
                                    "Reserving", "Solving" -> Color(0x33FFA500) to Color(0xFFFFA500)
                                    "Connecting" -> Color(0x3300F5FF) to Color(0xFF00F5FF)
                                    "Failed" -> Color(0x33FF1493) to Color(0xFFFF1493)
                                    else -> Color(0x33CCC2DC) to Color(0xFFCCC2DC)
                                }

                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(bgColor)
                                        .border(0.5.dp, fgColor.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .background(fgColor, RoundedCornerShape(3.dp))
                                        )
                                        Text(
                                            text = "$name: $state",
                                            color = Color.White,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. REAL-TIME SYSTEM TERMINAL CONSOLE
        if (consoleLogs.isNotEmpty()) {
            item {
                ElevatedCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, Color(0xFF262240), RoundedCornerShape(16.dp)),
                    colors = CardDefaults.elevatedCardColors(
                        containerColor = Color(0xFF090812) // Very dark terminal color
                    ),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Terminal,
                                    contentDescription = null,
                                    tint = Color(0xFF39FF14)
                                )
                                Text(
                                    text = "Remote Engine Terminal",
                                    color = Color.White,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .clickable { consoleLogs.clear() }
                                    .padding(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteSweep,
                                    contentDescription = "Clear logs",
                                    tint = Color(0xFF8B8A9D),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        HorizontalDivider(color = Color(0xFF262240))

                        // Render logs safely
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 200.dp)
                        ) {
                            LazyColumn(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                items(consoleLogs.toList()) { log ->
                                    Text(
                                        text = "> $log",
                                        color = if (log.contains("Error") || log.contains("failed")) Color(0xFFFF1493) else Color(0xFF39FF14),
                                        fontSize = 11.sp,
                                        fontFamily = FontFamily.Monospace,
                                        lineHeight = 14.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5. HISTORY PANEL
        item {
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.elevatedCardColors(
                    containerColor = Color(0xFF141226)
                ),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.List,
                                contentDescription = null,
                                tint = Color(0xFF00F5FF)
                            )
                            Text(
                                text = "Aanvalsgeschiedenis",
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        if (historyList.isNotEmpty()) {
                            Text(
                                text = "Wis alles",
                                color = Color(0xFFFF1493),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .clickable { viewModel.clearAllHistory() }
                                    .testTag("clear_history_button")
                            )
                        }
                    }

                    HorizontalDivider(color = Color(0xFF262240))

                    if (historyList.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.HourglassEmpty,
                                contentDescription = null,
                                tint = Color(0xFF8B8A9D),
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = "Geen geschiedenis beschikbaar",
                                color = Color(0xFF8B8A9D),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    } else {
                        // Display history rows
                        historyList.forEach { history ->
                            HistoryRowItem(
                                history = history,
                                onDelete = { viewModel.deleteHistory(history.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HistoryRowItem(
    history: GameHistory,
    onDelete: () -> Unit
) {
    val sdf = remember { SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()) }
    val formattedDate = remember(history.timestamp) { sdf.format(Date(history.timestamp)) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF1D1B36))
            .padding(12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "PIN: ${history.gamePin}",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Box(
                    modifier = Modifier
                        .background(
                            if (history.status == "Completed") Color(0x3339FF14) else Color(0x33FF1493),
                            RoundedCornerShape(4.dp)
                        )
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = if (history.status == "Completed") "OK" else "FAIL",
                        color = if (history.status == "Completed") Color(0xFF39FF14) else Color(0xFFFF1493),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            Text(
                text = "Prefix: ${history.botNamePrefix} | Bots: ${history.botCount}",
                color = Color(0xFFCCC2DC),
                fontSize = 12.sp
            )

            Text(
                text = formattedDate,
                color = Color(0xFF8B8A9D),
                fontSize = 10.sp
            )
        }

        IconButton(
            onClick = onDelete,
            modifier = Modifier.testTag("delete_history_button_${history.id}")
        ) {
            Icon(
                imageVector = Icons.Default.Delete,
                contentDescription = "Verwijder",
                tint = Color(0xFFFF453A),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
