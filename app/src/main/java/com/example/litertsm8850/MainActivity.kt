package com.example.litertsm8850

import android.Manifest
import android.app.Activity
import android.speech.RecognizerIntent
import android.content.BroadcastReceiver
import android.content.IntentFilter
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.os.SystemClock
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Notes
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Timer
import androidx.core.view.WindowCompat
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import kotlinx.coroutines.flow.collect
import kotlin.math.cos
import kotlin.math.sin
import androidx.core.content.FileProvider
import com.example.litertsm8850.data.ChatModes
import com.example.litertsm8850.data.ModelCategory
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    private val vm: LiteRtViewModel by viewModels()

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* no-op */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestNotificationsIfNeeded()
        // Fold state drives the shared Focus animation clock (phase keeps running across fold/unfold).
        lifecycleScope.launch {
            WindowInfoTracker.getOrCreate(this@MainActivity)
                .windowLayoutInfo(this@MainActivity)
                .collect { info ->
                    val bounds = windowManager.currentWindowMetrics.bounds
                    val density = resources.displayMetrics.density.coerceAtLeast(0.5f)
                    val cover = CoverPosture.isCover(bounds.width() / density, bounds.height() / density)
                    val fold = info.displayFeatures.filterIsInstance<FoldingFeature>().firstOrNull()
                    vm.coverScreen = cover
                    vm.foldState = when {
                        cover -> "folded"
                        fold == null -> "flat"
                        fold.state == FoldingFeature.State.HALF_OPENED -> "half"
                        else -> "flat"
                    }
                }
        }
        setContent {
            Surface(color = Lr.Bg, modifier = Modifier.fillMaxSize()) {
                MonkRoot(vm)
            }
        }
    }

    private fun requestNotificationsIfNeeded() {
        if (Build.VERSION.SDK_INT >= 33) {
            val granted = ContextCompat.checkSelfPermission(
                this, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}

@Composable
private fun MonkRoot(vm: LiteRtViewModel) {
    val view = LocalView.current
    val windowBg = Lr.Bg
    val lightBars = Lr.theme == AuraTheme.LUMINOUS
    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        window.decorView.setBackgroundColor(windowBg.toArgb())
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = lightBars
            isAppearanceLightNavigationBars = lightBars
        }
    }
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(Lr.Bg)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(
                WindowInsets.navigationBars.exclude(WindowInsets.ime)
                    .union(WindowInsets.ime)
            )
    ) {
        val wide = maxWidth >= 600.dp
        vm.portrait = maxHeight > maxWidth
        // 21:9 cover (Fold 8 Ultra outer display is ~409dp wide, so a 360dp cutoff misses it).
        val cover = CoverPosture.isCover(maxWidth.value, maxHeight.value)
        vm.coverScreen = cover
        FocusSessionHost(vm, cover)
        if (cover) {
            CoverGlance(vm)
            return@BoxWithConstraints
        }
        Column(Modifier.fillMaxSize()) {
            ErrorBanner(vm)
            if (wide) {
                Row(Modifier.fillMaxSize()) {
                    LeftRail(vm)
                    Column(Modifier.fillMaxSize()) {
                        TopBar(vm)
                        Box(Modifier.weight(1f).fillMaxWidth()) {
                            when (vm.tab) {
                                AppTab.Chat -> ChatPane(vm)
                                AppTab.Focus -> FocusPane(vm)
                                AppTab.Note -> NotePane(vm)
                                AppTab.Bench -> BenchPane(vm)
                                AppTab.Models -> ModelsPane(vm)
                            }
                        }
                    }
                }
            } else {
                Column(Modifier.fillMaxSize()) {
                    TopBar(vm)
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        when (vm.tab) {
                            AppTab.Chat -> ChatPane(vm)
                            AppTab.Focus -> FocusPane(vm)
                            AppTab.Note -> NotePane(vm)
                            AppTab.Bench -> BenchPane(vm)
                            AppTab.Models -> ModelsPane(vm)
                        }
                    }
                    BottomRail(vm)
                }
            }
        }
        // Reading mode is an exclusive full-screen route: suppress other overlays while it is open.
        val reading = vm.readingText
        if (reading != null) {
        ReadingOverlay(vm, reading, Modifier.align(Alignment.BottomCenter))
        } else {
        if (vm.showSettings) SettingsSheet(vm)
        if (vm.showAddHf) AddHfDialog(vm)
        }
        }
}

@Composable
private fun LeftRail(vm: LiteRtViewModel) {
    Column(
    Modifier
    .width(Lr.RailWidth)
    .fillMaxHeight()
    .background(Lr.Bg)
    .border(width = 1.dp, color = Lr.Line)
    .padding(horizontal = 10.dp),
    horizontalAlignment = Alignment.Start
    ) {
    Spacer(Modifier.height(14.dp))
    LotusLogo(Modifier.size(26.dp), tint = Lr.Accent)
    Spacer(Modifier.height(8.dp))
    Text("MonkLM", color = Lr.Text, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, letterSpacing = 0.3.sp)
    Text("Local · private", color = Lr.Faint, fontSize = 10.sp, modifier = Modifier.padding(top = 1.dp))
    Text(
    if (vm.modelLoaded) "${vm.activeModelName} · Ready" else "No model loaded",
    color = if (vm.modelLoaded) Lr.Green else Lr.Muted,
    fontSize = 10.sp,
    maxLines = 1,
    overflow = TextOverflow.Ellipsis
    )
    Spacer(Modifier.height(14.dp))
    AppTab.entries.forEach { t ->
    RailItem(
    icon = tabIcon(t),
    label = t.label,
    selected = vm.tab == t,
    onClick = { vm.selectTab(t) }
    )
    }
    Spacer(Modifier.weight(1f))
    IconButton(onClick = { vm.showSettings = true }) {
    Icon(Icons.Outlined.Settings, contentDescription = "Settings", tint = Lr.Muted, modifier = Modifier.size(18.dp))
    }
    Spacer(Modifier.height(8.dp))
    }
    }

@Composable
private fun BottomRail(vm: LiteRtViewModel) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(56.dp)
            .background(Lr.Bg)
            .border(width = 1.dp, color = Lr.Line)
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppTab.entries.forEach { t ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { vm.selectTab(t) }
                    .padding(vertical = 6.dp)
            ) {
                Icon(
                    tabIcon(t),
                    contentDescription = t.label,
                    tint = if (vm.tab == t) Lr.Accent else Lr.Faint,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    t.label,
                    color = if (vm.tab == t) Lr.Text else Lr.Faint,
                    fontSize = 10.sp,
                    fontWeight = if (vm.tab == t) FontWeight.Medium else FontWeight.Normal
                )
            }
        }
    }
}

@Composable
private fun RailItem(icon: ImageVector, label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
    verticalAlignment = Alignment.CenterVertically,
    modifier = Modifier
    .fillMaxWidth()
    .padding(vertical = 2.dp)
    .clip(RoundedCornerShape(12.dp))
    .background(if (selected) Lr.AccentSoft else Color.Transparent)
    .clickable(onClick = onClick)
    .padding(horizontal = 8.dp, vertical = 8.dp)
    ) {
    Icon(icon, contentDescription = label, tint = if (selected) Lr.Accent else Lr.Faint, modifier = Modifier.size(16.dp))
    Spacer(Modifier.width(8.dp))
    Text(label, color = if (selected) Lr.Text else Lr.Faint, fontSize = 12.sp, maxLines = 1)
    }
}

private fun tabIcon(t: AppTab): ImageVector = when (t) {
    AppTab.Chat -> Icons.Outlined.ChatBubbleOutline
    AppTab.Focus -> Icons.Outlined.SelfImprovement
    AppTab.Note -> Icons.AutoMirrored.Outlined.Notes
    AppTab.Bench -> Icons.Outlined.BarChart
    AppTab.Models -> Icons.Outlined.Storage
}

@Composable
private fun TopBar(vm: LiteRtViewModel) {
 if (vm.tab == AppTab.Chat && vm.chatOpen) {
 Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
 IconButton(onClick = { vm.chatOpen = false; vm.readingText = null }) {
 Icon(Icons.Outlined.Close, contentDescription = "Close chat", tint = Lr.Text, modifier = Modifier.size(20.dp))
 }
 Spacer(Modifier.weight(1f))
 Text(
 if (vm.modelLoaded) vm.activeModelName else "No model",
 color = Lr.Muted,
 fontSize = 12.sp,
 maxLines = 1,
 overflow = TextOverflow.Ellipsis,
 modifier = Modifier
 .widthIn(max = 220.dp)
 .clip(RoundedCornerShape(999.dp))
 .border(1.dp, Lr.Line, RoundedCornerShape(999.dp))
 .clickable { vm.goToModels() }
 .padding(horizontal = 12.dp, vertical = 6.dp)
 )
 }
 return
 }
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                LotusLogo(Modifier.size(26.dp), tint = Lr.Accent)
                Spacer(Modifier.width(8.dp))
                Column {
                    Text("MonkLM", color = Lr.Text, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, letterSpacing = 0.4.sp)
                    Text("local · private · calm", color = Lr.Faint, fontSize = 11.sp, maxLines = 1)
                    vm.backendNote?.let { note ->
                        Text(note, color = Lr.Muted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
        if (vm.tab != AppTab.Focus && vm.tab != AppTab.Note) {
            EngineStatusPill(vm)
            Spacer(Modifier.width(6.dp))
            StatusPill(text = vm.displayBackend(), fg = Lr.Muted, bg = Lr.Surface)
        }
        IconButton(onClick = { vm.showSettings = true }) {
            Icon(Icons.Outlined.Settings, contentDescription = "Settings", tint = Lr.Muted, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun ErrorBanner(vm: LiteRtViewModel) {
    val err = vm.dismissibleError ?: return
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Lr.Danger.copy(alpha = 0.14f))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            err,
            color = Lr.Danger,
            fontSize = 12.sp,
            modifier = Modifier.weight(1f),
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            "Copy",
            color = Lr.Accent,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .clickable { vm.copyToClipboard("error", err) }
                .padding(horizontal = 8.dp)
        )
        Text(
            "Dismiss",
            color = Lr.Muted,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .clickable { vm.dismissibleError = null }
                .padding(horizontal = 8.dp)
        )
    }
    if (vm.enginePhase is EnginePhase.Error) {
        Row(
            Modifier.padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "Retry on GPU",
                color = Lr.Accent,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clickable { vm.retryLoad(UiBackend.GPU) }.padding(vertical = 4.dp)
            )
            Text(
                "Retry on CPU",
                color = Lr.Accent,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clickable { vm.retryLoad(UiBackend.CPU) }.padding(vertical = 4.dp)
            )
        }
    }
}

private fun launchSpeech(speech: ActivityResultLauncher<Intent>, vm: LiteRtViewModel) {
    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to MonkLM")
    }
    runCatching { speech.launch(intent) }.onFailure {
        vm.dismissibleError = "Voice input isn't available on this device"
    }
}

@Composable
private fun ChatPane(vm: LiteRtViewModel) {
 if (!vm.chatOpen && vm.chatCoverFraction != 0f) vm.chatCoverFraction = 0f
 if (!vm.chatOpen) HomePane(vm) else ConversationPane(vm)
}

