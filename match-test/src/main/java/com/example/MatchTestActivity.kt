package com.example

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.engine.*
import com.example.model.*
import com.example.ui.screens.match.InteractiveMatchScreen
import com.example.ui.theme.FootballLifeTheme
import kotlinx.coroutines.delay

private val scenarios = linkedMapOf(
    "RANDOM" to "Yeni pozisyon",
    "ONE_ON_ONE" to "Kaleciyle karşı karşıya",
    "FREE_KICK_CURVE" to "Serbest vuruş",
    "PENALTY_KICK" to "Penaltı",
    "CORNER_KICK" to "Korner",
    "ACROBATIC_VOLLEY" to "Vole",
    "WING_CROSS_OR_CUT_IN" to "Kanat atağı",
    "EDGE_OF_BOX_FINESSE" to "Ceza sahası dışı",
    "WATCH" to "2D • Önemli an",
    "MATCH" to "Maçı baştan oyna"
)

private fun club(id: String, name: String, color: String) = Club(id, name, id, "TR", "İstanbul", "L", "Lig", 1,
    color, "#ffffff", 10000, 4, 74, "Kaya", "Pres", "Arena", 42000,
    keySquadMembers = listOf("Aras", "Tekin", "Wolf", "Sarp", "Bora", "Aslan", "Mira", "Silva", "Costa", "Alp", "Can")
        .mapIndexed { i, n -> SquadMemberInfo("$id$i", n, if (i == 0) Position.GK else Position.ST,
            listOf(1,2,3,4,5,6,8,10,11,7,9)[i], 75, 24) })

private val home = club("MAV", "Mavişehir", "#1872ff")
private val away = club("KOR", "Kor FK", "#eb2440")
private val fixture = LeagueFixture("test", "L", 1, 1, "1", "21:00", home.id, home.name, away.id, away.name, "Arena")
private val player = PlayerProfile("user", "Efe", "Kaya", "2004", 22, "TR", "İstanbul", "TR",
    "KAYA", 9, Position.ST, emptyList(), PreferredFoot.RIGHT, 180, 75, PlayerAppearance(),
    PlayerAttributes(shooting = 83, passing = 80, setPieces = 81, dribbling = 84), 94)
private val career = CareerSaveState(saveSlotId = 1, careerTitle = "Test", createdAtMs = 0, updatedAtMs = 0,
    currentLeagueId = "L", player = player, contract = Contract(home.id, home.name, 500, 50, 50, 2026, 2028, SquadRole.STARTER),
    balanceEur = 0, clubs = listOf(home, away), standings = emptyList(), fixtures = listOf(fixture),
    topScorers = emptyList(), npcs = emptyList(), calendarEvents = emptyList(), transactions = emptyList(),
    newsEvents = emptyList(), socialPosts = emptyList())

private class Session {
    lateinit var engine: MatchSimulationEngine
    private var seed = System.nanoTime()
    fun select(type: String): LiveMatchUiState {
        // Find a natural occurrence, so formations and wind use the normal game rules.
        repeat(150) {
            engine = MatchSimulationEngine(++seed)
            var state = engine.startKickOff(engine.createInitialMatchState(fixture, home, away, player, home.id, StartingStatus.STARTER))
            if (type == "MATCH") return state
            while (state.phase == MatchPhase.LIVE_PLAY) {
                state = engine.advanceMatchMinute(state, player)
                if (type == "WATCH" && state.broadcastChance != null) return state
                if (state.activeDecision?.scenarioType == type || (type == "RANDOM" && state.activeDecision != null)) return state
            }
        }
        return select("MATCH")
    }
}

class MatchTestActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { FootballLifeTheme { MatchTest() } }
        Toast.makeText(this, "Pozisyon seçmek veya tekrar denemek için Geri’ye bas", Toast.LENGTH_LONG).show()
    }
}

@Composable
private fun MatchTest() {
    val session = remember { Session() }
    var state by remember { mutableStateOf(session.select("RANDOM")) }
    var checkpoint by remember { mutableStateOf(state) }
    var menu by remember { mutableStateOf(false) }
    BackHandler { menu = true }
    LaunchedEffect(menu, state.phase, state.activeDecision?.id) {
        while (!menu && state.phase in listOf(MatchPhase.LIVE_PLAY, MatchPhase.ACTION_RESOLUTION, MatchPhase.GOAL_CELEBRATION, MatchPhase.CRITICAL_DECISION)) {
            delay(if (state.phase == MatchPhase.ACTION_RESOLUTION || state.phase == MatchPhase.GOAL_CELEBRATION) 28L else 42L)
            val old = state
            state = session.engine.stepAnimationFrame(old, player)
            if (state === old) break
            if (old.phase != MatchPhase.CRITICAL_DECISION && state.phase == MatchPhase.CRITICAL_DECISION) checkpoint = state
        }
    }
    Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
        InteractiveMatchScreen(career, state, GraphicsQuality.HIGH, {}, {},
            onResumeSecondHalf = { state = session.engine.resumeSecondHalf(state, player) },
            onChangeSpeed = { state = state.copy(speedMultiplier = it) },
            onChooseDecisionOption = { state = session.engine.resolveCriticalDecision(state, it, player) },
            onFinishMatch = { menu = true },
            onSkipToNextMoment = {
                state = session.engine.skipToNextPlayableMoment(state, player)
                if (state.phase == MatchPhase.CRITICAL_DECISION) checkpoint = state
            })
    }
    if (menu) Dialog(onDismissRequest = { menu = false }) {
        Surface(shape = MaterialTheme.shapes.large) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(18.dp)) {
                Text("Maç testi", style = MaterialTheme.typography.titleLarge)
                Button(onClick = { state = checkpoint; menu = false }, modifier = Modifier.fillMaxWidth()) {
                    Text("Aynı pozisyonu tekrar oyna")
                }
                scenarios.forEach { (type, label) ->
                    TextButton(onClick = { state = session.select(type); checkpoint = state; menu = false },
                        modifier = Modifier.fillMaxWidth()) { Text(label) }
                }
                TextButton(onClick = { menu = false }, modifier = Modifier.fillMaxWidth()) { Text("Devam et") }
            }
        }
    }
}
