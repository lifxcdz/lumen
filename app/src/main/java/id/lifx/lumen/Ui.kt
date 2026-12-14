package id.lifx.lumen

import android.Manifest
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

fun Prefs.accentColor() = Accents[accent.coerceIn(0, Accents.lastIndex)]
fun Prefs.fg() = if (theme == 1) Color(0xFF10131A) else Color.White
fun Prefs.bgColor() = when (theme) { 1 -> Color(0xFFEDF0F6); 2 -> Color.Black; else -> Color(0xFF0B0D12) }

@Composable
fun rememberLoader(): ImageLoader {
    val ctx = LocalContext.current
    return remember { ImageLoader.Builder(ctx).components { add(VideoFrameDecoder.Factory()) }.build() }
}

/** Panel "liquid glass": gradien tembus pandang + tepi berkilau. */
@Composable
fun Glass(p: Prefs, modifier: Modifier = Modifier, radius: Dp = p.corner.dp, content: @Composable BoxScope.() -> Unit) {
    val light = p.theme == 1
    val shape = RoundedCornerShape(radius)
    val a = if (light) p.glass + 0.4f else p.glass
    Box(
        modifier
            .shadow(if (light) 10.dp else 0.dp, shape, clip = false, ambientColor = Color(0x22000000), spotColor = Color(0x22000000))
            .clip(shape)
            .background(Brush.linearGradient(listOf(Color.White.copy(alpha = (a + 0.1f).coerceAtMost(0.9f)), Color.White.copy(alpha = a * 0.45f))))
            .border(
                1.dp,
                Brush.linearGradient(listOf(Color.White.copy(alpha = if (light) 0.9f else 0.55f), Color.White.copy(alpha = 0.06f), Color.White.copy(alpha = if (light) 0.6f else 0.28f))),
                shape,
            ),
        content = content,
    )
}

/** Latar dengan cahaya warna aksen supaya kaca terlihat "hidup". */
@Composable
fun Ambient(p: Prefs, content: @Composable BoxScope.() -> Unit) {
    val ac = p.accentColor()
    Box(
        Modifier.fillMaxSize().background(p.bgColor()).drawBehind {
            if (p.theme != 2) {
                val c1 = Offset(size.width * 0.15f, size.height * 0.08f)
                val c2 = Offset(size.width * 0.95f, size.height * 0.75f)
                drawCircle(Brush.radialGradient(listOf(ac.copy(alpha = 0.35f), Color.Transparent), center = c1, radius = size.width * 0.8f), radius = size.width * 0.8f, center = c1)
                drawCircle(Brush.radialGradient(listOf(ac.copy(alpha = 0.22f), Color.Transparent), center = c2, radius = size.width * 0.7f), radius = size.width * 0.7f, center = c2)
            }
        },
        content = content,
    )
}

@Composable
fun Chip(p: Prefs, modifier: Modifier, content: @Composable RowScope.() -> Unit) {
    Glass(p, modifier, radius = 50.dp) {
        Row(
            Modifier.background(Color.Black.copy(alpha = 0.3f)).padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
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

val PERMS: Array<String> = if (Build.VERSION.SDK_INT >= 33)
    arrayOf(Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VIDEO)
else arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)

fun hasPerm(ctx: Context) = PERMS.all { ContextCompat.checkSelfPermission(ctx, it) == PackageManager.PERMISSION_GRANTED }

@Composable
fun LumenApp(lib: Library, p: Prefs, pickType: String?, onPick: ((Uri) -> Unit)?, loader: ImageLoader) {
    val ctx = LocalContext.current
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
                pickType?.startsWith("image/") == true -> !it.isVideo
                pickType?.startsWith("video/") == true -> it.isVideo
                else -> true
            }
        }
    }

    BackHandler(enabled = album != null && tab == 1) { album = null }
    BackHandler(enabled = viewer != null) { viewer = null }

    Ambient(p) {
        val open: (List<Media>, Int) -> Unit = { list, i ->
            if (onPick != null) onPick(list[i].uri) else viewer = list to i
        }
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
            tab == 0 -> Grid(all, p, "Foto", lib.loading, loader, lib.motion) { i -> open(all, i) }
            tab == 1 && album != null -> {
                val list = all.filter { it.album == album }
                Grid(list, p, album ?: "", false, loader, lib.motion) { i -> open(list, i) }
            }
            tab == 1 -> Albums(all, p, loader) { album = it }
            else -> SettingsScreen(p)
        }
        NavBar(p, tab, { tab = it; album = null }, Modifier.align(Alignment.BottomCenter))
        viewer?.let { (list, i) -> Viewer(list, i, p, loader) { viewer = null } }
    }
}