@Composable
private fun HomePane(vm: LiteRtViewModel) {
 // Scenic cover: the waters canvas, the greeting, and the composer floating over it.
 // The model status sits in a small corner chip instead of a full card, so the scene stays open.
 val motionOn = vm.ambientMotion
 val clockMs = vm.frameClockMs
 val breathe: Float
 val drift: Float
 if (motionOn) {
 breathe = 0.97f + 0.11f * sin(2.0 * Math.PI * (clockMs % 8000L) / 8000.0).toFloat()
 drift = (clockMs % 24000L) / 24000f
 } else {
 breathe = 1f
 drift = 0f
 }
 val day = vm.auraTheme == AuraTheme.LUMINOUS
 Box(Modifier.fillMaxSize()) {
 MonkWatersScene(Modifier.fillMaxSize(), drift = drift, breathe = breathe)
 if (day) {
 Canvas(Modifier.fillMaxSize()) {
 drawRect(Brush.verticalGradient(listOf(Lr.AuraWarm.copy(alpha = 0.55f), Color.Transparent, Lr.Aura.copy(alpha = 0.45f))))
 }
 }
 Column(Modifier.fillMaxSize()) {
 Column(
 Modifier
 .weight(1f)
 .fillMaxWidth()
 .verticalScroll(rememberScrollState())
 .padding(horizontal = 22.dp)
 ) {
 Spacer(Modifier.height(26.dp))
 Text(
 "How can I help you today?",
 color = Lr.Text,
 fontFamily = FontFamily.Serif,
 fontSize = 32.sp,
 lineHeight = 38.sp
 )
 Spacer(Modifier.height(8.dp))
 Text("Start a new chat or continue your last one.", color = Lr.Muted, fontSize = 14.sp)
 Spacer(Modifier.height(22.dp))
 val last = vm.messages.lastOrNull { it.role == MsgRole.Assistant }
 if (last != null) {
 Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
 ChatBubble(vm.messages.last { it.role == MsgRole.User }.text, mine = true)
 ChatBubble(last.text, mine = false)
 }
 Spacer(Modifier.height(22.dp))
 }
 val dayLabel = java.time.LocalDate.now()
 .format(java.time.format.DateTimeFormatter.ofPattern("EEE d MMM", Locale.US))
 Row(
 Modifier
 .fillMaxWidth()
 .clip(RoundedCornerShape(Lr.CardRadius))
 .background(Lr.Surface)
 .border(1.dp, Lr.Line, RoundedCornerShape(Lr.CardRadius))
 .clickable { vm.chatOpen = true }
 .padding(horizontal = 16.dp, vertical = 14.dp),
 verticalAlignment = Alignment.CenterVertically
 ) {
 Column(Modifier.weight(1f)) {
 Text("Today's session", color = Lr.Text, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
 Text(dayLabel, color = Lr.Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 2.dp))
 }
 Text(
 if (vm.modelLoaded) "Ready" else "Off",
 color = if (vm.modelLoaded) Lr.Green else Lr.Amber,
 fontSize = 12.sp,
 fontWeight = FontWeight.SemiBold,
 modifier = Modifier
 .clip(RoundedCornerShape(999.dp))
 .background(if (vm.modelLoaded) Lr.GreenBg else Lr.AmberBg)
 .padding(horizontal = 10.dp, vertical = 5.dp)
 )
 Spacer(Modifier.width(10.dp))
 Text(
 "Open",
 color = Lr.AccentOn,
 fontSize = 12.sp,
 fontWeight = FontWeight.SemiBold,
 modifier = Modifier
 .clip(RoundedCornerShape(999.dp))
 .background(Lr.Accent)
 .clickable { vm.chatOpen = true }
 .padding(horizontal = 14.dp, vertical = 7.dp)
 )
 }
 Spacer(Modifier.height(18.dp))
 }
 ChatComposer(vm)
 }
 }
}

