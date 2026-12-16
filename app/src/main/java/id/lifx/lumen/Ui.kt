package id.lifx.lumen

import android.Manifest
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.unit.toOffset
import androidx.compose.ui.unit.toSize
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import kotlinx.coroutines.flow.collectLatest
import android.graphics.Typeface
import androidx.compose.foundation.Image
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import android.app.Activity
import android.app.RecoverableSecurityException
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.result.IntentSenderRequest
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Check
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import kotlinx.coroutines.launch
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.decode.VideoFrameDecoder
import coil.request.ImageRequest
import android.view.LayoutInflater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

// ---------- Tema & kaca ----------

val Accents = listOf(
    Color(0xFF7AA2FF), Color(0xFFFF7AB6), Color(0xFF5EEAD4), Color(0xFFFFB86B), Color(0xFFB794F6),
)

val FontTitle = FontFamily(Typeface.create("sans-serif-medium", Typeface.NORMAL))
val FontLight = FontFamily(Typeface.create("sans-serif-light", Typeface.NORMAL))

fun Prefs.accentColor() = Accents[accent.coerceIn(0, Accents.lastIndex)]
fun Prefs.fg() = if (theme == 1) Color(0xFF10131A) else Color.White
fun Prefs.bgColor() = when (theme) { 1 -> Color(0xFFEDF0F6); 2 -> Color.Black; else -> Color(0xFF0B0D12) }

@Composable
fun rememberLoader(): ImageLoader {
    val ctx = LocalContext.current
    return remember { ImageLoader.Builder(ctx).components { add(VideoFrameDecoder.Factory()) }.build() }
}

/**
 * Panel "liquid glass". Jika ada [LocalBackdrop] (Android 12+): latar di belakangnya diburamkan dan
 * diperbesar sedikit seperti lensa air. [strength] mengatur seberapa banyak warna putih/kilau
 * (menu memakai nilai lebih kecil supaya tidak terlalu putih).
 */
@Composable
fun Glass(p: Prefs, modifier: Modifier = Modifier, radius: Dp = p.corner.dp, strength: Float = 1f, content: @Composable BoxScope.() -> Unit) {
    val light = p.theme == 1
    val r = p.realismEff * strength
    val ac = p.accentColor()
    val shape = RoundedCornerShape(radius)
    val bd = LocalBackdrop.current
    val real = bd != null && p.blurOn
    var pos by remember { mutableStateOf(Offset.Zero) }
    val a = (if (light) p.glass + 0.3f else p.glass) * (0.5f + 0.5f * strength)
    val tintA = if (real) a * 0.6f else a
    val tint = Brush.linearGradient(listOf(Color.White.copy(alpha = (tintA + 0.03f).coerceAtMost(0.9f)), Color.White.copy(alpha = tintA * 0.45f)))
    Box(
        modifier
            .shadow(if (light) 10.dp else 0.dp, shape, clip = false, ambientColor = Color(0x22000000), spotColor = Color(0x22000000))
            .onGloballyPositioned { pos = it.positionInRoot() }
            .clip(shape)
            .then(if (real) Modifier else Modifier.background(tint))
            .drawWithCache {
                val w = size.width
                val h = size.height
                val rad = radius.toPx().coerceAtMost(minOf(w, h) / 2f)
                val inset = 5.dp.toPx()
                val hw = 0.75f.dp.toPx()
                val rim = Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.055f * r), Color.White.copy(alpha = 0.02f * r)),
                    start = Offset.Zero, end = Offset(w, h),
                )
                val gloss = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.18f * r), Color.White.copy(alpha = 0.015f * r)),
                    startY = inset, endY = h * 0.5f,
                )
                val c = Offset(w * 0.2f, h * 0.18f)
                val br = minOf(w, h) * 0.9f
                val spec = Brush.radialGradient(listOf(Color.White.copy(alpha = 0.20f * r), Color.Transparent), center = c, radius = br)
                val caustic = Brush.verticalGradient(
                    listOf(Color.Transparent, ac.copy(alpha = 0.12f * r), Color.White.copy(alpha = 0.08f * r)),
                    startY = h * 0.6f, endY = h,
                )
                val depth = Brush.linearGradient(
                    listOf(Color.Transparent, Color.Black.copy(alpha = 0.10f * r)),
                    start = Offset(w * 0.4f, h * 0.4f), end = Offset(w, h),
                )
                val hair = Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.20f * r), Color.White.copy(alpha = 0.02f), Color.White.copy(alpha = 0.10f * r)),
                    start = Offset.Zero, end = Offset(w, h),
                )
                onDrawWithContent {
                    drawContent()
                    if (r > 0.02f) {
                        floatArrayOf(14f, 10f, 6.5f, 3f).forEach { wd ->
                            val sw = wd.dp.toPx()
                            drawRoundRect(
                                rim, topLeft = Offset(sw / 2, sw / 2), size = Size(w - sw, h - sw),
                                cornerRadius = CornerRadius((rad - sw / 2).coerceAtLeast(0f)), style = Stroke(sw),
                            )
                        }
                        drawRoundRect(
                            gloss, topLeft = Offset(inset, inset), size = Size(w - inset * 2, h * 0.45f),
                            cornerRadius = CornerRadius((rad - inset).coerceAtLeast(0f)),
                        )
                        drawCircle(spec, radius = br, center = c)
                        drawRect(caustic)
                        drawRect(depth)
                        drawRoundRect(
                            hair, topLeft = Offset(hw / 2, hw / 2), size = Size(w - hw, h - hw),
                            cornerRadius = CornerRadius((rad - hw / 2).coerceAtLeast(0f)), style = Stroke(hw),
                        )
                    }
                }
            },
    ) {
        if (real && bd != null) {
            Box(
                Modifier.matchParentSize()
                    .graphicsLayer {
                        val blurPx = (8f + 14f * r).dp.toPx()
                        renderEffect = BlurEffect(blurPx, blurPx, TileMode.Clamp)
                    }
                    .drawBehind {
                        bd.version()
                        scale(1.04f + 0.05f * r, Offset(size.width / 2f, size.height / 2f)) {
                            translate(bd.origin.x - pos.x, bd.origin.y - pos.y) { drawLayer(bd.layer) }
                        }
                    },
            )
            Box(Modifier.matchParentSize().background(tint))
        }
        content()
    }
}

/** Latar dengan cahaya warna aksen supaya kaca terlihat "hidup". */
@Composable
fun Ambient(p: Prefs, content: @Composable BoxScope.() -> Unit) {
    val ac = p.accentColor()
    Box(Modifier.fillMaxSize().background(p.bgColor())) {
        // latar digambar di layer sendiri supaya tidak ikut digambar ulang tiap grid digulir
        Box(
            Modifier.fillMaxSize().graphicsLayer { }.drawBehind {
                if (p.theme != 2) {
                    val c1 = Offset(size.width * 0.15f, size.height * 0.08f)
                    val c2 = Offset(size.width * 0.95f, size.height * 0.75f)
                    drawCircle(Brush.radialGradient(listOf(ac.copy(alpha = 0.35f), Color.Transparent), center = c1, radius = size.width * 0.8f), radius = size.width * 0.8f, center = c1)
                    drawCircle(Brush.radialGradient(listOf(ac.copy(alpha = 0.22f), Color.Transparent), center = c2, radius = size.width * 0.7f), radius = size.width * 0.7f, center = c2)
                }
            },
        )
        content()
    }
}

