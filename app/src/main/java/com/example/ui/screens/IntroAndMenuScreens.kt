package com.example.ui.screens

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.graphics.graphicsLayer
import com.example.ui.theme.KitShape
import com.example.ui.theme.MatchdayDisplay
import com.example.ui.theme.LocalLiteMotion
import com.example.ui.theme.matchEntry
import com.example.ui.theme.kitPress
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.CareerSaveSummary
import com.example.data.UserSettings
import com.example.model.GraphicsQuality
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.CrispWhiteBorder
import com.example.ui.theme.DarkPitchSurface
import com.example.ui.theme.DarkTurfGreen
import com.example.ui.theme.DeepStadiumGreen
import com.example.ui.theme.MatchLossRed
import com.example.ui.theme.PrimaryWhite
import com.example.ui.theme.SecondaryMintGray
import com.example.ui.theme.TekoFontFamily
import kotlinx.coroutines.delay

@Composable
fun IntroSplashScreen(
    skipAutomatically: Boolean,
    onIntroFinished: () -> Unit
) {
    val lite = LocalLiteMotion.current
    val reveal = remember { Animatable(0f) }
    LaunchedEffect(skipAutomatically, lite) {
        if (!skipAutomatically) {
            reveal.animateTo(1f, tween(if (lite) 180 else 960, easing = FastOutSlowInEasing))
            delay(390)
        }
        onIntroFinished()
    }
    Box(Modifier.fillMaxSize().background(Color.Black).clickable(onClick = onIntroFinished)
        .testTag("intro_splash_screen"), contentAlignment = Alignment.Center) {
        Image(painterResource(R.drawable.img_stadium_hero), null, Modifier.fillMaxSize().graphicsLayer {
            alpha = 0.5f * reveal.value
            scaleX = if (lite) 1f else 1.18f - reveal.value * 0.18f
            scaleY = scaleX
        }, contentScale = ContentScale.Crop)
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Black,
            Color.Black.copy(alpha = 0.38f), Color.Black))))
        Column(Modifier.matchEntry(Unit, sweep = true), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("FL", color = MaterialTheme.colorScheme.primary, fontFamily = MatchdayDisplay,
                fontSize = 128.sp, lineHeight = 128.sp)
            Text("FOOTBALL LIFE", color = Color.White, letterSpacing = 5.sp,
                fontFamily = TekoFontFamily, fontWeight = FontWeight.Bold, fontSize = 22.sp)
            Spacer(Modifier.height(18.dp))
            val ink = MaterialTheme.colorScheme.primary
            Canvas(Modifier.width(156.dp).height(2.dp)) {
                drawRect(Color.White.copy(alpha = 0.2f))
                drawRect(ink, size = size.copy(width = size.width * reveal.value))
            }
        }
    }
}

@Composable
fun MainMenuScreen(
    saveSummaries: List<CareerSaveSummary>,
    settings: UserSettings,
    onStartNewCareer: () -> Unit,
    onContinueCareer: () -> Unit,
    onOpenSaveSlots: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val recent = saveSummaries.maxByOrNull { it.updatedAtMs }
    val ink = MaterialTheme.colorScheme.primary
    val lite = LocalLiteMotion.current
    val zoom = remember { Animatable(if (lite) 1f else 1.09f) }
    LaunchedEffect(lite) { zoom.animateTo(1f, tween(if (lite) 0 else 1700)) }
    BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black).testTag("main_menu_screen")) {
        val wide = maxWidth > 680.dp
        val heroHeight = (maxHeight * 0.34f).coerceIn(172.dp, 360.dp)
        Image(painterResource(R.drawable.img_stadium_hero), null,
            Modifier.fillMaxWidth().height(if (wide) maxHeight else maxHeight * 0.69f)
                .graphicsLayer { scaleX = zoom.value; scaleY = zoom.value }, contentScale = ContentScale.Crop)
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
            0f to Color(0xC9000000), 0.26f to Color(0x18000000),
            (if (wide) 1f else 0.68f) to Color.Black)))
        Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(listOf(Color(0xA3000000), Color.Transparent))))
        Canvas(Modifier.fillMaxSize()) {
            for (i in 0..2) {
                val x = size.width * (0.87f + i * 0.055f)
                drawLine(Brush.verticalGradient(listOf(ink.copy(alpha = 0.42f), Color.Transparent)),
                    Offset(x, 0f), Offset(x - size.width * 0.33f, size.height * 0.60f),
                    if (i == 0) 1.dp.toPx() else size.width * 0.04f)
            }
        }
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState()).padding(if (wide) 32.dp else 20.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("FL", color = ink, fontFamily = MatchdayDisplay, fontSize = 34.sp)
                Text("  /  OYUNCU KARİYERİ", color = PrimaryWhite, style = MaterialTheme.typography.labelMedium)
                Text(settings.accountDisplayName, Modifier.weight(1f).padding(start = 12.dp),
                    color = PrimaryWhite, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.End,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (wide) {
                Row(Modifier.fillMaxWidth().padding(top = 18.dp), horizontalArrangement = Arrangement.spacedBy(32.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { CareerMenuHero(true) }
                    Column(Modifier.weight(1f)) { CareerMenuActions(recent, saveSummaries.size, onStartNewCareer, onContinueCareer, onOpenSaveSlots, onOpenSettings) }
                }
            } else {
                Box(Modifier.heightIn(min = heroHeight), contentAlignment = Alignment.CenterStart) { CareerMenuHero(false) }
                CareerMenuActions(recent, saveSummaries.size, onStartNewCareer, onContinueCareer, onOpenSaveSlots, onOpenSettings)
            }
        }
    }
}

