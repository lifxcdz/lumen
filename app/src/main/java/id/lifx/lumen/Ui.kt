package id.lifx.lumen

import android.Manifest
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
 * diperbesar sedikit seperti lensa air. Di atasnya ada tepi tebal lembut, pantulan permukaan,
 * kilau cahaya, dan kedalaman supaya terasa 3D. Tanpa backdrop: tampilan gradien biasa.
 */
@Composable
fun Glass(p: Prefs, modifier: Modifier = Modifier, radius: Dp = p.corner.dp, content: @Composable BoxScope.() -> Unit) {
    val light = p.theme == 1
    val r = p.realism
    val ac = p.accentColor()
    val shape = RoundedCornerShape(radius)
    val bd = LocalBackdrop.current
    val real = bd != null && Build.VERSION.SDK_INT >= 31
    var pos by remember { mutableStateOf(Offset.Zero) }
    val a = if (light) p.glass + 0.3f else p.glass
    val tintA = if (real) a * 0.6f else a
    val tint = Brush.linearGradient(listOf(Color.White.copy(alpha = (tintA + 0.04f).coerceAtMost(0.9f)), Color.White.copy(alpha = tintA * 0.5f)))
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
                    listOf(Color.White.copy(alpha = 0.075f * r), Color.White.copy(alpha = 0.025f * r)),
                    start = Offset.Zero, end = Offset(w, h),
                )
                val gloss = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.26f * r), Color.White.copy(alpha = 0.02f * r)),
                    startY = inset, endY = h * 0.5f,
                )
                val c = Offset(w * 0.2f, h * 0.18f)
                val br = minOf(w, h) * 0.9f
                val spec = Brush.radialGradient(listOf(Color.White.copy(alpha = 0.30f * r), Color.Transparent), center = c, radius = br)
                val caustic = Brush.verticalGradient(
                    listOf(Color.Transparent, ac.copy(alpha = 0.14f * r), Color.White.copy(alpha = 0.16f * r)),
                    startY = h * 0.6f, endY = h,
                )
                val depth = Brush.linearGradient(
                    listOf(Color.Transparent, Color.Black.copy(alpha = 0.10f * r)),
                    start = Offset(w * 0.4f, h * 0.4f), end = Offset(w, h),
                )
                val hair = Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.28f * r), Color.White.copy(alpha = 0.03f), Color.White.copy(alpha = 0.14f * r)),
                    start = Offset.Zero, end = Offset(w, h),
                )
                onDrawWithContent {
                    drawContent()
                    if (r > 0.02f) {
                        // tepi kaca tebal: lapis tipis berjenjang, memudar lembut ke dalam (tanpa garis keras)
                        floatArrayOf(14f, 10f, 6.5f, 3f).forEach { wd ->
                            val sw = wd.dp.toPx()
                            drawRoundRect(
                                rim, topLeft = Offset(sw / 2, sw / 2), size = Size(w - sw, h - sw),
                                cornerRadius = CornerRadius((rad - sw / 2).coerceAtLeast(0f)), style = Stroke(sw),
                            )
                        }
                        // pantulan permukaan
                        drawRoundRect(
                            gloss, topLeft = Offset(inset, inset), size = Size(w - inset * 2, h * 0.45f),
                            cornerRadius = CornerRadius((rad - inset).coerceAtLeast(0f)),
                        )
                        // kilau cahaya kiri atas, kaustik dasar, dan kedalaman
                        drawCircle(spec, radius = br, center = c)
                        drawRect(caustic)
                        drawRect(depth)
                        // garis tepi super tipis
                        drawRoundRect(
                            hair, topLeft = Offset(hw / 2, hw / 2), size = Size(w - hw, h - hw),
                            cornerRadius = CornerRadius((rad - hw / 2).coerceAtLeast(0f)), style = Stroke(hw),
                        )
                    }
                }
            },
    ) {
        if (real && bd != null) {
            // lapis 1: salinan latar yang diburamkan + diperbesar (lensa)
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
            // lapis 2: warna kaca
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
    var viewer by remember { mutableStateOf<Pair<List<Media>, Int>?>(null) }

    val all = remember(lib.items, pickType) {
        lib.items.filter {
            when {
                pickType?.contains("image") == true -> !it.isVideo
                pickType?.contains("video") == true -> it.isVideo
                else -> true
            }
        }
    }

    BackHandler(enabled = album != null && tab == 1) { album = null }
    BackHandler(enabled = viewer != null) { viewer = null }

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

    Ambient(p) {
        val open: (List<Media>, Int) -> Unit = { list, i ->
            if (onPick != null) onPick(list[i].uri) else viewer = list to i
        }
        Box(Modifier.fillMaxSize().recordBackdrop(bd)) {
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
            tab == 0 -> Grid(all, p, "Foto", lib.loading, loader, lib, photoState, viewer != null) { i -> open(all, i) }
            tab == 1 && album != null -> {
                val list = all.filter { it.album == album }
                Grid(list, p, album ?: "", false, loader, lib, albumState, viewer != null) { i -> open(list, i) }
            }
            tab == 1 -> Albums(all, p, loader, albumsListState) { album = it }
            else -> SettingsScreen(p, settingsScroll)
        }
        }
        CompositionLocalProvider(LocalBackdrop provides bd) {
            NavBar(p, tab, { tab = it; album = null }, Modifier.align(Alignment.BottomCenter))
        }
        viewer?.let { (list, i) -> Viewer(list, i, p, loader, onChanged = { scope.launch { lib.load() } }, onClose = { viewer = null }) }
    }
}

