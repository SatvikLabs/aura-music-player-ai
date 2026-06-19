package com.example

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.BorderStroke
import com.example.data.SampleOfflineTracks
import com.example.data.Track
import com.example.ui.components.*
import com.example.util.AuraPalette
import com.example.viewmodel.AuraPlayerViewModel
import com.example.viewmodel.AuraTab
import com.example.viewmodel.DiaryEntry
import com.example.viewmodel.FolderItem
import com.example.viewmodel.PlayerUiState
import kotlin.random.Random

class MainActivity : ComponentActivity() {
    private val viewModel: AuraPlayerViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val uiState by viewModel.uiState.collectAsState()
            val visualizerBars by viewModel.visualizerBars.collectAsState()

            val context = androidx.compose.ui.platform.LocalContext.current
            LaunchedEffect(uiState.currentTrack.id) {
                val albumId = uiState.currentTrack.albumId
                // Decode bitmap from cache or media contentUri
                val artFile = java.io.File(context.cacheDir, "album_art_${uiState.currentTrack.id}.jpg")
                val bitmap: android.graphics.Bitmap? = try {
                    if (artFile.exists()) {
                        android.graphics.BitmapFactory.decodeFile(artFile.absolutePath)
                    } else if (albumId != null && albumId > 0L) {
                        val albumArtUri = android.content.ContentUris.withAppendedId(
                            android.net.Uri.parse("content://media/external/audio/albumart"),
                            albumId
                        )
                        context.contentResolver.openInputStream(albumArtUri).use { inputStream ->
                            android.graphics.BitmapFactory.decodeStream(inputStream)
                        }
                    } else {
                        null
                    }
                } catch (e: Exception) {
                    null
                }
                viewModel.extractColorsFromArt(bitmap, uiState.currentTrack.id)
            }

            val currentPalette by remember(uiState.activePalette) {
                derivedStateOf { uiState.activePalette }
            }

            androidx.compose.runtime.CompositionLocalProvider(
                com.example.ui.theme.LocalAuraColors provides currentPalette
            ) {
                AuraCrtContainer(palette = currentPalette) {
                Scaffold(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding(),
                    containerColor = Color.Transparent
                ) { innerPadding ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        // System Branded Facia Header block
                        AuraFaciaHeader(palette = uiState.activePalette)

                        Spacer(modifier = Modifier.height(8.dp))

                        // Dynamic Tab Router Display Frame
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            when (uiState.currentTab) {
                                AuraTab.FOLDERS -> {
                                    FolderBrowsingScreen(
                                        uiState = uiState,
                                        onFolderSelected = { viewModel.selectFolder(it) },
                                        onClearSelectedFolder = { viewModel.clearSelectedFolder() },
                                        onPlayTrack = { viewModel.playTrack(it) },
                                        onAddTrackToPlaylist = { plId, trId, onRes ->
                                            viewModel.addTrackToPlaylist(plId, trId, onRes)
                                        },
                                        onAddTracksToPlaylist = { plId, trIds, onRes ->
                                            viewModel.addTracksToPlaylist(plId, trIds, onRes)
                                        },
                                        onAddToQueue = { viewModel.addToQueue(it) },
                                        onPlayNext = { viewModel.playNext(it) },
                                        onLoadSongsByArtist = { folder, artist ->
                                            viewModel.loadSongsByArtistInFolder(folder, artist)
                                        },
                                        onLoadSongsByAlbum = { folder, album ->
                                            viewModel.loadSongsByAlbumInFolder(folder, album)
                                        },
                                        palette = uiState.activePalette
                                    )
                                }
                                AuraTab.ALL_SONGS -> {
                                    AuraLibraryTab(
                                        uiState = uiState,
                                        onTrackSelected = { viewModel.selectTrack(it) },
                                        onFolderClick = { viewModel.selectFolder(it) },
                                        onScanClick = { viewModel.scanDeviceTracks() },
                                        onAddTrackToPlaylist = { plId, trId, onRes ->
                                            viewModel.addTrackToPlaylist(plId, trId, onRes)
                                        },
                                        onAddTracksToPlaylist = { plId, trIds, onRes ->
                                            viewModel.addTracksToPlaylist(plId, trIds, onRes)
                                        },
                                        onAddToQueue = { viewModel.addToQueue(it) },
                                        onPlayNext = { viewModel.playNext(it) },
                                        palette = uiState.activePalette
                                    )
                                }
                                AuraTab.PLAYLISTS -> {
                                    PlaylistScreen(
                                        uiState = uiState,
                                        onCreatePlaylist = { viewModel.createPlaylist(it) },
                                        onPlaylistSelected = { viewModel.selectPlaylist(it) },
                                        onBackToPlaylists = { viewModel.clearSelectedPlaylist() },
                                        onPlayTrack = { viewModel.playTrack(it) },
                                        onRemoveTrackFromPlaylist = { plId, trId ->
                                            viewModel.removeTrackFromPlaylist(plId, trId)
                                        },
                                        palette = uiState.activePalette
                                    )
                                }
                                AuraTab.NOW_PLAYING -> AuraNowPlayingTab(
                                    uiState = uiState,
                                    visualizerBars = visualizerBars,
                                    onPlayPauseToggle = { viewModel.togglePlayPause() },
                                    onNext = { viewModel.skipNext() },
                                    onPrev = { viewModel.skipPrevious() },
                                    onSeek = { viewModel.seekTo(it) },
                                    onHighGainToggle = { viewModel.toggleHighGain() },
                                    onEqToggle = { viewModel.toggleEq() },
                                    onShuffleToggle = { viewModel.toggleShuffle() },
                                    onRepeatToggle = { viewModel.toggleRepeat() },
                                    palette = uiState.activePalette
                                )
                                AuraTab.EQ -> AuraEqTab(
                                    uiState = uiState,
                                    onPresetSelected = { viewModel.selectEqPreset(it) },
                                    onSliderChanged = { idx, dbVal -> viewModel.updateEqSlider(idx, dbVal) },
                                    onAutoEqQueryChanged = { viewModel.updateAutoEqQuery(it) },
                                    onApplyAutoEq = { viewModel.applyHeadphoneProfile(it) },
                                    onSaveCustomPreset = { name, sliders -> viewModel.saveCustomPreset(name, sliders) },
                                    onDeleteCustomPreset = { id -> viewModel.deleteCustomPreset(id) },
                                    onLoadCustomPreset = { preset -> viewModel.loadCustomPreset(preset) },
                                    palette = uiState.activePalette
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        AuraModuleTabsRow(
                            selectedTab = uiState.currentTab,
                            onTabSelected = { viewModel.selectTab(it) },
                            palette = uiState.activePalette
                        )
                    }
                }
            }
        }
    }
}
}