@Composable
private fun HomeStatusChip(vm: LiteRtViewModel) {
 val phase = vm.enginePhase
 val (fg, bg) = when (phase) {
 is EnginePhase.Initializing -> Lr.Amber to Lr.AmberBg
 is EnginePhase.Ready -> Lr.Green to Lr.GreenBg
 is EnginePhase.Error -> Lr.Danger to Lr.Danger.copy(alpha = 0.16f)
 else -> Lr.Accent to Lr.Surface
 }
 val label = when {
 phase is EnginePhase.Initializing -> "Loading"
 phase is EnginePhase.Error -> "Error"
 vm.modelLoaded -> vm.displayBackend()
 else -> "Off"
 }
 Row(
 verticalAlignment = Alignment.CenterVertically,
 modifier = Modifier
 .clip(RoundedCornerShape(999.dp))
 .background(bg.copy(alpha = 0.9f))
 .clickable { if (vm.modelLoaded) vm.goToModels() else vm.loadModel() }
 .padding(horizontal = 10.dp, vertical = 6.dp)
 ) {
 Box(Modifier.size(7.dp).clip(RoundedCornerShape(999.dp)).background(fg))
 Spacer(Modifier.width(6.dp))
 Text(label, color = fg, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
 }
}

@Composable
private fun ChatBubble(text: String, mine: Boolean) {
 Row(Modifier.fillMaxWidth(), horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start) {
 Text(
 text,
 color = if (mine) Lr.AccentOn else Lr.Text,
 fontSize = 14.sp,
 modifier = Modifier
 .widthIn(max = 320.dp)
 .clip(
 if (mine) RoundedCornerShape(16.dp, 16.dp, 5.dp, 16.dp)
 else RoundedCornerShape(16.dp, 16.dp, 16.dp, 5.dp)
 )
 .background(if (mine) Lr.Accent else Lr.Surface)
 .padding(horizontal = 14.dp, vertical = 10.dp)
 )
 }
}

@Composable
private fun ConversationPane(vm: LiteRtViewModel) {
 BoxWithConstraints(Modifier.fillMaxSize()) {
   val twoPane = maxWidth >= 720.dp
   if (twoPane) {
     Row(Modifier.fillMaxSize()) {
       Column(Modifier.weight(1f).fillMaxHeight()) { ConversationBody(vm) }
       Column(
         Modifier.width(340.dp).fillMaxHeight().padding(top = 8.dp, end = 8.dp),
         verticalArrangement = Arrangement.Bottom
       ) { ChatComposer(vm) }
     }
   } else {
     Column(Modifier.fillMaxSize()) {
       Box(Modifier.weight(1f).fillMaxWidth()) { ConversationBody(vm) }
       ChatComposer(vm)
     }
   }
 }
}

@Composable
private fun ConversationBody(vm: LiteRtViewModel) {
 val listState = rememberLazyListState()
    val lastText = vm.messages.lastOrNull()?.text?.length ?: 0
    LaunchedEffect(vm.messages.size, vm.sending, lastText) {
        if (vm.messages.isEmpty()) return@LaunchedEffect
        val last = vm.messages.lastIndex
        val nearBottom = !listState.canScrollForward ||
            listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index == last
        if (nearBottom || vm.sending) {
            listState.scrollToItem(last)
        }
    }
    LaunchedEffect(listState) {
        snapshotFlow {
            val info = listState.layoutInfo
            val viewport = info.viewportEndOffset - info.viewportStartOffset
            ChatOcclusion.fraction(
                listState.firstVisibleItemIndex,
                listState.firstVisibleItemScrollOffset,
                viewport
            )
        }.collect { vm.chatCoverFraction = it }
    }
    Column(Modifier.fillMaxSize()) {
        ActiveModelCard(vm)
        ModeSelector(vm)
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(top = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 8.dp)
        ) {
            if (vm.messages.isEmpty()) {
                item {
                    Text(
                        if (vm.modelLoaded) "Message below — fully on-device."
                        else "Load a model, then ask anything.",
                        color = Lr.Faint,
                        fontSize = 13.sp,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp)
                    )
                }
            }
            items(vm.messages, key = { it.id }) { m ->
                if (m.role == MsgRole.User) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        Column(
                            Modifier
                                .widthIn(max = 320.dp)
                                .clip(RoundedCornerShape(16.dp, 16.dp, 5.dp, 16.dp))
                                .background(Lr.Accent)
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            if (!m.attachmentLabel.isNullOrBlank()) {
                                Text(
                                    m.attachmentLabel!!,
                                    color = Lr.AccentOn.copy(alpha = 0.75f),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(Modifier.height(4.dp))
                            }
                            Text(
                                m.text,
                                color = Lr.AccentOn,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                } else {
                    Column(
                        Modifier
                            .widthIn(max = 400.dp)
                            .clip(RoundedCornerShape(16.dp, 16.dp, 16.dp, 5.dp))
                            .background(Lr.Surface)
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        MarkdownBubble(m.text, vm.readingMode) { label, code -> vm.copyToClipboard(label, code) }
                         if (!vm.readingMode) Row(
                            Modifier.fillMaxWidth().padding(top = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (!m.meta.isNullOrBlank()) {
                                Text(
                                    m.meta!!,
                                    color = Lr.Muted,
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace,
                                    modifier = Modifier.weight(1f)
                                )
                            } else Spacer(Modifier.weight(1f))
                            Icon(
                                Icons.Outlined.ContentCopy,
                                contentDescription = "Copy message",
                                tint = Lr.Muted,
                                modifier = Modifier
                                    .size(16.dp)
                                    .clickable { vm.copyToClipboard("message", m.text) }
                            )
                        }
                    }
                }
            }
            if (vm.sending) {
                item {
                    val label = if (vm.stressActive && vm.stressTotal > 0) {
                        "Stress ${vm.stressTurn}/${vm.stressTotal}…"
                    } else "Thinking on-device…"
                    Text(label, color = Lr.Muted, fontSize = 12.sp)
                }
            }
        }
        val showLiveStats = vm.modelLoaded || vm.sending || vm.tokPerSec > 0f || vm.ttftMs >= 0
        if (showLiveStats) {
            Row(
                Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StatChip(
                    Icons.Outlined.Bolt,
                    String.format(Locale.US, "%.1f", vm.tokPerSec),
                    "tok/s",
                    Modifier.weight(1f)
                )
                StatChip(
                    Icons.Outlined.Timer,
                    if (vm.ttftMs >= 0) vm.ttftMs.toString() else "—",
                    "ms",
                    Modifier.weight(1f)
                )
                StatChip(Icons.Outlined.Memory, vm.rssMb.toString(), "MB", Modifier.weight(1f))
                }
                }
                }
                }

@Composable
private fun ModeSelector(vm: LiteRtViewModel) {
    Row(
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ChatModes.ALL.forEach { mode ->
            val sel = vm.chatModeId == mode.id
            Text(
                mode.label,
                color = if (sel) Lr.AccentOn else Lr.Muted,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (sel) Lr.Accent else Lr.Surface)
                    .clickable { vm.setChatMode(mode.id) }
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            )
        }
        Text(
            "Clear",
            color = Lr.Danger,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .clickable { vm.clearChat() }
                .padding(horizontal = 8.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun ActiveModelCard(vm: LiteRtViewModel) {
    val kv = vm.kvTokens
    val max = vm.maxTokens.coerceAtLeast(1)
    val kvPct = (kv / max.toFloat()).coerceIn(0f, 1f)
    val downloading = vm.modelCards.firstOrNull { it.mode == ModelMode.Downloading }
    val shortName = vm.activeModelName
        .removeSuffix(" SM8850")
        .removeSuffix(" sm8850")
        .ifBlank { "No model" }
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Lr.Surface)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        shortName,
                        color = Lr.Text,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(Modifier.width(8.dp))
                    StatusPill(
                        if (vm.modelLoaded) vm.displayBackend() else "Off",
                        if (vm.modelLoaded) Lr.Green else Lr.Amber,
                        if (vm.modelLoaded) Lr.GreenBg else Lr.AmberBg
                    )
                }
                Text(
                    when (val phase = vm.enginePhase) {
                        is EnginePhase.Initializing -> phase.progressMessage
                        is EnginePhase.Ready -> "KV $kv/$max · ${phase.backend}"
                        else -> if (vm.modelLoaded) "KV $kv/$max · ${vm.displayBackend()}"
                        else "Tap Load · ${vm.selectedBackend.wire}"
                    },
                    color = Lr.Muted,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(top = 3.dp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            if (vm.enginePhase is EnginePhase.Initializing) {
                LoadingChip()
            } else {
                Pill(if (vm.modelLoaded) "Change" else "Load", outlined = true) {
                    if (vm.modelLoaded) vm.goToModels() else vm.loadModel()
                }
            }
        }
        Box(
            Modifier
                .padding(top = 8.dp)
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(Lr.Surface2)
        ) {
            Box(
                Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(if (vm.modelLoaded) kvPct.coerceAtLeast(0.02f) else 0.02f)
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (vm.modelLoaded) Lr.Water else Lr.Line)
            )
        }
        if (downloading != null) {
            Row(
                Modifier
                    .padding(top = 10.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Lr.Surface2)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Outlined.Download, null, tint = Lr.Amber, modifier = Modifier.size(14.dp))
                Column(Modifier.weight(1f).padding(horizontal = 8.dp)) {
                    Text(
                        "${downloading.name}  ${(downloading.progress * 100).toInt()}%",
                        color = Lr.Text,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    LinearProgressIndicator(
                        progress = { downloading.progress },
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .fillMaxWidth()
                            .height(3.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = Lr.Amber,
                        trackColor = Lr.Surface2
                    )
                }
                Text(
                    if (downloading.supportsResume) "Pause" else "Cancel",
                    color = Lr.Amber,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable {
                        downloading.preset?.let { vm.startDownload(it) }
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChatComposer(vm: LiteRtViewModel) {
    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        vm.setPendingImage(uri)
    }
    val pickAudio = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        vm.setPendingAudio(uri)
    }
    val pickDoc = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        vm.setPendingDocument(uri)
    }
    var showAttachMenu by remember { mutableStateOf(false) }
    var showTools by remember { mutableStateOf(false) }
    val ctx = LocalContext.current
    val speech = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode != Activity.RESULT_OK) return@rememberLauncherForActivityResult
        val said = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.trim().orEmpty()
        if (said.isEmpty()) return@rememberLauncherForActivityResult
        vm.draft = if (vm.draft.isBlank()) said else vm.draft.trimEnd() + " " + said
        vm.chatOpen = true
    }
    val micPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) launchSpeech(speech, vm) else vm.dismissibleError = "Microphone permission is needed for voice input"
    }

    Column(
    Modifier
    .fillMaxWidth()
    .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        if (vm.pendingAttachments.isNotEmpty()) {
            FlowRow(
                Modifier.padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                vm.pendingAttachments.forEachIndexed { idx, a ->
                    val label = when (a.kind) {
                        AttachmentKind.Image -> "Image · ${a.label}"
                        AttachmentKind.Audio -> "Audio · ${a.label}"
                        AttachmentKind.Document -> "Doc · ${a.label} ~${a.estimatedTokens}tok"
                    }
                    Row(
                        Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(Lr.WaterSoft)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            label,
                            color = Lr.Water,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 180.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            Icons.Outlined.Close,
                            null,
                            tint = Lr.Muted,
                            modifier = Modifier
                                .size(12.dp)
                                .clickable { vm.removePendingAttachment(idx) }
                        )
                    }
                }
            }
        }

        if (showAttachMenu) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "Photo" to { pickImage.launch("image/*") },
                    "Audio" to { pickAudio.launch("audio/*") },
                    "File" to {
                        pickDoc.launch(
                            arrayOf(
                                "text/*",
                                "application/pdf",
                                "application/json",
                                "text/csv",
                                "text/markdown",
                                "*/*"
                            )
                        )
                    }
                ).forEach { (label, action) ->
                    Text(
                        label,
                        color = Lr.AccentOn,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(Lr.Accent)
                            .clickable {
                                action()
                                showAttachMenu = false
                            }
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
                Text(
                    "Cancel",
                    color = Lr.Muted,
                    fontSize = 12.sp,
                    modifier = Modifier
                        .clickable { showAttachMenu = false }
                        .padding(horizontal = 8.dp, vertical = 7.dp)
                )
            }
        }

        val canSend = vm.draft.isNotBlank() || vm.pendingAttachments.isNotEmpty()
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(Lr.Surface.copy(alpha = 0.55f))
                .border(1.dp, Lr.Line.copy(alpha = 0.7f), RoundedCornerShape(28.dp))
                .padding(start = 4.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            IconButton(
                onClick = { showAttachMenu = !showAttachMenu },
                modifier = Modifier.size(44.dp)
            ) {
                Icon(
                    Icons.Outlined.AttachFile,
                    contentDescription = "Attach",
                    tint = if (showAttachMenu || vm.pendingAttachments.isNotEmpty()) Lr.Accent else Lr.Muted
                )
            }
            BasicTextField(
                value = vm.draft,
                onValueChange = { vm.draft = it },
                textStyle = TextStyle(color = Lr.Text, fontSize = 16.sp),
                cursorBrush = SolidColor(Lr.Accent),
                maxLines = 5,
                modifier = Modifier
                    .weight(1f)
                    .padding(bottom = 12.dp, top = 12.dp, end = 8.dp),
                decorationBox = { inner ->
                    Box {
                        if (vm.draft.isEmpty()) {
                            Text(
                                when {
                                    vm.pendingAttachments.any { it.kind == AttachmentKind.Image } ->
                                        "Ask about the image…"
                                    vm.pendingAttachments.any { it.kind == AttachmentKind.Document } ->
                                        "Ask about the document…"
                                    else -> "Ask anything"
                                },
                                color = Lr.Faint,
                                fontSize = 16.sp
                            )
                        }
                        inner()
                    }
                }
            )
            IconButton(
                onClick = {
                    val granted = ContextCompat.checkSelfPermission(
                        ctx, Manifest.permission.RECORD_AUDIO
                    ) == PackageManager.PERMISSION_GRANTED
                    if (granted) launchSpeech(speech, vm) else micPerm.launch(Manifest.permission.RECORD_AUDIO)
                },
                modifier = Modifier.size(40.dp)
            ) {
                Icon(Icons.Outlined.Mic, contentDescription = "Voice input", tint = Lr.Muted, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(4.dp))
            if (vm.sending) {
                Box(
                    Modifier
                        .padding(bottom = 2.dp)
                        .size(40.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Lr.Danger.copy(alpha = 0.22f))
                        .clickable { vm.cancelGeneration() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.Close, contentDescription = "Stop", tint = Lr.Danger, modifier = Modifier.size(18.dp))
                }
            } else {
                Box(
                    Modifier
                        .padding(bottom = 2.dp)
                        .size(40.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (!canSend) Lr.Accent.copy(alpha = 0.35f) else Lr.Accent)
                        .clickable(enabled = canSend) { vm.sendPrompt() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.AutoMirrored.Outlined.Send,
                        contentDescription = "Send",
                        tint = Lr.AccentOn,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Row(
            Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                if (showTools) "Hide tools" else "Tools",
                color = Lr.Faint,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .clickable { showTools = !showTools }
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
            if (vm.benchRepeat != 1) {
                Text(
                    "${vm.benchRepeat}×",
                    color = Lr.Amber,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }
            Spacer(Modifier.weight(1f))
            if (vm.modelLoaded) {
                Tiny("Reset KV") { vm.resetKv() }
                Tiny("Purge", danger = true) { vm.stopAndPurge() }
            } else {
                Tiny("Load") { vm.loadModel() }
            }
        }

        if (showTools) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("Repeat", color = Lr.Faint, fontSize = 11.sp)
                listOf(1, 10, 100).forEach { n ->
                    val selected = vm.benchRepeat == n
                    Text(
                        "${n}×",
                        color = if (selected) Lr.AccentOn else Lr.Muted,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (selected) Lr.Accent else Lr.Surface)
                            .clickable { vm.benchRepeat = n }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
                Tiny("Export .md") { vm.exportActiveChatMarkdown() }
                Tiny("Models") { vm.goToModels() }
            }
        }
    }
}

/** "Monk by the Water": dark sky-to-water gradient, drifting ripples, and a seated monk silhouette. */
@Composable
private fun MonkWatersScene(modifier: Modifier = Modifier, drift: Float = 0f, breathe: Float = 1f) {
 Canvas(modifier) {
 val w = size.width
 val h = size.height
 val horizon = h * 0.46f
 val day = Lr.theme == AuraTheme.LUMINOUS
 val skyTop = if (day) Lr.AuraWarm else Lr.BgDeep
 val skyMid = if (day) Lr.Bg else Lr.SurfaceStrong
 val waterTop = if (day) Lr.WaterSoft else Lr.Water.copy(alpha = 0.55f)
 val waterBot = if (day) Lr.Aura else Lr.BgDeep
 drawRect(Brush.verticalGradient(listOf(skyTop, skyMid, waterTop), endY = horizon + h * 0.06f))
 // Low sun, sitting just above the horizon.
 val sun = Offset(w * 0.62f, horizon - h * 0.05f)
 drawCircle(
 Brush.radialGradient(listOf(Lr.Gold.copy(alpha = if (day) 0.85f else 0.55f), Color.Transparent), center = sun, radius = w * 0.22f),
 radius = w * 0.22f,
 center = sun
 )
 drawCircle(Lr.Gold, radius = w * 0.045f, center = sun)
 drawRect(
 Brush.verticalGradient(listOf(waterTop, waterBot), startY = horizon, endY = h),
 topLeft = Offset(0f, horizon),
 size = Size(w, h - horizon)
 )
 for (i in 0 until 8) {
 val t = i / 7f
 val y = horizon + (h - horizon) * (0.10f + t * 0.78f)
 val phase = drift * 6.28318f + i * 0.9f
 val len = w * (0.16f + 0.30f * kotlin.math.abs(sin(phase + i * 1.7f)) * (1f - 0.45f * t))
 val x = w * 0.62f + (w * 0.30f) * sin(phase + i * 1.7f) - len / 2f
 drawLine(
 color = Lr.Water.copy(alpha = 0.14f + 0.22f * (1f - t)),
 start = Offset(x, y),
 end = Offset(x + len, y + 2.5f * sin(phase * 1.3f)),
 strokeWidth = 1.6f + 1.6f * (1f - t),
 cap = StrokeCap.Round
 )
 }
 // Far shore: low hills on the left, trees on the right.
 val hill = androidx.compose.ui.graphics.Path().apply {
 moveTo(0f, horizon)
 cubicTo(w * 0.10f, horizon - h * 0.05f, w * 0.20f, horizon - h * 0.09f, w * 0.32f, horizon - h * 0.03f)
 cubicTo(w * 0.40f, horizon + h * 0.01f, w * 0.46f, horizon - h * 0.02f, w * 0.52f, horizon)
 lineTo(0f, horizon + h * 0.02f)
 close()
 }
 drawPath(hill, Lr.SurfaceStrong.copy(alpha = if (day) 0.55f else 0.8f))
 for (k in 0 until 5) {
 val tx = w * (0.74f + k * 0.05f)
 val th = h * (0.10f + (k % 3) * 0.02f)
 drawLine(
 color = Lr.SurfaceStrong.copy(alpha = 0.9f),
 start = Offset(tx, horizon),
 end = Offset(tx, horizon - th),
 strokeWidth = 2.4f,
 cap = StrokeCap.Round
 )
 drawCircle(Lr.SurfaceStrong.copy(alpha = 0.85f), radius = 7f + (k % 2) * 3f, center = Offset(tx, horizon - th))
 }
 // The seated figure, dark against the water.
 val bx = w * 0.30f
 val by = horizon + (h - horizon) * 0.16f
 drawOval(Lr.BgDeep.copy(alpha = 0.35f), topLeft = Offset(bx - 46f, by + 6f), size = Size(92f, 16f))
 drawOval(Lr.BgDeep, topLeft = Offset(bx - 24f * breathe, by - 52f * breathe), size = Size(48f * breathe, 66f * breathe))
 drawCircle(Lr.BgDeep, radius = 12f, center = Offset(bx, by - 62f * breathe))
 }
}

@Composable
private fun FocusSessionHost(vm: LiteRtViewModel, cover: Boolean) {
    val ctx = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var lifeActive by remember { mutableStateOf(lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) }
    DisposableEffect(lifecycle) {
        val obs = LifecycleEventObserver { _, e ->
            lifeActive = when (e) {
                Lifecycle.Event.ON_RESUME -> true
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> false
                else -> lifeActive
            }
        }
        lifecycle.addObserver(obs)
        onDispose { lifecycle.removeObserver(obs) }
    }
    val pm = remember(ctx) { ctx.getSystemService(Context.POWER_SERVICE) as? PowerManager }
    var powerSave by remember { mutableStateOf(pm?.isPowerSaveMode == true) }
    DisposableEffect(ctx) {
        val filter = IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, i: Intent?) {
                powerSave = pm?.isPowerSaveMode == true
            }
        }
        ContextCompat.registerReceiver(ctx, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        onDispose { runCatching { ctx.unregisterReceiver(receiver) } }
    }
    var animatorOff by remember { mutableStateOf(false) }
    LaunchedEffect(lifeActive) {
        animatorOff = runCatching {
            Settings.Global.getFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        }.getOrDefault(1f) == 0f
    }
    val onFocusSurface = vm.tab == AppTab.Focus || cover
    val overlay = if (cover) 0f else vm.focusCovered
    val audioOn = FocusAmbiencePolicy.shouldPlayAudio(
        focusRunning = vm.focusRunning,
        waterSounds = vm.focusWaterSounds,
        lifeActive = lifeActive,
        powerSave = powerSave,
        animatorOff = animatorOff,
        overlayFraction = overlay,
        onFocusTab = onFocusSurface
    )
    val motionOn = FocusAmbiencePolicy.shouldAnimate(
        motionPref = vm.focusMotion,
        lifeActive = lifeActive,
        powerSave = powerSave,
        animatorOff = animatorOff,
        focusRunning = vm.focusRunning,
        overlayFraction = overlay
    )
    if (vm.ambientMotion != motionOn) vm.ambientMotion = motionOn
    DisposableEffect(audioOn) {
        if (audioOn) FocusAmbience.start(ctx) else FocusAmbience.stop()
        onDispose { FocusAmbience.stop() }
    }
    FrameClockTicker { if (motionOn) vm.frameClockMs = it }
}

@Composable
private fun CoverGlance(vm: LiteRtViewModel) {
    val sessionActive = vm.focusRunning || vm.focusRemainingSec != vm.focusDurationSec
    val openFocus = Modifier.clickable(
        indication = null,
        interactionSource = remember { MutableInteractionSource() }
    ) { vm.selectTab(AppTab.Focus) }
    Box(
        Modifier
            .fillMaxSize()
            .background(Lr.Bg)
            .then(openFocus)
            .padding(horizontal = 28.dp),
        contentAlignment = Alignment.Center
    ) {
        if (!sessionActive) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Focus", color = Lr.Muted, fontSize = 12.sp, letterSpacing = 2.sp)
                Spacer(Modifier.height(16.dp))
                Text(
                    "A minute counts.",
                    color = Lr.Text,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Light,
                    fontFamily = FontFamily.Serif
                )
                Spacer(Modifier.height(8.dp))
                Text("Tap to open Focus", color = Lr.Faint, fontSize = 13.sp)
            }
        } else {
            val motionOn = vm.ambientMotion
            val phase = if (motionOn) (vm.frameClockMs % 9000L) / 9000f else 0f
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Text(
                    "Focus · ${vm.focusDurationSec / 60} min",
                    color = Lr.Muted,
                    fontSize = 12.sp,
                    letterSpacing = 1.5.sp
                )
                Spacer(Modifier.height(18.dp))
                Text(
                    vm.focusClockLabel(),
                    color = Lr.Text,
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Light,
                    letterSpacing = 1.sp
                )
                Spacer(Modifier.height(18.dp))
                Canvas(Modifier.fillMaxWidth().height(28.dp)) {
                    val y = size.height / 2f
                    val x = size.width * (0.12f + 0.28f * phase)
                    drawLine(
                        color = Lr.Water.copy(alpha = 0.9f),
                        start = Offset(x, y),
                        end = Offset(x + size.width * 0.42f, y + 1.5f * sin(phase * 6.28318f)),
                        strokeWidth = 2.4f,
                        cap = StrokeCap.Round
                    )
                }
                Spacer(Modifier.height(22.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                    CoverControl(
                        icon = if (vm.focusRunning) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                        label = if (vm.focusRunning) "Pause" else "Resume",
                        tint = Lr.Text,
                        on = vm.focusRunning
                    ) { vm.toggleFocus() }
                    CoverControl(
                        icon = Icons.Outlined.MusicNote,
                        label = if (vm.focusWaterSounds) "Ambient on" else "Ambient off",
                        tint = if (vm.focusWaterSounds) Lr.Water else Lr.Faint,
                        on = vm.focusWaterSounds
                    ) { vm.focusWaterSounds = !vm.focusWaterSounds }
                    CoverControl(
                        icon = Icons.Outlined.Notifications,
                        label = if (vm.focusBell) "Bell on" else "Bell off",
                        tint = if (vm.focusBell) Lr.Accent else Lr.Faint,
                        on = vm.focusBell
                    ) { vm.focusBell = !vm.focusBell }
                }
                Spacer(Modifier.height(16.dp))
                Text(coverEndCaption(vm), color = Lr.Faint, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun CoverControl(
    icon: ImageVector,
    label: String,
    tint: Color,
    on: Boolean,
    onClick: () -> Unit
) {
    Box(
        Modifier
            .size(52.dp)
            .clip(CircleShape)
            .border(1.6.dp, if (on) tint.copy(alpha = 0.75f) else Lr.Hairline, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun coverEndCaption(vm: LiteRtViewModel): String {
    if (vm.focusRemainingSec <= 0) return "Ended"
    val endMs = System.currentTimeMillis() + vm.focusRemainingSec * 1000L
    val fmt = remember { SimpleDateFormat("h:mm a", Locale.getDefault()) }
    return "Ends ${fmt.format(Date(endMs))}"
}

@Composable
private fun ReadingOverlay(vm: LiteRtViewModel, text: String, modifier: Modifier = Modifier) {
    val question = remember(text, vm.messages.size) {
        val idx = vm.messages.indexOfLast { it.role == MsgRole.Assistant && it.text == text }
        if (idx > 0) vm.messages.subList(0, idx).lastOrNull { it.role == MsgRole.User }?.text else null
    }
    val minutes = remember(text) { ReadingEstimate.minutes(text) }
    Box(
        modifier
            .fillMaxSize()
            .background(Lr.Bg.copy(alpha = 0.97f))
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() }
            ) {}
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Reading mode",
                    color = Lr.Text,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Lr.AccentSoft)
                        .border(1.dp, Lr.Accent.copy(alpha = 0.35f), RoundedCornerShape(999.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                )
                Spacer(Modifier.weight(1f))
                Text(
                    if (vm.readingMode) "On" else "Off",
                    color = if (vm.readingMode) Lr.Accent else Lr.Muted,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { vm.toggleReadingModeInChat() }
                        .padding(horizontal = 12.dp, vertical = 14.dp)
                )
                IconButton(onClick = { vm.readingText = null }) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close reading mode", tint = Lr.Text)
                }
            }
            Column(
                Modifier
                    .weight(1f)
                    .widthIn(max = 380.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(top = 18.dp, bottom = 12.dp)
            ) {
                if (!question.isNullOrBlank()) {
                    Text(
                        question,
                        color = Lr.Text,
                        fontSize = 14.sp,
                        lineHeight = 22.sp,
                        modifier = Modifier
                            .widthIn(max = 300.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Lr.AccentSoft)
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                    Spacer(Modifier.height(22.dp))
                }
                Text(
                    text,
                    color = Lr.Text,
                    fontFamily = FontFamily.Serif,
                    fontSize = 14.sp,
                    lineHeight = 26.sp
                )
            }
            Text(
                "$minutes min read · generated on-device",
                color = Lr.Faint,
                fontSize = 12.sp,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }
    }
}

@Composable
private fun FrameClockTicker(onTick: (Long) -> Unit) {
    LaunchedEffect(Unit) {
        while (true) withFrameNanos { onTick(it / 1_000_000L) }
    }
}

@Composable
private fun FocusDurationWheel(selectedMin: Int, enabled: Boolean, onSelect: (Int) -> Unit) {
 val options = listOf(5, 10, 15, 20, 25, 30, 45)
 val selectedIndex = options.indexOf(selectedMin).let { if (it < 0) 4 else it }
 val state = rememberLazyListState(initialFirstVisibleItemIndex = selectedIndex)
 val scope = rememberCoroutineScope()
 LaunchedEffect(selectedMin) {
 val target = options.indexOf(selectedMin)
 if (target >= 0 && state.firstVisibleItemIndex != target) state.animateScrollToItem(target)
 }
 Box(Modifier.fillMaxWidth().height(168.dp), contentAlignment = Alignment.Center) {
 Box(
 Modifier
 .fillMaxWidth()
 .height(56.dp)
 .clip(RoundedCornerShape(999.dp))
 .background(Lr.Surface.copy(alpha = 0.72f))
 .border(1.dp, Lr.Gold.copy(alpha = 0.45f), RoundedCornerShape(999.dp))
 )
 LazyColumn(
 state = state,
 modifier = Modifier.fillMaxWidth().height(168.dp),
 horizontalAlignment = Alignment.CenterHorizontally,
 contentPadding = PaddingValues(vertical = 56.dp),
 userScrollEnabled = enabled
 ) {
 itemsIndexed(options) { index, minutes ->
 val distance = kotlin.math.abs(index - selectedIndex)
 val sel = index == selectedIndex
 Text(
 "$minutes min",
 color = when {
 sel -> Lr.Text
 distance == 1 -> Lr.Muted
 else -> Lr.Faint
 },
 fontSize = if (sel) 24.sp else 15.sp,
 fontWeight = if (sel) FontWeight.Medium else FontWeight.Normal,
 fontFamily = FontFamily.Serif,
 modifier = Modifier
 .fillMaxWidth()
 .height(56.dp)
 .clickable(enabled = enabled) {
 scope.launch { state.animateScrollToItem(index) }
 onSelect(minutes)
 },
 textAlign = androidx.compose.ui.text.style.TextAlign.Center
 )
 }
 }
 }
}

@Composable
private fun FocusSessionCard(vm: LiteRtViewModel) {
 val started = vm.focusRunning || vm.focusRemainingSec < vm.focusDurationSec
 Column(
 Modifier
 .fillMaxWidth()
 .shadow(10.dp, RoundedCornerShape(28.dp))
 .clip(RoundedCornerShape(28.dp))
 .background(Lr.Surface.copy(alpha = 0.94f))
 .border(1.dp, Lr.Line, RoundedCornerShape(28.dp))
 .padding(horizontal = 20.dp, vertical = 22.dp),
 horizontalAlignment = Alignment.CenterHorizontally
 ) {
 Text(
 if (started) "REMAINING" else "READY",
 color = Lr.Gold,
 fontSize = 11.sp,
 letterSpacing = 2.sp,
 fontWeight = FontWeight.SemiBold
 )
 Text(
 vm.focusClockLabel(),
 color = Lr.Text,
 fontSize = 52.sp,
 fontWeight = FontWeight.Light,
 letterSpacing = 1.sp,
 fontFamily = FontFamily.Serif,
 modifier = Modifier.padding(top = 6.dp)
 )
 Text(
 "${vm.focusDurationSec / 60} minutes · one sitting",
 color = Lr.Muted,
 fontSize = 13.sp,
 modifier = Modifier.padding(top = 2.dp, bottom = 18.dp)
 )
 Text(
 "Begin focus",
 color = Lr.AccentOn,
 fontSize = 16.sp,
 fontWeight = FontWeight.SemiBold,
 modifier = Modifier
 .fillMaxWidth()
 .shadow(4.dp, RoundedCornerShape(999.dp))
 .clip(RoundedCornerShape(999.dp))
 .background(Lr.Accent)
 .clickable { vm.toggleFocus() }
 .padding(vertical = 15.dp),
 textAlign = androidx.compose.ui.text.style.TextAlign.Center
 )
 if (started) {
 Spacer(Modifier.height(10.dp))
 Text(
 "End session",
 color = Lr.Muted,
 fontSize = 13.sp,
 modifier = Modifier
 .clip(RoundedCornerShape(999.dp))
 .clickable { vm.resetFocus() }
 .padding(horizontal = 16.dp, vertical = 8.dp)
 )
 }
 }
}

@Composable
private fun FocusSettingsList(vm: LiteRtViewModel) {
 Column(
 Modifier
 .fillMaxWidth()
 .clip(RoundedCornerShape(22.dp))
 .background(Lr.Surface.copy(alpha = 0.78f))
 .border(1.dp, Lr.Line, RoundedCornerShape(22.dp))
 ) {
 FocusSettingRow("Ambient sound", vm.focusWaterSounds) {
 vm.focusWaterSounds = !vm.focusWaterSounds
 }
 Box(Modifier.fillMaxWidth().height(1.dp).background(Lr.Line))
 Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
 Text("Soundscape", color = Lr.Text, fontSize = 14.sp)
 Spacer(Modifier.height(8.dp))
 Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
 FocusSoundscape.entries.forEach { scape ->
 val sel = vm.focusSoundscape == scape
 Text(
 scape.label,
 color = if (sel) Lr.AccentOn else Lr.Text,
 fontSize = 12.sp,
 modifier = Modifier
 .clip(RoundedCornerShape(999.dp))
 .background(if (sel) Lr.Gold else Color.Transparent)
 .border(1.dp, if (sel) Lr.Gold else Lr.Line, RoundedCornerShape(999.dp))
 .clickable { vm.selectSoundscape(scape) }
 .padding(horizontal = 12.dp, vertical = 7.dp)
 )
 }
 }
 }
 Box(Modifier.fillMaxWidth().height(1.dp).background(Lr.Line))
 FocusSettingRow("Motion", vm.focusMotion, "Ambient scene · battery saver when off") {
 vm.focusMotion = !vm.focusMotion
 }
 }
}

@Composable
private fun FocusSettingRow(label: String, on: Boolean, caption: String? = null, onToggle: () -> Unit) {
 Row(
 Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 13.dp),
 verticalAlignment = Alignment.CenterVertically
 ) {
 Column(Modifier.weight(1f)) {
 Text(label, color = Lr.Text, fontSize = 14.sp)
 if (caption != null) Text(caption, color = Lr.Faint, fontSize = 11.sp, modifier = Modifier.padding(top = 2.dp))
 }
 Box(
 Modifier
 .width(44.dp)
 .height(26.dp)
 .clip(RoundedCornerShape(999.dp))
 .background(if (on) Lr.Accent else Lr.Line.copy(alpha = 0.55f))
 .clickable { onToggle() },
 contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart
 ) {
 Box(
 Modifier
 .padding(3.dp)
 .size(20.dp)
 .clip(CircleShape)
 .background(Color.White)
 )
 }
 }
}

@Composable
private fun FocusRunning(vm: LiteRtViewModel) {
 val total = vm.focusDurationSec.coerceAtLeast(1)
 val frac = (vm.focusRemainingSec.toFloat() / total).coerceIn(0f, 1f)
 Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
 Box(contentAlignment = Alignment.Center, modifier = Modifier.size(220.dp)) {
 Canvas(Modifier.fillMaxSize()) {
 val stroke = 8.dp.toPx()
 drawArc(
 color = Lr.Line,
 startAngle = -90f,
 sweepAngle = 360f,
 useCenter = false,
 style = androidx.compose.ui.graphics.drawscope.Stroke(stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round)
 )
 drawArc(
 color = Lr.Accent,
 startAngle = -90f,
 sweepAngle = 360f * frac,
 useCenter = false,
 style = androidx.compose.ui.graphics.drawscope.Stroke(stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round)
 )
 }
 Column(horizontalAlignment = Alignment.CenterHorizontally) {
 Text("REMAINING", color = Lr.Gold, fontSize = 11.sp, letterSpacing = 2.sp, fontWeight = FontWeight.SemiBold)
 Text(vm.focusClockLabel(), color = Lr.Text, fontSize = 40.sp, fontWeight = FontWeight.Light, fontFamily = FontFamily.Serif)
 }
 }
 Spacer(Modifier.height(22.dp))
 Text(
 "Pause",
 color = Lr.AccentOn,
 fontSize = 16.sp,
 fontWeight = FontWeight.SemiBold,
 modifier = Modifier
 .fillMaxWidth()
 .clip(RoundedCornerShape(999.dp))
 .background(Lr.Accent)
 .clickable { vm.toggleFocus() }
 .padding(vertical = 15.dp),
 textAlign = androidx.compose.ui.text.style.TextAlign.Center
 )
 Spacer(Modifier.height(10.dp))
 Text(
 "End session",
 color = Lr.Muted,
 fontSize = 13.sp,
 modifier = Modifier
 .clip(RoundedCornerShape(999.dp))
 .clickable { vm.resetFocus() }
 .padding(horizontal = 16.dp, vertical = 8.dp)
 )
 }
}

@Composable
private fun FocusPane(vm: LiteRtViewModel) {
    val motionOn = vm.ambientMotion
    val clockMs = vm.frameClockMs
    val breathe: Float
    val drift: Float
    if (motionOn) {
        breathe = 0.97f + 0.11f * sin(2.0 * Math.PI * (clockMs % 8000L) / 8000.0).toFloat()
        drift = (clockMs % 24000L) / 24000f
    } else {
        breathe = 1f
        drift = 0f
    }
    Box(Modifier.fillMaxSize()) {
        if (vm.auraTheme == AuraTheme.LUMINOUS) {
            Canvas(Modifier.fillMaxSize()) {
                drawRect(Brush.verticalGradient(listOf(Lr.AuraWarm, Lr.Bg, Lr.Aura)))
                drawCircle(
                    Lr.Gold.copy(alpha = 0.10f),
                    radius = size.minDimension * (0.28f * breathe),
                    center = Offset(size.width * 0.5f, size.height * 0.34f)
                )
            }
        } else {
            MonkWatersScene(Modifier.fillMaxWidth().fillMaxHeight(0.58f), drift = drift, breathe = breathe)
        }
        Column(
        Modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
        ) {
        Spacer(Modifier.height(18.dp))
        Text(
        "FOCUS SESSION",
        color = Lr.Gold,
        fontSize = 11.sp,
        letterSpacing = 2.4.sp,
        fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.height(6.dp))
        Text(
        "A quieter mind goes further.",
        color = Lr.Text,
        fontFamily = FontFamily.Serif,
        fontSize = 26.sp,
        textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        Spacer(Modifier.height(18.dp))
        if (vm.focusRunning) {
        FocusRunning(vm)
        } else {
        FocusDurationWheel(
        selectedMin = vm.focusDurationSec / 60,
        enabled = true,
        onSelect = { vm.setFocusDuration(it) }
        )
        Spacer(Modifier.height(18.dp))
        FocusSessionCard(vm)
        Spacer(Modifier.height(18.dp))
        FocusSettingsList(vm)
        }
        Spacer(Modifier.height(14.dp))
        Text(
        "A minute counts. No streaks, no reminders, no catching up.",
        color = Lr.Faint,
        fontSize = 11.sp,
        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        modifier = Modifier.padding(horizontal = 12.dp)
        )
        Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun NotePane(vm: LiteRtViewModel) {
    if (vm.activeNoteId != null) NoteEditor(vm) else NoteList(vm)
}

@Composable
private fun NoteList(vm: LiteRtViewModel) {
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 8.dp)) {
            Text("Notes", color = Lr.Text, fontWeight = FontWeight.Medium, fontSize = 16.sp, modifier = Modifier.weight(1f))
        }
        Column(
            Modifier
                .fillMaxWidth()
                .shadow(6.dp, RoundedCornerShape(20.dp))
                .clip(RoundedCornerShape(20.dp))
                .background(Brush.linearGradient(listOf(Lr.Aura, Lr.AuraWarm)))
                .border(1.dp, Lr.Line, RoundedCornerShape(20.dp))
                .padding(16.dp)
        ) {
            Text("Capture the thought before it drifts.", color = Lr.Text, fontFamily = FontFamily.Serif, fontSize = 18.sp)
            if (vm.noteSavedAtMs > 0L) {
                Text(
                    "Saved • ${formatNoteTime(vm.noteSavedAtMs)}",
                    color = Lr.Green,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
            BasicTextField(
                value = vm.captureDraft,
                onValueChange = { vm.captureDraft = it },
                textStyle = TextStyle(color = Lr.Text, fontSize = 14.sp),
                cursorBrush = SolidColor(Lr.Accent),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Lr.Surface)
                    .padding(12.dp),
                decorationBox = { inner ->
                    if (vm.captureDraft.isEmpty()) Text("A line is enough.", color = Lr.Faint, fontSize = 14.sp)
                    inner()
                }
            )
            Spacer(Modifier.height(10.dp))
            Text(
                "Capture",
                color = Lr.AccentOn,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(Lr.Accent)
                    .clickable { vm.captureThought() }
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Ideas", "Today", "Later").forEach { shelf ->
                val sel = vm.noteShelf == shelf
                Text(
                    shelf,
                    color = if (sel) Lr.AccentOn else Lr.Text,
                    fontSize = 12.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (sel) Lr.Accent else Lr.Surface)
                        .border(1.dp, if (sel) Lr.Accent else Lr.Line, RoundedCornerShape(999.dp))
                        .clickable { vm.noteShelf = shelf }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        val shown = vm.notes.filter { it.category == vm.noteShelf }
        if (shown.isEmpty()) {
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Empty page", color = Lr.Muted, fontSize = 15.sp)
                    Spacer(Modifier.height(6.dp))
                    Text("Like old Notepad — type anything.", color = Lr.Faint, fontSize = 12.sp)
                    Spacer(Modifier.height(16.dp))
                    Pill("Start writing", filled = true) { vm.newNote() }
                }
            }
        } else {
            LazyColumn(
                Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 8.dp)
            ) {
                items(shown, key = { it.id }) { n ->
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Lr.Surface)
                            .border(1.dp, Lr.Line, RoundedCornerShape(14.dp))
                            .clickable { vm.openNote(n.id) }
                            .padding(14.dp)
                    ) {
                        Text(
                            n.title.ifBlank { "Untitled" },
                            color = Lr.Text,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1
                        )
                        if (n.body.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(n.body, color = Lr.Muted, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(formatNoteTime(n.updatedAtMs), color = Lr.Faint, fontSize = 10.sp)
                        Text(n.category, color = Lr.Gold, fontSize = 10.sp, modifier = Modifier.padding(top = 2.dp))
                    }
                }
            }
        }
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Pill("New note", filled = true) { vm.newNote() }
            Text("Summarise", color = Lr.Accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable { vm.askNote("Summarise") })
            Text("Clarify", color = Lr.Accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable { vm.askNote("Clarify") })
            Text("Turn into steps", color = Lr.Accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable { vm.askNote("Steps") })
        }
    }
}

@Composable
private fun NoteEditor(vm: LiteRtViewModel) {
    DisposableEffect(vm.activeNoteId) {
        onDispose {
            if (vm.activeNoteId != null) vm.saveActiveNote()
        }
    }
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Pill("Back", outlined = true) { vm.closeNote() }
            Spacer(Modifier.weight(1f))
            if (vm.noteSavedAtMs > 0L) {
                Text(
                    "Saved • ${formatNoteTime(vm.noteSavedAtMs)}",
                    color = Lr.Green,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1
                )
                Spacer(Modifier.width(8.dp))
            }
            Pill("Save", filled = true) { vm.saveActiveNote(confirm = true) }
            Spacer(Modifier.width(6.dp))
            IconButton(onClick = { vm.deleteActiveNote() }) {
                Icon(Icons.Outlined.Delete, contentDescription = "Delete", tint = Lr.Danger, modifier = Modifier.size(18.dp))
            }
        }
        BasicTextField(
            value = vm.noteTitleDraft,
            onValueChange = { vm.noteTitleDraft = it },
            singleLine = true,
            textStyle = TextStyle(color = Lr.Text, fontSize = 18.sp, fontWeight = FontWeight.Medium),
            cursorBrush = SolidColor(Lr.Accent),
            decorationBox = { inner ->
                Box(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                    if (vm.noteTitleDraft.isEmpty()) Text("Title", color = Lr.Faint, fontSize = 18.sp)
                    inner()
                }
            },
            modifier = Modifier.fillMaxWidth()
        )
        Box(Modifier.fillMaxWidth().height(1.dp).background(Lr.Line))
        BasicTextField(
            value = vm.noteBodyDraft,
            onValueChange = { vm.noteBodyDraft = it },
            textStyle = TextStyle(
                color = Lr.Text,
                fontSize = 15.sp,
                lineHeight = 22.sp,
                fontFamily = FontFamily.Monospace
            ),
            cursorBrush = SolidColor(Lr.Accent),
            decorationBox = { inner ->
                Box(Modifier.fillMaxSize().padding(16.dp)) {
                    if (vm.noteBodyDraft.isEmpty()) {
                        Text("Start typing…", color = Lr.Faint, fontSize = 15.sp, fontFamily = FontFamily.Monospace)
                    }
                    inner()
                }
            },
            modifier = Modifier.weight(1f).fillMaxWidth()
        )
    }
}

private fun formatNoteTime(ms: Long): String {
    if (ms <= 0L) return ""
    return SimpleDateFormat("MMM d · HH:mm", Locale.US).format(Date(ms))
}

@Composable
private fun BenchPane(vm: LiteRtViewModel) {
    val scroll = rememberScrollState()
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val compact = maxWidth < 520.dp
        val twoCol = maxWidth >= 720.dp
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(scroll)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            BenchActions(vm)
            MetricGrid(compact && !twoCol, vm)
            if (twoCol) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        DecodeCard(vm)
                        MatrixCard(vm)
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        HistoryCard(vm)
                    }
                }
            } else {
                DecodeCard(vm)
                MatrixCard(vm)
                HistoryCard(vm)
            }
        }
    }
}