@Composable
fun NavBar(p: Prefs, tab: Int, onTab: (Int) -> Unit, modifier: Modifier) {
    val fg = p.fg()
    val ac = p.accentColor()
    val entries = listOf("Foto" to Icons.Rounded.PhotoLibrary, "Album" to Icons.Rounded.Folder, "Setelan" to Icons.Rounded.Tune)
    Glass(p, modifier.navigationBarsPadding().padding(bottom = 12.dp), radius = 32.dp) {
        Row(Modifier.padding(6.dp)) {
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
fun Grid(items: List<Media>, p: Prefs, title: String, loading: Boolean, loader: ImageLoader, motion: Map<Long, Boolean>, onOpen: (Int) -> Unit) {
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Text(title, color = p.fg(), fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(20.dp, 16.dp, 20.dp, 8.dp))
        if (items.isEmpty()) {
            Text(if (loading) "Memuat…" else "Belum ada foto atau video", color = p.fg().copy(alpha = 0.6f), modifier = Modifier.padding(20.dp))
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(p.cols),
            contentPadding = PaddingValues(start = 6.dp, end = 6.dp, bottom = 120.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            itemsIndexed(items, key = { _, m -> m.id }) { i, m ->
                Cell(m, p, loader, m.pair != null || motion[m.id] == true) { onOpen(i) }
            }
        }
    }
}

@Composable
fun Cell(m: Media, p: Prefs, loader: ImageLoader, live: Boolean, onClick: () -> Unit) {
    val ctx = LocalContext.current
    val shape = RoundedCornerShape((p.corner / 2.5f).dp)
    Box(Modifier.aspectRatio(1f).clip(shape).background(Color(0x22808080)).clickable(onClick = onClick)) {
        AsyncImage(
            model = ImageRequest.Builder(ctx).data(m.uri).size(360).build(),
            imageLoader = loader, contentDescription = null,
            contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize(),
        )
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

@Composable
fun Albums(all: List<Media>, p: Prefs, loader: ImageLoader, onOpen: (String) -> Unit) {
    val ctx = LocalContext.current
    val albums = remember(all) { all.groupBy { it.album }.entries.sortedByDescending { it.value.size } }
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Text("Album", color = p.fg(), fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(20.dp, 16.dp, 20.dp, 8.dp))
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 120.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(albums, key = { it.key }) { e ->
                Box(Modifier.aspectRatio(1f).clip(RoundedCornerShape(p.corner.dp)).clickable { onOpen(e.key) }) {
                    AsyncImage(
                        model = ImageRequest.Builder(ctx).data(e.value.first().uri).size(480).build(),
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
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.25f)), contentAlignment = Alignment.Center, content = content)
    }
}

@Composable
fun Viewer(list: List<Media>, start: Int, p: Prefs, loader: ImageLoader, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val pager = rememberPagerState(start) { list.size }
    var zoomed by remember { mutableStateOf(false) }
    var chrome by remember { mutableStateOf(true) }
    LaunchedEffect(pager.currentPage) { zoomed = false }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        HorizontalPager(pager, Modifier.fillMaxSize(), userScrollEnabled = !zoomed, key = { list[it].id }) { page ->
            Page(list[page], p, loader, active = pager.currentPage == page, onZoom = { zoomed = it }, onTap = { chrome = !chrome })
        }
        AnimatedVisibility(chrome, Modifier.align(Alignment.TopStart).fillMaxWidth(), enter = fadeIn(), exit = fadeOut()) {
            Row(Modifier.fillMaxWidth().statusBarsPadding().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                GlassButton(p, onClose) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Kembali", tint = Color.White) }
                GlassButton(p, { share(ctx, list[pager.currentPage]) }) { Icon(Icons.Rounded.Share, "Bagikan", tint = Color.White) }
            }
        }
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
    LaunchedEffect(live, active) {
        if (live && active) { delay(350); playing = true } else playing = false
    }
    var scale by remember { mutableFloatStateOf(1f) }
    var off by remember { mutableStateOf(Offset.Zero) }

    Box(Modifier.fillMaxSize()) {
        val bgMod = if (Build.VERSION.SDK_INT >= 31) Modifier.blur(50.dp) else Modifier
        AsyncImage(model = m.uri, imageLoader = loader, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize().then(bgMod).alpha(0.55f))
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
            LiveBadge(p, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 24.dp).clickable { playing = !playing })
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

@Composable
fun VideoView(uri: Uri, controller: Boolean, modifier: Modifier = Modifier, onEnd: () -> Unit = {}) {
    val ctx = LocalContext.current
    var ready by remember(uri) { mutableStateOf(false) }
    val exo = remember(uri) {
        ExoPlayer.Builder(ctx).build().apply {
            setMediaItem(MediaItem.fromUri(uri)); prepare(); playWhenReady = true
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
            }
        },
        update = { it.player = exo },
        modifier = modifier.alpha(if (ready) 1f else 0f),
    )
}

// ---------- Setelan & Tentang ----------

@Composable
fun SettingsScreen(p: Prefs) {
    val fg = p.fg()
    val ac = p.accentColor()
    Column(
        Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp).padding(bottom = 120.dp),
    ) {
        Text("Setelan", color = fg, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(4.dp, 16.dp, 4.dp, 12.dp))

        Glass(p, Modifier.fillMaxWidth().height(90.dp)) {
            Text("Pratinjau kaca cair", color = fg, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.Center))
        }

        SectionLabel("Tema", fg)
        Glass(p, Modifier.fillMaxWidth(), radius = 22.dp) {
            Row(Modifier.padding(5.dp)) {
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
                SliderRow("Kaca (transparansi)", "${(p.glass * 100).toInt()}%", p.glass, 0.04f..0.4f, 0, fg, ac) { p.ubahGlass(it) }
                SliderRow("Sudut membulat", "${p.corner}dp", p.corner.toFloat(), 8f..36f, 0, fg, ac) { p.ubahCorner(it.toInt()) }
                SliderRow("Kolom grid", "${p.cols}", p.cols.toFloat(), 2f..5f, 2, fg, ac) { p.ubahCols(it.toInt()) }
            }
        }

        SectionLabel("Tentang", fg)
        Glass(p, Modifier.fillMaxWidth()) {
            Column(Modifier.padding(22.dp)) {
                Text("Lumen", color = fg, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
                Text("Galeri kaca cair", color = fg.copy(alpha = 0.7f), fontSize = 14.sp)
                Spacer(Modifier.height(12.dp))
                Text("by lifx", color = ac, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text("Versi 1.0", color = fg.copy(alpha = 0.55f), fontSize = 12.sp)
            }
        }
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