@Composable
fun NavBar(p: Prefs, tab: Int, onTab: (Int) -> Unit, modifier: Modifier) {
    val fg = p.fg()
    val ac = p.accentColor()
    val entries = listOf("Foto" to Icons.Rounded.PhotoLibrary, "Album" to Icons.Rounded.Folder, "Setelan" to Icons.Rounded.Tune)
    Glass(p, modifier.navigationBarsPadding().padding(bottom = 12.dp), radius = 32.dp) {
        Row(Modifier.waveTouch(170.dp).padding(6.dp)) {
            entries.forEachIndexed { i, (label, icon) ->
                val sel = i == tab
                Row(
                    Modifier.clip(RoundedCornerShape(26.dp))
                        .background(if (sel) ac.copy(alpha = 0.28f) else Color.Transparent)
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

// ---------- Grid foto & album ----------

@Composable
fun Grid(items: List<Media>, p: Prefs, title: String, loading: Boolean, loader: ImageLoader, lib: Library, gridState: LazyGridState, paused: Boolean, onOpen: (Int) -> Unit) {
    val motion = lib.motion
    // Cek Motion Photo hanya untuk foto yang sedang terlihat (hemat baca file, tidak berat)
    LaunchedEffect(items, gridState) {
        snapshotFlow { gridState.layoutInfo.visibleItemsInfo.map { it.index } }.collectLatest { idxs ->
            idxs.forEach { i -> items.getOrNull(i)?.let { lib.detect(it) } }
        }
    }
    // Putar otomatis di thumbnail: hanya jika saklar di Setelan aktif, maks. 3, berhenti saat digulir
    val playing by remember(items, paused) {
        derivedStateOf {
            if (paused || !p.autoThumb || gridState.isScrollInProgress) emptySet<Long>()
            else gridState.layoutInfo.visibleItemsInfo.mapNotNull { info ->
                items.getOrNull(info.index)?.takeIf { it.isVideo || it.pair != null || motion[it.id] == true }?.id
            }.take(3).toSet()
        }
    }
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Text(title, color = p.fg(), fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(20.dp, 16.dp, 20.dp, 8.dp))
        if (items.isEmpty()) {
            Text(if (loading) "Memuat…" else "Belum ada foto atau video", color = p.fg().copy(alpha = 0.6f), modifier = Modifier.padding(20.dp))
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(p.cols),
            state = gridState,
            contentPadding = PaddingValues(start = 6.dp, end = 6.dp, bottom = 120.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            itemsIndexed(items, key = { _, m -> m.id }) { i, m ->
                Cell(m, p, loader, m.pair != null || motion[m.id] == true, m.id in playing) { onOpen(i) }
            }
        }
    }
}

@Composable
fun Cell(m: Media, p: Prefs, loader: ImageLoader, live: Boolean, autoplay: Boolean, onClick: () -> Unit) {
    val ctx = LocalContext.current
    val shape = RoundedCornerShape((p.corner / 2.5f).dp)
    Box(Modifier.aspectRatio(1f).clip(shape).background(Color(0x22808080)).clickable(onClick = onClick)) {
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
                    Modifier.fillMaxWidth().aspectRatio(if (wide) 1.9f else 1f)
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

@Composable
fun GlassButton(p: Prefs, onClick: () -> Unit, content: @Composable BoxScope.() -> Unit) {
    Glass(p, Modifier.size(44.dp).clickable(onClick = onClick), radius = 22.dp) {
        Box(Modifier.fillMaxSize().waveTouch(70.dp).background(Color.Black.copy(alpha = 0.25f)), contentAlignment = Alignment.Center, content = content)
    }
}

@Composable
fun ActionBtn(icon: ImageVector, label: String, onClick: () -> Unit) {
    Row(
        Modifier.clip(RoundedCornerShape(24.dp)).clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, label, tint = Color.White)
        Spacer(Modifier.width(8.dp))
        Text(label, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
    }
}

@Composable
fun Viewer(list: List<Media>, start: Int, p: Prefs, loader: ImageLoader, startEditing: Boolean = false, onChanged: () -> Unit = {}, onClose: () -> Unit) {
    val ctx = LocalContext.current
    var items by remember { mutableStateOf(list) }
    val pager = rememberPagerState(start) { items.size }
    var zoomed by remember { mutableStateOf(false) }
    var chrome by remember { mutableStateOf(true) }
    var editing by remember { mutableStateOf<Media?>(if (startEditing) list.getOrNull(start) else null) }
    var confirm by remember { mutableStateOf<Media?>(null) }
    var lastDeleted by remember { mutableStateOf<Media?>(null) }
    LaunchedEffect(pager.currentPage) { zoomed = false }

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

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        Box(Modifier.fillMaxSize().recordBackdrop(bd)) {
            HorizontalPager(pager, Modifier.fillMaxSize(), userScrollEnabled = !zoomed, key = { items[it].id }) { page ->
                Page(items[page], p, loader, active = pager.currentPage == page, onZoom = { zoomed = it }, onTap = { chrome = !chrome })
            }
        }
        CompositionLocalProvider(LocalBackdrop provides bd) {
        AnimatedVisibility(chrome, Modifier.align(Alignment.TopStart).fillMaxWidth(), enter = fadeIn(), exit = fadeOut()) {
            Row(Modifier.fillMaxWidth().statusBarsPadding().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                GlassButton(p, onClose) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Kembali", tint = Color.White) }
                GlassButton(p, { cur?.let { share(ctx, it) } }) { Icon(Icons.Rounded.Share, "Bagikan", tint = Color.White) }
            }
        }
        if (cur != null) {
            AnimatedVisibility(chrome, Modifier.align(Alignment.BottomCenter), enter = fadeIn(), exit = fadeOut()) {
                Glass(p, Modifier.navigationBarsPadding().padding(bottom = 16.dp), radius = 30.dp) {
                    Row(Modifier.waveTouch(120.dp).padding(horizontal = 8.dp, vertical = 6.dp)) {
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
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f)).pointerInput(Unit) { detectTapGestures { confirm = null } }, contentAlignment = Alignment.Center) {
                Glass(p, Modifier.padding(32.dp), radius = 28.dp) {
                    Column(Modifier.background(Color.Black.copy(alpha = 0.3f)).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Hapus foto ini?", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(16.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Pill("Batal", false, p.accentColor()) { confirm = null }
                            Pill("Hapus", true, p.accentColor()) { confirm = null; doDelete(m) }
                        }
                    }
                }
            }
        }
        editing?.let { m -> if (m.isVideo) VideoEditor(m, p, onClose = { editing = null }, onSaved = onChanged) else Editor(m, p, onClose = { editing = null }, onSaved = onChanged) }
    }
}

@Composable
fun Page(m: Media, p: Prefs, loader: ImageLoader, active: Boolean, onZoom: (Boolean) -> Unit, onTap: () -> Unit) {
    val ctx = LocalContext.current
    if (m.isVideo) {
        VideoView(m.uri, controller = true, modifier = Modifier.fillMaxSize())
        return
    }
    val live by produceState(m.pair != null, m) {
        if (!value) value = withContext(Dispatchers.IO) { isMotion(ctx, m.uri) }
    }
    var playing by remember { mutableStateOf(false) }
    // Foto Live diputar otomatis saat halaman aktif
    LaunchedEffect(live, active, p.autoLive) {
        if (live && active && p.autoLive) { delay(350); playing = true } else playing = false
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
                        do {
                            val ev = awaitPointerEvent()
                            if (ev.changes.size > 1 || scale > 1f) {
                                scale = (scale * ev.calculateZoom()).coerceIn(1f, 5f)
                                off = if (scale > 1f) off + ev.calculatePan() else Offset.Zero
                                onZoom(scale > 1f)
                                ev.changes.forEach { if (it.positionChanged()) it.consume() }
                            }
                        } while (ev.changes.any { it.pressed })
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

        SectionLabel("Tampilan", fg)
        Glass(p, Modifier.fillMaxWidth(), radius = 22.dp) {
            Column(Modifier.padding(16.dp)) {
                SliderRow("Realisme kaca (kiri sederhana, kanan sangat realistis)", "${(p.realism * 100).toInt()}%", p.realism, 0f..1f, 0, fg, ac) { p.ubahRealism(it) }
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
            }
        }

        SectionLabel("Tentang", fg)
        AboutCard(p)
    }
}

/** Pratinjau kaca di atas foto pemandangan. Isi kaca = salinan latar yang diperbesar (efek lensa air). */
@Composable
fun LiquidPreview(p: Prefs, fg: Color) {
    val r = p.realism
    val painter = painterResource(R.drawable.scenery)
    BoxWithConstraints(Modifier.fillMaxWidth().height(230.dp).clip(RoundedCornerShape(p.corner.dp))) {
        Image(painter, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        val fullW = maxWidth
        val fullH = maxHeight
        val blurMod = if (Build.VERSION.SDK_INT >= 31) Modifier.blur((2f + 3f * r).dp, BlurredEdgeTreatment.Unbounded) else Modifier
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