@Composable
fun AuraFaciaHeader(palette: AuraPalette) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            MiniScrewHole(color = palette.neonAccent)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "AURA",
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.Monospace,
                letterSpacing = 2.sp
            )
            Text(
                text = " // SYSTEM RACK D-458",
                color = palette.neonAccent,
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .background(palette.secondaryAccent.copy(alpha = 0.15f))
                    .border(1.dp, palette.secondaryAccent.copy(alpha = 0.4f), RoundedCornerShape(3.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "DAC: SHARP",
                    color = palette.secondaryAccent,
                    fontSize = 8.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
            }
            MiniScrewHole(color = palette.neonAccent)
        }
    }
}

@Composable
fun AuraModuleTabsRow(
    selectedTab: AuraTab,
    onTabSelected: (AuraTab) -> Unit,
    palette: AuraPalette
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF070709))
            .border(1.dp, palette.neonAccent.copy(alpha = 0.15f))
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        AuraTab.values().forEach { tab ->
            val isSelected = selectedTab == tab
            val icon = when (tab) {
                AuraTab.FOLDERS -> Icons.Default.Folder
                AuraTab.ALL_SONGS -> Icons.Default.MusicNote
                AuraTab.PLAYLISTS -> Icons.Default.List
                AuraTab.NOW_PLAYING -> Icons.Default.PlayArrow
                AuraTab.EQ -> Icons.Default.Tune
            }
            
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .weight(1f)
                    .clickable { onTabSelected(tab) }
                    .testTag("tab_button_${tab.name}")
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = tab.name,
                    tint = if (isSelected) palette.neonAccent else Color.White.copy(alpha = 0.5f),
                    modifier = Modifier.size(24.dp)
                )
                
                // Micro LED Indicator (Y2K Walkman Hardware style!)
                Box(
                    modifier = Modifier
                        .size(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(
                            if (isSelected) palette.neonAccent else Color.Transparent
                        )
                )
            }
        }
    }
}

// ==================== TAB MODULES ====================

@Composable
fun AuraHomeTab(
    uiState: PlayerUiState,
    onTrackSelected: (Track) -> Unit,
    onPlayPauseToggle: () -> Unit,
    onNavigateTab: (AuraTab) -> Unit,
    palette: AuraPalette
) {
    val scrollState = rememberScrollState()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Branded Welcome banner (Skeuomorphic Plate)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFF2E1C4E), palette.darkBackground)
                    )
                )
                .border(2.dp, palette.neonAccent.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                .padding(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "AUDIOPHILE COMPANION ACTIVE",
                    color = palette.secondaryAccent,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    text = "AURA Offline Ecosystem",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    text = "High-fidelity local hardware playback. Synchronized tag matrices, local Wi-Fi transfer, and parametric acoustics bypass. Pure file ownership.",
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
        }

        // Library Summary Stats Display Grid
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatsCard(
                metric = "${uiState.tracksList.size}",
                label = "HI-RES SONGS",
                color = palette.neonAccent,
                modifier = Modifier.weight(1f)
            )
            StatsCard(
                metric = "4",
                label = "ALBUMS",
                color = palette.secondaryAccent,
                modifier = Modifier.weight(1f)
            )
            StatsCard(
                metric = "124.5",
                label = "HOURS LOGGED",
                color = palette.neonAccent,
                modifier = Modifier.weight(1.2f)
            )
        }

        // Continue Listening List Block
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF0F0F13))
                .border(1.5.dp, palette.neonAccent.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
                .padding(12.dp)
        ) {
            Text(
                text = "CONTINUE LISTENING // RECENT",
                color = palette.secondaryAccent,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
            Spacer(modifier = Modifier.height(8.dp))

            uiState.tracksList.take(3).forEach { track ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onTrackSelected(track) }
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = track.title,
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "${track.artist} // ${track.sampleRate}",
                            color = palette.neonAccent.copy(alpha = 0.7f),
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    Text(
                        text = track.durationFormatted,
                        color = Color.Gray,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }

        // Quick Access Cards Horizontal Row
        Text(
            text = "QUICK UTILITY CABINET",
            color = palette.neonAccent,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CabinetCard(title = "Folder Browser", desc = "Browse direct SD files", icon = Icons.Default.List, onClick = { onNavigateTab(AuraTab.FOLDERS) }, palette = palette)
            CabinetCard(title = "AutoEQ Target Finder", desc = "Search IEM preset maps", icon = Icons.Default.Star, onClick = { onNavigateTab(AuraTab.EQ) }, palette = palette)
        }

        // Discover Yourself Analytics Recommendation
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF0F0F13))
                .border(1.dp, palette.secondaryAccent.copy(alpha = 0.3f), RoundedCornerShape(6.dp))
                .padding(12.dp)
        ) {
            Text(
                text = "DISCOVER YOURSELF // AI OFFLINE DIGEST",
                color = palette.secondaryAccent,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Locally generated context models based on file plays",
                color = Color.Gray,
                fontSize = 9.sp,
                fontFamily = FontFamily.Monospace
            )
            Spacer(modifier = Modifier.height(10.dp))

            DiscoverItem(category = "Forgotten Favorite", song = "Perfect Blue", details = "Not played for 18 days. Fits current midnight listening patterns.", palette = palette)
            Divider(color = Color.DarkGray.copy(alpha = 0.3f), modifier = Modifier.padding(vertical = 8.dp))
            DiscoverItem(category = "Late Night Loop", song = "Stan", details = "You listen to this 84% more often between 12:00 AM and 3:00 AM.", palette = palette)
            Divider(color = Color.DarkGray.copy(alpha = 0.3f), modifier = Modifier.padding(vertical = 8.dp))
            DiscoverItem(category = "High Gain Thrash", song = "Voodoo People", details = "High speed transient peaks. Perfect matching for +12dB amp stage.", palette = palette)
        }
    }
}

