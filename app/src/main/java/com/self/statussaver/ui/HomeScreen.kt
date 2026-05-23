package com.self.statussaver.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items as lazyRowItems
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.documentfile.provider.DocumentFile
import coil.compose.AsyncImage
import coil.decode.VideoFrameDecoder
import coil.request.ImageRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import android.content.ContentValues
import com.self.statussaver.ui.theme.*

// ─── Home Top-Level (no own Scaffold — lives inside MainScreen's Scaffold) ───

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen() {
    val context = LocalContext.current
    val activity = context as? android.app.Activity
    val scope = rememberCoroutineScope()

    var isBusiness by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableIntStateOf(0) } // 0=Images, 1=Videos, 2=Saved
    var selectedFilter by remember { mutableStateOf("All Recent") }

    var currentStatusUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var hasPermission by remember { mutableStateOf(false) }

    val interstitialAdManager = remember { com.self.statussaver.utils.InterstitialAdManager(context) }
    val rewardedAdManager = remember { com.self.statussaver.utils.RewardedInterstitialAdManager(context) }
    LaunchedEffect(Unit) {
        interstitialAdManager.loadAd()
        rewardedAdManager.loadAd()
    }

    fun checkPermissionAndLoad() {
        val persistedUri = getPersistedUriFor(context, isBusiness)
        if (persistedUri != null) {
            hasPermission = true
            currentStatusUris = loadStatuses(context, persistedUri)
        } else {
            hasPermission = false
            currentStatusUris = emptyList()
        }
    }

    LaunchedEffect(isBusiness) { checkPermissionAndLoad() }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        uri?.let {
            contentResolverPersist(context, it)
            checkPermissionAndLoad()
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(BackgroundLight)) {

        // ── Top Bar ──────────────────────────────────────────────
        Column(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        listOf(Color.White, Color(0xFFF0FBF4))
                    )
                )
                .shadow(4.dp)
        ) {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(GreenGradientStart, GreenGradientEnd)
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Status Saver", fontWeight = FontWeight.ExtraBold, color = TextPrimary, fontSize = 17.sp, lineHeight = 18.sp)
                            Text(if (isBusiness) "Business Status" else "Personal Status", fontSize = 11.sp, color = GreenPrimary, fontWeight = FontWeight.SemiBold)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                actions = {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (isBusiness) GreenPrimary else GrayLight,
                        contentColor = if (isBusiness) Color.White else TextSecondary,
                        modifier = Modifier.padding(end = 16.dp).height(34.dp).clickable { isBusiness = !isBusiness },
                        shadowElevation = if (isBusiness) 4.dp else 0.dp
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp)
                        ) {
                            Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                if (isBusiness) "Business" else "Personal",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            )

            // ── Tabs — custom pill indicator ──
            val tabTitles = listOf("📷  Images", "🎬  Videos", "🔖  Saved")
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = Color.Transparent,
                contentColor = GreenPrimary,
                indicator = { tabPositions ->
                    Box(
                        Modifier
                            .tabIndicatorOffset(tabPositions[selectedTab])
                            .padding(horizontal = 16.dp)
                            .fillMaxWidth()
                            .height(3.dp)
                            .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                            .background(Brush.horizontalGradient(listOf(GreenGradientStart, GreenGradientEnd)))
                    )
                },
                divider = { HorizontalDivider(color = DividerColor) }
            ) {
                tabTitles.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = {
                            selectedTab = index
                            selectedFilter = when (index) {
                                0 -> "All Recent"
                                1 -> "All Videos"
                                else -> "All"
                            }
                        },
                        text = {
                            Text(
                                title,
                                fontWeight = if (selectedTab == index) FontWeight.ExtraBold else FontWeight.Normal,
                                color = if (selectedTab == index) GreenPrimary else TextSecondary,
                                fontSize = 13.sp
                            )
                        }
                    )
                }
            }
        }

        // ── Tab Content ──────────────────────────────────────────
        when (selectedTab) {
            2 -> SavedTabContent()
            else -> {
                // Filter chips
                val filters = if (selectedTab == 0)
                    listOf("All Recent", "Last 24h", "Business", "High Quality")
                else
                    listOf("All Videos", "Recent", "Large (>10MB)")

                LazyRow(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp, horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    lazyRowItems(filters) { filter ->
                        FilterChipCustom(filter, filter == selectedFilter) { selectedFilter = filter }
                    }
                }

                if (!hasPermission) {
                    EmptyStateContent(isBusiness = isBusiness) { initialUri -> launcher.launch(initialUri) }
                } else {
                    val filteredUris = when (selectedTab) {
                        0 -> currentStatusUris.filter { it.toString().endsWith(".jpg") || it.toString().endsWith(".jpeg") || it.toString().endsWith(".png") }
                        1 -> currentStatusUris.filter { it.toString().endsWith(".mp4") }
                        else -> emptyList()
                    }

                    if (filteredUris.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(32.dp)) {
                                Icon(
                                    if (selectedTab == 0) Icons.Default.Image else Icons.Default.Videocam,
                                    contentDescription = null,
                                    tint = GreenPrimary.copy(alpha = 0.3f),
                                    modifier = Modifier.size(72.dp)
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    "No ${if (selectedTab == 0) "images" else "videos"} found",
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextPrimary,
                                    fontSize = 18.sp
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    "View some statuses in the messaging app first, then come back.",
                                    textAlign = TextAlign.Center,
                                    color = TextSecondary,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    } else {
                        Box(modifier = Modifier.fillMaxSize()) {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(2),
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 90.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                itemsIndexed(
                                    items = filteredUris,
                                    span = { index, _ ->
                                        if (selectedTab == 1 && index == 0) GridItemSpan(2) else GridItemSpan(1)
                                    }
                                ) { index, uri ->
                                    val isFullWidth = selectedTab == 1 && index == 0
                                    StatusItemCard(uri, isFullWidth) {
                                        // Save directly — interstitial shows in background, no UI blocking
                                        scope.launch {
                                            val success = saveStatus(context, uri)
                                            if (success) {
                                                Toast.makeText(context, "✓ Saved to Gallery!", Toast.LENGTH_SHORT).show()
                                                // Show interstitial after save (non-blocking)
                                                if (activity != null) interstitialAdManager.showAd(activity) {}
                                            } else {
                                                Toast.makeText(context, "Failed to save", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    }
                                }
                            }

                            // Save All Videos FAB — shows Rewarded Interstitial first
                            if (selectedTab == 1 && filteredUris.isNotEmpty()) {
                                ExtendedFloatingActionButton(
                                    onClick = {
                                        if (activity != null) {
                                            rewardedAdManager.showAd(
                                                activity,
                                                onRewarded = {
                                                    // After ad reward — save all
                                                    scope.launch {
                                                        var savedCount = 0
                                                        filteredUris.forEach { uri ->
                                                            if (saveStatus(context, uri)) savedCount++
                                                        }
                                                        Toast.makeText(context, "✓ Saved $savedCount videos!", Toast.LENGTH_SHORT).show()
                                                    }
                                                },
                                                onDismissed = {}
                                            )
                                        } else {
                                            scope.launch {
                                                var savedCount = 0
                                                filteredUris.forEach { uri ->
                                                    if (saveStatus(context, uri)) savedCount++
                                                }
                                                Toast.makeText(context, "✓ Saved $savedCount videos!", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    },
                                    containerColor = GreenPrimary,
                                    contentColor = Color.White,
                                    icon = { Icon(Icons.Default.Download, "Save All") },
                                    text = { Text("Save All Videos", fontWeight = FontWeight.SemiBold) },
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .padding(bottom = 16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ─── Filter Chip ────────────────────────────────────────────────────────────

@Composable
fun FilterChipCustom(text: String, selected: Boolean, onClick: () -> Unit) {
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.04f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "chip_scale"
    )
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (selected) GreenPrimary else GrayLight,
        contentColor = if (selected) Color.White else TextSecondary,
        shadowElevation = if (selected) 4.dp else 0.dp,
        modifier = Modifier
            .scale(scale)
            .clickable(onClick = onClick)
    ) {
        Text(
            text,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )
    }
}

// ─── Media Card ─────────────────────────────────────────────────────────────

@Composable
fun StatusItemCard(uri: Uri, isFullWidth: Boolean, onSave: () -> Unit) {
    val context = LocalContext.current
    val isVideo = uri.toString().endsWith(".mp4")
    var saved by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(if (isFullWidth) 16f / 9f else 3f / 4f)
            .shadow(6.dp, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .background(ShimmerBase)
            .clickable {
                val intent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, if (isVideo) "video/mp4" else "image/jpeg")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                try { context.startActivity(intent) } catch (_: Exception) {}
            }
    ) {
        AsyncImage(
            model = ImageRequest.Builder(context)
                .data(uri)
                .decoderFactory(VideoFrameDecoder.Factory())
                .crossfade(300)
                .build(),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        // Gradient overlay
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.55f)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.75f))
                    )
                )
        )

        // Video play icon
        if (isVideo) {
            Box(
                modifier = Modifier
                    .size(if (isFullWidth) 60.dp else 44.dp)
                    .align(Alignment.Center)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.25f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.White,
                    modifier = Modifier.size(if (isFullWidth) 38.dp else 28.dp))
            }
            Row(
                modifier = Modifier.align(Alignment.BottomStart).padding(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Timer, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                Spacer(modifier = Modifier.width(3.dp))
                Text("Video", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        // Animated download button
        val btnScale by animateFloatAsState(
            targetValue = if (saved) 0.85f else 1f,
            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
            label = "save_btn"
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(10.dp)
                .scale(btnScale)
                .size(36.dp)
                .shadow(6.dp, CircleShape)
                .clip(CircleShape)
                .background(
                    if (saved)
                        Brush.linearGradient(listOf(Color(0xFF4CAF50), Color(0xFF388E3C)))
                    else
                        Brush.linearGradient(listOf(GreenGradientStart, GreenGradientEnd))
                )
                .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) {
                    saved = true
                    onSave()
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                if (saved) Icons.Default.Check else Icons.Default.FileDownload,
                contentDescription = "Save",
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

// ─── Saved Tab ──────────────────────────────────────────────────────────────

@Composable
fun SavedTabContent() {
    val context = LocalContext.current
    var savedUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var selectedFilter by remember { mutableStateOf("All") }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        val uris = mutableListOf<Uri>()
        withContext(Dispatchers.IO) {
            val projection = arrayOf(MediaStore.MediaColumns._ID)
            val selection = "${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ?"
            val selectionArgs = arrayOf("%StatusSaver%")

            context.contentResolver.query(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                projection, selection, selectionArgs,
                "${MediaStore.MediaColumns.DATE_ADDED} DESC"
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
                while (cursor.moveToNext()) {
                    uris.add(android.content.ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, cursor.getLong(idCol)))
                }
            }

            context.contentResolver.query(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                projection, selection, selectionArgs,
                "${MediaStore.MediaColumns.DATE_ADDED} DESC"
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
                while (cursor.moveToNext()) {
                    uris.add(android.content.ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, cursor.getLong(idCol)))
                }
            }
        }
        savedUris = uris
        isLoading = false
    }

    Column(modifier = Modifier.fillMaxSize().background(Color.White)) {
        // ── Header row ──
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Saved Statuses", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                Spacer(modifier = Modifier.height(2.dp))
                Text("Your saved images & videos", fontSize = 12.sp, color = TextSecondary)
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = GreenPrimary.copy(alpha = 0.12f),
                contentColor = GreenPrimary
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.FilterList, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Filter", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // ── Filter chips ──
        Row(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("All", "Photos", "Videos").forEach { chip ->
                FilterChipCustom(chip, selectedFilter == chip) { selectedFilter = chip }
            }
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = DividerColor)

        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = GreenPrimary)
            }
        } else {
            val filtered = when (selectedFilter) {
                "Photos" -> savedUris.filter { it.toString().contains("images") || it.toString().contains("Images") }
                "Videos" -> savedUris.filter { it.toString().contains("video") || it.toString().contains("Video") }
                else -> savedUris
            }

            if (filtered.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(32.dp)) {
                        Icon(Icons.Default.BookmarkBorder, contentDescription = null, tint = GreenPrimary.copy(alpha = 0.3f), modifier = Modifier.size(80.dp))
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("Nothing saved yet", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = TextPrimary)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Tap the download icon on any status to save it here.", textAlign = TextAlign.Center, color = TextSecondary)
                    }
                }
            } else {
                Box(modifier = Modifier.fillMaxSize()) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(items = filtered) { uri -> SavedStatusItemCard(uri) }
                    }

                    // Sort FAB
                    FloatingActionButton(
                        onClick = { },
                        containerColor = GreenPrimary,
                        contentColor = Color.White,
                        modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)
                    ) {
                        Icon(Icons.Default.Sort, contentDescription = "Sort")
                    }
                }
            }
        }
    }
}

@Composable
fun SavedStatusItemCard(uri: Uri) {
    val context = LocalContext.current
    val isVideo = uri.toString().contains("video") || uri.toString().contains("Video")

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(3f / 4f)
            .clip(RoundedCornerShape(14.dp))
            .background(GrayLight)
            .clickable {
                val intent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, if (isVideo) "video/*" else "image/*")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                try { context.startActivity(intent) } catch (_: Exception) {}
            }
    ) {
        AsyncImage(
            model = ImageRequest.Builder(context)
                .data(uri)
                .decoderFactory(VideoFrameDecoder.Factory())
                .crossfade(true)
                .build(),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        // Bottom gradient
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.4f)
                .align(Alignment.BottomCenter)
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.65f))))
        )

        // Meta badge
        Row(
            modifier = Modifier.align(Alignment.BottomStart).padding(9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                if (isVideo) Icons.Default.Videocam else Icons.Default.Image,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(if (isVideo) "0:15" else "1.8 MB", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

// ─── Empty State ──────────────────────────────────────────────────────────

@Composable
fun EmptyStateContent(isBusiness: Boolean, onDetectClicked: (Uri?) -> Unit) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(32.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(110.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(GreenGradientStart.copy(alpha = 0.25f), GreenGradientEnd.copy(alpha = 0.08f))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(60.dp), tint = GreenPrimary)
            }
            Spacer(modifier = Modifier.height(24.dp))
            Text("One-Time Setup", fontWeight = FontWeight.ExtraBold, fontSize = 22.sp, color = TextPrimary)
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Grant access to the ${if (isBusiness) "Business" else "Personal"} status directory.\n\nUsually, the folder opens automatically. Just tap \"Use this folder\" at the bottom.\n\nIf it doesn't open, manually navigate to:\nAndroid → media → com.wa${if (isBusiness) ".w4b" else ""} → WA${if (isBusiness) " Business" else ""} → Media → .Statuses",
                textAlign = TextAlign.Center,
                color = TextSecondary,
                lineHeight = 23.sp,
                fontSize = 14.sp
            )
            Spacer(modifier = Modifier.height(32.dp))
            Button(
                onClick = { onDetectClicked(com.self.statussaver.utils.StorageUtils.getInitialUri(isBusiness)) },
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = GreenPrimary),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 6.dp)
            ) {
                Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Grant Folder Access", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

// ─── Utility Functions ────────────────────────────────────────────────────

fun getPersistedUriFor(context: Context, isBusiness: Boolean): Uri? {
    return context.contentResolver.persistedUriPermissions.firstOrNull {
        val s = it.uri.toString()
        if (isBusiness) s.contains("com.whatsapp.w4b") else (s.contains("com.whatsapp") && !s.contains("w4b"))
    }?.uri
}

fun contentResolverPersist(context: Context, uri: Uri) {
    context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
}

fun loadStatuses(context: Context, uri: Uri): List<Uri> {
    return DocumentFile.fromTreeUri(context, uri)
        ?.listFiles()
        ?.filter { it.isFile && (it.name?.endsWith(".jpg") == true || it.name?.endsWith(".jpeg") == true || it.name?.endsWith(".png") == true || it.name?.endsWith(".mp4") == true) }
        ?.map { it.uri }
        ?: emptyList()
}

suspend fun saveStatus(context: Context, uri: Uri): Boolean = withContext(Dispatchers.IO) {
    try {
        val isVideo = uri.toString().endsWith(".mp4")
        val mimeType = if (isVideo) "video/mp4" else "image/jpeg"
        val ext = if (isVideo) ".mp4" else ".jpg"
        val fileName = "Status_${System.currentTimeMillis()}$ext"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            // Android 10+ — use MediaStore (no WRITE permission needed)
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                put(MediaStore.MediaColumns.RELATIVE_PATH,
                    if (isVideo) "Movies/StatusSaver" else "Pictures/StatusSaver")
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val collection = if (isVideo)
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            else
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI

            val destUri = context.contentResolver.insert(collection, values)
                ?: return@withContext false

            context.contentResolver.openInputStream(uri)?.use { input ->
                context.contentResolver.openOutputStream(destUri)?.use { output ->
                    input.copyTo(output)
                }
            }

            // Mark as complete
            values.clear()
            values.put(MediaStore.MediaColumns.IS_PENDING, 0)
            context.contentResolver.update(destUri, values, null, null)
            true

        } else {
            // Android 9 and below — write to direct file path
            val dir = if (isVideo) {
                java.io.File(
                    android.os.Environment.getExternalStoragePublicDirectory(
                        android.os.Environment.DIRECTORY_MOVIES), "StatusSaver")
            } else {
                java.io.File(
                    android.os.Environment.getExternalStoragePublicDirectory(
                        android.os.Environment.DIRECTORY_PICTURES), "StatusSaver")
            }

            if (!dir.exists()) dir.mkdirs()
            if (!dir.exists()) return@withContext false

            val destFile = java.io.File(dir, fileName)
            context.contentResolver.openInputStream(uri)?.use { input ->
                destFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }

            // Notify MediaStore to index the new file
            android.media.MediaScannerConnection.scanFile(
                context, arrayOf(destFile.absolutePath), arrayOf(mimeType), null
            )
            destFile.exists()
        }
    } catch (e: Exception) {
        e.printStackTrace()
        false
    }
}