@Composable
private fun BenchActions(vm: LiteRtViewModel) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    Pill("Backend matrix", filled = true) { vm.runBackendMatrix() }
    Pill("Purge loop ×3", outlined = true) { vm.runPurgeLoop(3) }
    Pill("Export", outlined = true) {
    scope.launch {
    val csv = vm.exportBenchCsv()
    val uri = withContext(Dispatchers.IO) {
                    val dir = File(ctx.cacheDir, "exports").apply { mkdirs() }
                    dir.listFiles()?.forEach { it.delete() }
                    val out = File(dir, "monklm-bench-${System.currentTimeMillis()}.csv")
                    out.writeText(csv)
                    FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", out)
                }
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = "text/csv"
                    putExtra(Intent.EXTRA_SUBJECT, "MonkLM bench export")
                    putExtra(Intent.EXTRA_STREAM, uri)
                    clipData = ClipData.newUri(ctx.contentResolver, "MonkLM bench export", uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                ctx.startActivity(Intent.createChooser(send, "Export bench CSV"))
                }
                }
                }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Pill("M1 HW probe", filled = true) { vm.runHwProbe() }
        Pill("M2 kernel", outlined = true) { vm.runKernelBench() }
    }
}

@Composable
private fun DecodeCard(vm: LiteRtViewModel) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Lr.CardRadius))
            .background(Lr.Surface)
            .padding(16.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
                Text("Decode speed", color = Lr.Muted, fontSize = 12.sp)
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        String.format(Locale.US, "%.1f", vm.tokPerSec),
                        color = Lr.Text,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(" tok/s", color = Lr.Muted, fontSize = 13.sp, modifier = Modifier.padding(bottom = 4.dp))
                }
            }
            StatusPill("Live", Lr.Green, Lr.GreenBg)
        }
        Sparkline(vm.tpsSamples.toList(), Modifier.fillMaxWidth().height(56.dp).padding(top = 16.dp))
    }
}