@Composable
private fun CareerMenuHero(wide: Boolean) {
    val size = if (wide) 84 else 68
    Column {
        Text("FOOTBALL", Modifier.matchEntry(Unit, -1, 45), color = PrimaryWhite, fontFamily = MatchdayDisplay,
            fontSize = size.sp, lineHeight = size.sp, letterSpacing = (-1).sp)
        Text("LIFE", Modifier.matchEntry(Unit, -1, 115), color = MaterialTheme.colorScheme.primary,
            fontFamily = MatchdayDisplay, fontSize = size.sp, lineHeight = size.sp, letterSpacing = (-1).sp)
    }
}

@Composable
private fun CareerMenuActions(
    recent: CareerSaveSummary?, saveCount: Int, onStart: () -> Unit, onContinue: () -> Unit,
    onSaves: () -> Unit, onSettings: () -> Unit
) {
    Column(Modifier.matchEntry(Unit, delay = 145), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (recent != null) {
            Text("SON KARİYER   /   ${recent.dateLabel}", color = SecondaryMintGray,
                style = MaterialTheme.typography.labelMedium, letterSpacing = 1.sp)
            CareerMenuTile("DEVAM ET", "${recent.playerName}  •  ${recent.clubName}", "btn_continue_career",
                Icons.Default.PlayArrow, true, onContinue, recent.overallRating)
        }
        CareerMenuTile(if (recent == null) "KARİYERE BAŞLA" else "YENİ KARİYER",
            "Oyuncunu ve kulübünü seç", "btn_start_career", Icons.Default.AddCircle, recent == null, onStart)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.weight(1f)) {
                CareerMenuTile("KAYITLAR", "$saveCount / 3 yuva", "btn_career_saves", Icons.Default.FolderOpen, false, onSaves)
            }
            Box(Modifier.weight(1f)) {
                CareerMenuTile("AYARLAR", "Oyun tercihleri", "btn_settings", Icons.Default.Settings, false, onSettings)
            }
        }
    }
}

@Composable
private fun CareerMenuTile(title: String, subtitle: String, tag: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector, primary: Boolean, onClick: () -> Unit, rating: Int? = null) {
    val ink = MaterialTheme.colorScheme.primary
    val foreground = if (primary) Color.Black else PrimaryWhite
    val touch = remember { MutableInteractionSource() }
    Surface(onClick = onClick, interactionSource = touch, shape = KitShape,
        color = if (primary) ink else com.example.ui.theme.SurfaceGlass,
        border = BorderStroke(1.dp, if (primary) ink else CrispWhiteBorder),
        modifier = Modifier.fillMaxWidth().kitPress(touch).testTag(tag)) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = if (primary) 18.dp else 14.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, Modifier.size(if (primary) 30.dp else 20.dp), tint = if (primary) foreground else ink)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = foreground, fontFamily = MatchdayDisplay, fontSize = if (primary) 27.sp else 20.sp)
                Text(subtitle, color = foreground.copy(alpha = 0.8f), style = MaterialTheme.typography.bodySmall,
                    maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            if (rating != null) Text("$rating", Modifier.padding(start = 6.dp), color = foreground,
                fontFamily = MatchdayDisplay, fontSize = 40.sp)
        }
    }
}