@Composable
fun StatsCard(metric: String, label: String, color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xFF0F0F13))
            .border(1.dp, color.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
            .padding(10.dp)
    ) {
        Column {
            Text(
                text = metric,
                color = color,
                fontSize = 18.sp,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.Monospace
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                color = Color.White.copy(alpha = 0.6f),
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
        }
    }
}

@Composable
fun CabinetCard(
    title: String,
    desc: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    palette: AuraPalette
) {
    Box(
        modifier = Modifier
            .width(134.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xFF0F0F13))
            .border(1.dp, palette.neonAccent.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
            .clickable { onClick() }
            .padding(10.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(imageVector = icon, contentDescription = title, tint = palette.neonAccent, modifier = Modifier.size(18.dp))
            Text(
                text = title,
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
            Text(
                text = desc,
                color = Color.Gray,
                fontSize = 8.sp,
                fontFamily = FontFamily.Monospace,
                lineHeight = 10.sp
            )
        }
    }
}

@Composable
fun DiscoverItem(category: String, song: String, details: String, palette: AuraPalette) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Column(modifier = Modifier.weight(0.75f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .background(palette.neonAccent.copy(alpha = 0.2f))
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = category.uppercase(),
                        color = palette.neonAccent,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = song,
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = details,
                color = Color.Gray,
                fontSize = 9.sp,
                fontFamily = FontFamily.Monospace,
                lineHeight = 12.sp
            )
        }
    }
}