@Composable
fun Chip(p: Prefs, modifier: Modifier, content: @Composable RowScope.() -> Unit) {
    Row(
        modifier.clip(RoundedCornerShape(50)).background(Color.Black.copy(alpha = 0.38f)).padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

@Composable
fun LiveBadge(p: Prefs, modifier: Modifier = Modifier) {
    Chip(p, modifier) {
        Canvas(Modifier.size(12.dp)) {
            drawCircle(Color.White, radius = size.minDimension * 0.18f)
            drawCircle(Color.White, radius = size.minDimension * 0.46f, style = androidx.compose.ui.graphics.drawscope.Stroke(1.6f))
        }
        Spacer(Modifier.width(4.dp))
        Text("LIVE", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
    }
}

fun fmt(ms: Long): String { val s = ms / 1000; return "%d:%02d".format(s / 60, s % 60) }

// ---------- Aplikasi utama ----------

val PERMS: Array<String> = when {
    Build.VERSION.SDK_INT >= 33 -> arrayOf(Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VIDEO)
    Build.VERSION.SDK_INT >= 29 -> arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
    else -> arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.WRITE_EXTERNAL_STORAGE)
}

fun hasPerm(ctx: Context) = PERMS.all { ContextCompat.checkSelfPermission(ctx, it) == PackageManager.PERMISSION_GRANTED }

data class ViewerReq(val list: List<Media>, val index: Int, val origin: Rect?, val grid: LazyGridState?)

/** Posisi thumbnail (di layar) berdasarkan kunci item grid. */
fun gridRect(state: LazyGridState, root: Offset, key: Any): Rect? {
    val info = state.layoutInfo.visibleItemsInfo.firstOrNull { it.key == key } ?: return null
    return Rect(root + info.offset.toOffset(), info.size.toSize())
}

@Composable
fun LumenApp(lib: Library, p: Prefs, pickType: String?, onPick: ((Uri) -> Unit)?, loader: ImageLoader) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var granted by remember { mutableStateOf(hasPerm(ctx)) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { granted = hasPerm(ctx) }
    LaunchedEffect(granted) { if (granted) lib.load() }
    LaunchedEffect(Unit) { if (!granted) launcher.launch(PERMS) }

    var tab by remember { mutableIntStateOf(0) }
    var album by remember { mutableStateOf<String?>(null) }
    var viewer by remember { mutableStateOf<ViewerReq?>(null) }
    var viewId by remember { mutableStateOf<Long?>(null) }   // foto yang sedang dibuka di layar penuh; selnya di grid dikosongkan
    var filter by remember { mutableIntStateOf(0) }
    var selected by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var confirmDelete by remember { mutableStateOf(false) }
    val navVisible = remember { mutableStateOf(true) }
    val gridRoot = remember { mutableStateOf(Offset.Zero) }
    val selecting = selected.isNotEmpty()

    val all = remember(lib.items, pickType) {
        lib.items.filter {
            when {
                pickType?.contains("image") == true -> !it.isVideo
                pickType?.contains("video") == true -> it.isVideo
                else -> true
            }
        }
    }
    val shown = remember(all, filter, p.favs, lib.motion.size) {
        when (filter) {
            1 -> all.filter { it.pair != null || lib.motion[it.id] == true }
            2 -> all.filter { it.isVideo }
            3 -> all.filter { p.isFav(it.id) }
            else -> all
        }
    }
    LaunchedEffect(filter) { if (filter == 1) lib.detectAll() }
    LaunchedEffect(tab) { navVisible.value = true; selected = emptySet() }

    // Nav bar sembunyi saat menggulir ke bawah, muncul lagi saat menggulir ke atas
    val nav = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y < -12f) navVisible.value = false else if (available.y > 12f) navVisible.value = true
                return Offset.Zero
            }
        }
    }

    BackHandler(enabled = album != null && tab == 1) { album = null }
    BackHandler(enabled = selecting) { selected = emptySet() }

    val photoState = rememberLazyGridState()
    val albumState = rememberLazyGridState()
    val albumsListState = rememberLazyGridState()
    val settingsScroll = rememberScrollState()
    val bd = rememberBackdrop {
        tab * 31 +
            photoState.firstVisibleItemIndex * 7919 + photoState.firstVisibleItemScrollOffset +
            albumState.firstVisibleItemIndex * 104729 + albumState.firstVisibleItemScrollOffset +
            albumsListState.firstVisibleItemIndex * 1299709 + albumsListState.firstVisibleItemScrollOffset +
            settingsScroll.value
    }

    fun toggle(m: Media) {
        if (onPick == null) selected = if (m.id in selected) selected - m.id else selected + m.id
    }
    val open: (List<Media>, Int, Rect?, LazyGridState?) -> Unit = { list, i, rect, g ->
        if (onPick != null) onPick(list[i].uri) else { viewer = ViewerReq(list, i, rect, g); viewId = list[i].id }
    }

    val delLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { r ->
        if (r.resultCode == Activity.RESULT_OK) {
            selected = emptySet()
            scope.launch { lib.load() }
        }
    }
    fun deleteSelected() {
        val uris = lib.items.filter { it.id in selected }.flatMap { listOfNotNull(it.uri, it.pair) }
        if (uris.isEmpty()) return
        try {
            if (Build.VERSION.SDK_INT >= 30) {
                delLauncher.launch(IntentSenderRequest.Builder(MediaStore.createDeleteRequest(ctx.contentResolver, uris).intentSender).build())
            } else {
                var fail = 0
                uris.forEach { try { ctx.contentResolver.delete(it, null, null) } catch (e: Exception) { fail++ } }
                if (fail > 0) Toast.makeText(ctx, "Sebagian gagal dihapus", Toast.LENGTH_SHORT).show()
                selected = emptySet()
                scope.launch { lib.load() }
            }
        } catch (e: Exception) {
            Toast.makeText(ctx, "Gagal menghapus", Toast.LENGTH_SHORT).show()
        }
    }

    Ambient(p) {
        Box(Modifier.fillMaxSize().nestedScroll(nav).recordBackdrop(bd, p.blurOn)) {
            when {
                !granted -> Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                    Glass(p, Modifier.fillMaxWidth().clickable { launcher.launch(PERMS) }) {
                        Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Izinkan akses foto & video", color = p.fg(), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(6.dp))
                            Text("Ketuk untuk memberi izin", color = p.fg().copy(alpha = 0.7f), fontSize = 14.sp)
                        }
                    }
                }
                tab == 0 -> Grid(
                    shown, p, "Foto", lib.loading, loader, lib, photoState, viewer != null, selected,
                    filterBar = { FilterBar(p, filter) { filter = it } },
                    emptyText = when (filter) { 1 -> "Belum ada foto Live"; 2 -> "Belum ada video"; 3 -> "Belum ada favorit"; else -> null },
                    onRoot = { gridRoot.value = it }, onToggle = { toggle(it) },
                    onOpen = { i, r -> open(shown, i, r, photoState) },
                    hiddenId = viewId.takeIf { viewer != null },
                )
                tab == 1 && album != null -> {
                    val list = all.filter { it.album == album }
                    Grid(
                        list, p, album ?: "", false, loader, lib, albumState, viewer != null, selected,
                        filterBar = null, emptyText = null,
                        onRoot = { gridRoot.value = it }, onToggle = { toggle(it) },
                        onOpen = { i, r -> open(list, i, r, albumState) },
                        hiddenId = viewId.takeIf { viewer != null },
                    )
                }
                tab == 1 -> Albums(all, p, loader, albumsListState) { album = it }
                else -> SettingsScreen(p, settingsScroll)
            }
        }
        CompositionLocalProvider(LocalBackdrop provides bd) {
            if (selecting) {
                SelectionBar(
                    p, selected.size,
                    onShare = { shareMany(ctx, lib.items.filter { it.id in selected }) },
                    onDelete = { if (Build.VERSION.SDK_INT >= 30) deleteSelected() else confirmDelete = true },
                    onClear = { selected = emptySet() },
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            } else {
                NavBar(p, tab, { tab = it; album = null }, navVisible.value, Modifier.align(Alignment.BottomCenter))
            }
        }
        viewer?.let { v ->
            Viewer(
                v.list, v.index, p, loader,
                origin = v.origin,
                originFor = { m -> v.grid?.let { g -> gridRect(g, gridRoot.value, m.id) } },
                onChanged = { scope.launch { lib.load() } },
                onPage = { viewId = it.id },
                onClose = { viewer = null; viewId = null },
            )
        }
        if (confirmDelete) {
            ConfirmDialog(p, "Hapus ${selected.size} item?", "Hapus", onCancel = { confirmDelete = false }, onOk = { confirmDelete = false; deleteSelected() })
        }
    }
}

