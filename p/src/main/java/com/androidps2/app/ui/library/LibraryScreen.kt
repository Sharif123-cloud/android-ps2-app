package com.androidps2.app.ui.library

import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.androidps2.app.data.SettingsRepository
import com.androidps2.app.library.CoverArtRepository
import com.androidps2.app.library.GameEntry
import com.androidps2.app.library.GameScanner
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    repo: SettingsRepository,
    onOpenSettings: () -> Unit,
    onLaunch: (String, String) -> Unit
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var games by remember { mutableStateOf<List<GameEntry>>(emptyList()) }
    val folder by repo.gameDir.collectAsState(initial = null)

    LaunchedEffect(folder) {
        folder?.let {
            games = GameScanner.scan(ctx, Uri.parse(it))
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("ANDROID PS2 APP") },
                actions = {
                    IconButton(onClick = {
                        scope.launch {
                            folder?.let {
                                games = GameScanner.scan(ctx, Uri.parse(it))
                            }
                        }
                    }) {
                        Icon(Icons.Default.Refresh, contentDescription = null)
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Default.Settings, contentDescription = null)
                    }
                }
            )
        }
    ) { padding ->
        if (games.isEmpty()) {
            Box(
                Modifier.padding(padding).fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    if (folder == null) "No game folder set"
                    else "No games found in folder"
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(160.dp),
                modifier = Modifier.padding(padding)
            ) {
                items(games) { g ->
                    GameCard(g) {
                        onLaunch(g.serial ?: "unknown", g.uri.toString())
                    }
                }
            }
        }
    }
}

@Composable
private fun GameCard(g: GameEntry, onClick: () -> Unit) {
    val ctx = LocalContext.current
    var bmp by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    LaunchedEffect(g.serial) {
        bmp = CoverArtRepository.load(ctx, g.serial)
    }
    Card(Modifier.padding(6.dp).clickable(onClick = onClick)) {
        Column {
            if (bmp != null) {
                Image(
                    bmp!!.asImageBitmap(),
                    contentDescription = null,
                    modifier = Modifier.fillMaxWidth().aspectRatio(0.7f),
                    contentScale = ContentScale.Crop
                )
            } else {
                Box(
                    Modifier.fillMaxWidth().aspectRatio(0.7f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(g.serial ?: g.format)
                }
            }
            Text(g.name, maxLines = 2, modifier = Modifier.padding(8.dp))
        }
    }
}
