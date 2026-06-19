package com.example.ui.components

import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Track
import com.example.util.AuraPalette
import com.example.viewmodel.PlayerUiState

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PlaylistScreen(
    uiState: PlayerUiState,
    onCreatePlaylist: (String) -> Unit,
    onPlaylistSelected: (Long) -> Unit,
    onBackToPlaylists: () -> Unit,
    onPlayTrack: (Track) -> Unit,
    onRemoveTrackFromPlaylist: (Long, Long) -> Unit,
    palette: AuraPalette,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showCreateDialog by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        if (uiState.activePlaylistId == null) {
            // PLAYLISTS MAIN TAB LIST
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "HARDWARE PLAYLIST MATRIX",
                    color = palette.secondaryAccent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )

                if (uiState.playlistsList.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .border(1.dp, palette.neonAccent.copy(alpha = 0.2f), RoundedCornerShape(6.dp))
                            .background(Color(0xFF0F0F13))
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "NO DATABANK PLAYLISTS FOUND",
                                color = Color.White.copy(alpha = 0.5f),
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Sync tracks to static playlists. Pure EEPROM storage bypass.",
                                color = Color.White.copy(alpha = 0.3f),
                                fontSize = 9.sp,
                                fontFamily = FontFamily.Monospace,
                                lineHeight = 13.sp
                            )
                            Button(
                                onClick = { showCreateDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = palette.neonAccent),
                                shape = RoundedCornerShape(4.dp),
                                modifier = Modifier.testTag("cue_create_playlist_btn")
                            ) {
                                Text("INITIALIZE NEW PLAYLIST", color = Color.Black, fontSize = 10.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(uiState.playlistsList) { playlist ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(6.dp))
                                    .border(1.2.dp, palette.neonAccent.copy(alpha = 0.3f), RoundedCornerShape(6.dp))
                                    .testTag("playlist_card_${playlist.name}"),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF0F0F13)),
                                onClick = { onPlaylistSelected(playlist.id) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = playlist.name.uppercase(),
                                            color = Color.White,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Black,
                                            fontFamily = FontFamily.Monospace
                                        )
                                        Text(
                                            text = "STORAGE MAP PATH // DB_IDX ${playlist.id}",
                                            color = palette.secondaryAccent,
                                            fontSize = 8.sp,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Default.PlayArrow,
                                        contentDescription = "Open Playlist",
                                        tint = palette.neonAccent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Bottom helper tip
                    Text(
                        text = "* Long-press any playlist song inside details to remove it from database link.",
                        color = Color.White.copy(alpha = 0.4f),
                        fontSize = 8.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            // Create Playlist FAB Button
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = palette.neonAccent,
                contentColor = Color.Black,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
                    .testTag("create_playlist_fab")
            ) {
                Icon(imageVector = Icons.Default.Add, contentDescription = "Create Playlist")
            }

        } else {
            // PLAYLIST DETAILS TAB VIEW SCREEN
            val activePlaylist = uiState.playlistsList.find { it.id == uiState.activePlaylistId }
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    IconButton(
                        onClick = onBackToPlaylists,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.Black)
                            .border(1.dp, palette.neonAccent.copy(alpha = 0.3f), RoundedCornerShape(4.dp))
                    ) {
                        Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Back", tint = palette.neonAccent)
                    }

                    Column {
                        Text(
                            text = (activePlaylist?.name ?: "PLAYLIST").uppercase(),
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "DATABASE FILEMAP INDEX ID: ${uiState.activePlaylistId} // LOSSLESS SYNCED",
                            color = palette.secondaryAccent,
                            fontSize = 8.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                if (uiState.playlistSongs.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .border(1.dp, palette.neonAccent.copy(alpha = 0.15f), RoundedCornerShape(4.dp))
                            .background(Color(0xFF0F0F13))
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "PLAYLIST IS EMPTY",
                                color = Color.White.copy(alpha = 0.4f),
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Go to FOLDERS or LIBRARY tabs and tap '+' next to any song to map it here.",
                                color = Color.White.copy(alpha = 0.3f),
                                fontSize = 8.sp,
                                fontFamily = FontFamily.Monospace,
                                lineHeight = 11.sp
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(uiState.playlistSongs) { song ->
                            val isSelected = uiState.currentTrack.id == song.id

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(if (isSelected) palette.neonAccent.copy(alpha = 0.08f) else Color(0xFF0F0F13))
                                    .border(
                                        width = if (isSelected) 1.dp else 0.5.dp,
                                        color = if (isSelected) palette.neonAccent.copy(alpha = 0.8f) else palette.neonAccent.copy(alpha = 0.1f),
                                        shape = RoundedCornerShape(4.dp)
                                    )
                                    .combinedClickable(
                                        onClick = { onPlayTrack(song) },
                                        onLongClick = {
                                            onRemoveTrackFromPlaylist(uiState.activePlaylistId!!, song.id.toLong())
                                            Toast.makeText(context, "Removed track from playlist", Toast.LENGTH_SHORT).show()
                                        }
                                    )
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                    .testTag("playlist_song_row_${song.title}")
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(0.75f)) {
                                        Text(
                                            text = song.title,
                                            color = if (isSelected) palette.neonAccent else Color.White,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = FontFamily.Monospace,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = "${song.artist} // ${song.genre}",
                                            color = Color.White.copy(alpha = 0.5f),
                                            fontSize = 9.sp,
                                            fontFamily = FontFamily.Monospace,
                                            maxLines = 1
                                        )
                                    }

                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .background(palette.secondaryAccent.copy(alpha = 0.1f))
                                                .padding(horizontal = 4.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = song.fileSize,
                                                color = palette.secondaryAccent,
                                                fontSize = 8.sp,
                                                fontFamily = FontFamily.Monospace
                                            )
                                        }

                                        IconButton(
                                            onClick = {
                                                onRemoveTrackFromPlaylist(uiState.activePlaylistId!!, song.id.toLong())
                                                Toast.makeText(context, "Removed track from playlist", Toast.LENGTH_SHORT).show()
                                            },
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = "Remove song",
                                                tint = Color.Red.copy(alpha = 0.6f),
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // CREATE PLAYLIST DIALOG
    if (showCreateDialog) {
        var playlistNameInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = {
                Text(
                    "INITIALIZE CORE PLAYLIST",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Input a unique non-empty alphanumeric label to allocate SQL mapping sectors:",
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace
                    )
                    OutlinedTextField(
                        value = playlistNameInput,
                        onValueChange = { playlistNameInput = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_playlist_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.neonAccent,
                            unfocusedBorderColor = palette.neonAccent.copy(alpha = 0.4f),
                            focusedLabelColor = palette.neonAccent,
                            unfocusedLabelColor = Color.White.copy(alpha = 0.4f),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        placeholder = { Text("e.g. Vintage Rock Mix", color = Color.White.copy(alpha = 0.3f), fontSize = 11.sp) },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (playlistNameInput.isNotBlank()) {
                            onCreatePlaylist(playlistNameInput.trim())
                            showCreateDialog = false
                            Toast.makeText(context, "Playlist initialized", Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.neonAccent),
                    shape = RoundedCornerShape(3.dp),
                    modifier = Modifier.testTag("confirm_create_playlist_btn")
                ) {
                    Text("ALLOCATE", color = Color.Black, fontSize = 10.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text("ABORT", color = Color.White, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                }
            },
            containerColor = Color(0xFF131317),
            shape = RoundedCornerShape(6.dp),
            modifier = Modifier.border(1.5.dp, palette.neonAccent.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
        )
    }
}