@Composable
private fun MatrixCard(vm: LiteRtViewModel) {
    if (vm.matrixResults.isEmpty()) return
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Lr.CardRadius))
            .background(Lr.Surface)
            .padding(12.dp)
    ) {
        Text("Backend matrix", color = Lr.Text, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        Spacer(Modifier.height(8.dp))
        vm.matrixResults.forEach { r ->
            Text(
                "${r.backend} cold ${r.coldMs} ttft ${r.ttftMs} ${String.format(Locale.US, "%.1f", r.decodeTps)} tok/s rss ${r.peakRss}",
                color = Lr.Text,
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.padding(vertical = 3.dp)
            )
        }
    }
}

@Composable
private fun HistoryCard(vm: LiteRtViewModel) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Lr.CardRadius))
            .background(Lr.Surface)
            .padding(8.dp)
    ) {
        Text(
            "History",
            color = Lr.Text,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            modifier = Modifier.padding(8.dp)
        )
        if (vm.history.isEmpty()) {
            Text("Run a prompt to record history.", color = Lr.Faint, fontSize = 12.sp, modifier = Modifier.padding(12.dp))
        }
        vm.history.forEach { h ->
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(h.run, color = Lr.Text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${h.whenLabel} · ${h.note}", color = Lr.Faint, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(h.speed, color = Lr.Text, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                    Text("${h.ttft} TTFT", color = Lr.Muted, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                }
            }
        }
    }
}