@Composable
fun AuraNowPlayingTab(
    uiState: PlayerUiState,
    visualizerBars: List<Float>,
    onPlayPauseToggle: () -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onSeek: (Int) -> Unit,
    onHighGainToggle: () -> Unit,
    onEqToggle: () -> Unit,
    onShuffleToggle: () -> Unit,
    onRepeatToggle: () -> Unit,
    palette: AuraPalette
) {
    val scrollState = rememberScrollState()
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // LCD Hardware Matrix display
        LcdDisplay(
            track = uiState.currentTrack,
            isPlaying = uiState.isPlaying,
            currentTimeSec = uiState.currentProgSeconds,
            visualizerBars = visualizerBars,
            isHighGain = uiState.isHighGain,
            eqEnabled = uiState.eqEnabled,
            palette = palette
        )

        // Spin disk art panel
        AlbumArtDeck(
            track = uiState.currentTrack,
            isPlaying = uiState.isPlaying,
            palette = palette,
            modifier = Modifier.height(144.dp)
        )

        // SEEK PROGRESS CONTROL BAR
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF0F0F13))
                .border(1.dp, palette.neonAccent.copy(alpha = 0.3f), RoundedCornerShape(6.dp))
                .padding(10.dp)
        ) {
            val progressNorm = if (uiState.currentTrack.durationSeconds > 0) {
                uiState.currentProgSeconds.toFloat() / uiState.currentTrack.durationSeconds
            } else 0f

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = String.format("%02d:%02d", uiState.currentProgSeconds / 60, uiState.currentProgSeconds % 60),
                    color = palette.neonAccent,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "HARDWARE BITSTREAM PROGRESS",
                    color = Color.White.copy(alpha = 0.5f),
                    fontSize = 8.sp,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    text = uiState.currentTrack.durationFormatted,
                    color = palette.neonAccent,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Draggable/clickable slide bar track
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .background(Color.Black, RoundedCornerShape(2.dp))
                    .clickable {
                        // Simple seek shortcut: click seeks forward in steps of 20s
                        val step = (uiState.currentProgSeconds + 20) % uiState.currentTrack.durationSeconds
                        onSeek(step)
                    },
                contentAlignment = Alignment.CenterStart
            ) {
                // Glow progress fill
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(progressNorm.coerceIn(0.01f, 1f))
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(palette.secondaryAccent, palette.neonAccent)
                            )
                        )
                )

                // Classic neon tick marks on seek timeline
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val ticks = 10
                    for (i in 1 until ticks) {
                        val tx = (size.width / ticks) * i
                        drawLine(
                            color = Color.White.copy(alpha = 0.25f),
                            start = Offset(tx, 0f),
                            end = Offset(tx, size.height),
                            strokeWidth = 1f
                        )
                    }
                }
            }
        }

        // PHYSICAL SKEUOMORPHIC CONTROLS DECK
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF0F0F13))
                .border(2.dp, palette.neonAccent.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                .padding(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Loop state toggle
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (uiState.isRepeat) palette.secondaryAccent.copy(alpha = 0.2f) else Color.Transparent)
                        .border(1.dp, if (uiState.isRepeat) palette.secondaryAccent else Color.DarkGray, RoundedCornerShape(4.dp))
                        .clickable { onRepeatToggle() },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "REP",
                        color = if (uiState.isRepeat) palette.secondaryAccent else Color.Gray,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }

                // Custom vector Previous Track Button (Zero resolve errors!)
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF1B1B22))
                        .border(1.2.dp, palette.neonAccent.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
                        .clickable { onPrev() }
                        .testTag("prev_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(14.dp)) {
                        val w = size.width
                        val h = size.height
                        // Draw vertical bar on left
                        drawRect(color = Color.White, topLeft = Offset(0f, 0f), size = Size(3f, h))
                        // Draw two overlapping left-facing triangles
                        val path = Path().apply {
                            moveTo(w, 0f)
                            lineTo(w * 0.45f, h / 2f)
                            lineTo(w, h)
                            close()
                            moveTo(w * 0.45f, 0f)
                            lineTo(3f, h / 2f)
                            lineTo(w * 0.45f, h)
                            close()
                        }
                        drawPath(path, color = Color.White)
                    }
                }

                // Custom Play / Pause Button with responsive Canvas drawings
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(27.dp))
                        .background(if (uiState.isPlaying) Color(0xFFD32F2F) else palette.neonAccent)
                        .clickable { onPlayPauseToggle() }
                        .border(2.dp, Color.White.copy(alpha = 0.4f), RoundedCornerShape(27.dp))
                        .testTag("play_pause_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    if (uiState.isPlaying) {
                        // Custom Drawn Pause Bars
                        Canvas(modifier = Modifier.size(16.dp)) {
                            val w = size.width
                            val h = size.height
                            drawRect(color = Color.White, topLeft = Offset(w * 0.22f, 0f), size = Size(4.5f, h))
                            drawRect(color = Color.White, topLeft = Offset(w * 0.62f, 0f), size = Size(4.5f, h))
                        }
                    } else {
                        // Custom Drawn Play Triangle
                        Canvas(modifier = Modifier.size(18.dp)) {
                            val w = size.width
                            val h = size.height
                            val path = Path().apply {
                                moveTo(w * 0.2f, 0f)
                                lineTo(w, h / 2f)
                                lineTo(w * 0.2f, h)
                                close()
                            }
                            drawPath(path, color = Color.Black)
                        }
                    }
                }

                // Custom vector Next Track Button
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF1B1B22))
                        .border(1.2.dp, palette.neonAccent.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
                        .clickable { onNext() }
                        .testTag("next_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(14.dp)) {
                        val w = size.width
                        val h = size.height
                        // Draw vertical bar on right
                        drawRect(color = Color.White, topLeft = Offset(w - 3f, 0f), size = Size(3f, h))
                        // Draw two overlapping right-facing triangles
                        val path = Path().apply {
                            moveTo(0f, 0f)
                            lineTo(w * 0.55f, h / 2f)
                            lineTo(0f, h)
                            close()
                            moveTo(w * 0.55f, 0f)
                            lineTo(w - 3f, h / 2f)
                            lineTo(w * 0.55f, h)
                            close()
                        }
                        drawPath(path, color = Color.White)
                    }
                }

                // Shuffle state toggle
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (uiState.isShuffle) palette.neonAccent.copy(alpha = 0.15f) else Color.Transparent)
                        .border(1.dp, if (uiState.isShuffle) palette.neonAccent else Color.DarkGray, RoundedCornerShape(4.dp))
                        .clickable { onShuffleToggle() },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "SHF",
                        color = if (uiState.isShuffle) palette.neonAccent else Color.Gray,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Amp Accessory states button triggers
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AccessoryToggle(
                    label = "AMP INPUT STAGE",
                    status = if (uiState.isHighGain) "+12dB PUSH active" else "Neutral Line Out",
                    isActive = uiState.isHighGain,
                    onClick = onHighGainToggle,
                    palette = palette,
                    modifier = Modifier.weight(1f),
                    tag = "high_gain_toggle"
                )

                AccessoryToggle(
                    label = "AURA CORE EQUALIZER",
                    status = if (uiState.eqEnabled) "DuraLink Custom" else "Pure Bypass",
                    isActive = uiState.eqEnabled,
                    onClick = onEqToggle,
                    palette = palette,
                    modifier = Modifier.weight(1f),
                    tag = "eq_bypass_toggle"
                )
            }
        }

        // SYNCHRONIZED KARAOKE LYRICS DISPLAY MODULE
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(Color.Black)
                .border(1.5.dp, palette.neonAccent.copy(alpha = 0.25f), RoundedCornerShape(6.dp))
                .padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "AURA SYNCED LYRICS",
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    text = "[TAG SOURCE: LVR_METADATA]",
                    color = palette.neonAccent,
                    fontSize = 8.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
            Spacer(modifier = Modifier.height(10.dp))

            // Discover and display current lyrics corresponding to time
            val lyricsList = uiState.lyricsList
            val currentProg = uiState.currentProgSeconds
            val activeLyricIdx = lyricsList.indexOfLast { currentProg >= it.first }.coerceAtLeast(0)

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                lyricsList.forEachIndexed { idx, pair ->
                    val isActive = idx == activeLyricIdx
                    val opacity = if (isActive) 1.0f else if (kotlin.math.abs(idx - activeLyricIdx) <= 1) 0.5f else 0.2f

                    Text(
                        text = pair.second,
                        color = if (isActive) palette.secondaryAccent else Color.White.copy(alpha = opacity),
                        fontSize = if (isActive) 13.sp else 11.sp,
                        fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.Medium,
                        fontFamily = FontFamily.Monospace,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        lineHeight = 16.sp
                    )
                }
            }
        }
    }
}