@Composable
fun ConfirmDialog(p: Prefs, text: String, okLabel: String, onCancel: () -> Unit, onOk: () -> Unit) {
    Box(
        Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f)).pointerInput(Unit) { detectTapGestures { onCancel() } },
        contentAlignment = Alignment.Center,
    ) {
        Glass(p, Modifier.padding(32.dp), radius = 28.dp) {
            Column(Modifier.background(Color.Black.copy(alpha = 0.3f)).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(text, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Pill("Batal", false, p.accentColor(), onCancel)
                    Pill(okLabel, true, p.accentColor(), onOk)
                }
            }
        }
    }
}

@Composable
fun NavBar(p: Prefs, tab: Int, onTab: (Int) -> Unit, visible: Boolean, modifier: Modifier) {
    val fg = p.fg()
    val ac = p.accentColor()
    val hide by animateFloatAsState(if (visible) 0f else 1f, spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMediumLow), label = "nav")
    val entries = listOf("Foto" to Icons.Rounded.PhotoLibrary, "Album" to Icons.Rounded.Folder, "Setelan" to Icons.Rounded.Tune)
    Glass(
        p,
        modifier.graphicsLayer { translationY = hide * (size.height + 72.dp.toPx()); alpha = 1f - 0.7f * hide }
            .navigationBarsPadding().padding(bottom = 12.dp),
        radius = 32.dp, strength = 0.65f,
    ) {
        Row(Modifier.waveTouch().padding(6.dp)) {
            entries.forEachIndexed { i, (label, icon) ->
                val sel = i == tab
                Row(
                    Modifier.jellyPress(0.88f)
                        .animateContentSize(spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessLow))
                        .clip(RoundedCornerShape(26.dp))
                        .background(if (sel) ac.copy(alpha = 0.26f) else Color.Transparent)
                        .clickable { onTab(i) }
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(icon, label, tint = if (sel) ac else fg.copy(alpha = 0.7f))
                    if (sel) {
                        Spacer(Modifier.width(6.dp))
                        Text(label, color = fg, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun SelectionBar(p: Prefs, count: Int, onShare: () -> Unit, onDelete: () -> Unit, onClear: () -> Unit, modifier: Modifier) {
    val fg = p.fg()
    Glass(p, modifier.navigationBarsPadding().padding(bottom = 12.dp), radius = 32.dp, strength = 0.65f) {
        Row(Modifier.waveTouch().padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            ActionBtn(Icons.Rounded.Close, "", fg) { onClear() }
            Text("$count dipilih", color = fg, fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.padding(horizontal = 6.dp))
            ActionBtn(Icons.Rounded.Share, "Bagikan", fg) { onShare() }
            ActionBtn(Icons.Rounded.Delete, "Hapus", fg) { onDelete() }
        }
    }
}

@Composable
fun FilterBar(p: Prefs, filter: Int, onFilter: (Int) -> Unit) {
    val fg = p.fg()
    val ac = p.accentColor()
    Row(
        Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        listOf("Semua", "Live", "Video", "Favorit").forEachIndexed { i, t ->
            val sel = filter == i
            Box(
                Modifier.jellyPress(0.9f).clip(RoundedCornerShape(50))
                    .background(if (sel) ac.copy(alpha = 0.30f) else fg.copy(alpha = 0.08f))
                    .clickable { onFilter(i) }.padding(horizontal = 16.dp, vertical = 7.dp),
            ) {
                Text(t, color = if (sel) fg else fg.copy(alpha = 0.75f), fontSize = 13.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium)
            }
        }
    }
}

// ---------- Grid foto & album ----------

sealed class GridEntry {
    data class Header(val label: String) : GridEntry()
    data class Photo(val m: Media, val idx: Int) : GridEntry()
}

fun dayLabel(ms: Long): String {
    val d = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).toLocalDate()
    val today = LocalDate.now()
    val diff = ChronoUnit.DAYS.between(d, today)
    val loc = Locale("id", "ID")
    return when {
        diff == 0L -> "Hari ini"
        diff == 1L -> "Kemarin"
        d.year == today.year -> d.format(DateTimeFormatter.ofPattern("d MMMM", loc))
        else -> d.format(DateTimeFormatter.ofPattern("d MMMM yyyy", loc))
    }
}

fun buildEntries(items: List<Media>): List<GridEntry> {
    val out = ArrayList<GridEntry>(items.size + 32)
    var last = ""
    items.forEachIndexed { i, m ->
        val label = dayLabel(m.date)
        if (label != last) { out += GridEntry.Header(label); last = label }
        out += GridEntry.Photo(m, i)
    }
    return out
}

@Composable
fun Grid(
    items: List<Media>, p: Prefs, title: String, loading: Boolean, loader: ImageLoader, lib: Library,
    gridState: LazyGridState, paused: Boolean, selected: Set<Long>,
    filterBar: (@Composable () -> Unit)?, emptyText: String?,
    onRoot: (Offset) -> Unit, onToggle: (Media) -> Unit, onOpen: (Int, Rect?) -> Unit,
    hiddenId: Long? = null,
) {
    val motion = lib.motion
    val entries = remember(items) { buildEntries(items) }
    var root by remember { mutableStateOf(Offset.Zero) }

    // Foto yang dibuka di layar penuh: selnya dikosongkan (tidak ada foto ganda), grid ikut bergulir ke foto
    // yang sedang dilihat supaya saat ditutup foto kembali ke tempatnya, dan sel di sekitarnya terguncang seperti gummy.
    val shock = remember { Animatable(0f) }          // waktu gelombang (detik)
    var shockSign by remember { mutableStateOf(1f) }  // +1 tertarik ke tengah dulu (dibuka), -1 terdorong dulu (ditutup)
    var shockC by remember { mutableStateOf(Offset.Zero) }
    var prevHidden by remember { mutableStateOf<Long?>(null) }
    val bottomPad = LocalDensity.current.density * 120f
    LaunchedEffect(hiddenId) {
        val wasHidden = prevHidden
        prevHidden = hiddenId
        val id = hiddenId ?: wasHidden ?: return@LaunchedEffect
        fun infoOf() = gridState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == id }
        if (hiddenId != null && wasHidden != null) {
            val vh = gridState.layoutInfo.viewportSize.height
            val i = infoOf()
            val inView = i != null && i.offset.y >= 0 && i.offset.y + i.size.height <= vh - bottomPad
            if (!inView) {
                val idx = entries.indexOfFirst { it is GridEntry.Photo && it.m.id == id }
                if (idx >= 0) gridState.animateScrollToItem(idx, -vh / 3)
            }
        }
        val info = infoOf() ?: return@LaunchedEffect
        shockC = Offset(info.offset.x + info.size.width / 2f, info.offset.y + info.size.height / 2f)
        // gelombang merambat dari tengah ke luar: mulai dari nol (halus), membal beberapa kali, lalu mereda
        shockSign = if (hiddenId != null) 1f else -1f
        shock.snapTo(0f)
        shock.animateTo(1.8f, tween(1800, easing = LinearEasing))
    }

    // Cek Motion Photo hanya untuk foto yang sedang terlihat
    LaunchedEffect(entries, gridState) {
        snapshotFlow { gridState.layoutInfo.visibleItemsInfo.map { it.index } }.collectLatest { idxs ->
            idxs.forEach { i -> (entries.getOrNull(i) as? GridEntry.Photo)?.let { lib.detect(it.m) } }
        }
    }
    // Putar otomatis di thumbnail: hanya jika saklar aktif, maks. 3, berhenti saat digulir
    val playing by remember(entries, paused) {
        derivedStateOf {
            if (paused || !p.autoThumbOn || gridState.isScrollInProgress) emptySet<Long>()
            else gridState.layoutInfo.visibleItemsInfo.mapNotNull { info ->
                (entries.getOrNull(info.index) as? GridEntry.Photo)?.m
                    ?.takeIf { it.isVideo || it.pair != null || motion[it.id] == true }?.id
            }.take(3).toSet()
        }
    }
    val selecting = selected.isNotEmpty()

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Text(title, color = p.fg(), fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(20.dp, 16.dp, 20.dp, 6.dp))
        filterBar?.invoke()
        if (items.isEmpty()) {
            Text(if (loading) "Memuat…" else emptyText ?: "Belum ada foto atau video", color = p.fg().copy(alpha = 0.6f), modifier = Modifier.padding(20.dp))
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(p.cols),
            state = gridState,
            modifier = Modifier.onGloballyPositioned { root = it.positionInRoot(); onRoot(root) },
            contentPadding = PaddingValues(start = 6.dp, end = 6.dp, bottom = 120.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            items(
                entries,
                key = { e -> when (e) { is GridEntry.Header -> "h_" + e.label; is GridEntry.Photo -> e.m.id } },
                span = { e -> GridItemSpan(if (e is GridEntry.Header) maxLineSpan else 1) },
            ) { e ->
                when (e) {
                    is GridEntry.Header -> Text(
                        e.label, color = p.fg(), fontFamily = FontTitle, fontSize = 15.sp,
                        modifier = Modifier.padding(start = 10.dp, top = 16.dp, bottom = 6.dp),
                    )
                    is GridEntry.Photo -> {
                        val m = e.m
                        Cell(
                            m, p, loader, m.pair != null || motion[m.id] == true, m.id in playing,
                            selecting, m.id in selected, p.isFav(m.id),
                            modifier = Modifier.graphicsLayer {
                                val tm = shock.value
                                if (tm > 0f && tm < 1.8f) {
                                    val me = gridState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == m.id }
                                    if (me != null) {
                                        val w = me.size.width.toFloat()
                                        val dx = shockC.x - (me.offset.x + w / 2f)
                                        val dy = shockC.y - (me.offset.y + me.size.height / 2f)
                                        val dist = kotlin.math.hypot(dx, dy)
                                        val tt = tm - dist / (w * 3.5f)   // makin jauh, makin telat kena
                                        if (dist > 1f && tt > 0f) {
                                            val r = (tt / 0.12f).coerceIn(0f, 1f)
                                            val ramp = r * r * (3f - 2f * r)
                                            val wave = kotlin.math.sin(2f * Math.PI.toFloat() * 1.6f * tt) * kotlin.math.exp(-2.8f * tt) * ramp
                                            val fall = kotlin.math.exp(-dist / (w * 2.2f))
                                            val mv = shockSign * wave * w * 0.5f * fall
                                            translationX = dx / dist * mv
                                            translationY = dy / dist * mv
                                            val sc = 1f - 0.05f * abs(wave) * fall
                                            scaleX = sc; scaleY = sc
                                        }
                                    }
                                }
                                alpha = if (m.id == hiddenId) 0f else 1f
                            },
                            onTap = {
                                if (selecting) onToggle(m) else onOpen(e.idx, gridRect(gridState, root, m.id))
                            },
                            onLong = { onToggle(m) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun Cell(
    m: Media, p: Prefs, loader: ImageLoader, live: Boolean, autoplay: Boolean,
    selecting: Boolean, selected: Boolean, fav: Boolean, onTap: () -> Unit, onLong: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ctx = LocalContext.current
    val shape = RoundedCornerShape((p.corner / 2.5f).dp)
    val ac = p.accentColor()
    val sel by animateFloatAsState(if (selected) 1f else 0f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMediumLow), label = "sel")
    val tapNow by rememberUpdatedState(onTap)
    val longNow by rememberUpdatedState(onLong)
    Box(
        modifier.aspectRatio(1f)
            .graphicsLayer { val k = 1f - 0.12f * sel; scaleX = k; scaleY = k }
            .jellyPress(0.7f, dip = 0.6f, bounce = 0.2f)
            .clip(shape)
            .background(Color(0x22808080))
            .pointerInput(Unit) { detectTapGestures(onTap = { tapNow() }, onLongPress = { longNow() }) },
    ) {
        AsyncImage(
            model = remember(m.uri) { ImageRequest.Builder(ctx).data(m.uri).size(360).build() },
            imageLoader = loader, contentDescription = null,
            contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize(),
        )
        if (autoplay) ThumbPlayer(m)
        if (m.isVideo) {
            Chip(p, Modifier.align(Alignment.BottomStart).padding(6.dp)) {
                Icon(Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(12.dp))
                Spacer(Modifier.width(2.dp))
                Text(fmt(m.duration), color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
        } else if (live) {
            LiveBadge(p, Modifier.align(Alignment.TopStart).padding(6.dp))
        }
        if (fav && !selecting) {
            Icon(Icons.Rounded.Favorite, null, tint = Color.White, modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp).size(14.dp))
        }
        if (selected) Box(Modifier.fillMaxSize().border(3.dp, ac, shape))
        if (selecting) {
            Box(
                Modifier.align(Alignment.TopEnd).padding(6.dp).size(22.dp).clip(CircleShape)
                    .background(if (selected) ac else Color.Black.copy(alpha = 0.25f))
                    .border(1.5.dp, Color.White, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                if (selected) Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(14.dp))
            }
        }
    }
}

/** Pemutar mini di thumbnail: tanpa suara, berulang, mengisi kotak. */
@Composable
fun ThumbPlayer(m: Media) {
    val ctx = LocalContext.current
    val src by produceState<Uri?>(if (m.isVideo) m.uri else m.pair, m) {
        if (value == null) {
            value = withContext(Dispatchers.IO) { extractMotion(ctx, m.uri) }?.let { Uri.fromFile(it) }
        }
    }
    src?.let { VideoView(it, controller = false, muted = true, loop = true, zoom = true, modifier = Modifier.fillMaxSize()) }
}

@Composable
fun Albums(all: List<Media>, p: Prefs, loader: ImageLoader, gridState: LazyGridState, onOpen: (String) -> Unit) {
    val ctx = LocalContext.current
    val albums = remember(all) { all.groupBy { it.album }.entries.sortedByDescending { it.value.size } }
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Text("Album", color = p.fg(), fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(20.dp, 16.dp, 20.dp, 8.dp))
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            state = gridState,
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 120.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Pola: lebar (landscape), kotak, kotak, lebar, kotak, kotak, ...
            itemsIndexed(albums, key = { _, e -> e.key }, span = { i, _ -> GridItemSpan(if (i % 3 == 0) 2 else 1) }) { i, e ->
                val wide = i % 3 == 0
                Box(
                    Modifier.fillMaxWidth().aspectRatio(if (wide) 1.9f else 1f).jellyPress(0.95f)
                        .clip(RoundedCornerShape(p.corner.dp)).waveTouch(160.dp).clickable { onOpen(e.key) },
                ) {
                    AsyncImage(
                        model = ImageRequest.Builder(ctx).data(e.value.first().uri).size(if (wide) 720 else 480).build(),
                        imageLoader = loader, contentDescription = null,
                        contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize(),
                    )
                    Glass(p, Modifier.align(Alignment.BottomStart).padding(8.dp), radius = (p.corner * 0.6f).dp) {
                        Column(Modifier.background(Color.Black.copy(alpha = 0.25f)).padding(horizontal = 12.dp, vertical = 6.dp)) {
                            Text(e.key, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1)
                            Text("${e.value.size}", color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

// ---------- Penampil ----------

fun share(ctx: Context, m: Media) {
    val i = Intent(Intent.ACTION_SEND).apply {
        type = if (m.isVideo) "video/*" else "image/*"
        putExtra(Intent.EXTRA_STREAM, m.uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    ctx.startActivity(Intent.createChooser(i, null))
}

fun shareMany(ctx: Context, items: List<Media>) {
    if (items.isEmpty()) return
    val uris = ArrayList<Uri>(items.map { it.uri })
    val i = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
        type = "*/*"
        putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    ctx.startActivity(Intent.createChooser(i, null))
}

@Composable
fun GlassButton(p: Prefs, onClick: () -> Unit, content: @Composable BoxScope.() -> Unit) {
    Glass(p, Modifier.size(44.dp).jellyPress(0.85f).clickable(onClick = onClick), radius = 22.dp, strength = 0.8f) {
        Box(Modifier.fillMaxSize().waveTouch().background(Color.Black.copy(alpha = 0.25f)), contentAlignment = Alignment.Center, content = content)
    }
}

@Composable
fun ActionBtn(icon: ImageVector, label: String, tint: Color = Color.White, onClick: () -> Unit) {
    Row(
        Modifier.jellyPress(0.9f).clip(RoundedCornerShape(24.dp)).clickable(onClick = onClick)
            .padding(horizontal = if (label.isEmpty()) 12.dp else 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, label, tint = tint)
        if (label.isNotEmpty()) {
            Spacer(Modifier.width(8.dp))
            Text(label, color = tint, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        }
    }
}

@Composable
fun Viewer(
    list: List<Media>, start: Int, p: Prefs, loader: ImageLoader,
    startEditing: Boolean = false, onChanged: () -> Unit = {},
    origin: Rect? = null, originFor: (Media) -> Rect? = { null },
    onPage: (Media) -> Unit = {},
    onClose: () -> Unit,
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var items by remember { mutableStateOf(list) }
    val pager = rememberPagerState(start) { items.size }
    var zoomed by remember { mutableStateOf(false) }
    var chrome by remember { mutableStateOf(true) }
    var editing by remember { mutableStateOf<Media?>(if (startEditing) list.getOrNull(start) else null) }
    var confirm by remember { mutableStateOf<Media?>(null) }
    var lastDeleted by remember { mutableStateOf<Media?>(null) }
    val openT = remember { Animatable(0f) }
    val dragY = remember { Animatable(0f) }
    var rect by remember { mutableStateOf(origin) }
    var closing by remember { mutableStateOf(false) }
    LaunchedEffect(pager.currentPage) { zoomed = false }
    LaunchedEffect(pager.currentPage, items) { items.getOrNull(pager.currentPage)?.let(onPage) }
    // buka: membesar dari thumbnail dengan pegas membal (jelly)
    LaunchedEffect(Unit) { openT.animateTo(1f, spring(dampingRatio = 0.58f, stiffness = 170f)) }

    // tutup: mengecil kembali ke thumbnail dengan pegas
    fun closeNow() {
        if (closing) return
        closing = true
        rect = items.getOrNull(pager.currentPage)?.let(originFor)
        scope.launch {
            launch { dragY.animateTo(0f, spring(stiffness = Spring.StiffnessMedium)) }
            openT.animateTo(0f, spring(dampingRatio = 0.72f, stiffness = 260f))
            onClose()
        }
    }
    BackHandler(enabled = !closing) { closeNow() }

    fun finishDelete(m: Media) {
        items = items.filterNot { it.id == m.id }
        onChanged()
        if (items.isEmpty()) onClose()
    }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { r ->
        val m = lastDeleted
        if (r.resultCode == Activity.RESULT_OK && m != null) {
            if (Build.VERSION.SDK_INT < 30) {
                listOfNotNull(m.uri, m.pair).forEach { try { ctx.contentResolver.delete(it, null, null) } catch (_: Exception) {} }
            }
            finishDelete(m)
        }
        lastDeleted = null
    }

    fun doDelete(m: Media) {
        val uris = listOfNotNull(m.uri, m.pair)
        lastDeleted = m
        try {
            if (Build.VERSION.SDK_INT >= 30) {
                launcher.launch(IntentSenderRequest.Builder(MediaStore.createDeleteRequest(ctx.contentResolver, uris).intentSender).build())
            } else {
                uris.forEach { ctx.contentResolver.delete(it, null, null) }
                finishDelete(m)
            }
        } catch (e: Exception) {
            if (Build.VERSION.SDK_INT >= 29 && e is RecoverableSecurityException) {
                launcher.launch(IntentSenderRequest.Builder(e.userAction.actionIntent.intentSender).build())
            } else {
                Toast.makeText(ctx, "Gagal menghapus", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val cur = items.getOrNull(pager.currentPage)
    val bd = rememberBackdrop { pager.currentPage * 1000 + (pager.currentPageOffsetFraction * 1000).toInt() }

    Box(
        Modifier.fillMaxSize().drawBehind {
            val dim = 1f - (dragY.value / 1400f).coerceIn(0f, 0.7f)
            drawRect(Color.Black.copy(alpha = (0.7f * openT.value.coerceIn(0f, 1f) * dim).coerceIn(0f, 1f)))
        },
    ) {
        Box(
            Modifier.fillMaxSize()
                .graphicsLayer {
                    val t = openT.value
                    val tc = t.coerceIn(0f, 1f)
                    val rc = rect
                    val drag = dragY.value
                    val dragScale = 1f - (drag / 1800f).coerceIn(0f, 0.3f)
                    if (rc != null && size.width > 0f) {
                        val s0 = rc.width / size.width
                        val s = (s0 + (1f - s0) * t) * dragScale
                        scaleX = s
                        scaleY = s
                        translationX = (rc.center.x - size.width / 2f) * (1f - t)
                        translationY = (rc.center.y - size.height / 2f) * (1f - t) + drag
                        val bandH = rc.height / s0 + (size.height - rc.height / s0) * tc
                        val visR = (p.corner / 2.5f * density) * (1f - tc)
                        shape = BandShape(bandH, visR / s.coerceAtLeast(0.05f))
                        clip = true
                    } else {
                        val s = (0.85f + 0.15f * t) * dragScale
                        scaleX = s
                        scaleY = s
                        alpha = tc
                        translationY = drag
                    }
                }
                .background(Color.Black),
        ) {
            Box(Modifier.fillMaxSize().recordBackdrop(bd, p.blurOn)) {
                HorizontalPager(pager, Modifier.fillMaxSize(), userScrollEnabled = !zoomed, key = { items[it].id }) { page ->
                    Page(
                        items[page], p, loader, active = pager.currentPage == page,
                        onZoom = { zoomed = it }, onTap = { chrome = !chrome },
                        onDrag = { dy -> scope.launch { dragY.snapTo(dy.coerceAtLeast(0f)) } },
                        onDragEnd = { dismiss ->
                            if (dismiss) closeNow()
                            else scope.launch { dragY.animateTo(0f, spring(dampingRatio = 0.55f, stiffness = 300f)) }
                        },
                    )
                }
            }
            CompositionLocalProvider(LocalBackdrop provides bd) {
                AnimatedVisibility(chrome, Modifier.align(Alignment.TopStart).fillMaxWidth(), enter = fadeIn(), exit = fadeOut()) {
                    Row(Modifier.fillMaxWidth().statusBarsPadding().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        GlassButton(p, { closeNow() }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Kembali", tint = Color.White) }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            GlassButton(p, { cur?.let { p.toggleFav(it.id) } }) {
                                val fav = cur != null && p.isFav(cur.id)
                                Icon(
                                    if (fav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, "Favorit",
                                    tint = if (fav) Color(0xFFFF6B8A) else Color.White,
                                )
                            }
                            GlassButton(p, { cur?.let { share(ctx, it) } }) { Icon(Icons.Rounded.Share, "Bagikan", tint = Color.White) }
                        }
                    }
                }
                if (cur != null) {
                    AnimatedVisibility(chrome, Modifier.align(Alignment.BottomCenter), enter = fadeIn(), exit = fadeOut()) {
                        Glass(p, Modifier.navigationBarsPadding().padding(bottom = 16.dp), radius = 30.dp, strength = 0.65f) {
                            Row(Modifier.waveTouch().padding(horizontal = 8.dp, vertical = 6.dp)) {
                                ActionBtn(Icons.Rounded.Edit, "Edit") { editing = cur }
                                if (cur.uri.authority == MediaStore.AUTHORITY) {
                                    ActionBtn(Icons.Rounded.Delete, "Hapus") {
                                        if (Build.VERSION.SDK_INT >= 30) doDelete(cur) else confirm = cur
                                    }
                                }
                            }
                        }
                    }
                }
            }
            confirm?.let { m ->
                ConfirmDialog(p, "Hapus foto ini?", "Hapus", onCancel = { confirm = null }, onOk = { confirm = null; doDelete(m) })
            }
            editing?.let { m ->
                if (m.isVideo) VideoEditor(m, p, onClose = { editing = null }, onSaved = onChanged)
                else Editor(m, p, onClose = { editing = null }, onSaved = onChanged)
            }
        }
    }
}

@Composable
fun Page(
    m: Media, p: Prefs, loader: ImageLoader, active: Boolean,
    onZoom: (Boolean) -> Unit, onTap: () -> Unit,
    onDrag: (Float) -> Unit, onDragEnd: (Boolean) -> Unit,
) {
    val ctx = LocalContext.current
    if (m.isVideo) {
        VideoView(m.uri, controller = true, modifier = Modifier.fillMaxSize())
        return
    }
    val dragNow by rememberUpdatedState(onDrag)
    val dragEndNow by rememberUpdatedState(onDragEnd)
    val live by produceState(m.pair != null, m) {
        if (!value) value = withContext(Dispatchers.IO) { isMotion(ctx, m.uri) }
    }
    var playing by remember { mutableStateOf(false) }
    LaunchedEffect(live, active, p.autoLiveOn) {
        if (live && active && p.autoLiveOn) { delay(350); playing = true } else playing = false
    }
    var scale by remember { mutableFloatStateOf(1f) }
    var off by remember { mutableStateOf(Offset.Zero) }

    Box(Modifier.fillMaxSize()) {
        // latar buram dibuat dari gambar mini (48px) yang diperbesar: jauh lebih ringan dari blur penuh
        AsyncImage(
            model = remember(m.uri) { ImageRequest.Builder(ctx).data(m.uri).size(48).build() },
            imageLoader = loader, contentDescription = null, contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().alpha(0.55f),
        )
        Box(
            Modifier.fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = { onTap() },
                        onDoubleTap = {
                            if (scale > 1f) { scale = 1f; off = Offset.Zero } else scale = 2.5f
                            onZoom(scale > 1f)
                        },
                        onLongPress = { if (live) playing = true },
                    )
                }
                .pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        var totalX = 0f
                        var totalY = 0f
                        var decided = false
                        var vertical = false
                        do {
                            val ev = awaitPointerEvent()
                            if (ev.changes.size > 1 || scale > 1f) {
                                decided = true
                                scale = (scale * ev.calculateZoom()).coerceIn(1f, 5f)
                                off = if (scale > 1f) off + ev.calculatePan() else Offset.Zero
                                onZoom(scale > 1f)
                                ev.changes.forEach { if (it.positionChanged()) it.consume() }
                            } else {
                                val c = ev.changes.firstOrNull()
                                if (c != null && c.pressed) {
                                    val d = c.positionChange()
                                    totalX += d.x
                                    totalY += d.y
                                    if (!decided && (abs(totalX) > 24f || abs(totalY) > 24f)) {
                                        decided = true
                                        vertical = totalY > 0f && abs(totalY) > abs(totalX) * 1.6f
                                    }
                                    if (vertical) {
                                        c.consume()
                                        dragNow(totalY)
                                    }
                                }
                            }
                        } while (ev.changes.any { it.pressed })
                        if (vertical) dragEndNow(totalY > 240f)
                    }
                }
                .graphicsLayer { scaleX = scale; scaleY = scale; translationX = off.x; translationY = off.y },
        ) {
            AsyncImage(model = m.uri, imageLoader = loader, contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
        }
        if (playing) LiveVideo(m) { playing = false }
        if (live) {
            LiveBadge(p, Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 20.dp).clickable { playing = !playing })
        }
    }
}

@Composable
fun LiveVideo(m: Media, onEnd: () -> Unit) {
    val ctx = LocalContext.current
    val src by produceState<Uri?>(m.pair, m) {
        if (value == null) {
            value = withContext(Dispatchers.IO) { extractMotion(ctx, m.uri) }?.let { Uri.fromFile(it) }
            if (value == null) onEnd()
        }
    }
    src?.let { VideoView(it, controller = false, onEnd = onEnd, modifier = Modifier.fillMaxSize()) }
}

@OptIn(UnstableApi::class)
@Composable
fun VideoView(
    uri: Uri, controller: Boolean, modifier: Modifier = Modifier, onEnd: () -> Unit = {},
    muted: Boolean = false, loop: Boolean = false, zoom: Boolean = false,
) {
    val ctx = LocalContext.current
    var ready by remember(uri) { mutableStateOf(false) }
    val exo = remember(uri) {
        ExoPlayer.Builder(ctx).build().apply {
            setMediaItem(MediaItem.fromUri(uri))
            repeatMode = if (loop) Player.REPEAT_MODE_ALL else Player.REPEAT_MODE_OFF
            volume = if (muted) 0f else 1f
            prepare(); playWhenReady = true
        }
    }
    DisposableEffect(exo) {
        val l = object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) { if (state == Player.STATE_ENDED) onEnd() }
            override fun onRenderedFirstFrame() { ready = true }
        }
        exo.addListener(l)
        onDispose { exo.removeListener(l); exo.release() }
    }
    // Transparan sampai frame pertama siap, supaya foto tidak berubah hitam
    AndroidView(
        factory = { c ->
            (LayoutInflater.from(c).inflate(R.layout.player_texture, null) as PlayerView).apply {
                player = exo
                useController = controller
                if (zoom) resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
            }
        },
        update = { it.player = exo },
        modifier = modifier.alpha(if (ready) 1f else 0f),
    )
}

// ---------- Setelan & Tentang ----------

@Composable
fun SettingsScreen(p: Prefs, scroll: ScrollState) {
    val fg = p.fg()
    val ac = p.accentColor()
    Column(
        Modifier.fillMaxSize().statusBarsPadding().verticalScroll(scroll)
            .padding(horizontal = 16.dp).padding(bottom = 120.dp),
    ) {
        Text("Setelan", color = fg, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(4.dp, 16.dp, 4.dp, 12.dp))

        LiquidPreview(p, fg)

        SectionLabel("Tema", fg)
        Glass(p, Modifier.fillMaxWidth(), radius = 22.dp) {
            Row(Modifier.waveTouch(120.dp).padding(5.dp)) {
                listOf("Gelap", "Terang", "AMOLED").forEachIndexed { i, t ->
                    val sel = p.theme == i
                    Box(
                        Modifier.weight(1f).clip(RoundedCornerShape(18.dp))
                            .background(if (sel) ac.copy(alpha = 0.3f) else Color.Transparent)
                            .clickable { p.ubahTheme(i) }.padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) { Text(t, color = fg, fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal) }
                }
            }
        }

        SectionLabel("Warna aksen", fg)
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Accents.forEachIndexed { i, c ->
                Box(
                    Modifier.size(40.dp).clip(CircleShape).background(c)
                        .border(if (p.accent == i) 3.dp else 0.dp, fg, CircleShape)
                        .clickable { p.ubahAccent(i) },
                )
            }
        }

        SectionLabel("Performa", fg)
        Glass(p, Modifier.fillMaxWidth(), radius = 22.dp) {
            Column(Modifier.padding(5.dp)) {
                Row(Modifier.waveTouch(120.dp)) {
                    listOf("Otomatis", "Hemat", "Seimbang", "Penuh").forEachIndexed { i, t ->
                        val sel = p.perfMode == i
                        Box(
                            Modifier.weight(1f).clip(RoundedCornerShape(18.dp))
                                .background(if (sel) ac.copy(alpha = 0.3f) else Color.Transparent)
                                .clickable { p.ubahPerfMode(i) }.padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) { Text(t, color = fg, fontSize = 13.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal) }
                    }
                }
                val d = p.device
                val note = when {
                    p.perfMode == 0 -> "Otomatis: HP ini terbaca ${p.tier.label.lowercase()} (RAM ${ramText(d.ramBytes)}, ${d.androidName}, layar ${d.refreshHz} Hz)."
                    else -> "Dipilih manual: ${p.tier.label.lowercase()}."
                }
                val effect = when (p.tier) {
                    Tier.LOW -> "Blur kaca dan putar otomatis dimatikan, kaca dibuat sederhana."
                    Tier.MID -> "Blur kaca lebih ringan, putar otomatis di thumbnail dimatikan."
                    Tier.FULL -> if (d.blurSupported) "Semua efek aktif sesuai pengaturanmu." else "Semua efek aktif, kecuali blur kaca (butuh Android 12 ke atas)."
                }
                Text(
                    note + " " + effect,
                    color = fg.copy(alpha = 0.65f), fontSize = 12.sp, lineHeight = 17.sp,
                    modifier = Modifier.padding(start = 11.dp, end = 11.dp, top = 10.dp, bottom = 8.dp),
                )
            }
        }

        SectionLabel("Tampilan", fg)
        Glass(p, Modifier.fillMaxWidth(), radius = 22.dp) {
            Column(Modifier.padding(16.dp)) {
                SliderRow("Realisme kaca (kiri sederhana, kanan sangat realistis)", "${(p.realism * 100).toInt()}%", p.realism, 0f..1f, 0, fg, ac) { p.ubahRealism(it) }
                if (p.realismEff < p.realism - 0.005f) {
                    Text("Dibatasi mode ${p.tier.label.lowercase()} menjadi ${(p.realismEff * 100).toInt()}%.", color = fg.copy(alpha = 0.55f), fontSize = 12.sp)
                }
                SliderRow("Kaca (transparansi)", "${(p.glass * 100).toInt()}%", p.glass, 0.04f..0.4f, 0, fg, ac) { p.ubahGlass(it) }
                SliderRow("Sudut membulat", "${p.corner}dp", p.corner.toFloat(), 8f..36f, 0, fg, ac) { p.ubahCorner(it.toInt()) }
                SliderRow("Kolom grid", "${p.cols}", p.cols.toFloat(), 2f..5f, 2, fg, ac) { p.ubahCols(it.toInt()) }
            }
        }

        SectionLabel("Pemutaran otomatis", fg)
        Glass(p, Modifier.fillMaxWidth(), radius = 22.dp) {
            Column(Modifier.padding(16.dp)) {
                ToggleRow("Video & foto Live di thumbnail", "Putar sendiri di grid. Matikan jika terasa berat.", p.autoThumb, fg, ac) { p.ubahAutoThumb(it) }
                ToggleRow("Foto Live di layar penuh", "Putar otomatis saat dibuka. Tetap bisa ditahan untuk memutar.", p.autoLive, fg, ac) { p.ubahAutoLive(it) }
                if ((p.autoThumb && !p.autoThumbOn) || (p.autoLive && !p.autoLiveOn)) {
                    Text("Sebagian putar otomatis ditahan oleh mode ${p.tier.label.lowercase()}. Ubah di bagian Performa.", color = fg.copy(alpha = 0.55f), fontSize = 12.sp)
                }
            }
        }

        SectionLabel("Info perangkat", fg)
        DeviceInfoCard(p)

        SectionLabel("Tentang", fg)
        AboutCard(p)
    }
}

private fun ramText(bytes: Long): String = "%.1f GB".format(Locale.forLanguageTag("id"), bytes / 1_073_741_824.0)

@Composable
fun DeviceInfoCard(p: Prefs) {
    val ctx = LocalContext.current
    val fg = p.fg()
    val d = p.device
    // sisa penyimpanan dibaca ulang tiap Setelan dibuka
    val free = remember { d.freeStorage() }
    val total = remember { d.totalStorage() }
    fun size(b: Long) = android.text.format.Formatter.formatFileSize(ctx, b)
    val blur = when {
        !d.blurSupported -> "Tidak didukung (butuh Android 12 ke atas)"
        p.blurOn -> "Didukung dan aktif"
        else -> "Didukung, dimatikan oleh mode ${p.tier.label.lowercase()}"
    }
    Glass(p, Modifier.fillMaxWidth(), radius = 22.dp) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            InfoRow("Model", d.model, fg)
            InfoRow("Android", d.androidName, fg)
            InfoRow("RAM", ramText(d.ramBytes), fg)
            InfoRow("Layar", "${d.refreshHz} Hz", fg)
            InfoRow("Penyimpanan kosong", if (free >= 0 && total > 0) "${size(free)} dari ${size(total)}" else "Tidak terbaca", fg)
            InfoRow("Blur kaca", blur, fg)
        }
    }
}

@Composable
fun InfoRow(label: String, value: String, fg: Color) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = fg.copy(alpha = 0.65f), fontSize = 14.sp)
        Spacer(Modifier.width(16.dp))
        Text(value, color = fg, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
    }
}

/** Pratinjau kaca di atas foto pemandangan. Isi kaca = salinan latar yang diperbesar (efek lensa air). */
@Composable
fun LiquidPreview(p: Prefs, fg: Color) {
    val r = p.realismEff
    val painter = painterResource(R.drawable.scenery)
    BoxWithConstraints(Modifier.fillMaxWidth().height(230.dp).clip(RoundedCornerShape(p.corner.dp))) {
        Image(painter, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        val fullW = maxWidth
        val fullH = maxHeight
        val blurMod = if (p.blurOn) Modifier.blur((2f + 3f * r).dp, BlurredEdgeTreatment.Unbounded) else Modifier
        Glass(p, Modifier.align(Alignment.Center).size(250.dp, 96.dp), radius = 30.dp) {
            // salinan latar ukuran penuh, otomatis terpusat sejajar dengan latar asli, lalu diperbesar
            Image(
                painter, null,
                Modifier.requiredSize(fullW, fullH)
                    .graphicsLayer { scaleX = 1.10f; scaleY = 1.10f; transformOrigin = TransformOrigin.Center }
                    .then(blurMod),
                contentScale = ContentScale.Crop,
            )
            Box(Modifier.fillMaxSize().waveTouch(150.dp), contentAlignment = Alignment.Center) {
                Text("Liquid Glass", color = Color.White, fontFamily = FontTitle, fontSize = 20.sp, letterSpacing = 1.sp)
            }
        }
    }
}

@Composable
fun AboutCard(p: Prefs) {
    val fg = p.fg()
    val ac = p.accentColor()
    val sections = listOf(
        "GALERI & ALBUM" to "Semua foto dan video tampil rapi dalam grid. Album disusun dengan tata letak bervariasi, ada yang lebar dan ada yang kotak, supaya lebih enak dipandang.",
        "LIVE PHOTO & VIDEO" to "Foto Live (Motion Photo Android atau pasangan HEIC + MOV dari iPhone) dan video diputar otomatis langsung di thumbnail saat layar berhenti digulir. Di layar penuh, foto Live diputar otomatis dan bisa diputar ulang dengan menahan fotonya.",
        "TAMPILAN KUSTOM" to "Pilih tema gelap, terang, atau AMOLED, warna aksen, tingkat realisme kaca, transparansi, kebulatan sudut, dan jumlah kolom. Setiap sentuhan menghasilkan gelombang cahaya lembut yang mengikuti jarimu.",
        "EDIT & HAPUS" to "Edit foto dengan filter, kecerahan, kontras, saturasi, kehangatan, potong, putar, dan balik. Edit video dengan potong durasi, bisukan suara, putar, dan filter. Semua hasil disimpan sebagai salinan baru, jadi file asli tetap aman.",
        "GALERI DEFAULT" to "Jadikan Lumen galeri utama di HP kamu. Foto dari kamera, file manager, atau menu Bagikan terbuka di sini, lengkap dengan geser ke foto lain di album yang sama.",
    )
    Glass(p, Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 30.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Canvas(Modifier.size(76.dp)) {
                drawCircle(Brush.linearGradient(listOf(ac, Color(0xFFB06CFF))), radius = size.minDimension / 2)
                drawCircle(Color.White.copy(alpha = 0.35f), radius = size.minDimension * 0.30f)
                drawCircle(Color.White, radius = size.minDimension * 0.12f)
            }
            Spacer(Modifier.height(14.dp))
            Text("Lumen", color = fg, fontFamily = FontTitle, fontSize = 34.sp, letterSpacing = 2.sp, textAlign = TextAlign.Center)
            Text("Galeri kaca cair", color = fg.copy(alpha = 0.7f), fontFamily = FontLight, fontSize = 15.sp, textAlign = TextAlign.Center)
            Spacer(Modifier.height(12.dp))
            Box(Modifier.clip(RoundedCornerShape(50)).background(ac.copy(alpha = 0.18f)).padding(horizontal = 14.dp, vertical = 4.dp)) {
                Text("Versi 1.1", color = ac, fontFamily = FontTitle, fontSize = 12.sp)
            }
            Spacer(Modifier.height(26.dp))
            sections.forEachIndexed { i, (title, body) ->
                if (i > 0) {
                    Box(Modifier.fillMaxWidth(0.25f).height(1.dp).background(fg.copy(alpha = 0.15f)))
                    Spacer(Modifier.height(20.dp))
                }
                Text(title, color = ac, fontFamily = FontTitle, fontSize = 12.sp, letterSpacing = 1.8.sp, textAlign = TextAlign.Center)
                Spacer(Modifier.height(8.dp))
                Text(body, color = fg.copy(alpha = 0.9f), fontFamily = FontLight, fontSize = 14.sp, lineHeight = 22.sp, textAlign = TextAlign.Center)
                Spacer(Modifier.height(20.dp))
            }
            Box(Modifier.fillMaxWidth(0.25f).height(1.dp).background(fg.copy(alpha = 0.15f)))
            Spacer(Modifier.height(18.dp))
            Text("Dibuat oleh", color = fg.copy(alpha = 0.6f), fontFamily = FontLight, fontSize = 12.sp, textAlign = TextAlign.Center)
            Text("lifx", color = ac, fontFamily = FontTitle, fontSize = 28.sp, letterSpacing = 3.sp, textAlign = TextAlign.Center)
        }
    }
}

@Composable
fun ToggleRow(label: String, desc: String, checked: Boolean, fg: Color, ac: Color, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(label, color = fg, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(desc, color = fg.copy(alpha = 0.6f), fontSize = 12.sp)
        }
        Switch(checked, onChange, colors = SwitchDefaults.colors(checkedTrackColor = ac, checkedThumbColor = Color.White))
    }
}

@Composable
fun SectionLabel(t: String, fg: Color) {
    Text(t, color = fg.copy(alpha = 0.65f), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(4.dp, 20.dp, 4.dp, 8.dp))
}

@Composable
fun SliderRow(label: String, value: String, v: Float, range: ClosedFloatingPointRange<Float>, steps: Int, fg: Color, ac: Color, onChange: (Float) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = fg, fontSize = 14.sp)
        Text(value, color = fg.copy(alpha = 0.6f), fontSize = 14.sp)
    }
    Slider(v, onChange, valueRange = range, steps = steps, colors = SliderDefaults.colors(thumbColor = ac, activeTrackColor = ac, inactiveTrackColor = fg.copy(alpha = 0.2f)))
}


/** Saat Lumen dipakai sebagai galeri default: buka foto dari aplikasi lain, tapi bisa digeser ke foto lain di album yang sama. */
@Composable
fun ExternalHost(lib: Library, p: Prefs, first: Media, loader: ImageLoader, edit: Boolean, onClose: () -> Unit) {
    val ctx = LocalContext.current
    var ready by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!edit && first.uri.authority == MediaStore.AUTHORITY && hasPerm(ctx)) {
            try { lib.load(false) } catch (_: Exception) {}
        }
        ready = true
    }
    Ambient(p) {
        if (ready) {
            val (list, start) = remember {
                val idx = lib.items.indexOfFirst { it.uri == first.uri || it.pair == first.uri }
                if (idx >= 0) {
                    val album = lib.items[idx].album
                    val l = lib.items.filter { it.album == album }
                    l to l.indexOfFirst { it.id == lib.items[idx].id }.coerceAtLeast(0)
                } else listOf(first) to 0
            }
            Viewer(list, start, p, loader, startEditing = edit, onClose = onClose)
        }
    }
}