@Composable
fun SaveSlotsScreen(
    saveSummaries: List<CareerSaveSummary>,
    onBack: () -> Unit,
    onLoadSlot: (Int) -> Unit,
    onCreateInSlot: (Int) -> Unit,
    onDeleteSlot: (Int) -> Unit
) {
    val kitInk = MaterialTheme.colorScheme.primary
    val slotMap = saveSummaries.associateBy { it.slotId }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkPitchSurface)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("btn_back_from_saves")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri", tint = PrimaryWhite)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = "KAYITLAR",
                    fontFamily = MatchdayDisplay,
                    fontSize = 32.sp,
                    color = PrimaryWhite
                )
                Text(
                    text = "${saveSummaries.size} / 3 kariyer yuvası dolu",
                    style = MaterialTheme.typography.bodySmall,
                    color = SecondaryMintGray
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(listOf(1, 2, 3)) { slotId ->
                val summary = slotMap[slotId]
                Surface(
                    color = DeepStadiumGreen,
                    shape = KitShape,
                    border = BorderStroke(
                        1.5.dp,
                        if (summary != null) kitInk else CrispWhiteBorder
                    ),
                    modifier = Modifier.fillMaxWidth().matchEntry(slotId, 1, (slotId - 1) * 55)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "KAYIT YUVASI #$slotId",
                                style = MaterialTheme.typography.labelMedium,
                                color = ChampionshipGold
                            )
                            Text(
                                text = summary?.dateLabel ?: "Boş yuva",
                                style = MaterialTheme.typography.labelSmall,
                                color = SecondaryMintGray
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        if (summary != null) {
                            Text(
                                text = "${summary.playerName}  •  ${summary.positionCode}  /  ${summary.overallRating}",
                                style = MaterialTheme.typography.headlineSmall,
                                color = PrimaryWhite
                            )
                            Text(
                                text = "${summary.clubName} • ${summary.leagueName}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = kitInk
                            )
                            Text(
                                text = "Gün ${summary.currentDayIndex}  •  ${com.example.ui.components.FLFormatters.formatCurrency(summary.balanceEur)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = SecondaryMintGray
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = { onLoadSlot(slotId) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = kitInk,
                                        contentColor = DarkPitchSurface
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("btn_load_slot_$slotId")
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("DEVAM ET", fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = { onDeleteSlot(slotId) },
                                    border = BorderStroke(1.dp, MatchLossRed),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MatchLossRed),
                                    modifier = Modifier.testTag("btn_delete_slot_$slotId")
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "Sil")
                                }
                            }
                        } else {
                            Text(
                                text = "Bu kayıt yuvasında henüz bir kariyer bulunmuyor.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SecondaryMintGray
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = { onCreateInSlot(slotId) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = DarkTurfGreen,
                                    contentColor = PrimaryWhite
                                ),
                                border = BorderStroke(1.dp, kitInk),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("btn_new_slot_$slotId")
                            ) {
                                Icon(Icons.Default.AddCircle, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("YUVA #$slotId İÇİNDE YENİ KARİYER BAŞLAT")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsMenuScreen(
    settings: UserSettings,
    onBack: () -> Unit,
    onToggleAmbience: (Boolean) -> Unit,
    onToggleSfx: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onSelectGraphics: (GraphicsQuality) -> Unit,
    onToggleSkipIntro: (Boolean) -> Unit,
    onSaveAccountName: (String) -> Unit,
    onSaveGeminiApiKey: (String) -> Unit = {},
    onSelectGeminiModel: (String) -> Unit = {},
    onToggleAiDialogues: (Boolean) -> Unit = {},
    externalConnectionStatus: String? = null,
    onTestGeminiConnection: ((String, String) -> Unit)? = null
) {
    com.example.ui.screens.settings.SettingsScreen(
        settings = settings,
        onBack = onBack,
        onSaveGeminiApiKey = onSaveGeminiApiKey,
        onSelectGeminiModel = onSelectGeminiModel,
        onToggleAiDialogues = onToggleAiDialogues,
        onToggleAmbience = onToggleAmbience,
        onToggleSfx = onToggleSfx,
        onToggleHaptics = onToggleHaptics,
        onSelectGraphics = onSelectGraphics,
        onToggleSkipIntro = onToggleSkipIntro,
        onSaveAccountName = onSaveAccountName,
        externalConnectionStatus = externalConnectionStatus,
        onTestGeminiConnection = onTestGeminiConnection
    )
}