@Composable
fun AuraLibraryTab(
    uiState: PlayerUiState,
    onTrackSelected: (Track) -> Unit,
    onFolderClick: (String) -> Unit,
    onScanClick: () -> Unit,
    onAddTrackToPlaylist: (Long, Long, (String) -> Unit) -> Unit,
    onAddTracksToPlaylist: (Long, List<Long>, (String, Int) -> Unit) -> Unit,
    onAddToQueue: (Track) -> Unit,
    onPlayNext: (Track) -> Unit,
    palette: AuraPalette
) {
    var songForPlaylistDialog by remember { mutableStateOf<Track?>(null) }
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Mode Header Selector
        Text(
            text = "ALL STORAGE SONGS / METADATA MATRIX",
            color = palette.secondaryAccent,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )

        // Standard metadata tracks database list screen
        PlaylistDeck(
            currentTrack = uiState.currentTrack,
            isPlaying = uiState.isPlaying,
            tracksList = uiState.tracksList,
            playlistsList = uiState.playlistsList,
            onTrackSelected = onTrackSelected,
            onScanClick = { onScanClick() },
            onAddClick = { songForPlaylistDialog = it },
            onAddTracksToPlaylist = onAddTracksToPlaylist,
            onAddToQueue = onAddToQueue,
            onPlayNext = onPlayNext,
            palette = palette,
            modifier = Modifier.weight(1f)
        )
    }

    // ADD TO PLAYLIST SELECTION DIALOG (Step 5)
    songForPlaylistDialog?.let { targetSong ->
        AlertDialog(
            onDismissRequest = { songForPlaylistDialog = null },
            title = {
                Text(
                    "ADD TO PLAYLIST MATCH",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Map '${targetSong.title}' to SQL sectors:",
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace
                    )
                    
                    if (uiState.playlistsList.isEmpty()) {
                        Text(
                            text = "[ERROR] No available playlists found. Initialize one in the PLAYLISTS tab first.",
                            color = Color.Red.copy(alpha = 0.8f),
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 200.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(uiState.playlistsList) { playlist ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color.Black)
                                        .border(0.5.dp, palette.neonAccent.copy(alpha = 0.3f), RoundedCornerShape(4.dp))
                                        .clickable {
                                            onAddTrackToPlaylist(playlist.id, targetSong.id.toLong()) { playlistName ->
                                                Toast.makeText(context, "Added to $playlistName", Toast.LENGTH_SHORT).show()
                                            }
                                            songForPlaylistDialog = null
                                        }
                                        .padding(10.dp)
                                        .testTag("dialog_select_playlist_${playlist.name}")
                                ) {
                                    Text(
                                        text = playlist.name.uppercase(),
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
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { songForPlaylistDialog = null }) {
                    Text("ABORT", color = Color.White, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                }
            },
            containerColor = Color(0xFF131317),
            shape = RoundedCornerShape(6.dp),
            modifier = Modifier.border(1.5.dp, palette.neonAccent.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
        )
    }
}

@Composable
fun AuraEqTab(
    uiState: PlayerUiState,
    onPresetSelected: (String) -> Unit,
    onSliderChanged: (Int, Float) -> Unit,
    onAutoEqQueryChanged: (String) -> Unit,
    onApplyAutoEq: (String) -> Unit,
    onSaveCustomPreset: (String, List<Float>) -> Unit,
    onDeleteCustomPreset: (Long) -> Unit,
    onLoadCustomPreset: (com.example.data.CustomEqPreset) -> Unit,
    palette: AuraPalette
) {
    val scrollState = rememberScrollState()
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Multi-band rack equalizer component
        EqualizerDeck(
            eqEnabled = uiState.eqEnabled,
            selectedPreset = uiState.selectedEqPreset,
            eqSliders = uiState.eqSliders,
            onPresetSelected = onPresetSelected,
            onSliderChanged = onSliderChanged,
            customPresetsList = uiState.customPresetsList,
            onSaveCustomPreset = onSaveCustomPreset,
            onDeleteCustomPreset = onDeleteCustomPreset,
            onLoadCustomPreset = onLoadCustomPreset,
            palette = palette
        )

        // AUTO-EQ PROFILE DIRECT TARGET SEARCH COUPLER
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF0F0F13))
                .border(1.5.dp, palette.secondaryAccent.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
                .padding(12.dp)
        ) {
            Text(
                text = "AUTOEQ TARGET PROFILE INTEGRATION",
                color = palette.secondaryAccent,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
            Text(
                text = "Match direct compensation curves for standard reference IEM models",
                color = Color.Gray,
                fontSize = 9.sp,
                fontFamily = FontFamily.Monospace
            )
            Spacer(modifier = Modifier.height(10.dp))

            // Search query bar field
            OutlinedTextField(
                value = uiState.autoEqProfileQuery,
                onValueChange = onAutoEqQueryChanged,
                modifier = Modifier.fillMaxWidth().testTag("auto_eq_input"),
                textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace, color = Color.White),
                placeholder = { Text("Search e.g. Sennheiser, Moondrop...", color = Color.DarkGray, fontSize = 12.sp, fontFamily = FontFamily.Monospace) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.neonAccent,
                    unfocusedBorderColor = Color.DarkGray,
                    focusedContainerColor = Color.Black,
                    unfocusedContainerColor = Color.Black
                ),
                maxLines = 1,
                trailingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = "search", tint = palette.neonAccent) }
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Filter targets list matching search query
            val rawProfiles = listOf(
                "Sennheiser HD600 Reference Slate",
                "Moondrop Aria IEM Target",
                "Sony IER-M9 Stage Flat",
                "KZ ZSN Pro Bright Acoustic",
                "Generic Harman In-Ear Curve 2021"
            )
            val filteredProfiles = rawProfiles.filter {
                it.contains(uiState.autoEqProfileQuery, ignoreCase = true)
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                filteredProfiles.forEach { profile ->
                    val isCurrent = uiState.selectedHeadphoneProfile == profile

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (isCurrent) palette.neonAccent else Color.Black)
                            .border(1.dp, palette.neonAccent.copy(alpha = 0.2f))
                            .clickable {
                                onApplyAutoEq(profile)
                                Toast.makeText(context, "$profile loaded into Hardware Phase Modulators", Toast.LENGTH_SHORT).show()
                            }
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = profile,
                            color = if (isCurrent) Color.Black else Color.White,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                        if (isCurrent) {
                            Text(
                                text = "ACTIVE COMP",
                                color = Color.Black,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AuraIntelligenceTab(palette: AuraPalette) {
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Branded intelligence header panel
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF0F0F13))
                .border(2.dp, palette.neonAccent.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                .padding(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "AURA INTELLIGENCE LABS",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    text = "Locally executed analytics models. No cloud processing telemetry. Stored completely offline.",
                    color = Color.Gray,
                    fontSize = 9.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
        }

        // Modular intelligence score gauges
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GaugeScoreBox(
                metric = "84%",
                label = "NIGHT OWL SCORE",
                desc = "Listening hours concentrated late night.",
                marker = "ACTIVE OWL",
                color = palette.neonAccent,
                modifier = Modifier.weight(1f)
            )

            GaugeScoreBox(
                metric = "64%",
                label = "ARTIST LOYALTY",
                desc = "Concentrated plays on Jamiroquai.",
                marker = "HIGH LOYALTY",
                color = palette.secondaryAccent,
                modifier = Modifier.weight(1f)
            )
        }

        // Discovery Rate metric
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF0F0F13))
                .border(1.dp, palette.neonAccent.copy(alpha = 0.25f), RoundedCornerShape(6.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "DISCOVERY TRANSIENT RATE",
                color = palette.neonAccent,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
            Text(
                text = "average 4.5 New master FLAC imports weekly",
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
            Spacer(modifier = Modifier.height(4.dp))
            // Dynamic progression bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .background(Color.Black, RoundedCornerShape(3.dp))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(0.68f)
                        .background(palette.neonAccent)
                )
            }
        }

        // METADATA MATRIX CALENDAR HEATMAP
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF0F0F13))
                .border(1.5.dp, palette.secondaryAccent.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
                .padding(12.dp)
        ) {
            Text(
                text = "LOCAL LISTENING LOG HEATMAP",
                color = palette.secondaryAccent,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
            Text(
                text = "Skeuomorphic recording density by day & hour index",
                color = Color.Gray,
                fontSize = 9.sp,
                fontFamily = FontFamily.Monospace
            )

            Spacer(modifier = Modifier.height(14.dp))

            // 7 Days Heatmap rows
            val days = listOf("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN")
            days.forEach { day ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = day,
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 8.sp,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.width(32.dp)
                    )

                    // Draw 14 simulated heat blocks for hour frames
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        for (hourCell in 0..13) {
                            val opacity = when {
                                day == "FRI" && hourCell in 8..12 -> 1.0f
                                day == "THU" && hourCell in 4..6 -> 0.7f
                                day == "SAT" && hourCell in 10..13 -> 0.9f
                                day == "SUN" -> 0.1f
                                else -> (Random.nextFloat() * 0.5f).coerceIn(0.1f, 0.6f)
                            }

                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(palette.secondaryAccent.copy(alpha = opacity))
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "DARK BLOCK: BYPASS // BRIGHT ACCENT: HIGH DENSITY",
                color = Color.Gray,
                fontSize = 8.sp,
                fontFamily = FontFamily.Monospace,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun GaugeScoreBox(metric: String, label: String, desc: String, marker: String, color: Color, modifier: Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xFF0F0F13))
            .border(1.5.dp, color.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
            .padding(12.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = label, color = Color.White.copy(alpha = 0.75f), fontSize = 8.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                Box(modifier = Modifier.background(color.copy(alpha = 0.2f)).padding(horizontal = 4.dp, vertical = 2.dp)) {
                    Text(text = marker, color = color, fontSize = 7.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                }
            }

            Text(text = metric, color = color, fontSize = 28.sp, fontWeight = FontWeight.Black, fontFamily = FontFamily.Monospace)

            Text(text = desc, color = Color.Gray, fontSize = 8.sp, fontFamily = FontFamily.Monospace, lineHeight = 11.sp)
        }
    }
}

@Composable
fun AuraLinkTab(
    uiState: PlayerUiState,
    onTriggerDrop: (String, Double) -> Unit,
    palette: AuraPalette
) {
    val scrollState = rememberScrollState()
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Portal credentials skeuomorphic panel
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(Color.Black)
                .border(2.dp, palette.neonAccent.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "AURA-LINK TRANSVERSE PORTAL",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (uiState.isAuraLinkActive) palette.neonAccent else Color.Red)
                )
            }

            Text(
                text = "PORTAL IP COMPILER:",
                color = Color.Gray,
                fontSize = 8.sp,
                fontFamily = FontFamily.Monospace
            )
            Text(
                text = "http://192.168.1.142:8080/",
                color = palette.secondaryAccent,
                fontSize = 16.sp,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.testTag("portal_url")
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Open this address on any laptop/computer connected to the same Wi-Fi. Simply drag-and-drop FLAC files to immediately stream them locally onto your device storage.",
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                lineHeight = 14.sp
            )
        }

        // SIMULATED INTERACTIVE NETWORK TRIGGER DRAGGER
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF0F0F13))
                .border(1.dp, palette.secondaryAccent.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                .padding(12.dp)
        ) {
            Text(
                text = "SIMULATE WI-FI FLAC FILE TRANSMISSION",
                color = palette.secondaryAccent,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
            Text(
                text = "Emulate dragging and dropping dynamic files into laptop portal web.",
                color = Color.Gray,
                fontSize = 8.sp,
                fontFamily = FontFamily.Monospace
            )
            Spacer(modifier = Modifier.height(12.dp))

            // Standard preset simulation files to click drop
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Button(
                    onClick = {
                        onTriggerDrop("Starman_Master_Record.flac", 182.4)
                        Toast.makeText(context, "Emulated dropping Starman_Master_Record.flac via portal successfully", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Black),
                    shape = RoundedCornerShape(4.dp),
                    border = BorderStroke(1.dp, palette.neonAccent)
                ) {
                    Text("DROP STARMAN", color = palette.neonAccent, fontSize = 8.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = {
                        onTriggerDrop("Tubular_Bells_Live.flac", 298.1)
                        Toast.makeText(context, "Emulated dropping Tubular_Bells_Live.flac via portal successfully", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Black),
                    shape = RoundedCornerShape(4.dp),
                    border = BorderStroke(1.dp, palette.secondaryAccent)
                ) {
                    Text("DROP TUBULAR", color = palette.secondaryAccent, fontSize = 8.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                }
            }
        }

        // TELEMETRY TERMINAL INTERFACE LOGS
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(Color.Black)
                .border(1.5.dp, Color.DarkGray)
                .padding(8.dp)
        ) {
            Text(
                text = "PORTAL WEBSOCKET LOG TELEMETRY",
                color = Color.Gray,
                fontSize = 8.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))

            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(uiState.auroraLinkLogs) { log: String ->
                    val isSecAccent = log.indexOf("incoming") != -1 || log.indexOf("Successfully") != -1
                    val isNeonAccent = log.indexOf("Connected") != -1
                    Text(
                        text = log,
                        color = if (isSecAccent) palette.secondaryAccent else if (isNeonAccent) palette.neonAccent else Color.White,
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(vertical = 1.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun AuraDiaryTab(
    uiState: PlayerUiState,
    onTrackNameChanged: (String) -> Unit,
    onHeadphoneChanged: (String) -> Unit,
    onNotesChanged: (String) -> Unit,
    onSaveDiary: () -> Unit,
    onDeleteDiary: (Int) -> Unit,
    palette: AuraPalette
) {
    val scrollState = rememberScrollState()
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Title banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF0F0F13))
                .border(1.5.dp, palette.neonAccent.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                .padding(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "AURA SESSION DIARY",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    text = "A private listening journal logging track vibes, output gear impedance notes, and ambient thoughts.",
                    color = Color.Gray,
                    fontSize = 9.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
        }

        // ADD NEW JOURNAL ENTRY FORM
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF0F0F13))
                .border(1.5.dp, palette.secondaryAccent.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "LOG CURRENT MUSIC SPEC VIBES",
                color = palette.secondaryAccent,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )

            // Track name input
            OutlinedTextField(
                value = uiState.inputDiaryTrack,
                onValueChange = onTrackNameChanged,
                modifier = Modifier.fillMaxWidth().testTag("track_name_input"),
                textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace, color = Color.White),
                placeholder = { Text("Song matching vibe (blank defaults to current)", color = Color.DarkGray, fontSize = 11.sp, fontFamily = FontFamily.Monospace) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.neonAccent,
                    unfocusedBorderColor = Color.DarkGray,
                    focusedContainerColor = Color.Black,
                    unfocusedContainerColor = Color.Black
                ),
                maxLines = 1
            )

            // Headphone used input
            OutlinedTextField(
                value = uiState.inputDiaryHeadphone,
                onValueChange = onHeadphoneChanged,
                modifier = Modifier.fillMaxWidth(),
                textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace, color = Color.White),
                placeholder = { Text("Active headphones e.g. Moondrop Aria", color = Color.DarkGray, fontSize = 11.sp, fontFamily = FontFamily.Monospace) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.neonAccent,
                    unfocusedBorderColor = Color.DarkGray,
                    focusedContainerColor = Color.Black,
                    unfocusedContainerColor = Color.Black
                ),
                maxLines = 1
            )

            // Notes review body input
            OutlinedTextField(
                value = uiState.inputDiaryNotes,
                onValueChange = onNotesChanged,
                modifier = Modifier.fillMaxWidth().height(80.dp),
                textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace, color = Color.White),
                placeholder = { Text("What did you hear? Bass extension? Sparkles? Treble rollback values?", color = Color.DarkGray, fontSize = 11.sp, fontFamily = FontFamily.Monospace) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.neonAccent,
                    unfocusedBorderColor = Color.DarkGray,
                    focusedContainerColor = Color.Black,
                    unfocusedContainerColor = Color.Black
                ),
                maxLines = 3
            )

            Button(
                onClick = {
                    onSaveDiary()
                    Toast.makeText(context, "Diary note recorded.", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = palette.secondaryAccent),
                shape = RoundedCornerShape(4.dp)
            ) {
                Text("SAVE LISTENING VIBE", color = Color.Black, fontSize = 11.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
            }
        }

        // DIARY ENTRIES PREVIOUS RECORDS LIST
        Text(
            text = "JOURNAL LOG ENTRIES LIST",
            color = palette.neonAccent,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )

        uiState.diaryList.forEach { log ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFF0F0F13))
                    .border(1.dp, palette.neonAccent.copy(alpha = 0.25f), RoundedCornerShape(6.dp))
                    .padding(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = log.trackTitle, color = palette.secondaryAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        IconButton(onClick = { onDeleteDiary(log.id) }, modifier = Modifier.size(24.dp)) {
                            Icon(imageVector = Icons.Default.Close, contentDescription = "delete", tint = Color.Red, modifier = Modifier.size(14.dp))
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.background(palette.neonAccent.copy(alpha = 0.2f)).padding(horizontal = 4.dp, vertical = 2.dp)) {
                            Text(text = log.headphoneUsed, color = palette.neonAccent, fontSize = 8.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                        }
                        Text(text = "LOGGED: ${log.date}", color = Color.Gray, fontSize = 8.sp, fontFamily = FontFamily.Monospace)
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = log.notes,
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        lineHeight = 14.sp
                    )
                }
            }
        }
    }
}

