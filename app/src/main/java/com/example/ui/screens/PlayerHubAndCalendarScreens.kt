package com.example.ui.screens

import com.example.ui.theme.matchEntry
import com.example.ui.theme.MatchdayDisplay
import com.example.ui.theme.KitShape
import com.example.ui.theme.ScoreRoll
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.engine.CareerEngine
import com.example.engine.TrainingDrillDefinition
import com.example.engine.WorldDataCatalog
import com.example.model.CareerSaveState
import com.example.model.DynamicStoryChoice
import com.example.ui.components.BroadcastPlayerCard
import com.example.ui.components.ClubCrestBadge
import com.example.ui.components.TournamentCrestBadge
import com.example.ui.components.FLFormatters
import com.example.ui.components.FLPrimaryButton
import com.example.ui.components.FLSecondaryButton
import com.example.ui.components.FLSectionHeader
import com.example.ui.components.FootballerAvatarCanvas
import com.example.ui.components.StatusMeterPill
import com.example.ui.theme.BackgroundPrimary
import com.example.ui.theme.BackgroundSecondary
import com.example.ui.theme.BarlowCondensedFontFamily
import com.example.ui.theme.BrightGold
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.CrispWhiteBorder
import com.example.ui.theme.CrispWhiteBorderStrong
import com.example.ui.theme.DarkPitchSurface
import com.example.ui.theme.DeepStadiumGreen
import com.example.ui.theme.GoldBorder
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.MatchDrawAmber
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.PrimaryWhite
import com.example.ui.theme.SecondaryMintGray
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.StrokePremium
import com.example.ui.theme.StrokePremiumStrong
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.SurfacePrimary
import com.example.ui.theme.TekoFontFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun PlayerHubScreen(
    career: CareerSaveState,
    onOpenTraining: () -> Unit,
    onOpenSocialLife: () -> Unit,
    onOpenTransfers: () -> Unit,
    onOpenProfileCard: () -> Unit,
    onOpenPhone: () -> Unit,
    onOpenLeague: () -> Unit = {},
    onOpenCoachMeeting: () -> Unit = {},
    onOpenVoiceCall: (String?) -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onPlayNextMatch: () -> Unit,
    onAdvanceNextDay: () -> Unit,
    onAdvanceToMatchDay: () -> Unit,
    onResolveDilemma: (DynamicStoryChoice) -> Unit
) {
    val player = career.player
    val club = career.currentClub
    val nextFixture = career.todayUserFixture ?: career.nextUnplayedUserFixture
    val isMatchToday = career.todayUserFixture != null
    val shortDateStr = CareerEngine.formatShortDate(career.currentDayIndex)
    val clockStr = career.formattedClockTime

    val ink = MaterialTheme.colorScheme.primary
    val clubColor = remember(club.primaryColorHex, ink) {
        runCatching { Color(android.graphics.Color.parseColor(club.primaryColorHex)) }.getOrDefault(ink)
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(BackgroundPrimary)
            .padding(horizontal = 16.dp).testTag("player_hub_screen"),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("SEZON  /  ${career.currentSeasonYear}–${(career.currentSeasonYear + 1) % 100}",
                        color = ink, style = MaterialTheme.typography.labelMedium, letterSpacing = 1.4.sp)
                    Text("KARİYER MERKEZİ", color = TextPrimary, fontFamily = MatchdayDisplay, fontSize = 30.sp)
                }
                IconButton(onClick = onOpenSettings, modifier = Modifier.testTag("btn_hub_open_settings")) {
                    Icon(Icons.Default.Settings, "Ayarlar", tint = TextPrimary)
                }
            }
        }
        item {
            Surface(shape = KitShape, color = SurfacePrimary, border = BorderStroke(1.dp, StrokePremiumStrong),
                modifier = Modifier.fillMaxWidth()) {
                Box(Modifier.fillMaxWidth()) {
                    Image(painterResource(R.drawable.img_locker_room), null, Modifier.matchParentSize(),
                        contentScale = ContentScale.Crop)
                    Box(Modifier.matchParentSize().background(Brush.horizontalGradient(
                        listOf(clubColor.copy(alpha = 0.62f), Color.Transparent)))
                        .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.55f),
                            Color.Black.copy(alpha = 0.83f), SurfacePrimary))))
                    Column(Modifier.padding(14.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(shortDateStr, style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                                ScoreRoll(clockStr) { time ->
                                    Text(time, fontFamily = SpaceGroteskFontFamily, fontSize = 17.sp, color = ink)
                                }
                            }
                            FLPrimaryButton("İLERLE", onAdvanceNextDay,
                                icon = Icons.Default.PlayArrow, testTag = "btn_advance_next_day")
                        }
                        Spacer(Modifier.height(18.dp))

                        // Player Portrait + Name + OVR Shield
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onOpenProfileCard() }
                            ) {
                                Box(contentAlignment = Alignment.BottomEnd) {
                                    Surface(
                                        color = BackgroundPrimary.copy(alpha = 0.65f),
                                        shape = RoundedCornerShape(16.dp),
                                        border = BorderStroke(1.dp, StrokePremiumStrong),
                                        modifier = Modifier.size(76.dp)
                                    ) {
                                        FootballerAvatarCanvas(
                                            playerId = player.id,
                                            appearance = player.appearance,
                                            clubPrimaryHex = club.primaryColorHex,
                                            clubSecondaryHex = club.secondaryColorHex,
                                            kitNumber = player.kitNumber,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    ClubCrestBadge(
                                        shortName = club.shortName,
                                        primaryHex = club.primaryColorHex,
                                        secondaryHex = club.secondaryColorHex,
                                        size = 28.dp,
                                        clubId = club.id,
                                        clubName = club.name
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Surface(
                                            color = ink,
                                            shape = RoundedCornerShape(5.dp)
                                        ) {
                                            Text(
                                                text = player.primaryPosition.code,
                                                fontFamily = SpaceGroteskFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 10.sp,
                                                color = BackgroundPrimary,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "#${player.kitNumber} • ${club.name}",
                                            fontFamily = OutfitFontFamily,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 11.5.sp,
                                            color = TextSecondary
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = player.fullName,
                                        maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                        fontFamily = MatchdayDisplay,
                                        fontSize = 28.sp,
                                        lineHeight = 28.sp,
                                        color = TextPrimary,
                                        modifier = Modifier.testTag("hub_player_name")
                                    )
                                    Text(
                                        text = "${career.nextMatchStartingStatus.labelTr} • ${player.currentSeasonStats.appearances} Maç ${player.currentSeasonStats.goals}G ${player.currentSeasonStats.assists}A",
                                        fontFamily = OutfitFontFamily,
                                        fontSize = 11.sp,
                                        color = ink
                                    )
                                }
                            }

                            Surface(
                                color = BackgroundPrimary.copy(alpha = 0.90f),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, StrokePremiumStrong),
                                modifier = Modifier.clickable { onOpenProfileCard() }
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "GEN",
                                        fontFamily = SpaceGroteskFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 9.sp,
                                        color = TextSecondary
                                    )
                                    Text(
                                        text = player.overallRating.toString(),
                                        fontFamily = MatchdayDisplay,
                                        fontSize = 32.sp,
                                        lineHeight = 30.sp,
                                        color = TextPrimary,
                                        modifier = Modifier.testTag("hub_player_ovr")
                                    )
                                    Text(
                                        text = "POT ${player.potential}",
                                        fontFamily = SpaceGroteskFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 9.5.sp,
                                        color = ink
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // 4 Status Meters
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            StatusMeterPill(
                                label = "ENERJİ",
                                value = player.energy,
                                accentColor = if (player.energy >= 60) ink else MatchDrawAmber,
                                modifier = Modifier.weight(1f)
                            )
                            StatusMeterPill(
                                label = "MORAL",
                                value = player.morale,
                                accentColor = ink,
                                modifier = Modifier.weight(1f)
                            )
                            StatusMeterPill(
                                label = "FORM",
                                value = player.form,
                                accentColor = TextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            StatusMeterPill(
                                label = "GÜVEN",
                                value = career.managerTrust,
                                accentColor = ink,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            for ((label, amount) in listOf("PİYASA DEĞERİ" to FLFormatters.formatMarketValue(player.marketValueEur),
                                "BAKİYE" to FLFormatters.formatCurrency(career.balanceEur))) {
                                Column(Modifier.weight(1f)) {
                                    Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                    Text(amount, style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                                }
                            }
                        }
                    }
                }
            }
        }

        // =====================================================================
        // Keep the fixture readable even with long names and large system fonts.
        item {
            if (nextFixture == null) {
                Text("Sezon tamamlandı", color = TextSecondary)
            } else {
                val days = (nextFixture.dayIndex - career.currentDayIndex).coerceAtLeast(0)
                Surface(shape = KitShape, color = SurfacePrimary, border = BorderStroke(1.dp,
                    if (isMatchToday) ink else StrokePremiumStrong),
                    modifier = Modifier.fillMaxWidth().matchEntry(nextFixture.id, delay = 85)) {
                    Box {
                        Image(painterResource(R.drawable.img_stadium_hero), null, Modifier.matchParentSize(),
                            contentScale = ContentScale.Crop)
                        Column(Modifier.fillMaxWidth().background(Brush.verticalGradient(
                            listOf(Color(0xDA000000), Color(0x96000000), SurfacePrimary))).padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text(if (isMatchToday) "MAÇ GÜNÜ" else "SONRAKİ MAÇ", Modifier.weight(1f),
                                    fontFamily = MatchdayDisplay, fontSize = 21.sp, color = ink)
                                Text("${nextFixture.week}. HAFTA", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                            }
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                for (home in listOf(true, false)) {
                                    val id = if (home) nextFixture.homeClubId else nextFixture.awayClubId
                                    val team = career.clubs.firstOrNull { it.id == id }
                                    val name = if (home) nextFixture.homeClubName else nextFixture.awayClubName
                                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                        ClubCrestBadge(shortName = team?.shortName ?: name.take(3),
                                            primaryHex = team?.primaryColorHex ?: "#3A424E",
                                            secondaryHex = team?.secondaryColorHex ?: "#FFFFFF",
                                            size = 54.dp, clubId = id, clubName = name)
                                        Text(name, Modifier.padding(top = 6.dp), style = MaterialTheme.typography.titleSmall,
                                            textAlign = TextAlign.Center, maxLines = 2, color = TextPrimary)
                                    }
                                    if (home) Column(Modifier.padding(horizontal = 6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(nextFixture.kickOffTime, fontFamily = MatchdayDisplay, fontSize = 29.sp, color = TextPrimary)
                                        Text(if (isMatchToday) "BUGÜN" else "$days GÜN", color = ink,
                                            style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            }
                            Text("${nextFixture.dateLabel}  •  ${nextFixture.stadiumName}", Modifier.fillMaxWidth(),
                                color = TextSecondary, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodySmall)
                            if (isMatchToday) {
                                FLPrimaryButton("MAÇA ÇIK", onPlayNextMatch, Modifier.fillMaxWidth(),
                                    icon = Icons.Default.SportsSoccer, testTag = "btn_play_match_now")
                            } else {
                                FLSecondaryButton("Maç gününe ilerle", onAdvanceToMatchDay, Modifier.fillMaxWidth())
                            }
                        }
                    }
                }
            }
        }
        item {
            Surface(onClick = onOpenLeague, shape = KitShape, color = SurfacePrimary,
                border = BorderStroke(1.dp, StrokePremium)) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    FLSectionHeader("Puan durumu", club.leagueName, "Tüm lig", onOpenLeague)
                    val index = career.standings.indexOfFirst { it.clubId == club.id }
                    val start = (index - 2).coerceIn(0, (career.standings.size - 5).coerceAtLeast(0))
                    Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp)) {
                        Text("#   KULÜP", Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Text("O", Modifier.width(36.dp), textAlign = TextAlign.End, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Text("P", Modifier.width(36.dp), textAlign = TextAlign.End, style = MaterialTheme.typography.labelSmall, color = ink)
                    }
                    career.standings.drop(start).take(5).forEachIndexed { i, row ->
                        val own = row.clubId == club.id
                        Row(Modifier.fillMaxWidth().background(if (own) ink.copy(alpha = 0.12f) else Color.Transparent)
                            .padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("${start + i + 1}", Modifier.width(26.dp), color = TextSecondary, fontSize = 12.sp)
                            Text(row.clubName, Modifier.weight(1f), color = if (own) ink else TextPrimary,
                                style = MaterialTheme.typography.titleSmall, maxLines = 1)
                            Text("${row.played}", Modifier.width(36.dp), textAlign = TextAlign.End, color = TextSecondary)
                            Text("${row.points}", Modifier.width(36.dp), textAlign = TextAlign.End, color = ink, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // 3. BİLDİRİMLER & GÜNLÜK YAPILACAKLAR (TOPLANTI, ANTRENMAN, TRANSFER)
        // =====================================================================
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = SurfacePrimary,
                border = BorderStroke(1.dp, StrokePremiumStrong),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.NotificationsActive,
                                contentDescription = null,
                                tint = ink,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "BİLDİRİMLER & YAPILACAKLAR",
                                fontFamily = BarlowCondensedFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = TextPrimary
                            )
                        }
                        Text(
                            text = "Saat $clockStr",
                            fontFamily = SpaceGroteskFontFamily,
                            fontSize = 11.sp,
                            color = ink,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Active Dilemma / Meeting notification if any
                    career.activeDilemma?.let { dilemma ->
                        Surface(
                            color = SurfaceElevated,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, ink),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("dilemma_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "KRİTİK KARAR • ${dilemma.speakerName} (${dilemma.speakerRole})",
                                    fontFamily = SpaceGroteskFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.5.sp,
                                    color = ink
                                )
                                Text(dilemma.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Bold)
                                Text(dilemma.narrative, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                dilemma.choices.forEach { choice ->
                                    Surface(
                                        color = BackgroundPrimary,
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, StrokePremiumStrong),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onResolveDilemma(choice) }
                                            .testTag("dilemma_choice_${choice.id}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(choice.label, style = MaterialTheme.typography.labelMedium, color = ink, fontWeight = FontWeight.Bold)
                                            Text("Seç ▸", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 1. Antrenman Bildirimi
                    HubNotificationRow(
                        icon = Icons.Default.FitnessCenter,
                        timeTag = "11:00",
                        title = if (career.trainedToday) "Günlük Antrenman Tamamlandı ✓" else "${club.name} Tesisleri • Antrenman Programı",
                        subtitle = if (career.trainedToday) "Teknik heyet bugünkü çalışmanı kaydetti." else "Bireysel ve taktik gelişim çalışması için tesislere git.",
                        badgeText = if (career.trainedToday) "TAMAM" else "BEKLİYOR",
                        badgeColor = if (career.trainedToday) TextSecondary else ink,
                        onClick = onOpenTraining,
                        testTag = "btn_open_training"
                    )

                    // 2. Menajer & Transfer Toplantısı Bildirimi
                    HubNotificationRow(
                        icon = Icons.Default.SwapHoriz,
                        timeTag = "15:00",
                        title = if (career.transferOffers.isNotEmpty()) "Menajer Toplantısı: ${career.transferOffers.size} Resmi Teklif Var!" else "Sözleşme & Menajerlik Dosyası",
                        subtitle = "Menajerin ${career.contract.agentName} ile transfer ve maaş (${FLFormatters.formatWage(career.contract.weeklyWageEur)}) gündemi.",
                        badgeText = if (career.transferOffers.isNotEmpty()) "${career.transferOffers.size} TEKLİF" else "GÖRÜŞ",
                        badgeColor = if (career.transferOffers.isNotEmpty()) GoldPrimary else TextPrimary,
                        onClick = onOpenTransfers,
                        testTag = "btn_open_transfers"
                    )

                    // 2b. Teknik Direktör Odası (Canlı AI Görüşme & Kadro/Taktik Tartışması)
                    HubNotificationRow(
                        icon = Icons.Default.Groups,
                        timeTag = "16:30",
                        title = "Teknik Direktör Odası • ${club.managerName}",
                        subtitle = "İlk 11 talebi, taktik sorumluluk veya hoca ile birebir serbest diyalog başlat.",
                        badgeText = "ODAYA GİT",
                        badgeColor = ink,
                        onClick = onOpenCoachMeeting,
                        testTag = "btn_open_coach_meeting"
                    )

                    // 2c. Canlı Sesli Telefon Görüşmesi (Menajer, Aile, Başkan, Hoca, Basın)
                    val pendingCall = career.callRecords.firstOrNull { !it.completed }
                    HubNotificationRow(
                        icon = Icons.Default.Call,
                        timeTag = "18:00",
                        title = if (pendingCall != null) {
                            "Gelen Çağrı: ${pendingCall.callerName} (${pendingCall.callerRole})"
                        } else {
                            "Canlı Telefon Görüşmesi • Menajer, Aile, Başkan & Hoca"
                        },
                        subtitle = pendingCall?.topic
                            ?: "Menajerin, ailen, kulüp başkanı veya teknik direktör ile sesli konuş.",
                        badgeText = if (pendingCall != null) "YANITLA" else "SESLİ ARA",
                        badgeColor = if (pendingCall != null) GoldPrimary else ink,
                        onClick = { onOpenVoiceCall(pendingCall?.id) },
                        testTag = "btn_open_voice_call"
                    )

                    // 3. Sosyal Yaşam & Transfermarkt Hızlı Erişim Satırı
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            color = BackgroundPrimary.copy(alpha = 0.78f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, StrokePremium),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onOpenSocialLife() }
                                .testTag("btn_open_social_life")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.LocalCafe, contentDescription = null, tint = ink, modifier = Modifier.size(16.dp))
                                Column {
                                    Text("Sosyal Hayat", fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = TextPrimary)
                                    Text("${2 - career.socialActionCountToday} Aktivite Hakkı", fontFamily = OutfitFontFamily, fontSize = 10.sp, color = TextSecondary)
                                }
                            }
                        }

                        Surface(
                            color = BackgroundPrimary.copy(alpha = 0.78f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, StrokePremium),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onOpenProfileCard() }
                                .testTag("btn_open_profile_card")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.Badge, contentDescription = null, tint = Color(0xFF00A6FF), modifier = Modifier.size(16.dp))
                                Column {
                                    Text("Transfermarkt", fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = TextPrimary)
                                    Text("Oyuncu Profili", fontFamily = OutfitFontFamily, fontSize = 10.sp, color = TextSecondary)
                                }
                            }
                        }
                    }
                }
            }
        }

        // =====================================================================
        // 4. ALT BÖLÜM: GELEN MESAJLAR (WHATSAPP & INSTAGRAM DM BİLDİRİMLERİ)
        // =====================================================================
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = SurfacePrimary,
                border = BorderStroke(1.dp, StrokePremiumStrong),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Smartphone,
                                contentDescription = null,
                                tint = ink,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "GELEN MESAJLAR",
                                fontFamily = BarlowCondensedFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = TextPrimary
                            )
                        }
                        Text(
                            text = "Tümünü Aç ▸",
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.5.sp,
                            color = ink,
                            modifier = Modifier.clickable { onOpenPhone() }
                        )
                    }

                    // Gather latest WhatsApp messages & Instagram DM requests/messages
                    val recentWhatsApp = career.npcs
                        .filter { it.messages.isNotEmpty() }
                        .sortedByDescending { it.unreadCount }
                        .take(3)

                    recentWhatsApp.forEach { npc ->
                        val lastMsg = npc.messages.last()
                        Surface(
                            color = BackgroundPrimary.copy(alpha = 0.82f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                1.dp,
                                if (npc.unreadCount > 0) Color(0xFF25D366).copy(alpha = 0.65f) else StrokePremium
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenPhone() }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.logo_whatsapp),
                                        contentDescription = "WhatsApp",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .scale(1.24f)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${npc.name} (${npc.roleTitle})",
                                            fontFamily = OutfitFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.5.sp,
                                            color = TextPrimary
                                        )
                                        Text(
                                            text = lastMsg.timeLabel,
                                            fontFamily = SpaceGroteskFontFamily,
                                            fontSize = 10.sp,
                                            color = Color(0xFF25D366)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = lastMsg.text,
                                        fontFamily = OutfitFontFamily,
                                        fontSize = 11.5.sp,
                                        color = if (npc.unreadCount > 0) TextPrimary else TextSecondary,
                                        maxLines = 1
                                    )
                                    if (!lastMsg.impactSummary.isNullOrBlank()) {
                                        Text(
                                            text = "Etki: ${lastMsg.impactSummary}",
                                            fontFamily = SpaceGroteskFontFamily,
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = ink
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Show latest Instagram DM / Pending Request notification
                    val latestInstaDm = career.instaDmThreads.firstOrNull { it.isPendingRequest }
                        ?: career.instaDmThreads.firstOrNull()
                    if (latestInstaDm != null) {
                        val lastInstaMsg = latestInstaDm.messages.lastOrNull()
                        Surface(
                            color = BackgroundPrimary.copy(alpha = 0.82f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, Color(0xFFE1306C).copy(alpha = 0.55f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenPhone() }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.logo_instagram),
                                        contentDescription = "Instagram",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .scale(1.24f)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${latestInstaDm.senderHandle} • ${if (latestInstaDm.isPendingRequest) "Mesaj İsteği" else "Instagram Direct"}",
                                            fontFamily = OutfitFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.5.sp,
                                            color = TextPrimary
                                        )
                                        Text(
                                            text = lastInstaMsg?.timeLabel ?: "Şimdi",
                                            fontFamily = SpaceGroteskFontFamily,
                                            fontSize = 10.sp,
                                            color = Color(0xFFE1306C)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = lastInstaMsg?.text ?: "Yeni mesaj isteği",
                                        fontFamily = OutfitFontFamily,
                                        fontSize = 11.5.sp,
                                        color = TextPrimary,
                                        maxLines = 1
                                    )
                                    if (!lastInstaMsg?.impactSummary.isNullOrBlank()) {
                                        Text(
                                            text = "Etki: ${lastInstaMsg?.impactSummary}",
                                            fontFamily = SpaceGroteskFontFamily,
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF3797F0)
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

@Composable
private fun HubNotificationRow(
    icon: ImageVector,
    timeTag: String,
    title: String,
    subtitle: String,
    badgeText: String,
    badgeColor: Color,
    onClick: () -> Unit,
    testTag: String
) {
    val kitInk = MaterialTheme.colorScheme.primary
    Surface(
        color = BackgroundPrimary.copy(alpha = 0.80f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, StrokePremium),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    color = SurfaceElevated,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, StrokePremium)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = badgeColor,
                        modifier = Modifier
                            .padding(8.dp)
                            .size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = timeTag,
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            color = kitInk
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = title,
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = TextPrimary,
                            maxLines = 1
                        )
                    }
                    Text(
                        text = subtitle,
                        fontFamily = OutfitFontFamily,
                        fontSize = 11.sp,
                        color = TextSecondary,
                        maxLines = 1
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                color = SurfaceElevated,
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(0.8.dp, badgeColor.copy(alpha = 0.6f))
            ) {
                Text(
                    text = badgeText,
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.5.sp,
                    color = badgeColor,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                )
            }
        }
    }
}