@Composable
private fun MetricGrid(compact: Boolean, vm: LiteRtViewModel) {
    val items = listOf(
        Triple("VmRSS", "${vm.rssMb} MB", "peak ${vm.peakRssMb}") to Icons.Outlined.Memory,
        Triple("Native Heap", "${vm.nativeHeapMb} MB", "peak ${vm.peakNativeMb}") to Icons.Outlined.Storage,
        Triple(
            "Cold Load",
            if (vm.coldLoadMs >= 0) "${vm.coldLoadMs} ms" else "—",
            "Model to ready"
        ) to Icons.Outlined.Timer,
        Triple(
            "TTFT",
            if (vm.ttftMs >= 0) "${vm.ttftMs} ms" else "—",
            if (vm.decodeMs >= 0) "decode ${vm.decodeMs} ms" else "First token"
        ) to Icons.Outlined.Bolt,
        Triple(
            "Thermal",
            thermalLabel(vm.thermalStatus) + if (vm.throttled) " ⚠" else "",
            if (vm.batteryTempC >= 0) String.format(Locale.US, "%.1f°C batt", vm.batteryTempC) else "PowerManager"
        ) to Icons.Outlined.Speed,
        Triple(
            "Decode",
            String.format(Locale.US, "%.1f", vm.tokPerSec),
            "tok/s (1st→last)"
        ) to Icons.Outlined.Bolt,
        Triple(
            "Prefill",
            String.format(Locale.US, "%.1f", vm.prefillTokPerSec),
            "tok/s (prompt/ttft)"
        ) to Icons.Outlined.Timer,
        Triple(
            "Tokens",
            "${vm.promptTokens}/${vm.generatedTokens}",
            "prompt / generated"
        ) to Icons.Outlined.Memory
    )
    if (compact) {
        items.forEach { (t, icon) ->
            Metric(t.first, t.second, t.third, icon, Modifier.fillMaxWidth())
        }
    } else {
        items.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { (t, icon) ->
                    Metric(t.first, t.second, t.third, icon, Modifier.weight(1f))
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun LiveTelemetryPane(vm: LiteRtViewModel) {
    Column(
        Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(Lr.CardRadius))
            .background(Lr.Surface)
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Live telemetry", color = Lr.Text, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Text("Backend ${vm.resolvedBackend}", color = Lr.Muted, fontSize = 12.sp)
        Text("KV ${vm.kvTokens}/${vm.maxTokens}", color = Lr.Text, fontFamily = FontFamily.Monospace, fontSize = 13.sp)
        Text("VmRSS ${vm.rssMb} MB (peak ${vm.peakRssMb})", color = Lr.Text, fontFamily = FontFamily.Monospace, fontSize = 13.sp)
        Text("Native ${vm.nativeHeapMb} MB (peak ${vm.peakNativeMb})", color = Lr.Text, fontFamily = FontFamily.Monospace, fontSize = 13.sp)
        Text("TTFT ${if (vm.ttftMs >= 0) vm.ttftMs else "—"} ms", color = Lr.Text, fontFamily = FontFamily.Monospace, fontSize = 13.sp)
        Text("Decode ${String.format(Locale.US, "%.1f", vm.tokPerSec)} tok/s", color = Lr.Text, fontFamily = FontFamily.Monospace, fontSize = 13.sp)
        Text("Thermal ${thermalLabel(vm.thermalStatus)}", color = Lr.Text, fontFamily = FontFamily.Monospace, fontSize = 13.sp)
        if (vm.batteryTempC >= 0) {
            Text(String.format(Locale.US, "Battery %.1f°C", vm.batteryTempC), color = Lr.Text, fontFamily = FontFamily.Monospace, fontSize = 13.sp)
        }
        Sparkline(vm.tpsSamples.toList(), Modifier.fillMaxWidth().height(80.dp).padding(top = 8.dp))
    }
}

@Composable
private fun ModelsPane(vm: LiteRtViewModel) {
    val scroll = rememberScrollState()
    LaunchedEffect(Unit) { vm.refreshModels() }
    val q = vm.modelQuery
    val filtered = vm.modelCards.filter { c ->
        val catOk = vm.modelCategoryFilter == null || c.category == vm.modelCategoryFilter ||
            (c.custom && vm.modelCategoryFilter == ModelCategory.Fast)
        val qOk = ModelQuery.matches(q, displayModelName(c), c.fileName, c.detail, c.category.label)
        val tokens = c.preset?.recommendedMaxTokens ?: vm.settingsMaxTokens
        val fitOk = !vm.compatibleOnly ||
            DeviceCapability.fit(vm.deviceProfile, c.approximateBytes, tokens) != ModelFit.ExceedsRam
        catOk && qOk && fitOk
    }
    val recommended = filtered.filter { c ->
 val tokens = c.preset?.recommendedMaxTokens ?: vm.settingsMaxTokens
 DeviceCapability.recommended(vm.deviceProfile, c.approximateBytes, tokens)
 }
        val hidden = vm.modelCards.count { c ->
        val tokens = c.preset?.recommendedMaxTokens ?: vm.settingsMaxTokens
        DeviceCapability.fit(vm.deviceProfile, c.approximateBytes, tokens) == ModelFit.ExceedsRam
        }
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ModelsActionBar(vm)
        TextField(
            value = vm.modelQuery,
            onValueChange = { vm.modelQuery = it },
            placeholder = { Text("Search models", color = Lr.Faint) },
            leadingIcon = {
                Icon(Icons.Outlined.Search, contentDescription = "Search models", tint = Lr.Muted)
            },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp)),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Lr.Surface,
                unfocusedContainerColor = Lr.Surface,
                disabledContainerColor = Lr.Surface,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                cursorColor = Lr.Accent,
                focusedTextColor = Lr.Text,
                unfocusedTextColor = Lr.Text
            )
        )
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Compatible with this device", color = Lr.Text, fontSize = 13.sp)
            Text(
                if (vm.compatibleOnly) "On" else "Off",
                color = if (vm.compatibleOnly) Lr.AccentOn else Lr.Muted,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (vm.compatibleOnly) Lr.Accent else Lr.Surface)
                    .clickable { vm.compatibleOnly = !vm.compatibleOnly }
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            )
        }
        if (vm.compatibleOnly && hidden > 0) {
            Text(
                "Hiding $hidden model${if (hidden == 1) "" else "s"} that exceed this device's RAM",
                color = Lr.Faint,
                fontSize = 11.sp
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("On-device models", color = Lr.Muted, fontSize = 13.sp)
            Text(
                "${filtered.size} shown",
                color = Lr.Muted,
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace
            )
        }
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val allSel = vm.modelCategoryFilter == null
            Text(
                "All",
                color = if (allSel) Lr.AccentOn else Lr.Muted,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (allSel) Lr.Accent else Lr.Surface)
                    .clickable { vm.modelCategoryFilter = null }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            )
            ModelCategory.entries.forEach { cat ->
                val sel = vm.modelCategoryFilter == cat
                Text(
                    cat.label,
                    color = if (sel) Lr.AccentOn else Lr.Muted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (sel) Lr.Accent else Lr.Surface)
                        .clickable { vm.modelCategoryFilter = cat }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
        filtered.forEach { m -> ModelCard(vm, m) }
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Lr.Surface2)
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Outlined.Memory, null, tint = Lr.Water, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                "Downloads resume via HTTP Range · free RAM ≈ ${vm.availableRamMb()} MB",
                color = Lr.Muted,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
private fun ModelsActionBar(vm: LiteRtViewModel) {
    val pickModel = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) vm.importModel(uri)
    }
    Column(
        Modifier
            .fillMaxWidth()
            .background(Lr.Bg)
            .border(1.dp, Lr.Line)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        if (vm.notice.isNotBlank()) {
            Text(vm.notice, color = Lr.Water, fontSize = 12.sp, modifier = Modifier.padding(bottom = 8.dp))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .border(1.dp, Lr.Line, RoundedCornerShape(14.dp))
                    .clickable { pickModel.launch(arrayOf("*/*")) }
                    .padding(vertical = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("Import .litertlm", color = Lr.Text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
            Box(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Lr.Accent)
                    .clickable { vm.showAddHf = true }
                    .padding(vertical = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Add, null, tint = Lr.AccentOn, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add from HF", color = Lr.AccentOn, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun ModelCard(vm: LiteRtViewModel, m: ModelCardState) {
    val statusColor = when (m.mode) {
        ModelMode.Loaded -> Lr.Green
        ModelMode.Downloading -> Lr.Amber
        ModelMode.Ready -> Lr.Water
        ModelMode.Needs -> Lr.Amber
    }
    val statusBg = when (m.mode) {
        ModelMode.Loaded -> Lr.GreenBg
        ModelMode.Downloading -> Lr.AmberBg
        ModelMode.Ready -> Lr.WaterSoft
        ModelMode.Needs -> Lr.AmberBg
    }
    val action = when (m.mode) {
        ModelMode.Loaded -> "Unload"
        ModelMode.Downloading -> if (m.supportsResume) "Pause" else "Cancel"
        ModelMode.Ready -> "Load"
        ModelMode.Needs -> "Download"
    }
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Lr.CardRadius))
            .background(Lr.Surface)
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Box(
                Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.6.dp, Lr.Hairline, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Outlined.Memory,
                    contentDescription = null,
                    tint = Lr.Water,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f).padding(end = 10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        displayModelName(m),
                        color = Lr.Text,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    StatusPill(m.status, statusColor, statusBg)
                }
                Text(
                    loadingSubtitle(vm, m) ?: "${modelSizeLabel(m)} · ${m.detail}",
                    color = Lr.Muted,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 4.dp),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FitBadge(vm, m)
                    if (m.gated) Badge("Gated")
                    if (m.moe) Badge("MoE ⚠")
                    if (m.singleTurnWarning) Badge("Single-turn")
                    if (m.preset?.vision == true) Badge("Vision")
                    if (m.preset?.audio == true) Badge("Audio")
                }
            }
            when (m.mode) {
                ModelMode.Loaded -> {
                    if (vm.enginePhase is EnginePhase.Initializing) LoadingChip()
                    else Pill(action, outlined = true) { vm.stopAndPurge() }
                }
                ModelMode.Needs, ModelMode.Downloading -> {
                    if (m.preset != null) {
                        val override = vm.ramOverrideFile == m.fileName
                        Pill(if (override) "Download anyway" else action, filled = true) {
                            vm.startDownload(m.preset, forceRam = override)
                        }
                    } else if (m.custom) {
                        Text(
                            "Delete",
                            color = Lr.Danger,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { vm.deleteModel(m.fileName) }
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }
                }
                ModelMode.Ready -> {
                    if (vm.enginePhase is EnginePhase.Initializing) LoadingChip()
                    else Pill(action) {
                        if (m.preset != null) {
                            if (m.preset.recommendedMaxTokens > vm.settingsMaxTokens) {
                                vm.settingsMaxTokens = m.preset.recommendedMaxTokens
                            }
                            vm.loadPreset(m.preset)
                        } else {
                            vm.activeModelPath = vm.absoluteModelPath(m.fileName)
                            vm.activeModelName = m.name
                            vm.loadModel(vm.activeModelPath)
                        }
                    }
                }
            }
        }
        if (m.mode == ModelMode.Downloading || m.mode == ModelMode.Loaded) {
            Box(
                Modifier
                    .padding(top = 14.dp)
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Lr.Surface2)
            ) {
                Box(
                    Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(m.progress.coerceAtLeast(0.02f))
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (m.mode == ModelMode.Downloading) Lr.Amber else Lr.Green)
                )
            }
        }
        if (m.mode == ModelMode.Needs) {
            Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Storage, null, tint = Lr.Muted, modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    "Requires ${vm.formatSize(m.approximateBytes)} free space",
                    color = Lr.Muted,
                    fontSize = 11.sp
                )
            }
        }
        if (m.custom && m.mode != ModelMode.Needs) {
            Text(
                "Delete",
                color = Lr.Danger,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .padding(top = 10.dp)
                    .clickable { vm.deleteModel(m.fileName) }
            )
        }
    }
}