@Composable
fun AuraWorkbenchTab(
    uiState: PlayerUiState,
    onTrackSelectedToEdit: (Int) -> Unit,
    onTitleChanged: (String) -> Unit,
    onArtistChanged: (String) -> Unit,
    onGenreChanged: (String) -> Unit,
    onSaveTags: () -> Unit,
    palette: AuraPalette
) {
    val scrollState = rememberScrollState()
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Tag controller description
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF0F0F13))
                .border(1.5.dp, palette.neonAccent.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                .padding(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "AURA METADATA WORKBENCH",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    text = "Direct tag editor compiler, cleaning broken offline file information, artist structures & file paths completely offline.",
                    color = Color.Gray,
                    fontSize = 9.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
        }

        // STEP 1: Select track list
        Text(
            text = "STEP 1: CHOOSE TARGET FLAC STREAM TO WORK ON",
            color = palette.neonAccent,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            uiState.tracksList.forEach { track ->
                val isSelected = uiState.workbenchSelectedTrackId == track.id
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (isSelected) palette.neonAccent else Color.Black)
                        .border(1.dp, palette.neonAccent.copy(alpha = 0.4f), RoundedCornerShape(4.dp))
                        .clickable { onTrackSelectedToEdit(track.id) }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = track.title,
                        color = if (isSelected) Color.Black else Color.White,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // STEP 2: Edit form parameters
        Text(
            text = "STEP 2: WRITE COMPILER METADATA VALUES",
            color = palette.neonAccent,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF0F0F13))
                .border(2.dp, palette.secondaryAccent.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "TAG EDIT FORM - FLAC ID: ${uiState.workbenchSelectedTrackId}",
                color = palette.secondaryAccent,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )

            // Title Tag
            Column {
                Text(text = "TITLE TAG COMPILER:", color = Color.Gray, fontSize = 8.sp, fontFamily = FontFamily.Monospace)
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedTextField(
                    value = uiState.editTitle,
                    onValueChange = onTitleChanged,
                    modifier = Modifier.fillMaxWidth().testTag("tag_edit_title"),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace, color = Color.White),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.neonAccent,
                        unfocusedBorderColor = Color.DarkGray,
                        focusedContainerColor = Color.Black,
                        unfocusedContainerColor = Color.Black
                    ),
                    maxLines = 1
                )
            }

            // Artist Tag
            Column {
                Text(text = "ARTIST LABEL TAG:", color = Color.Gray, fontSize = 8.sp, fontFamily = FontFamily.Monospace)
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedTextField(
                    value = uiState.editArtist,
                    onValueChange = onArtistChanged,
                    modifier = Modifier.fillMaxWidth(),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace, color = Color.White),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.neonAccent,
                        unfocusedBorderColor = Color.DarkGray,
                        focusedContainerColor = Color.Black,
                        unfocusedContainerColor = Color.Black
                    ),
                    maxLines = 1
                )
            }

            // Genre Tag
            Column {
                Text(text = "GENRE SPECIFICATION:", color = Color.Gray, fontSize = 8.sp, fontFamily = FontFamily.Monospace)
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedTextField(
                    value = uiState.editGenre,
                    onValueChange = onGenreChanged,
                    modifier = Modifier.fillMaxWidth(),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace, color = Color.White),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.neonAccent,
                        unfocusedBorderColor = Color.DarkGray,
                        focusedContainerColor = Color.Black,
                        unfocusedContainerColor = Color.Black
                    ),
                    maxLines = 1
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = {
                    onSaveTags()
                    Toast.makeText(context, "Metadata tags written back into local binary successfully.", Toast.LENGTH_LONG).show()
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = palette.neonAccent),
                shape = RoundedCornerShape(4.dp)
            ) {
                Text("WRITE TAGS INTO BINARY FILE", color = Color.Black, fontSize = 11.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun MiniScrewHole(color: Color) {
    Box(
        modifier = Modifier
            .size(10.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(Color(0xFF2E2E38)) // screw cavity color
            .border(1.dp, color.copy(alpha = 0.4f), RoundedCornerShape(5.dp)),
        contentAlignment = Alignment.Center
    ) {
        // Screw line flathead slot
        Box(
            modifier = Modifier
                .width(6.dp)
                .height(1.dp)
                .background(Color.White.copy(alpha = 0.4f))
        )
    }
}

@Composable
fun AccessoryToggle(
    label: String,
    status: String,
    isActive: Boolean,
    onClick: () -> Unit,
    palette: AuraPalette,
    modifier: Modifier = Modifier,
    tag: String
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(Color.Black)
            .border(
                1.dp,
                if (isActive) palette.neonAccent.copy(alpha = 0.4f) else Color.DarkGray,
                RoundedCornerShape(4.dp)
            )
            .clickable { onClick() }
            .padding(8.dp)
            .testTag(tag)
    ) {
        Column {
            Text(
                text = label,
                color = Color.White.copy(alpha = 0.61f),
                fontSize = 7.sp,
                fontFamily = FontFamily.Monospace
            )
            Spacer(modifier = Modifier.height(2.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = status,
                    color = if (isActive) palette.neonAccent else Color.DarkGray,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
                // tiny indicator light
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(RoundedCornerShape(2.5.dp))
                        .background(if (isActive) palette.neonAccent else Color.Red)
                )
            }
        }
    }
}
