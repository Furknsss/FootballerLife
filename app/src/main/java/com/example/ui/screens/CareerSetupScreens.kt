package com.example.ui.screens

import com.example.ui.theme.matchEntry
import com.example.ui.theme.MatchdayDisplay
import com.example.ui.theme.KitShape
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.engine.RealPlayerPreset
import com.example.engine.WorldDataCatalog
import com.example.ui.components.BroadcastPlayerCard
import com.example.ui.screens.setup.DeepPlayerCreatorScreen
import com.example.ui.screens.setup.TurkishLeagueClubPickerScreen
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.CrispWhiteBorder
import com.example.ui.theme.DarkPitchSurface
import com.example.ui.theme.DeepStadiumGreen
import com.example.ui.theme.GoldBorder
import com.example.ui.theme.PrimaryWhite
import com.example.ui.theme.SecondaryMintGray
import com.example.viewmodel.CustomPlayerDraft

@Composable
fun CareerPathChoiceScreen(
    slotId: Int,
    onBack: () -> Unit,
    onSelectRealPlayerPath: () -> Unit,
    onSelectCustomPlayerPath: () -> Unit
) {
    LazyColumn(Modifier.fillMaxSize().background(DarkPitchSurface)
        .windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 16.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item { com.example.ui.components.FLTopBar("YENİ KARİYER", "Kayıt yuvası $slotId", onBack) }
        item {
            PathTile("01", "KENDİ OYUNCUN", "Adını, mevkini ve görünümünü belirle.",
                R.drawable.img_training_ground, "btn_path_custom_player", onSelectCustomPlayerPath)
        }
        item {
            PathTile("02", "GERÇEK OYUNCU", "Bir futbolcu seç ve kariyerini devral.",
                R.drawable.img_stadium_hero, "btn_path_real_player", onSelectRealPlayerPath)
        }
    }
}

@Composable
private fun PathTile(number: String, title: String, subtitle: String, photo: Int, tag: String, select: () -> Unit) {
    val ink = MaterialTheme.colorScheme.primary
    Surface(onClick = select, shape = KitShape, modifier = Modifier.fillMaxWidth()
        .matchEntry(number, 1, if (number == "01") 40 else 115).testTag(tag)) {
        Box {
            Image(painterResource(photo), null, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
            Box(Modifier.matchParentSize().background(Brush.verticalGradient(
                listOf(DarkPitchSurface.copy(alpha = 0.18f), DarkPitchSurface.copy(alpha = 0.96f)))))
            Column(Modifier.fillMaxWidth().padding(20.dp)) {
                Text(number, color = DarkPitchSurface, fontFamily = MatchdayDisplay, fontSize = 22.sp,
                    modifier = Modifier.background(ink, KitShape).padding(horizontal = 14.dp, vertical = 4.dp))
                Spacer(Modifier.height(98.dp))
                Text(title, color = PrimaryWhite, fontFamily = MatchdayDisplay, fontSize = 33.sp)
                Text(subtitle, color = SecondaryMintGray, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
fun RealPlayerPickerScreen(
    onBack: () -> Unit,
    onStartAtCurrentClub: (RealPlayerPreset) -> Unit,
    onPickCustomClubForPreset: (RealPlayerPreset) -> Unit
) {
    val kitInk = MaterialTheme.colorScheme.primary
    var searchQuery by remember { mutableStateOf("") }
    val presets by androidx.compose.runtime.produceState(WorldDataCatalog.realPlayerPresets,searchQuery) {
        val term = searchQuery
        if (term.isNotBlank()) kotlinx.coroutines.delay(140)
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
            WorldDataCatalog.searchPlayers(term)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkPitchSurface)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri", tint = PrimaryWhite)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = "OYUNCU SEÇ",
                    fontFamily = MatchdayDisplay,
                    fontSize = 32.sp,
                    color = PrimaryWhite
                )
                Text(
                    text = "${presets.size} oyuncu",
                    style = MaterialTheme.typography.bodySmall,
                    color = kitInk
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = kitInk) },
            placeholder = { Text("İsim, kulüp, ülke veya mevki") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("input_search_real_player")
        )

        Spacer(modifier = Modifier.height(12.dp))

        if (presets.isEmpty()) {
            Surface(
                color = DeepStadiumGreen,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, CrispWhiteBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "\"$searchQuery\" için doğrulanmış katalog kaydı bulunamadı.",
                        style = MaterialTheme.typography.titleMedium,
                        color = PrimaryWhite
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Başka bir isim, kulüp veya mevki dene.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SecondaryMintGray
                    )
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(presets, key = { it.id }) { preset ->
                    val team = WorldDataCatalog.findClubById(preset.defaultClubId)
                    val ovr = preset.attributes.calculateOverall(preset.primaryPosition)
                    Surface(
                        color = DeepStadiumGreen,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, GoldBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            BroadcastPlayerCard(
                                playerId = preset.id,
                                clubId = preset.defaultClubId,
                                fullName = "${preset.firstName} ${preset.lastName}",
                                kitName = preset.kitName,
                                kitNumber = preset.kitNumber,
                                position = preset.primaryPosition,
                                overallRating = ovr,
                                potential = preset.potential,
                                clubName = preset.currentClubDisplayName,
                                clubShortName = preset.currentClubDisplayName.take(3).uppercase(),
                                clubPrimaryHex = team?.primaryColorHex ?: "#1B4F72",
                                clubSecondaryHex = team?.secondaryColorHex ?: "#F7FAF8",
                                nationality = preset.nationality,
                                attributes = preset.attributes,
                                appearance = preset.appearance
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Verified,
                                    contentDescription = null,
                                    tint = kitInk,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = preset.verifiedSeasonSource,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = kitInk
                                )
                            }

                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = preset.careerSummary,
                                style = MaterialTheme.typography.bodySmall,
                                color = SecondaryMintGray
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Yaş: ${preset.age} • Boy: ${preset.heightCm} cm • Ayak: ${preset.preferredFoot.labelTr} • Sözleşme Bitiş: ${preset.contractEndYear} • Maaş: ${preset.weeklyWageEur} €/Hafta",
                                style = MaterialTheme.typography.labelSmall,
                                color = PrimaryWhite
                            )

                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = { onStartAtCurrentClub(preset) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = kitInk,
                                        contentColor = DarkPitchSurface
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("btn_start_real_${preset.id}")
                                ) {
                                    Text(
                                        text = "${preset.currentClubDisplayName.uppercase()} İLE BAŞLA",
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                OutlinedButton(
                                    onClick = { onPickCustomClubForPreset(preset) },
                                    border = BorderStroke(1.dp, ChampionshipGold),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ChampionshipGold)
                                ) {
                                    Text("Farklı Kulüp Seç")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CustomPlayerCreatorScreen(
    draft: CustomPlayerDraft,
    onUpdateDraft: ((CustomPlayerDraft) -> CustomPlayerDraft) -> Unit,
    onBack: () -> Unit,
    onProceedToClubSelect: () -> Unit
) {
    DeepPlayerCreatorScreen(
        draft = draft,
        onUpdateDraft = onUpdateDraft,
        onBack = onBack,
        onProceedToClubSelect = onProceedToClubSelect
    )
}

@Composable
fun LeagueAndClubPickerScreen(
    selectedLeagueId: String,
    onSelectLeague: (String) -> Unit,
    onSignWithClub: (String, String) -> Unit,
    onBack: () -> Unit
) {
    TurkishLeagueClubPickerScreen(
        selectedLeagueId = selectedLeagueId,
        onSelectLeague = onSelectLeague,
        onSignWithClub = onSignWithClub,
        onBack = onBack
    )
}