@Composable
private fun Badge(text: String) {
    Text(
        text,
        color = Lr.Amber,
        fontSize = 10.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(Lr.AmberBg)
            .padding(horizontal = 6.dp, vertical = 2.dp)
    )
}

private fun displayModelName(m: ModelCardState): String {
    return m.name
        .removeSuffix(" SM8850")
        .removeSuffix(" sm8850")
}

private fun modelSizeLabel(m: ModelCardState): String {
    val desc = m.description.lowercase()
    return when {
        m.custom -> "Imported · ${formatBytesShort(m.approximateBytes)}"
        m.moe -> "MoE · ${formatBytesShort(m.approximateBytes)}"
        m.preset?.vision == true || "vision" in desc ->
            "${guessParams(m)} · Vision"
        m.preset?.audio == true || "audio" in desc ->
            "${guessParams(m)} · Audio"
        else -> "${guessParams(m)} · ${formatBytesShort(m.approximateBytes)}"
    }
}

private fun guessParams(m: ModelCardState): String {
    val n = (m.name + m.fileName).lowercase()
    return when {
        "0.5b" in n || "0.8b" in n -> if ("0.5" in n) "0.5B" else "0.8B"
        "1.5b" in n || "1.7b" in n -> if ("1.5" in n) "1.5B" else "1.7B"
        "2b" in n || "e2b" in n -> "2B"
        "4b" in n || "e4b" in n -> "4B"
        "740m" in n -> "740M"
        "26b" in n -> "26B-A4B"
        else -> formatBytesShort(m.approximateBytes)
    }
}

private fun formatBytesShort(bytes: Long): String =
    if (bytes >= 1_000_000_000L) String.format(Locale.US, "%.2f GB", bytes / 1e9)
    else "${bytes / 1_000_000} MB"

@Composable
private fun SamplingSlider(label: String, value: Float, range: ClosedFloatingPointRange<Float>, fmt: String, onChange: (Float) -> Unit) {
 Column(Modifier.padding(top = 10.dp)) {
 Row(verticalAlignment = Alignment.CenterVertically) {
 Text(label, color = Lr.Text, fontSize = 13.sp, modifier = Modifier.weight(1f))
 Text(String.format(fmt, value), color = Lr.Water, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
 }
 Slider(
 value = value.coerceIn(range.start, range.endInclusive),
 onValueChange = onChange,
 valueRange = range
 )
 }
}

@Composable
private fun SettingsSheet(vm: LiteRtViewModel) {
    var showToken by remember { mutableStateOf(false) }
    Box(
    Modifier
    .fillMaxSize()
    .background(Lr.BgDeep.copy(alpha = 0.72f))
    .clickable { vm.showSettings = false; vm.persistSettings() }
    .padding(horizontal = 16.dp, vertical = 28.dp)
    ) {
    Column(
    Modifier
    .align(Alignment.Center)
    .fillMaxWidth()
    .heightIn(max = 720.dp)
    .clip(RoundedCornerShape(22.dp))
    .background(Lr.Surface)
    .border(1.dp, Lr.Hairline, RoundedCornerShape(22.dp))
    .clickable(enabled = false) {}
    .verticalScroll(rememberScrollState())
    .padding(18.dp)
    ) {
    Box(
    Modifier
    .align(Alignment.CenterHorizontally)
    .padding(bottom = 12.dp)
    .width(36.dp)
    .height(4.dp)
    .clip(RoundedCornerShape(999.dp))
    .background(Lr.Line)
    )
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
    Column(Modifier.weight(1f)) {
    Text("Settings", color = Lr.Text, fontWeight = FontWeight.Bold, fontSize = 20.sp)
    Text("Saved when you close", color = Lr.Faint, fontSize = 11.sp)
    }
    IconButton(onClick = { vm.persistSettings(); vm.showSettings = false }) {
    Icon(Icons.Outlined.Close, null, tint = Lr.Muted)
    }
    }

            if (vm.settings.usingPlainFallback) {
 Text(
 "Encrypted settings unavailable (Keystore error). The Hugging Face token is being stored in plain app-private storage.",
 color = Lr.Amber, fontSize = 12.sp, lineHeight = 16.sp,
 modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
 )
 }

 SettingsGroup("Look")
 SectionLabel("Aura")
 Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
     AuraTheme.entries.forEach { theme ->
         val sel = vm.auraTheme == theme
         Text(
             theme.label,
             color = if (sel) Lr.AccentOn else Lr.Text,
             fontSize = 13.sp,
             fontWeight = FontWeight.SemiBold,
             modifier = Modifier
                 .clip(RoundedCornerShape(999.dp))
                 .background(if (sel) Lr.Accent else Lr.Surface2)
                 .clickable { vm.selectAura(theme) }
                 .padding(horizontal = 14.dp, vertical = 8.dp)
         )
     }
 }

 SettingsGroup("Engine")
 SectionLabel("Backend preference")
  ChipRow(
  UiBackend.entries.map { it.wire to it },
  selected = vm.selectedBackend.wire
  ) { vm.selectedBackend = it }

  SectionLabel("Context / KV budget (maxNumTokens)")
            ChipRow(
                listOf(2048, 4096, 8192, 32768).map { it.toString() to it },
                selected = vm.settingsMaxTokens.toString()
            ) { vm.settingsMaxTokens = it }

            SectionLabel("Thinking mode (Gemma 4 / MedGemma)")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(false to "Off", true to "On").forEach { (on, label) ->
                    val sel = vm.thinkingEnabled == on
                    Text(
                        label,
                        color = if (sel) Lr.AccentOn else Lr.Text,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (sel) Lr.Accent else Lr.Surface2)
                            .clickable { vm.thinkingEnabled = on }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
            if (vm.thinkingEnabled) {
                SectionLabel("Thinking token budget")
                ChipRow(
                    listOf(256, 512, 1024, 2048).map { it.toString() to it },
                    selected = vm.thinkingBudget.toString()
                ) { vm.thinkingBudget = it }
            }

            SettingsGroup("Account")
 SectionLabel("Hugging Face token")
            TextField(
                value = vm.hfTokenDraft,
                onValueChange = { vm.hfTokenDraft = it },
                placeholder = { Text("hf_…", color = Lr.Faint) },
                visualTransformation = if (showToken) VisualTransformation.None else PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Lr.Surface2,
                    unfocusedContainerColor = Lr.Surface2,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    cursorColor = Lr.Accent,
                    focusedTextColor = Lr.Text,
                    unfocusedTextColor = Lr.Text
                ),
                singleLine = true
            )
            Row(
                Modifier.padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Pill("Save token", filled = true) { vm.saveHfToken(vm.hfTokenDraft) }
                Pill("Test token", outlined = true) { vm.testHfToken() }
                Pill(if (showToken) "Hide" else "Show", outlined = true) { showToken = !showToken }
            }
            if (vm.hfTokenStatus.isNotBlank()) {
                Text(vm.hfTokenStatus, color = Lr.Water, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
            }

            SettingsGroup("Prompt & sampling")
 SectionLabel("Custom system prompt")
            TextField(
                value = vm.customSystemPrompt,
                onValueChange = { vm.customSystemPrompt = it },
                placeholder = { Text("Used when Chat mode = Custom", color = Lr.Faint) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 80.dp).clip(RoundedCornerShape(12.dp)),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Lr.Surface2,
                    unfocusedContainerColor = Lr.Surface2,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    cursorColor = Lr.Accent,
                    focusedTextColor = Lr.Text,
                    unfocusedTextColor = Lr.Text
                ),
                maxLines = 5
            )

            SectionLabel("Sampling")
 SamplingSlider("Temperature", vm.temperature, 0f..2f, "%.2f") { vm.temperature = it }
 SamplingSlider("Top-P", vm.topP, 0.05f..1f, "%.2f") { vm.topP = it }
 SamplingSlider("Top-K", vm.topK.toFloat(), 1f..200f, "%.0f") { vm.topK = it.toInt() }
 Text(
 "Applied on next Load model (per-conversation sampler).",
 color = Lr.Faint, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp)
 )

 SettingsGroup("Reading & stress")
 SectionLabel("Reading mode")
 Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
 listOf(false to "Off", true to "On").forEach { (on, label) ->
 val sel = vm.readingMode == on
 Text(
 label,
 color = if (sel) Lr.AccentOn else Lr.Text,
 fontWeight = FontWeight.SemiBold,
 fontSize = 13.sp,
 modifier = Modifier
 .clip(RoundedCornerShape(20.dp))
 .background(if (sel) Lr.Accent else Lr.Surface2)
 .clickable {
  vm.readingMode = on
  vm.readingText = if (on) {
   vm.messages.lastOrNull { it.role == MsgRole.Assistant && it.text.isNotBlank() }?.text
  } else {
   null
  }
 }
 .padding(horizontal = 16.dp, vertical = 8.dp)
 )
 }
 }
 Text(
 "Plain text, larger line spacing, hides stats chips in chat.",
 color = Lr.Faint, fontSize = 11.sp, modifier = Modifier.padding(top = 6.dp)
 )

 SectionLabel("Stress KV policy")
            Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(true to "Keep KV", false to "Reset each turn").forEach { (keep, label) ->
                    val sel = vm.stressKeepKv == keep
                    Text(
                        label,
                        color = if (sel) Lr.AccentOn else Lr.Text,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (sel) Lr.Accent else Lr.Surface2)
                            .clickable { vm.stressKeepKv = keep }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }

            SectionLabel("Long prefill probe")
            ChipRow(
                listOf(0, 512, 1024, 1536).map { (if (it == 0) "Off" else "$it") to it },
                selected = if (vm.longPrefillTokens == 0) "Off" else vm.longPrefillTokens.toString()
            ) { vm.longPrefillTokens = it }

            Text(
                "Changes to backend / max tokens / thinking / system prompt apply on next Load Model.",
                color = Lr.Faint,
                fontSize = 11.sp,
                modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)
            )
            Pill("Save & close", filled = true) {
                vm.persistSettings()
                vm.showSettings = false
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun AddHfDialog(vm: LiteRtViewModel) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Lr.BgDeep.copy(alpha = 0.80f))
            .clickable { vm.showAddHf = false }
    ) {
        Column(
            Modifier
                .align(Alignment.Center)
                .fillMaxWidth(0.92f)
                .clip(RoundedCornerShape(18.dp))
                .background(Lr.Surface)
                .clickable(enabled = false) {}
                .padding(18.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Add Hugging Face model", color = Lr.Text, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                IconButton(onClick = { vm.showAddHf = false }) {
                    Icon(Icons.Outlined.Close, null, tint = Lr.Muted)
                }
            }
            Text(
                "Paste org/repo or a direct .litertlm URL. Gated repos need an HF token in Settings.",
                color = Lr.Muted,
                fontSize = 12.sp
            )
            TextField(
                value = vm.hfRepoInput,
                onValueChange = { vm.hfRepoInput = it },
                placeholder = { Text("litert-community/medgemma-2-e4b-it-litert-lm", color = Lr.Faint) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp)
                    .clip(RoundedCornerShape(12.dp)),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Lr.Surface2,
                    unfocusedContainerColor = Lr.Surface2,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    cursorColor = Lr.Accent,
                    focusedTextColor = Lr.Text,
                    unfocusedTextColor = Lr.Text
                ),
                singleLine = true
            )
            Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill("List .litertlm", filled = true) { vm.listHfRepo(vm.hfRepoInput) }
                Pill(
                    "Download URL",
                    outlined = true
                ) {
                    val t = vm.hfRepoInput.trim()
                    if (t.startsWith("http")) {
                        val name = t.substringAfterLast('/').substringBefore('?')
                        vm.downloadCustom(t, name)
                    } else {
                        vm.notice = "Enter a full https URL to download directly."
                    }
                }
            }
            if (vm.hfListingBusy) {
                Text("Listing…", color = Lr.Amber, fontSize = 12.sp, modifier = Modifier.padding(top = 10.dp))
            }
            vm.hfListing.forEach { f ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Lr.Surface2)
                        .clickable { vm.downloadCustom(f.url, f.path.substringAfterLast('/'), f.size) }
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(f.path, color = Lr.Text, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        if (f.size > 0) {
                            Text(formatBytesShort(f.size), color = Lr.Muted, fontSize = 11.sp)
                        }
                    }
                    Text("Get", color = Lr.Accent, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun SettingsGroup(title: String) {
 Text(
 title.uppercase(),
 color = Lr.Accent,
 fontSize = 11.sp,
 fontWeight = FontWeight.Bold,
 letterSpacing = 1.1.sp,
 modifier = Modifier.padding(top = 22.dp, bottom = 2.dp)
 )
}

@Composable
private fun SectionLabel(text: String) {
 Text(text, color = Lr.Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 12.dp))
}