@Composable
fun TrainingCenterScreen(
    career: CareerSaveState,
    onSelectDrill: (TrainingDrillDefinition) -> Unit,
    onBack: () -> Unit
) {
    val kitInk = MaterialTheme.colorScheme.primary
    val p = career.player
    val attr = p.attributes
    var selectedCategory by remember { mutableStateOf("TÜMÜ") }
    val categories = listOf("TÜMÜ", "HÜCUM", "TEKNİK", "FİZİKSEL", "SAVUNMA", "TAKTİK", "ÖZEL", "DİNLENME")

    val filteredDrills = remember(selectedCategory) {
        if (selectedCategory == "TÜMÜ") {
            WorldDataCatalog.trainingDrills
        } else {
            WorldDataCatalog.trainingDrills.filter { it.category == selectedCategory }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkPitchSurface)
            .padding(16.dp)
            .testTag("training_center_screen"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Facility Hero Header
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = DeepStadiumGreen,
                border = BorderStroke(1.dp, CrispWhiteBorderStrong),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_training_ground),
                        contentDescription = "Antrenman Tesisleri",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                            .alpha(0.45f)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, DeepStadiumGreen)
                                )
                            )
                    )
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = onBack, modifier = Modifier.testTag("btn_back_from_training")) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri", tint = PrimaryWhite)
                                }
                                Column {
                                    Text(
                                        text = "${career.currentClub.name.uppercase()} TESİSLERİ",
                                        fontFamily = TekoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 28.sp,
                                        color = PrimaryWhite
                                    )
                                    Text(
                                        text = "Tesis Kalitesi: ${career.currentClub.facilityQuality}/5 Yıldız • Genel Reyting: ${p.overallRating} (Potansiyel: ${p.potential})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = kitInk
                                    )
                                }
                            }
                            Surface(
                                color = DarkPitchSurface.copy(alpha = 0.85f),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, CrispWhiteBorder)
                            ) {
                                Text(
                                    text = "ENERJİ %${p.energy}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (p.energy >= 55) kitInk else MatchDrawAmber,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Current 13 Detailed Sub-Attributes Summary Strip
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MiniSubStatBadge("Şut", attr.shooting)
                            MiniSubStatBadge("Pas", attr.passing)
                            MiniSubStatBadge("Dribbling", attr.dribbling)
                            MiniSubStatBadge("İlk Kontrol", attr.firstTouch)
                            MiniSubStatBadge("Hız", attr.pace)
                            MiniSubStatBadge("Çeviklik", attr.agility)
                            MiniSubStatBadge("Dayanıklılık", attr.stamina)
                            MiniSubStatBadge("Fizik Güç", attr.strength)
                            MiniSubStatBadge("Savunma", attr.defending)
                            MiniSubStatBadge("Taktik", attr.tactics)
                            MiniSubStatBadge("Görüş", attr.vision)
                            MiniSubStatBadge("Duran Top", attr.setPieces)
                        }
                    }
                }
            }
        }

        // Category Filter Row
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categories.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = kitInk,
                            selectedLabelColor = DarkPitchSurface
                        )
                    )
                }
            }
        }

        items(filteredDrills, key = { it.id }) { drill ->
            val isRecommended = p.primaryPosition in drill.recommendedPositions
            Surface(
                color = DeepStadiumGreen,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(
                    1.dp,
                    if (isRecommended) kitInk else CrispWhiteBorder
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = drill.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = PrimaryWhite
                                )
                                if (isRecommended) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Surface(
                                        color = kitInk.copy(alpha = 0.2f),
                                        shape = RoundedCornerShape(4.dp)
                                    ) {
                                        Text(
                                            text = "MEVKİ UYUMLU",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = kitInk,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = drill.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = SecondaryMintGray
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Gelişim: +${drill.primaryAttributeName} & +${drill.secondaryAttributeName}",
                                style = MaterialTheme.typography.labelMedium,
                                color = ChampionshipGold
                            )
                            Text(
                                text = if (drill.energyCost >= 0) {
                                    "Kondisyon Tüketimi: -%${drill.energyCost} • Sakatlık Riski: %${drill.injuryRiskPct}"
                                } else {
                                    "Enerji Yenileme: +%${-drill.energyCost} • Sıfır Sakatlık Riski"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = SecondaryMintGray
                            )
                        }

                        Button(
                            onClick = { onSelectDrill(drill) },
                            enabled = !career.trainedToday,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = kitInk,
                                contentColor = DarkPitchSurface
                            ),
                            modifier = Modifier.testTag("btn_drill_${drill.id}")
                        ) {
                            Text(
                                text = if (career.trainedToday) "TAMAMLANDI" else "UYGULA",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniSubStatBadge(label: String, value: Int) {
    val kitInk = MaterialTheme.colorScheme.primary
    Surface(
        color = DarkPitchSurface.copy(alpha = 0.85f),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, CrispWhiteBorder)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = SecondaryMintGray)
            Text(
                text = value.toString(),
                fontFamily = TekoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = if (value >= 75) kitInk else PrimaryWhite
            )
        }
    }
}

@Composable
fun CalendarScreen(
    career: CareerSaveState,
    onAdvanceNextDay: () -> Unit,
    onAdvanceToMatchDay: () -> Unit,
    onPlayMatchToday: () -> Unit,
    onOpenTraining: () -> Unit = {},
    onOpenCeremony: () -> Unit = {}
) {
    val kitInk = MaterialTheme.colorScheme.primary
    val viewMode = "AYLIK" // Sadece aylık görünüm (haftalık kaldırıldı)
    var selectedMonthIdx by remember(career.currentDayIndex) {
        mutableStateOf(CareerEngine.getMonthIndexForDay(career.currentDayIndex))
    }
    var selectedDayIndex by remember(career.currentDayIndex) {
        mutableStateOf(career.currentDayIndex)
    }

    val isMatchToday = career.todayUserFixture != null
    val monthGrid = remember(career, selectedMonthIdx) {
        CareerEngine.getMonthCalendarGrid(career, selectedMonthIdx)
    }

    val selectedDayEvents = remember(career.calendarEvents, selectedDayIndex) {
        career.calendarEvents.filter { it.dayIndex == selectedDayIndex }
    }
    val selectedDayFixture = remember(career.fixtures, selectedDayIndex, career.contract.clubId) {
        career.fixtures.find {
            it.dayIndex == selectedDayIndex &&
                (it.homeClubId == career.contract.clubId || it.awayClubId == career.contract.clubId)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundPrimary)
            .padding(16.dp)
            .matchEntry(selectedMonthIdx, 1).testTag("calendar_screen"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Coated Schedule Header + Custom Segmented AYLIK / HAFTALIK Switcher
        item {
            Surface(
                color = SurfacePrimary,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, StrokePremiumStrong),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .background(
                            Brush.verticalGradient(
                                listOf(SurfaceElevated.copy(alpha = 0.65f), SurfacePrimary)
                            )
                        )
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "KARİYER TAKVİMİ",
                                fontFamily = BarlowCondensedFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 30.sp,
                                letterSpacing = 0.6.sp,
                                color = TextPrimary
                            )
                            Text(
                                text = "GÜN ${career.currentDayIndex} • ${CareerEngine.formatGameDate(career.currentDayIndex, career.currentSeasonYear)}",
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.5.sp,
                                color = kitInk
                            )
                        }

                    }
                }
            }
        }

        if (viewMode == "AYLIK") {
            // 2. REAL 7-COLUMN MONTHLY GRID (Pzt - Sal - Çar - Per - Cum - Cmt - Paz)
            item {
                Surface(
                    color = SurfacePrimary,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, StrokePremiumStrong),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("monthly_calendar_grid_card")
                ) {
                    Column(
                        modifier = Modifier
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        SurfaceElevated.copy(alpha = 0.55f),
                                        SurfacePrimary,
                                        BackgroundSecondary
                                    )
                                )
                            )
                            .padding(14.dp)
                    ) {
                        // Month Navigation Bar (< AĞUSTOS 2026 >)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = BackgroundPrimary.copy(alpha = 0.85f),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, StrokePremium),
                                modifier = Modifier.clickable(enabled = selectedMonthIdx > 0) {
                                    selectedMonthIdx = (selectedMonthIdx - 1).coerceAtLeast(0)
                                }
                            ) {
                                Text(
                                    text = "‹ ÖNCEKİ",
                                    fontFamily = SpaceGroteskFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = if (selectedMonthIdx > 0) TextPrimary else TextSecondary.copy(alpha = 0.4f),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = monthGrid.monthTitleTr.uppercase(),
                                    fontFamily = BarlowCondensedFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 26.sp,
                                    letterSpacing = 0.8.sp,
                                    color = TextPrimary,
                                    modifier = Modifier.testTag("calendar_month_title")
                                )
                                Text(
                                    text = "${career.currentClub.leagueName} Takvimi",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                            Surface(
                                color = BackgroundPrimary.copy(alpha = 0.85f),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, StrokePremium),
                                modifier = Modifier.clickable(enabled = selectedMonthIdx < 9) {
                                    selectedMonthIdx = (selectedMonthIdx + 1).coerceAtMost(9)
                                }
                            ) {
                                Text(
                                    text = "SONRAKİ ›",
                                    fontFamily = SpaceGroteskFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = if (selectedMonthIdx < 9) TextPrimary else TextSecondary.copy(alpha = 0.4f),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // 7-Column Weekday Header Row
                        val weekDays = listOf("PZT", "SAL", "ÇAR", "PER", "CUM", "CMT", "PAZ")
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(BackgroundPrimary.copy(alpha = 0.65f))
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            weekDays.forEach { wd ->
                                Text(
                                    text = wd,
                                    fontFamily = SpaceGroteskFontFamily,
                                    fontSize = 10.5.sp,
                                    color = TextSecondary,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // 6 Weeks x 7 Columns Grid
                        val weeks = monthGrid.cells.chunked(7)
                        weeks.forEach { weekRow ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp),
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                weekRow.forEach { cell ->
                                    val isSelected = cell.dayIndex != null && cell.dayIndex == selectedDayIndex
                                    val cellBg = when {
                                        cell.dayOfMonth == 0 -> Color.Transparent
                                        cell.isCurrentDay -> kitInk.copy(alpha = 0.24f)
                                        isSelected -> SurfaceElevated
                                        cell.isMatchDay -> SurfaceElevated.copy(alpha = 0.85f)
                                        else -> BackgroundPrimary.copy(alpha = 0.68f)
                                    }
                                    val cellBorder = when {
                                        cell.dayOfMonth == 0 -> Color.Transparent
                                        cell.isCurrentDay -> kitInk
                                        isSelected -> TextPrimary
                                        cell.isMatchDay -> kitInk.copy(alpha = 0.7f)
                                        else -> StrokePremium
                                    }

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(56.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(cellBg)
                                            .clickable(enabled = cell.dayIndex != null) {
                                                cell.dayIndex?.let { selectedDayIndex = it }
                                            }
                                            .let { mod ->
                                                if (cell.dayIndex != null) mod.testTag("cal_day_${cell.dayIndex}") else mod
                                            },
                                        contentAlignment = Alignment.TopCenter
                                    ) {
                                        if (cell.dayOfMonth > 0) {
                                            Surface(
                                                color = Color.Transparent,
                                                shape = RoundedCornerShape(10.dp),
                                                border = BorderStroke(
                                                    if (cell.isCurrentDay || isSelected) 1.4.dp else 0.8.dp,
                                                    cellBorder
                                                ),
                                                modifier = Modifier.fillMaxSize()
                                            ) {
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .padding(4.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text(
                                                        text = "${cell.dayOfMonth}",
                                                        fontFamily = SpaceGroteskFontFamily,
                                                        fontSize = 11.sp,
                                                        fontWeight = if (cell.isCurrentDay || cell.isMatchDay) FontWeight.Bold else FontWeight.Medium,
                                                        color = when {
                                                            cell.dayIndex == null -> TextSecondary.copy(alpha = 0.30f)
                                                            cell.isCurrentDay -> kitInk
                                                            cell.isMatchDay -> TextPrimary
                                                            else -> TextSecondary
                                                        }
                                                    )

                                                    // Event Marker Badge / Micro Tag (Gerçek Turnuva Logosu ile)
                                                    if (cell.isMatchDay) {
                                                        val fx = cell.fixture
                                                        val oppClub = if (fx != null) {
                                                            if (fx.homeClubId == career.contract.clubId) career.clubs.find { it.id == fx.awayClubId }
                                                            else career.clubs.find { it.id == fx.homeClubId }
                                                        } else null
                                                        val oppShort = oppClub?.shortName ?: if (fx != null) {
                                                            if (fx.homeClubId == career.contract.clubId) fx.awayClubName.take(3).uppercase()
                                                            else fx.homeClubName.take(3).uppercase()
                                                        } else "MAÇ"
                                                        val tournamentLogoRes = com.example.engine.tournament.getTournamentDrawableRes(
                                                            leagueId = fx?.leagueId,
                                                            fixtureId = fx?.id,
                                                            dateLabel = fx?.dateLabel
                                                        )

                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                                                        ) {
                                                            if (tournamentLogoRes != null) {
                                                                Image(
                                                                    painter = painterResource(id = tournamentLogoRes),
                                                                    contentDescription = "Turnuva",
                                                                    modifier = Modifier
                                                                        .size(13.dp)
                                                                        .clip(RoundedCornerShape(2.dp)),
                                                                    contentScale = ContentScale.Fit
                                                                )
                                                            } else if (oppClub != null) {
                                                                ClubCrestBadge(
                                                                    shortName = oppClub.shortName,
                                                                    primaryHex = oppClub.primaryColorHex,
                                                                    secondaryHex = oppClub.secondaryColorHex,
                                                                    size = 13.dp,
                                                                    clubId = oppClub.id,
                                                                    clubName = oppClub.name,
                                                                    showStars = false
                                                                )
                                                            }
                                                            Surface(
                                                                color = if (fx?.played == true) SurfacePrimary else kitInk,
                                                                shape = RoundedCornerShape(4.dp),
                                                                border = if (fx?.played == true) BorderStroke(0.8.dp, kitInk) else null
                                                            ) {
                                                                Text(
                                                                    text = if (fx?.played == true) "${fx.homeScore}-${fx.awayScore}" else oppShort,
                                                                    fontFamily = SpaceGroteskFontFamily,
                                                                    fontSize = 8.sp,
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = if (fx?.played == true) kitInk else BackgroundPrimary,
                                                                    modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp)
                                                                )
                                                            }
                                                        }
                                                    } else if (cell.events.any { it.title.contains("Gala", ignoreCase = true) || it.title.contains("Ödül", ignoreCase = true) || it.id.contains("SEASON_END") }) {
                                                        Surface(
                                                            color = BrightGold.copy(alpha = 0.22f),
                                                            shape = RoundedCornerShape(4.dp),
                                                            border = BorderStroke(0.8.dp, BrightGold)
                                                        ) {
                                                            Text(
                                                                text = "🏆 GALA",
                                                                fontFamily = SpaceGroteskFontFamily,
                                                                fontSize = 7.5.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                color = BrightGold,
                                                                modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp)
                                                            )
                                                        }
                                                    } else if (cell.events.any { it.title.contains("Millî", ignoreCase = true) || it.title.contains("Milli", ignoreCase = true) || it.eventType.contains("NAT") }) {
                                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                                            Image(
                                                                painter = painterResource(id = R.drawable.logo_milli_takim),
                                                                contentDescription = "Millî Takım",
                                                                modifier = Modifier.size(12.dp)
                                                            )
                                                            Text(
                                                                text = "MİLLÎ",
                                                                fontFamily = SpaceGroteskFontFamily,
                                                                fontSize = 7.5.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                color = Color(0xFFE74C3C)
                                                            )
                                                        }
                                                    } else if (cell.isTrainingDay) {
                                                        Surface(
                                                            color = kitInk.copy(alpha = 0.16f),
                                                            shape = RoundedCornerShape(3.dp),
                                                            border = BorderStroke(0.6.dp, kitInk.copy(alpha = 0.7f))
                                                        ) {
                                                            Text(
                                                                text = "İDMAN",
                                                                fontFamily = SpaceGroteskFontFamily,
                                                                fontSize = 7.5.sp,
                                                                fontWeight = FontWeight.SemiBold,
                                                                color = kitInk,
                                                                modifier = Modifier.padding(horizontal = 3.dp, vertical = 0.5.dp)
                                                            )
                                                        }
                                                    } else if (cell.isSocialOrTransferDay) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(6.dp)
                                                                .clip(CircleShape)
                                                                .background(GoldPrimary)
                                                        )
                                                    } else {
                                                        Spacer(modifier = Modifier.height(4.dp))
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Calendar Legend Strip
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CalendarLegendItem(color = kitInk, label = "Bugün")
                            CalendarLegendItem(color = kitInk, label = "Maç Günü")
                            CalendarLegendItem(color = kitInk.copy(alpha = 0.65f), label = "Antrenman")
                            CalendarLegendItem(color = GoldPrimary, label = "Etkinlik")
                        }
                    }
                }
            }

            // 3. SEÇİLİ GÜN DETAYLARI PANELİ (Coated Dossier Panel)
            item {
                val isSelectedToday = selectedDayIndex == career.currentDayIndex
                val isSelectedFuture = selectedDayIndex > career.currentDayIndex
                Surface(
                    color = SurfacePrimary,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(
                        1.2.dp,
                        if (isSelectedToday) kitInk else StrokePremiumStrong
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("selected_day_detail_panel")
                ) {
                    Column(
                        modifier = Modifier
                            .background(
                                Brush.verticalGradient(
                                    listOf(SurfaceElevated.copy(alpha = 0.60f), SurfacePrimary)
                                )
                            )
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "SEÇİLİ GÜN PROGRAMI",
                                    fontFamily = SpaceGroteskFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.5.sp,
                                    color = kitInk
                                )
                                Text(
                                    text = "GÜN $selectedDayIndex • ${CareerEngine.formatGameDate(selectedDayIndex, career.currentSeasonYear)}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (isSelectedToday) {
                                Surface(
                                    color = kitInk,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = "BUGÜN",
                                        fontFamily = SpaceGroteskFontFamily,
                                        fontSize = 10.5.sp,
                                        color = BackgroundPrimary,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }

                        if (selectedDayFixture != null) {
                            val homeClub = career.clubs.find { it.id == selectedDayFixture.homeClubId } ?: career.currentClub
                            val awayClub = career.clubs.find { it.id == selectedDayFixture.awayClubId } ?: career.clubs.last()
                            val isUserHome = selectedDayFixture.homeClubId == career.contract.clubId
                            val opponentClub = if (isUserHome) awayClub else homeClub
                            val userClub = if (isUserHome) homeClub else awayClub
                            val opponentRank = career.standings.indexOfFirst { it.clubId == opponentClub.id }.let { if (it >= 0) it + 1 else null }
                            val opponentStanding = career.standings.find { it.clubId == opponentClub.id }
                            val userRank = career.standings.indexOfFirst { it.clubId == userClub.id }.let { if (it >= 0) it + 1 else null }
                            val userStanding = career.standings.find { it.clubId == userClub.id }

                            Surface(
                                color = BackgroundPrimary.copy(alpha = 0.88f),
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.2.dp, StrokePremiumStrong),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    // Top Bar: Turnuva / Lig Rozeti & Karşılaşma Bilgisi
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            TournamentCrestBadge(
                                                leagueId = selectedDayFixture.leagueId,
                                                fixtureId = selectedDayFixture.id,
                                                dateLabel = selectedDayFixture.dateLabel,
                                                size = 26.dp
                                            )
                                            Column {
                                                Text(
                                                    text = if (selectedDayFixture.isCupMatch) selectedDayFixture.dateLabel.uppercase() else "HAFTA ${selectedDayFixture.week} • ${career.currentClub.leagueName.uppercase()}",
                                                    fontFamily = SpaceGroteskFontFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 11.sp,
                                                    color = kitInk
                                                )
                                                Text(
                                                    text = if (isUserHome) "🏠 İÇ SAHA KARŞILAŞMASI" else "✈️ DEPLASMAN MÜCADELESİ",
                                                    fontFamily = SpaceGroteskFontFamily,
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontSize = 9.5.sp,
                                                    color = TextSecondary
                                                )
                                            }
                                        }
                                        Surface(
                                            color = if (selectedDayFixture.played) SurfaceElevated else kitInk.copy(alpha = 0.16f),
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(1.dp, if (selectedDayFixture.played) StrokePremium else kitInk)
                                        ) {
                                            Text(
                                                text = if (selectedDayFixture.played) "TAMAMLANDI" else "⏰ ${selectedDayFixture.kickOffTime}",
                                                fontFamily = SpaceGroteskFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 10.sp,
                                                color = if (selectedDayFixture.played) TextSecondary else kitInk,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(14.dp))

                                    // Scoreboard Row with High-Resolution Crest Badges & Table Ranks
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        // Home Club
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            ClubCrestBadge(
                                                shortName = homeClub.shortName,
                                                primaryHex = homeClub.primaryColorHex,
                                                secondaryHex = homeClub.secondaryColorHex,
                                                size = 48.dp,
                                                clubId = homeClub.id,
                                                clubName = homeClub.name
                                            )
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = homeClub.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = TextPrimary,
                                                fontWeight = FontWeight.Bold,
                                                textAlign = TextAlign.Center,
                                                maxLines = 1
                                            )
                                            val hRank = career.standings.indexOfFirst { it.clubId == homeClub.id }.let { if (it >= 0) it + 1 else null }
                                            val hStanding = career.standings.find { it.clubId == homeClub.id }
                                            if (hRank != null) {
                                                Surface(
                                                    color = SurfaceElevated.copy(alpha = 0.6f),
                                                    shape = RoundedCornerShape(4.dp),
                                                    modifier = Modifier.padding(top = 2.dp)
                                                ) {
                                                    Text(
                                                        text = "$hRank. Sıra • ${hStanding?.points ?: 0}P",
                                                        fontFamily = SpaceGroteskFontFamily,
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = if (hRank <= 3) BrightGold else TextSecondary,
                                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                                    )
                                                }
                                            }
                                        }

                                        // Center VS / Score
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier.padding(horizontal = 8.dp)
                                        ) {
                                            Surface(
                                                color = SurfaceElevated,
                                                shape = RoundedCornerShape(10.dp),
                                                border = BorderStroke(1.2.dp, if (selectedDayFixture.played) kitInk else StrokePremium)
                                            ) {
                                                Text(
                                                    text = if (selectedDayFixture.played) {
                                                        "${selectedDayFixture.homeScore} - ${selectedDayFixture.awayScore}"
                                                    } else {
                                                        "VS"
                                                    },
                                                    fontFamily = BarlowCondensedFontFamily,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontSize = 24.sp,
                                                    color = if (selectedDayFixture.played) kitInk else BrightGold,
                                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = if (selectedDayFixture.played) "MAÇ SONUCU" else selectedDayFixture.kickOffTime,
                                                fontFamily = SpaceGroteskFontFamily,
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = TextSecondary
                                            )
                                        }

                                        // Away Club
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            ClubCrestBadge(
                                                shortName = awayClub.shortName,
                                                primaryHex = awayClub.primaryColorHex,
                                                secondaryHex = awayClub.secondaryColorHex,
                                                size = 48.dp,
                                                clubId = awayClub.id,
                                                clubName = awayClub.name
                                            )
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = awayClub.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = TextPrimary,
                                                fontWeight = FontWeight.Bold,
                                                textAlign = TextAlign.Center,
                                                maxLines = 1
                                            )
                                            val aRank = career.standings.indexOfFirst { it.clubId == awayClub.id }.let { if (it >= 0) it + 1 else null }
                                            val aStanding = career.standings.find { it.clubId == awayClub.id }
                                            if (aRank != null) {
                                                Surface(
                                                    color = SurfaceElevated.copy(alpha = 0.6f),
                                                    shape = RoundedCornerShape(4.dp),
                                                    modifier = Modifier.padding(top = 2.dp)
                                                ) {
                                                    Text(
                                                        text = "$aRank. Sıra • ${aStanding?.points ?: 0}P",
                                                        fontFamily = SpaceGroteskFontFamily,
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = if (aRank <= 3) BrightGold else TextSecondary,
                                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(14.dp))

                                    // CANLI RAKİP ANALİZİ & STADYUM KARTI
                                    Surface(
                                        color = SurfaceElevated.copy(alpha = 0.55f),
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, StrokePremium),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    Text(text = "🏟️", fontSize = 12.sp)
                                                    Text(
                                                        text = "${selectedDayFixture.stadiumName} (${opponentClub.stadiumCapacity} Kapasite)",
                                                        fontFamily = SpaceGroteskFontFamily,
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = TextPrimary
                                                    )
                                                }
                                                if (opponentRank != null) {
                                                    Surface(
                                                        color = kitInk.copy(alpha = 0.18f),
                                                        shape = RoundedCornerShape(4.dp),
                                                        border = BorderStroke(0.8.dp, kitInk)
                                                    ) {
                                                        Text(
                                                            text = "Rakip: $opponentRank. Sırada",
                                                            fontFamily = SpaceGroteskFontFamily,
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = kitInk,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                            }

                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "Teknik Direktör: ${opponentClub.managerName} (${opponentClub.managerTacticalStyle})",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontSize = 10.sp,
                                                    color = TextSecondary
                                                )
                                                if (opponentStanding != null && opponentStanding.recentForm.isNotEmpty()) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                    ) {
                                                        opponentStanding.recentForm.takeLast(4).forEach { formLetter ->
                                                            val formColor = when (formLetter) {
                                                                "G" -> Color(0xFF2ECC71)
                                                                "B" -> Color(0xFFF1C40F)
                                                                else -> Color(0xFFE74C3C)
                                                            }
                                                            Surface(
                                                                color = formColor.copy(alpha = 0.2f),
                                                                shape = RoundedCornerShape(2.dp),
                                                                border = BorderStroke(0.6.dp, formColor)
                                                            ) {
                                                                Text(
                                                                    text = formLetter,
                                                                    fontFamily = SpaceGroteskFontFamily,
                                                                    fontSize = 8.5.sp,
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = formColor,
                                                                    modifier = Modifier.padding(horizontal = 3.dp, vertical = 0.5.dp)
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))

                                    if (selectedDayFixture.played) {
                                        Text(
                                            text = "Karşılaşma tamamlandı • Maç Skoru: ${selectedDayFixture.homeScore} - ${selectedDayFixture.awayScore}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = kitInk
                                        )
                                    } else if (isSelectedToday) {
                                        FLPrimaryButton(
                                            text = "MAÇA ÇIK (${career.nextMatchStartingStatus.labelTr})",
                                            onClick = onPlayMatchToday,
                                            icon = Icons.Default.SportsSoccer,
                                            modifier = Modifier.fillMaxWidth(),
                                            testTag = "btn_selected_day_play_match"
                                        )
                                    } else if (isSelectedFuture) {
                                        Text(
                                            text = "Bu karşılaşma Gün $selectedDayIndex (${selectedDayFixture.kickOffTime}) tarihinde oynanacak. Oynamak için takvimi ilerletin.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary
                                        )
                                    }
                                }
                            }
                        }

                        selectedDayEvents.forEach { ev ->
                            Surface(
                                color = BackgroundPrimary.copy(alpha = 0.78f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, StrokePremium),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "${ev.eventType} • ${ev.timeLabel}",
                                            fontFamily = SpaceGroteskFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.5.sp,
                                            color = kitInk
                                        )
                                        Text(
                                            text = ev.location,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = ev.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = ev.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                    ev.outcomeSummary?.let { out ->
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "Rapor: $out",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = kitInk
                                        )
                                    }
                                }
                            }
                        }

                        if (isSelectedToday && !career.trainedToday && selectedDayFixture == null) {
                            FLSecondaryButton(
                                text = "BUGÜNKÜ ANTRENMAN TESİSLERİNE GİT",
                                onClick = onOpenTraining,
                                icon = Icons.Default.FitnessCenter,
                                borderColor = kitInk,
                                textColor = kitInk,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        } else {
            // HAFTALIK GÖRÜNÜM LİSTESİ
            val weeklyEvents = career.calendarEvents.filter {
                it.dayIndex in career.currentDayIndex..(career.currentDayIndex + 10)
            }
            items(weeklyEvents, key = { it.id }) { ev ->
                val isToday = ev.dayIndex == career.currentDayIndex
                val isMatch = ev.eventType == "MAÇ"
                Surface(
                    color = if (isToday) SurfaceElevated else SurfacePrimary,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                        width = if (isToday || isMatch) 1.2.dp else 1.dp,
                        color = when {
                            isToday -> kitInk
                            isMatch -> kitInk
                            else -> StrokePremium
                        }
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        val fxOnDay = if (isMatch) career.fixtures.find { it.dayIndex == ev.dayIndex && (it.homeClubId == career.contract.clubId || it.awayClubId == career.contract.clubId) } else null
                        val oppClub = fxOnDay?.let {
                            if (it.homeClubId == career.contract.clubId) career.clubs.find { c -> c.id == it.awayClubId }
                            else career.clubs.find { c -> c.id == it.homeClubId }
                        }
                        val weekTourLogo = com.example.engine.tournament.getTournamentDrawableRes(
                            leagueId = fxOnDay?.leagueId,
                            fixtureId = fxOnDay?.id,
                            dateLabel = fxOnDay?.dateLabel ?: ev.title
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (weekTourLogo != null) {
                                Image(
                                    painter = painterResource(id = weekTourLogo),
                                    contentDescription = "Turnuva Logosu",
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(RoundedCornerShape(4.dp)),
                                    contentScale = ContentScale.Fit
                                )
                            } else if (oppClub != null) {
                                ClubCrestBadge(
                                    shortName = oppClub.shortName,
                                    primaryHex = oppClub.primaryColorHex,
                                    secondaryHex = oppClub.secondaryColorHex,
                                    size = 22.dp,
                                    clubId = oppClub.id,
                                    clubName = oppClub.name,
                                    showStars = false
                                )
                            }
                            Text(
                                text = "GÜN ${ev.dayIndex} • ${ev.dateLabel} • ${ev.eventType}",
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = if (isMatch) kitInk else TextSecondary
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (oppClub != null) {
                                ClubCrestBadge(
                                    shortName = oppClub.shortName,
                                    primaryHex = oppClub.primaryColorHex,
                                    secondaryHex = oppClub.secondaryColorHex,
                                    size = 28.dp,
                                    clubId = oppClub.id,
                                    clubName = oppClub.name
                                )
                            }
                            Column {
                                Text(ev.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Bold)
                                Text(ev.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarLegendItem(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary
        )
    }
}

@Composable
fun PlayerProfileArchiveScreen(
    career: CareerSaveState,
    onBack: () -> Unit
) {
    val kitInk = MaterialTheme.colorScheme.primary
    val p = career.player
    val club = career.currentClub
    val attr = p.attributes
    val stats = p.currentSeasonStats

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkPitchSurface)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri", tint = PrimaryWhite)
                }
                Column {
                    Text(
                        text = "OYUNCU PROFİLİ VE KARİYER İSTATİSTİKLERİ",
                        fontFamily = TekoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 30.sp,
                        color = PrimaryWhite
                    )
                    Text(
                        text = p.dataSourceInfo,
                        style = MaterialTheme.typography.labelSmall,
                        color = kitInk
                    )
                }
            }
        }

        item {
            BroadcastPlayerCard(
                playerId = p.id,
                clubId = club.id,
                fullName = p.fullName,
                kitName = p.kitName,
                kitNumber = p.kitNumber,
                position = p.primaryPosition,
                overallRating = p.overallRating,
                potential = p.potential,
                clubName = club.name,
                clubShortName = club.shortName,
                clubPrimaryHex = club.primaryColorHex,
                clubSecondaryHex = club.secondaryColorHex,
                nationality = p.nationality,
                attributes = attr,
                appearance = p.appearance
            )
        }

        // Contract & Bio Summary
        item {
            Surface(
                color = DeepStadiumGreen,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, CrispWhiteBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("KİŞİSEL KİMLİK & SÖZLEŞME", style = MaterialTheme.typography.labelLarge, color = ChampionshipGold)
                    Text("Yaş: ${p.age} (${p.birthDate}) • Doğum Yeri: ${p.city}, ${p.country}", style = MaterialTheme.typography.bodySmall, color = PrimaryWhite)
                    Text("Boy / Kilo: ${p.heightCm} cm / ${p.weightKg} kg • Baskın Ayak: ${p.preferredFoot.labelTr}", style = MaterialTheme.typography.bodySmall, color = PrimaryWhite)
                    Text("Piyasa Değeri: ${p.marketValueEur} € • Maaş: ${career.contract.weeklyWageEur} €/Hafta", style = MaterialTheme.typography.bodySmall, color = kitInk)
                    Text("Sözleşme: ${career.contract.startSeasonYear} - ${career.contract.endSeasonYear} (${career.contract.role.labelTr})", style = MaterialTheme.typography.bodySmall, color = SecondaryMintGray)
                    Text("Geçmiş: ${p.backgroundStory}", style = MaterialTheme.typography.bodySmall, color = SecondaryMintGray)
                }
            }
        }

        // Current Season Stats
        item {
            Surface(
                color = DeepStadiumGreen,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, GoldBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${career.currentSeasonYear}/${career.currentSeasonYear + 1} SEZONU İSTATİSTİKLERİ", style = MaterialTheme.typography.labelLarge, color = ChampionshipGold)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        StatBox("MAÇ", stats.appearances.toString())
                        StatBox("İLK 11", stats.starts.toString())
                        StatBox("DAKİKA", stats.minutesPlayed.toString())
                        StatBox("GOL", stats.goals.toString())
                        StatBox("ASİST", stats.assists.toString())
                        StatBox("ORT. PUAN", stats.averageRating.toString())
                    }
                }
            }
        }

        // Detailed 13 Attributes Breakdown
        item {
            Surface(
                color = DeepStadiumGreen,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, CrispWhiteBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("DETAYLI ALT ÖZELLİKLER", style = MaterialTheme.typography.labelLarge, color = ChampionshipGold)
                    AttributeBarRow("Şut / Bitiricilik", attr.shooting)
                    AttributeBarRow("Pas İsabeti", attr.passing)
                    AttributeBarRow("Dribbling / Çalım", attr.dribbling)
                    AttributeBarRow("İlk Kontrol", attr.firstTouch)
                    AttributeBarRow("Hız / Sprint", attr.pace)
                    AttributeBarRow("Çeviklik", attr.agility)
                    AttributeBarRow("Dayanıklılık", attr.stamina)
                    AttributeBarRow("Fiziksel Güç", attr.strength)
                    AttributeBarRow("Savunma / Müdahale", attr.defending)
                    AttributeBarRow("Taktik Disiplin", attr.tactics)
                    AttributeBarRow("Oyun Görüşü", attr.vision)
                    AttributeBarRow("Duran Toplar", attr.setPieces)
                }
            }
        }

        // Past Seasons Archive
        if (p.careerArchive.isNotEmpty()) {
            item {
                Surface(
                    color = DeepStadiumGreen,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, CrispWhiteBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("KARİYER ARŞİVİ VE KUPALAR", style = MaterialTheme.typography.labelLarge, color = ChampionshipGold)
                        p.careerArchive.forEach { rec ->
                            Surface(
                                color = DarkPitchSurface,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        text = "${rec.seasonYear}/${rec.seasonYear + 1} • ${rec.clubName} (${rec.leagueName})",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = PrimaryWhite
                                    )
                                    Text(
                                        text = "${rec.appearances} Maç (${rec.starts} İlk 11) • ${rec.goals} Gol • ${rec.assists} Asist • Ort: ${rec.averageRating}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = kitInk
                                    )
                                    if (rec.trophiesWon.isNotEmpty()) {
                                        Text(
                                            text = "Kupalar: ${rec.trophiesWon.joinToString(", ")}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = BrightGold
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

@Composable
private fun StatBox(label: String, value: String) {
    val kitInk = MaterialTheme.colorScheme.primary
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = SecondaryMintGray)
        Text(
            text = value,
            fontFamily = TekoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 26.sp,
            color = kitInk
        )
    }
}

@Composable
private fun AttributeBarRow(name: String, value: Int) {
    val kitInk = MaterialTheme.colorScheme.primary
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = name,
            style = MaterialTheme.typography.bodySmall,
            color = PrimaryWhite,
            modifier = Modifier.width(130.dp)
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(8.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.12f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction = (value.coerceIn(1, 99) / 100f))
                    .height(8.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            value >= 80 -> kitInk
                            value >= 65 -> kitInk
                            else -> ChampionshipGold
                        }
                    )
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = value.toString(),
            style = MaterialTheme.typography.labelMedium,
            color = PrimaryWhite,
            modifier = Modifier.width(28.dp),
            textAlign = TextAlign.End
        )
    }
}