@Composable
private fun <T> ChipRow(options: List<Pair<String, T>>, selected: String, onPick: (T) -> Unit) {
    Row(
        Modifier
            .padding(top = 8.dp)
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { (label, value) ->
            val sel = label == selected
            Text(
                label,
                color = if (sel) Lr.AccentOn else Lr.Text,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (sel) Lr.Accent else Lr.Surface2)
                    .clickable { onPick(value) }
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            )
        }
    }
}

/** Minimal markdown: headings, lists, fenced code with copy. */
@Composable
private fun MarkdownBubble(text: String, readingMode: Boolean, onCopyCode: (String, String) -> Unit) {
 if (readingMode) {
 Text(text, color = Lr.Text, fontSize = 16.sp, lineHeight = 26.sp)
 return
 }
 val blocks = remember(text) { parseMarkdownBlocks(text) }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        blocks.forEach { block ->
            when (block) {
                is MdBlock.Code -> {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Lr.Surface2)
                            .padding(10.dp)
                    ) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(block.lang.ifBlank { "code" }, color = Lr.Faint, fontSize = 10.sp)
                            Icon(
                                Icons.Outlined.ContentCopy,
                                null,
                                tint = Lr.Accent,
                                modifier = Modifier
                                    .size(14.dp)
                                    .clickable { onCopyCode("code", block.code) }
                            )
                        }
                        SelectionContainer {
                            Text(
                                block.code,
                                color = Lr.Text,
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                        }
                    }
                }
                is MdBlock.Heading -> Text(
                    block.text,
                    color = Lr.Text,
                    fontWeight = FontWeight.Bold,
                    fontSize = (18 - block.level).coerceAtLeast(14).sp
                )
                is MdBlock.Bullet -> Text("• ${block.text}", color = Lr.Text, fontSize = 14.sp, lineHeight = 21.sp)
                is MdBlock.Paragraph -> Text(block.text, color = Lr.Text, fontSize = 14.sp, lineHeight = 21.sp)
            }
        }
    }
}

private sealed class MdBlock {
    data class Paragraph(val text: String) : MdBlock()
    data class Heading(val level: Int, val text: String) : MdBlock()
    data class Bullet(val text: String) : MdBlock()
    data class Code(val lang: String, val code: String) : MdBlock()
}

private fun parseMarkdownBlocks(src: String): List<MdBlock> {
    val out = mutableListOf<MdBlock>()
    val lines = src.replace("\r\n", "\n").split('\n')
    var i = 0
    val para = StringBuilder()
    fun flushPara() {
        val t = para.toString().trim()
        if (t.isNotEmpty()) out += MdBlock.Paragraph(t)
        para.clear()
    }
    while (i < lines.size) {
        val line = lines[i]
        when {
            line.startsWith("```") -> {
                flushPara()
                val lang = line.removePrefix("```").trim()
                val body = StringBuilder()
                i++
                while (i < lines.size && !lines[i].startsWith("```")) {
                    if (body.isNotEmpty()) body.append('\n')
                    body.append(lines[i])
                    i++
                }
                out += MdBlock.Code(lang, body.toString())
            }
            line.startsWith("### ") -> {
                flushPara(); out += MdBlock.Heading(3, line.removePrefix("### ").trim())
            }
            line.startsWith("## ") -> {
                flushPara(); out += MdBlock.Heading(2, line.removePrefix("## ").trim())
            }
            line.startsWith("# ") -> {
                flushPara(); out += MdBlock.Heading(1, line.removePrefix("# ").trim())
            }
            line.trimStart().startsWith("- ") || line.trimStart().startsWith("* ") -> {
                flushPara()
                val t = line.trimStart().drop(2)
                out += MdBlock.Bullet(t)
            }
            line.isBlank() -> flushPara()
            else -> {
                if (para.isNotEmpty()) para.append(' ')
                para.append(line.trim())
            }
        }
        i++
    }
    flushPara()
    if (out.isEmpty()) out += MdBlock.Paragraph(src)
    return out
}

@Composable
private fun Metric(label: String, value: String, sub: String, icon: ImageVector, modifier: Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(Lr.CardRadius))
            .background(Lr.Surface)
            .padding(14.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = Lr.Muted, fontSize = 12.sp)
            Icon(icon, null, tint = Lr.Water, modifier = Modifier.size(16.dp))
        }
        Text(
            value,
            color = Lr.Text,
            fontSize = 22.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.padding(top = 8.dp)
        )
        Text(sub, color = Lr.Faint, fontSize = 11.sp, modifier = Modifier.padding(top = 6.dp))
    }
}

@Composable
private fun StatChip(icon: ImageVector, value: String, unit: String, modifier: Modifier) {
    Row(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Lr.Surface)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = Lr.Water, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(6.dp))
        Text(value, color = Lr.Text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Monospace)
        Spacer(Modifier.width(4.dp))
        Text(unit, color = Lr.Muted, fontSize = 10.sp)
    }
}

@Composable
private fun Sparkline(samples: List<Float>, modifier: Modifier) {
    val teal = Lr.Water
    Canvas(modifier) {
        if (samples.isEmpty()) return@Canvas
        if (samples.size == 1) {
            val y = size.height * 0.5f
            val x = size.width * 0.5f
            drawLine(teal.copy(alpha = 0.35f), Offset(0f, y), Offset(size.width, y), strokeWidth = 1.5.dp.toPx())
            drawCircle(teal, radius = 4.dp.toPx(), center = Offset(x, y))
            return@Canvas
        }
        val max = (samples.maxOrNull() ?: 1f).coerceAtLeast(1f)
        val min = samples.minOrNull() ?: 0f
        val range = (max - min).coerceAtLeast(0.1f)
        val stepX = size.width / (samples.size - 1)
        val path = Path()
        val area = Path()
        samples.forEachIndexed { i, v ->
            val x = i * stepX
            val y = size.height - ((v - min) / range) * size.height * 0.85f - size.height * 0.05f
            if (i == 0) {
                path.moveTo(x, y)
                area.moveTo(x, size.height)
                area.lineTo(x, y)
            } else {
                path.lineTo(x, y)
                area.lineTo(x, y)
            }
        }
        area.lineTo(size.width, size.height)
        area.close()
        drawPath(area, color = teal.copy(alpha = 0.14f))
        drawPath(path, color = teal, style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        val lastY = size.height - ((samples.last() - min) / range) * size.height * 0.85f - size.height * 0.05f
        drawCircle(teal, radius = 3.5.dp.toPx(), center = Offset(size.width, lastY))
    }
}

@Composable
private fun EngineStatusPill(vm: LiteRtViewModel) {
    val (text, fg, bg, pulse) = when (val phase = vm.enginePhase) {
        is EnginePhase.Initializing -> Quad("loading", Lr.Amber, Lr.AmberBg, true)
        is EnginePhase.Ready -> Quad("loaded", Lr.Green, Lr.GreenBg, false)
        is EnginePhase.Error -> Quad("error", Lr.Danger, Lr.Danger.copy(alpha = 0.16f), false)
        EnginePhase.Unloaded -> if (vm.modelLoaded) {
            Quad("loaded", Lr.Green, Lr.GreenBg, false)
        } else {
            Quad("idle", Lr.Muted, Lr.Surface, false)
        }
    }
    StatusPill(text, fg, bg, pulse)
}

private data class Quad(val text: String, val fg: Color, val bg: Color, val pulse: Boolean)

@Composable
private fun LoadingChip() {
    Row(
        Modifier
            .clip(RoundedCornerShape(999.dp))
            .border(1.dp, Lr.Line, RoundedCornerShape(999.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(14.dp),
            strokeWidth = 2.dp,
            color = Lr.Accent
        )
        Spacer(Modifier.width(6.dp))
        Text("Loading...", color = Lr.Text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun FitBadge(vm: LiteRtViewModel, m: ModelCardState) {
    val tokens = m.preset?.recommendedMaxTokens ?: vm.settingsMaxTokens
    val fit = DeviceCapability.fit(vm.deviceProfile, m.approximateBytes, tokens)
    val (fg, bg) = when (fit) {
        ModelFit.Optimal -> Lr.Green to Lr.GreenBg
        ModelFit.Tight -> Lr.Amber to Lr.AmberBg
        ModelFit.ExceedsRam -> Lr.Danger to Lr.Danger.copy(alpha = 0.16f)
    }
    StatusPill(fit.label, fg, bg)
}

private fun loadingSubtitle(vm: LiteRtViewModel, m: ModelCardState): String? {
    val phase = vm.enginePhase as? EnginePhase.Initializing ?: return null
    val matches = phase.modelId == m.fileName || vm.activeModelPath.endsWith(m.fileName)
    return if (matches) phase.progressMessage else null
}

@Composable
private fun StatusPill(text: String, fg: Color, bg: Color, pulse: Boolean = false) {
    val transition = rememberInfiniteTransition(label = "status-pill")
    val alpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
        label = "status-pulse"
    )
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .padding(horizontal = 8.dp, vertical = 2.dp)
    ) {
        Box(
            Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(fg.copy(alpha = if (pulse) alpha else 1f))
        )
        Spacer(Modifier.width(4.dp))
        Text(text, color = fg, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun Pill(
    label: String,
    outlined: Boolean = false,
    filled: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val bg = when {
        filled -> Lr.Accent
        outlined -> Color.Transparent
        else -> Lr.Surface2
    }
    val fg = if (filled) Lr.AccentOn else Lr.Text
    Text(
        label,
        color = fg,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .then(if (outlined) Modifier.border(1.dp, Lr.Line, RoundedCornerShape(999.dp)) else Modifier)
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    )
}

@Composable
private fun Tiny(label: String, danger: Boolean = false, onClick: () -> Unit) {
    Text(
        label,
        color = if (danger) Lr.Danger else Lr.Muted,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    )
}

private fun thermalLabel(status: Int): String = when (status) {
    PowerManager.THERMAL_STATUS_NONE -> "NONE"
    PowerManager.THERMAL_STATUS_LIGHT -> "LIGHT"
    PowerManager.THERMAL_STATUS_MODERATE -> "MODERATE"
    PowerManager.THERMAL_STATUS_SEVERE -> "SEVERE"
    PowerManager.THERMAL_STATUS_CRITICAL -> "CRITICAL"
    PowerManager.THERMAL_STATUS_EMERGENCY -> "EMERGENCY"
    PowerManager.THERMAL_STATUS_SHUTDOWN -> "SHUTDOWN"
    else -> status.toString()
}
