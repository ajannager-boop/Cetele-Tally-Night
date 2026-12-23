package com.nagerlabs.cetele.ui.genericgame

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.net.Uri
import android.os.Environment
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nagerlabs.cetele.R
import com.nagerlabs.cetele.core.data.GenericSessionSnapshot
import com.nagerlabs.cetele.core.data.Player
import com.nagerlabs.cetele.core.model.GameDefinitions
import com.nagerlabs.cetele.core.model.GameType
import com.nagerlabs.cetele.core.model.PenaltyPreset
import com.nagerlabs.cetele.games.batak.BatakEngine
import com.nagerlabs.cetele.games.king.KingEngine
import com.nagerlabs.cetele.games.pisti.PistiEngine
import com.nagerlabs.cetele.games.tileokey.TileOkeyScoring
import com.nagerlabs.cetele.games.tavla.TavlaEngine
import com.nagerlabs.cetele.ui.MAX_MANUAL_SCORE
import com.nagerlabs.cetele.ui.kut.KutAvatar
import com.nagerlabs.cetele.ui.parseManualScore
import com.nagerlabs.cetele.ui.sanitizeManualScoreInput
import com.nagerlabs.cetele.ui.sanitizeRemainingInput
import com.nagerlabs.cetele.ui.rememberSaveableFormList
import com.nagerlabs.cetele.ui.rememberSaveableFormValue
import com.nagerlabs.cetele.ui.rememberSaveableNullablePlayerId
import com.nagerlabs.cetele.ui.rememberSaveableNullableString
import com.nagerlabs.cetele.ui.rememberSaveablePlayerMap
import com.nagerlabs.cetele.ui.rememberSaveableSideTextMap
import com.nagerlabs.cetele.util.shareScoreSnapshot
import androidx.compose.ui.platform.LocalContext
import com.nagerlabs.cetele.ui.design.AdaptivePanelWidth
import com.nagerlabs.cetele.ui.design.dialogMaxWidth
import com.nagerlabs.cetele.ui.design.BrandCard
import com.nagerlabs.cetele.ui.design.adaptiveContent
import com.nagerlabs.cetele.ui.design.rememberAdaptiveWindow
import com.nagerlabs.cetele.ui.design.BrandLoading
import com.nagerlabs.cetele.ui.design.GameFeedbackKind
import com.nagerlabs.cetele.ui.design.rememberGameFeedback
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GenericGameScreen(
  viewModel: GenericGameViewModel,
  gameType: GameType,
  sessionId: Long = 0,
  onExitHome: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val busy by viewModel.actionInProgress.collectAsStateWithLifecycle()
  val snapshot = state.snapshot
  val appContext = androidx.compose.ui.platform.LocalContext.current
  val feedback = rememberGameFeedback()
  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()
  val handSavedText = stringResource(R.string.generic_hand_saved)
  val undoText = stringResource(R.string.generic_undo_saved_hand)
  var showExit by remember { mutableStateOf(false) }
  val inActiveGame = snapshot != null && !state.isFinished

  LaunchedEffect(gameType, sessionId) { viewModel.loadForGame(gameType, sessionId) }

  // Küt'teki gibi: aktif oyunda geri tuşu çıkış onayı sorar (oyun kayıtlı, devam edilebilir).
  BackHandler(enabled = inActiveGame) { showExit = true }

  // El kaydı / oyun bitişi geri bildirimi: tüm paneller tek noktadan izlenir.
  var prevScoredCount by remember { mutableStateOf<Int?>(null) }
  var prevFinished by remember { mutableStateOf<Boolean?>(null) }
  val scoredCount = snapshot?.scoredRoundCount
  LaunchedEffect(snapshot?.sessionId, scoredCount, state.isFinished) {
    val prevScored = prevScoredCount
    val wasFinished = prevFinished
    if (prevScored != null && scoredCount != null && wasFinished != null) {
      when {
        state.isFinished && !wasFinished -> {
          snackbarHostState.currentSnackbarData?.dismiss()
          feedback.play(GameFeedbackKind.FINISH)
        }
        scoredCount > prevScored -> {
          feedback.play(GameFeedbackKind.SAVE)
          val savedRound = snapshot.scoredRounds.maxByOrNull { it.roundIndex }
          val savedSessionId = snapshot.sessionId
          scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val result =
              snackbarHostState.showSnackbar(
                message = handSavedText,
                actionLabel = undoText,
                withDismissAction = true,
                duration = SnackbarDuration.Short,
              )
            if (result == SnackbarResult.ActionPerformed && savedRound != null) {
              viewModel.undoLastHand(savedSessionId, savedRound.roundIndex)
            }
          }
        }
      }
    }
    prevScoredCount = scoredCount
    prevFinished = state.isFinished
  }

  Scaffold(containerColor = Color.Transparent,
    modifier = modifier,
    snackbarHost = { SnackbarHost(snackbarHostState) },
    topBar = {
      TopAppBar(colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent), 
        title = {
          Text(
            snapshot?.config?.get("name")?.takeIf { gameType == GameType.CUSTOM }
              ?: stringResource(gameType.titleRes)
          )
        },
        navigationIcon = {
          IconButton(onClick = { if (inActiveGame) showExit = true else onExitHome() }) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.common_back))
          }
        },
      )
    },
  ) { innerPadding ->
    when {
      snapshot == null -> {
        if (state.loading) {
          BrandLoading(modifier = Modifier.padding(innerPadding))
        } else if (state.loadError) {
          Box(modifier = Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
              Text(stringResource(R.string.generic_load_error))
              Button(onClick = { viewModel.loadForGame(gameType, sessionId) }) {
                Text(stringResource(R.string.generic_retry))
              }
            }
          }
        } else {
          Box(modifier = Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
              Text(stringResource(R.string.generic_game_not_found))
              Button(onClick = onExitHome) { Text(stringResource(R.string.generic_home_button)) }
            }
          }
        }
      }
      state.isFinished -> {
        GenericResultContent(
          snapshot = snapshot,
          kingMade = state.kingMade,
          onHome = onExitHome,
          onRematch = { viewModel.rematch {} },
          rematchEnabled = !busy,
          onUndo = { viewModel.undoLastHand() },
          modifier = Modifier.padding(innerPadding),
        )
      }
      else -> {
        GenericActiveContent(
          viewModel = viewModel,
          snapshot = snapshot,
          modifier = Modifier.padding(innerPadding),
        )
      }
    }
  }
  if (showExit) {
    AlertDialog(
      modifier = Modifier.dialogMaxWidth(),
      onDismissRequest = { showExit = false },
      title = { Text(stringResource(R.string.kut_exit_title)) },
      text = { Text(stringResource(R.string.kut_exit_confirm)) },
      confirmButton = {
        Button(
          onClick = {
            showExit = false
            onExitHome()
          }
        ) {
          Text(stringResource(R.string.kut_exit))
        }
      },
      dismissButton = {
        TextButton(onClick = { showExit = false }) { Text(stringResource(R.string.common_cancel)) }
      },
    )
  }
}

@Composable
private fun GenericActiveContent(
  viewModel: GenericGameViewModel,
  snapshot: GenericSessionSnapshot,
  modifier: Modifier = Modifier,
) {
  val appContext = androidx.compose.ui.platform.LocalContext.current
  val type = snapshot.gameType
  val config = snapshot.config
  // Skorlu tur sayısı üzerinden: ceza için açılan skoruz tur el sayısını artırmaz,
  // panel durumu (saveable form, girdisi el) ceza eklenince sıfırlanmaz.
  val roundIndex = snapshot.scoredRoundCount + 1
  val players = snapshot.playersSeatOrder
  val offset = startOffset(type, config)
  val displayTotals = snapshot.totalsByPlayerId.mapValues { (_, v) -> v + offset }
  var confirmFinish by remember { mutableStateOf(false) }
  var confirmUndo by remember { mutableStateOf(false) }

  val leaderUnit: Pair<String, Int>? = remember(snapshot) {
    if (snapshot.scoredRoundCount == 0) {
      null
    } else {
      val units: List<Pair<String, Int>> =
        if (GameDefinitions.isTeams(type, config) && players.size == 4) {
          val tt = GameDefinitions.teamTotals(players.map { it.id }, snapshot.totalsByPlayerId)
          listOf((tt[0] ?: 0), (tt[1] ?: 0)).mapIndexed { i, v -> (if (i == 0) "A" else "B") to v }
        } else {
          players.map { it.fullName to (displayTotals[it.id] ?: 0) }
        }
      val sorted =
        if (GameDefinitions.winnerHighest(type, config)) units.sortedByDescending { it.second }
        else units.sortedBy { it.second }
      val top = sorted.firstOrNull()
      val second = sorted.getOrNull(1)
      if (top == null || second == null || top.second == second.second) null
      else top.first to kotlin.math.abs(top.second - second.second)
    }
  }

  // Bloklar iki düzende de aynen kullanılır: dar ekranda tek sütun LazyColumn,
  // geniş ekranda (tablet/yatay) solda tablo, sağda giriş paneli.
  val headerBlock: @Composable () -> Unit = {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      HandHeader(snapshot, roundIndex)
    leaderUnit?.let { (label, gap) ->
      val leaderLabel =
        when (label) {
          "A" -> stringResource(R.string.generic_team_a)
          "B" -> stringResource(R.string.generic_team_b)
          else -> label
        }
      Text(
        stringResource(R.string.generic_leader_gap_format, leaderLabel, gap),
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 4.dp),
        )
      }
    }
  }
  val totalsBlock: @Composable () -> Unit = {
    BrandCard(modifier = Modifier.fillMaxWidth()) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          stringResource(R.string.generic_totals_title),
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
        if (GameDefinitions.isTeams(type, config) && players.size == 4) {
          val teamTotals = GameDefinitions.teamTotals(players.map { it.id }, snapshot.totalsByPlayerId)
          // Klasik eşlide (yeni hesap) takım toplamı başlangıç puanından düşülür.
          val teamOffset =
            if (type == GameType.OKEY_CLASSIC && config["teamScoring"] == "team") offset else 0
          Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("${stringResource(R.string.generic_team_a)}: ${(teamTotals[0] ?: 0) + teamOffset}", fontWeight = FontWeight.Bold)
            Text("${stringResource(R.string.generic_team_b)}: ${(teamTotals[1] ?: 0) + teamOffset}", fontWeight = FontWeight.Bold)
          }
        }
        players.forEach { player ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              KutAvatar(player, sizeDp = 32)
              Text(player.fullName)
            }
            Text(
              (displayTotals[player.id] ?: 0).toString(),
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.SemiBold,
            )
          }
        }
      }
    }
  }
  val panelBlock: @Composable () -> Unit = {
    when (type) {
      GameType.KING -> KingPanel(viewModel, snapshot, roundIndex)
      GameType.BATAK -> BatakPanel(viewModel, snapshot, roundIndex)
      GameType.PISTI -> PistiPanel(viewModel, snapshot, roundIndex)
      GameType.TAVLA -> TavlaPanel(viewModel, snapshot, roundIndex)
      GameType.OKEY_CLASSIC -> ClassicOkeyPanel(viewModel, snapshot, roundIndex)
      GameType.OKEY_101 -> Okey101Panel(viewModel, snapshot, roundIndex)
      else -> CustomScorePanel(viewModel, snapshot, roundIndex)
    }
  }
  val penaltiesBlock: @Composable () -> Unit = {
    val presets = GameDefinitions.penaltyPresets(type, config)
    if (presets.isNotEmpty()) {
      PenaltiesSection(
        viewModel = viewModel,
        snapshot = snapshot,
        roundIndex = roundIndex,
        presets = presets,
      )
    } else if (type == GameType.CUSTOM) {
      val quick = GameDefinitions.quickScoreButtons(config)
      if (quick.isNotEmpty()) {
        Text(
          stringResource(R.string.custom_game_quick_title),
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
        )
      }
    }
  }
  val actionsBlock: @Composable () -> Unit = {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedButton(
          onClick = { confirmUndo = true },
          enabled = snapshot.scoredRoundCount > 0,
          modifier = Modifier.weight(1f),
        ) {
          Text(stringResource(R.string.common_undo))
        }
        Button(
          onClick = { shareScoreSnapshot(appContext, snapshot) },
          modifier = Modifier.weight(1f),
        ) {
          Icon(Icons.Rounded.Share, contentDescription = null)
          Text(stringResource(R.string.share_score_title), modifier = Modifier.padding(start = 8.dp))
        }
      }
      OutlinedButton(
        onClick = { confirmFinish = true },
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text(stringResource(R.string.generic_finish_now))
      }
    }
  }

  val window = rememberAdaptiveWindow()
  if (window.isExpanded) {
    Row(
      modifier = modifier.fillMaxSize().padding(16.dp),
      horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      LazyColumn(
        modifier = Modifier.weight(1f).fillMaxHeight(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        item { headerBlock() }
        item { totalsBlock() }
        item { actionsBlock() }
      }
      Column(
        modifier =
          Modifier.width(AdaptivePanelWidth)
            .fillMaxHeight()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        panelBlock()
        penaltiesBlock()
      }
    }
  } else {
    // LazyColumn değil Column: panel öğe kaydına (SaveableStateHolder)
    // gömülürse döndürmede geniş düzene geçişte form durumu kaybolur.
    // İçerik küçük ve sınırlı; kaydırma performansı etkilenmez.
    Column(
      modifier =
        modifier.fillMaxHeight().adaptiveContent()
          .verticalScroll(rememberScrollState())
          .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      headerBlock()
      totalsBlock()
      panelBlock()
      penaltiesBlock()
      actionsBlock()
    }
  }

  if (confirmUndo) {
    AlertDialog(
      modifier = Modifier.dialogMaxWidth(),
      onDismissRequest = { confirmUndo = false },
      title = { Text(stringResource(R.string.common_undo)) },
      text = { Text(stringResource(R.string.undo_confirm_message)) },
      confirmButton = {
        TextButton(
          onClick = {
            confirmUndo = false
            viewModel.undoLastHand()
          }
        ) {
          Text(stringResource(R.string.common_ok))
        }
      },
      dismissButton = {
        TextButton(onClick = { confirmUndo = false }) {
          Text(stringResource(R.string.common_cancel))
        }
      },
    )
  }

  if (confirmFinish) {
    AlertDialog(
      modifier = Modifier.dialogMaxWidth(),
      onDismissRequest = { confirmFinish = false },
      title = { Text(stringResource(R.string.generic_finish_now)) },
      text = { Text(stringResource(R.string.generic_finish_confirm_message)) },
      confirmButton = {
        TextButton(
          onClick = {
            confirmFinish = false
            viewModel.finishNow()
          }
        ) {
          Text(stringResource(R.string.common_ok))
        }
      },
      dismissButton = {
        TextButton(onClick = { confirmFinish = false }) {
          Text(stringResource(R.string.common_cancel))
        }
      },
    )
  }
}

@Composable
private fun HandHeader(snapshot: GenericSessionSnapshot, roundIndex: Int) {
  val type = snapshot.gameType
  val config = snapshot.config
  val expected = GameDefinitions.expectedRounds(type, config)
  Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
    Text(
      if (expected > 0) stringResource(R.string.generic_hand_of_format, roundIndex, expected)
      else stringResource(R.string.generic_hand_format, roundIndex),
      style = MaterialTheme.typography.headlineSmall,
      fontWeight = FontWeight.Bold,
    )
    if (type == GameType.KING && config["kingMode"] == KingEngine.MODE_CHOICE) {
      val playerCount = snapshot.playersSeatOrder.size
      val selectorSeat = KingEngine.selectorSeatForHand(snapshot.scoredRoundCount, playerCount)
      val selector = snapshot.playersSeatOrder.getOrNull(selectorSeat)
      if (selector != null) {
        Text(stringResource(R.string.king_selector_format, selector.fullName))
      }
      val playedSelections = snapshot.scoredRounds.flatMap { round ->
        val sel = round.meta["selector"]?.toIntOrNull() ?: return@flatMap emptyList<Pair<Int, String>>()
        listOf(sel to (round.meta["section"] ?: ""))
      }.filter { it.second.isNotEmpty() }
      val rights = KingEngine.choiceRightsRemaining(playedSelections, playerCount)
      snapshot.playersSeatOrder.forEachIndexed { seat, player ->
        val (ceza, koz) = rights[seat] ?: (3 to 2)
        Text(
          stringResource(R.string.king_rights_choice_format, player.fullName, ceza, koz),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    } else if (type == GameType.KING) {
      val def = KingEngine.buildSequence(snapshot.playersSeatOrder.size).getOrNull(roundIndex - 1)
      if (def != null) {
        Text(
          stringResource(kingSectionRes(def.section.key)),
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.SemiBold,
        )
        val taker = snapshot.playersSeatOrder.getOrNull(def.takerSeat)
        if (taker != null) {
          Text(stringResource(R.string.king_taker_format, taker.fullName))
        }
        Text(
          stringResource(
            R.string.king_unit_points_format,
            KingEngine.sectionWithPoints(def.section, config).unitPoints,
          )
        )
        Text(stringResource(R.string.king_counts_hint), color = MaterialTheme.colorScheme.onSurfaceVariant)
        snapshot.playersSeatOrder.forEachIndexed { seat, player ->
          val playedKoz =
            KingEngine.buildSequence(snapshot.playersSeatOrder.size)
              .take(snapshot.scoredRoundCount)
              .count { it.section.key == KingEngine.KOZ.key && it.takerSeat == seat }
          Text(
            stringResource(R.string.king_rights_format, player.fullName, 2 - playedKoz),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
    if (type == GameType.OKEY_CLASSIC && config["endMode"] == "race") {
      val start = config["startPoints"]?.toIntOrNull() ?: 0
      // Yeni eşli hesapta kalan, en düşük takım toplamına göre gösterilir.
      val lowest =
        if (GameDefinitions.isTeams(type, config) && config["teamScoring"] == "team" &&
          snapshot.playersSeatOrder.size == 4) {
          GameDefinitions.teamTotals(
              snapshot.playersSeatOrder.map { it.id },
              snapshot.totalsByPlayerId,
            )
            .values
            .minOrNull() ?: 0
        } else {
          snapshot.totalsByPlayerId.values.minOrNull() ?: 0
        }
      Text(stringResource(R.string.okey_remaining_points, start + lowest))
    }
  }
}

@Composable
internal fun kingSectionRes(key: String): Int =
  when (key) {
    KingEngine.EL.key -> R.string.king_section_el
    KingEngine.KUPA.key -> R.string.king_section_kupa
    KingEngine.ERKEK.key -> R.string.king_section_erkek
    KingEngine.KIZ.key -> R.string.king_section_kiz
    KingEngine.RIFKI.key -> R.string.king_section_rifki
    KingEngine.SONIKI.key -> R.string.king_section_soniki
    else -> R.string.king_section_koz
  }

@Composable
private fun presetLabel(preset: PenaltyPreset): String =
  when (preset.typeKey) {
    "islek_tas" -> stringResource(R.string.penalty_islek_tas)
    "okey_atma" -> stringResource(R.string.penalty_okey_atma)
    "geri_toplama" -> stringResource(R.string.penalty_geri_toplama)
    "okey_alinmasi" -> stringResource(R.string.penalty_okey_alinmasi)
    "el_gosterme" -> stringResource(R.string.penalty_el_gosterme)
    else -> preset.label
  }

@Composable
private fun storedPenaltyLabel(typeKey: String, label: String): String =
  when (typeKey) {
    "islek_tas" -> stringResource(R.string.penalty_islek_tas)
    "okey_atma" -> stringResource(R.string.penalty_okey_atma)
    "geri_toplama" -> stringResource(R.string.penalty_geri_toplama)
    "okey_alinmasi" -> stringResource(R.string.penalty_okey_alinmasi)
    "el_gosterme" -> stringResource(R.string.penalty_el_gosterme)
    "isler_atma" -> stringResource(R.string.kut_penalty_isler)
    "speaker_bonus" -> stringResource(R.string.kut_speaker_bonus_title)
    else -> label
  }

@Composable
private fun PenaltiesSection(
  viewModel: GenericGameViewModel,
  snapshot: GenericSessionSnapshot,
  roundIndex: Int,
  presets: List<PenaltyPreset>,
) {
  val currentRound = snapshot.rounds.lastOrNull { it.roundIndex == roundIndex }
  val busy by viewModel.actionInProgress.collectAsStateWithLifecycle()
  val feedback = rememberGameFeedback()
  var deleteTarget by remember {
    mutableStateOf<com.nagerlabs.cetele.core.data.PenaltyEntryEntity?>(null)
  }
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Text(
      stringResource(R.string.generic_penalty_title),
      style = MaterialTheme.typography.titleMedium,
      fontWeight = FontWeight.Bold,
    )
    snapshot.playersSeatOrder.forEach { player ->
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(player.fullName, fontWeight = FontWeight.Medium)
        presets.forEach { preset ->
          Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.errorContainer,
            modifier =
              Modifier.heightIn(min = 48.dp)
                .semantics { role = Role.Button }
                .clickable(enabled = !busy) {
                  feedback.play(GameFeedbackKind.PENALTY)
                  viewModel.addPenalty(player.id, preset.typeKey, preset.label, preset.points)
                },
          ) {
            Text(
              "${presetLabel(preset)} (${preset.points})",
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
              color = MaterialTheme.colorScheme.onErrorContainer,
              style = MaterialTheme.typography.labelLarge,
            )
          }
        }
      }
    }
    currentRound?.penalties?.forEach { penalty ->
      val owner =
        snapshot.sessionPlayerIdByPlayerId.entries
          .firstOrNull { it.value == penalty.sessionPlayerId }
          ?.key
          ?.let { id -> snapshot.playersSeatOrder.firstOrNull { it.id == id } }
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("${owner?.fullName ?: ""}: ${storedPenaltyLabel(penalty.typeKey, penalty.label)} ${penalty.points}")
        IconButton(onClick = { deleteTarget = penalty }) {
          Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.common_delete))
        }
      }
    }
  }
  deleteTarget?.let { penalty ->
    AlertDialog(
      modifier = Modifier.dialogMaxWidth(),
      onDismissRequest = { deleteTarget = null },
      title = { Text(stringResource(R.string.penalty_delete_title)) },
      text = {
        Text(
          stringResource(
            R.string.penalty_delete_confirm_format,
            storedPenaltyLabel(penalty.typeKey, penalty.label),
            penalty.points,
          )
        )
      },
      confirmButton = {
        TextButton(
          onClick = {
            deleteTarget = null
            viewModel.deletePenalty(penalty.id)
          }
        ) {
          Text(stringResource(R.string.common_delete), color = MaterialTheme.colorScheme.error)
        }
      },
      dismissButton = {
        TextButton(onClick = { deleteTarget = null }) {
          Text(stringResource(R.string.common_cancel))
        }
      },
    )
  }
}

/* ------------------------------- Paneller ------------------------------- */

/**
 * Geri alınan el bu oturumun bu eline aitse giriş durumunu döndürür;
 * paneller alanlarını bununla başlatır (undo sonrası giriş boşalmaz).
 */
@Composable
private fun restoredFor(
  viewModel: GenericGameViewModel,
  snapshot: GenericSessionSnapshot,
  roundIndex: Int,
): RestoredHand? {
  val restored by viewModel.restoredHand.collectAsStateWithLifecycle()
  return restored?.takeIf { it.sessionId == snapshot.sessionId && it.roundIndex == roundIndex }
}

/**
 * Form durumu anahtarı/girdileri: anahtar oturuma bağlıdır (süreç ölümü
 * sonrası aynı oturumun formu döner, başkası sızmaz); girdiler (oturum, el,
 * undo token'ı) değişince form sıfırlanır — yeni el boş, undo meta'dan dolu.
 */
private fun formKey(snapshot: GenericSessionSnapshot, panel: String, field: String): String =
  "form-${snapshot.sessionId}-$panel-$field"

private fun formInputs(
  snapshot: GenericSessionSnapshot,
  roundIndex: Int,
  restored: RestoredHand?,
): Array<out Any?> = arrayOf<Any?>(snapshot.sessionId, roundIndex, restored?.token)

/** Pişti "sides" meta'sını taraf girişlerine çevirir (undo geri yükleme). */
private fun parsePistiSides(raw: String?, sideCount: Int): List<PistiEngine.SideInput> {
  if (raw.isNullOrBlank()) return emptyList()
  return raw.split(Regex("[;|]")).mapNotNull { part ->
    val body = part.substringAfter("=", "")
    val fields = body.split(":")
    if (fields.size < 8) return@mapNotNull null
    PistiEngine.SideInput(
      pistiCount = fields[0].toIntOrNull() ?: 0,
      valePistiCount = fields[1].toIntOrNull() ?: 0,
      aceCount = fields[2].toIntOrNull() ?: 0,
      jackCount = fields[3].toIntOrNull() ?: 0,
      hasSinek2 = fields[4] == "1",
      hasKaro10 = fields[5] == "1",
      mostCards = fields[6] == "1",
      cardsTaken = fields.getOrNull(8)?.toIntOrNull(),
    )
  }.take(sideCount)
}

/** Pişti taraf girişini saveable saklama biçimine çevirir (meta "sides" ile aynı alanlar). */
private fun encodePistiSide(side: PistiEngine.SideInput): String =
  "${side.pistiCount}:${side.valePistiCount}:${side.aceCount}:${side.jackCount}:" +
    "${if (side.hasSinek2) 1 else 0}:${if (side.hasKaro10) 1 else 0}:" +
    "${if (side.mostCards) 1 else 0}:${side.cardsTaken ?: -1}"

private fun decodePistiSide(raw: String?): PistiEngine.SideInput {
  val fields = raw.orEmpty().split(":")
  if (fields.size < 8) return PistiEngine.SideInput()
  return PistiEngine.SideInput(
    pistiCount = fields[0].toIntOrNull() ?: 0,
    valePistiCount = fields[1].toIntOrNull() ?: 0,
    aceCount = fields[2].toIntOrNull() ?: 0,
    jackCount = fields[3].toIntOrNull() ?: 0,
    hasSinek2 = fields[4] == "1",
    hasKaro10 = fields[5] == "1",
    mostCards = fields[6] == "1",
    cardsTaken = fields[7].toIntOrNull()?.takeIf { it >= 0 },
  )
}

/** "id:değer,id:değer" meta alanını haritaya çevirir. */
private fun parseIdValueMap(raw: String?): Map<Long, String> =
  raw.orEmpty().split(",").mapNotNull { part ->
    val pieces = part.split(":", limit = 2)
    if (pieces.size != 2) null
    else pieces[0].toLongOrNull()?.let { it to pieces[1] }
  }.toMap()

@Composable
private fun SimpleScorePanel(
  viewModel: GenericGameViewModel,
  snapshot: GenericSessionSnapshot,
  roundIndex: Int,
  presets: List<PenaltyPreset>,
  quickSetter: ((Long) -> Unit)? = null,
  onTextChange: ((Long, String) -> Unit)? = null,
  texts: MutableMap<Long, String>? = null,
) {
  val players = snapshot.playersSeatOrder
  val localTexts = texts ?: rememberSaveablePlayerMap(
    key = formKey(snapshot, "simple", "texts"),
    inputs = arrayOf<Any?>(snapshot.sessionId, roundIndex),
  ) {
    players.associate { it.id to "" }
  }
  val busy by viewModel.actionInProgress.collectAsStateWithLifecycle()
  val scoresValid = players.all { parseManualScore(localTexts[it.id] ?: "") != null }
  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    players.forEach { player ->
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        KutAvatar(player, sizeDp = 36)
        Text(player.fullName, modifier = Modifier.weight(1f), fontWeight = FontWeight.Medium)
        OutlinedTextField(
          value = localTexts[player.id] ?: "",
          onValueChange = { value ->
            val filtered = sanitizeManualScoreInput(value)
            localTexts[player.id] = filtered
            onTextChange?.invoke(player.id, filtered)
          },
          isError = parseManualScore(localTexts[player.id] ?: "") == null,
          label = { Text(stringResource(R.string.generic_score_hint)) },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          modifier = Modifier.size(width = 110.dp, height = 56.dp),
        )
      }
      if (presets.isNotEmpty()) {
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          presets.forEach { preset ->
            Surface(
              shape = RoundedCornerShape(50),
              color = MaterialTheme.colorScheme.surfaceVariant,
              modifier =
                Modifier.heightIn(min = 48.dp)
                  .semantics { role = Role.Button }
                  .clickable {
                  onTextChange?.invoke(player.id, preset.points.toString())
                  localTexts[player.id] = preset.points.toString()
                },
            ) {
              Text(
                "${presetLabel(preset)} (${preset.points})",
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                style = MaterialTheme.typography.labelLarge,
              )
            }
          }
        }
      }
      quickSetter?.invoke(player.id)
    }
    Button(
      onClick = {
        val scores = players.associate { it.id to (parseManualScore(localTexts[it.id] ?: "") ?: 0) }
        viewModel.saveHand(scores, emptyMap())
      },
      enabled = scoresValid && !busy,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Icon(Icons.Rounded.Check, contentDescription = null)
      Text(stringResource(R.string.generic_save_hand), modifier = Modifier.padding(start = 8.dp))
    }
  }
}

@Composable
private fun CustomScorePanel(viewModel: GenericGameViewModel, snapshot: GenericSessionSnapshot, roundIndex: Int) {
  val players = snapshot.playersSeatOrder
  val quick = GameDefinitions.quickScoreButtons(snapshot.config)
  val restored = restoredFor(viewModel, snapshot, roundIndex)
  val texts = rememberSaveablePlayerMap(
    key = formKey(snapshot, "custom", "texts"),
    inputs = formInputs(snapshot, roundIndex, restored),
  ) {
    players.associate { it.id to (restored?.scoresByPlayerId?.get(it.id)?.toString() ?: "") }
  }
  val busy by viewModel.actionInProgress.collectAsStateWithLifecycle()
  val scoresValid = players.all { parseManualScore(texts[it.id] ?: "") != null }
  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    players.forEach { player ->
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        KutAvatar(player, sizeDp = 36)
        Text(player.fullName, modifier = Modifier.weight(1f), fontWeight = FontWeight.Medium)
        OutlinedTextField(
          value = texts[player.id] ?: "",
          onValueChange = { texts[player.id] = sanitizeManualScoreInput(it) },
          isError = parseManualScore(texts[player.id] ?: "") == null,
          label = { Text(stringResource(R.string.generic_score_hint)) },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          modifier = Modifier.size(width = 110.dp, height = 56.dp),
        )
      }
      if (quick.isNotEmpty()) {
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          quick.forEach { preset ->
            Surface(
              shape = RoundedCornerShape(50),
              color = MaterialTheme.colorScheme.surfaceVariant,
              modifier =
                Modifier.heightIn(min = 48.dp)
                  .semantics { role = Role.Button }
                  .clickable {
                  val current = parseManualScore(texts[player.id] ?: "") ?: 0
                  texts[player.id] =
                    (current + preset.points).coerceIn(-MAX_MANUAL_SCORE, MAX_MANUAL_SCORE).toString()
                },
            ) {
              Text(
                "${preset.label} (${preset.points})",
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                style = MaterialTheme.typography.labelLarge,
              )
            }
          }
        }
      }
    }
    Button(
      onClick = {
        val scores = players.associate { it.id to (parseManualScore(texts[it.id] ?: "") ?: 0) }
        viewModel.saveHand(scores, emptyMap())
      },
      enabled = scoresValid && !busy,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Icon(Icons.Rounded.Check, contentDescription = null)
      Text(stringResource(R.string.generic_save_hand), modifier = Modifier.padding(start = 8.dp))
    }
  }
}

@Composable
private fun Okey101Panel(viewModel: GenericGameViewModel, snapshot: GenericSessionSnapshot, roundIndex: Int) {
  val busy by viewModel.actionInProgress.collectAsStateWithLifecycle()
  val players = snapshot.playersSeatOrder
  val restored = restoredFor(viewModel, snapshot, roundIndex)
  val restoredMeta = restored?.meta.orEmpty()
  val formInputs = formInputs(snapshot, roundIndex, restored)
  var finisherId by rememberSaveableNullablePlayerId(
    key = formKey(snapshot, "okey101", "finisher"), inputs = formInputs,
  ) { restoredMeta["finisher"]?.toLongOrNull() }
  var finishType by rememberSaveableFormValue(
    key = formKey(snapshot, "okey101", "finishType"), inputs = formInputs,
  ) { restoredMeta["finishType"] ?: TileOkeyScoring.FINISH_NORMAL }
  val statusByPlayer = rememberSaveablePlayerMap(
    key = formKey(snapshot, "okey101", "statuses"), inputs = formInputs,
  ) {
    val saved = parseIdValueMap(restoredMeta["statuses"])
    players.associate { it.id to (saved[it.id] ?: TileOkeyScoring.STATUS_NOT_OPEN) }
  }
  val remainingByPlayer = rememberSaveablePlayerMap(
    key = formKey(snapshot, "okey101", "remaining"), inputs = formInputs,
  ) {
    val saved = parseIdValueMap(restoredMeta["remaining"])
    players.associate { it.id to (saved[it.id] ?: "0") }
  }
  val jokerCountByPlayer = rememberSaveablePlayerMap(
    key = formKey(snapshot, "okey101", "jokerCounts"), inputs = formInputs,
  ) {
    val saved = parseIdValueMap(restoredMeta["jokerCounts"])
    players.associate { it.id to (saved[it.id]?.toIntOrNull() ?: 0) }
  }

  val teams = GameDefinitions.isTeams(GameType.OKEY_101, snapshot.config)
  val partnerId: Long? =
    if (teams && finisherId != null && players.size == 4) {
      val finisherSeat = players.indexOfFirst { it.id == finisherId }
      if (finisherSeat >= 0) players[(finisherSeat + 2) % 4].id else null
    } else {
      null
    }
  val eldenFinish =
    finishType == TileOkeyScoring.FINISH_ELDEN || finishType == TileOkeyScoring.FINISH_ELDEN_OK
  val eldenPartnerZero = snapshot.config["eldenPartner"] == "zero"
  val partnerZeroApplies = partnerId != null && (!eldenFinish || eldenPartnerZero)

  val scores =
    TileOkeyScoring.score101(
      finisherId = finisherId,
      finishType = finishType,
      statusByPlayerId = statusByPlayer,
      remainingByPlayerId =
        players.associate {
          it.id to (remainingByPlayer[it.id]?.toIntOrNull() ?: 0).coerceIn(0, TileOkeyScoring.MAX_REMAINING)
        },
      jokerLeftIds = emptySet(),
      playerIds = players.map { it.id },
      partnerId = partnerId,
      kafaSoft = snapshot.config["kafa"] == "on",
      jokerCountByPlayerId = jokerCountByPlayer,
      finisherPoints = snapshot.config["finisherPoints"]?.toIntOrNull() ?: TileOkeyScoring.FINISHER_POINTS,
      notOpenPoints = snapshot.config["notOpenPoints"]?.toIntOrNull() ?: TileOkeyScoring.NOT_OPEN_PENALTY,
      jokerLeftPoints = snapshot.config["jokerLeftPoints"]?.toIntOrNull() ?: TileOkeyScoring.JOKER_LEFT_PENALTY,
      // Anahtarı taşımayan eski oturumlar eski davranışla devam eder (404×çarpan);
      // yeni oyunların varsayılanı düz 202'dir (defaultsFor "flat" yazar).
      pairsNotOpenFlat = snapshot.config["pairsNotOpenRule"] == "flat",
      eldenPartnerZero = eldenPartnerZero,
      deckOutRule = snapshot.config["deckOutRule"] ?: TileOkeyScoring.DECK_OUT_FULL,
    )

  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Text(stringResource(R.string.okey_finisher_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
    PlayerChips(players, finisherId, noneLabel = stringResource(R.string.okey101_no_finisher)) { finisherId = it }
    if (finisherId != null) {
      OptionChips(
        title = stringResource(R.string.okey101_finish_type_title),
        options =
          listOf(
            TileOkeyScoring.FINISH_NORMAL to stringResource(R.string.okey101_finish_normal),
            TileOkeyScoring.FINISH_OK to stringResource(R.string.okey101_finish_okey),
            TileOkeyScoring.FINISH_PAIRS to stringResource(R.string.okey101_finish_pairs),
            TileOkeyScoring.FINISH_PAIRS_OK to stringResource(R.string.okey101_finish_pairs_okey),
            TileOkeyScoring.FINISH_ELDEN to stringResource(R.string.okey101_finish_elden),
            TileOkeyScoring.FINISH_ELDEN_OK to stringResource(R.string.okey101_finish_elden_okey),
          ),
        selectedKey = finishType,
        onSelect = { finishType = it },
      )
    }
    players.forEach { player ->
      val status = statusByPlayer[player.id] ?: TileOkeyScoring.STATUS_NOT_OPEN
      val isFinisher = player.id == finisherId
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          KutAvatar(player, sizeDp = 36)
          Text(player.fullName, fontWeight = FontWeight.Medium)
          Text(
            (scores[player.id] ?: 0).toString(),
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.End,
            fontWeight = FontWeight.Bold,
          )
        }
        if (partnerZeroApplies && player.id == partnerId) {
          Text(
            stringResource(R.string.okey101_partner_zero),
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
          )
        }
        if (!isFinisher && !(partnerZeroApplies && player.id == partnerId)) {
          Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            ChipItem(stringResource(R.string.okey101_status_open), status == TileOkeyScoring.STATUS_OPEN) {
              statusByPlayer[player.id] = TileOkeyScoring.STATUS_OPEN
            }
            ChipItem(stringResource(R.string.okey101_status_pairs), status == TileOkeyScoring.STATUS_PAIRS) {
              statusByPlayer[player.id] = TileOkeyScoring.STATUS_PAIRS
            }
            ChipItem(stringResource(R.string.okey101_status_notopen), status == TileOkeyScoring.STATUS_NOT_OPEN) {
              statusByPlayer[player.id] = TileOkeyScoring.STATUS_NOT_OPEN
            }
            ChipItem(
              stringResource(R.string.okey101_status_pairs_notopen),
              status == TileOkeyScoring.STATUS_PAIRS_NOT_OPEN,
            ) {
              statusByPlayer[player.id] = TileOkeyScoring.STATUS_PAIRS_NOT_OPEN
            }
          }
          if (status == TileOkeyScoring.STATUS_OPEN || status == TileOkeyScoring.STATUS_PAIRS) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              OutlinedTextField(
                value = remainingByPlayer[player.id] ?: "0",
                onValueChange = { remainingByPlayer[player.id] = sanitizeRemainingInput(it) },
                label = { Text(stringResource(R.string.okey101_remaining_label)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f),
              )
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(stringResource(R.string.okey101_joker_left), modifier = Modifier.weight(1f))
              Stepper(
                value = jokerCountByPlayer[player.id] ?: 0,
                onChange = { jokerCountByPlayer[player.id] = it.coerceIn(0, 2) },
                label = stringResource(R.string.okey101_joker_left),
              )
            }
          }
        }
      }
    }
    Button(
      onClick = {
        val meta =
          buildMap {
            finisherId?.let { put("finisher", it.toString()) }
            put("finishType", finishType)
            put("statuses", statusByPlayer.entries.joinToString(",") { "${it.key}:${it.value}" })
            put("jokerCounts", jokerCountByPlayer.entries.joinToString(",") { "${it.key}:${it.value}" })
            put("remaining", remainingByPlayer.entries.joinToString(",") { "${it.key}:${it.value}" })
          }
        viewModel.saveHand(scores, meta)
      },
      enabled = !busy,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Icon(Icons.Rounded.Check, contentDescription = null)
      Text(stringResource(R.string.generic_save_hand), modifier = Modifier.padding(start = 8.dp))
    }
  }
}

@Composable
private fun QuickChip(label: String, onClick: () -> Unit) {
  Surface(
    shape = RoundedCornerShape(50),
    color = MaterialTheme.colorScheme.primaryContainer,
    modifier =
      Modifier.heightIn(min = 48.dp)
        .semantics { role = Role.Button }
        .clickable(onClick = onClick),
  ) {
    Text(
      label,
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
      style = MaterialTheme.typography.labelLarge,
      fontWeight = FontWeight.SemiBold,
    )
  }
}

@Composable
private fun ClassicOkeyPanel(viewModel: GenericGameViewModel, snapshot: GenericSessionSnapshot, roundIndex: Int) {
  val busy by viewModel.actionInProgress.collectAsStateWithLifecycle()
  val players = snapshot.playersSeatOrder
  val config = snapshot.config
  val restored = restoredFor(viewModel, snapshot, roundIndex)
  val restoredMeta = restored?.meta.orEmpty()
  val formInputs = formInputs(snapshot, roundIndex, restored)
  var finisherId by rememberSaveableNullablePlayerId(
    key = formKey(snapshot, "classic", "finisher"), inputs = formInputs,
  ) { restoredMeta["finisher"]?.toLongOrNull() }
  var finishType by rememberSaveableFormValue(
    key = formKey(snapshot, "classic", "finishType"), inputs = formInputs,
  ) { restoredMeta["finishType"] ?: TileOkeyScoring.CLASSIC_NORMAL }
  // Gösterge ön seçimi yok: gösterge, eşini elinde tutan oyuncudur; sırayla
  // dönmez. Kullanıcı her el kendisi seçer.
  var indicatorId by rememberSaveableNullablePlayerId(
    key = formKey(snapshot, "classic", "indicator"), inputs = formInputs,
  ) { restoredMeta["indicator"]?.toLongOrNull() }
  val indicatorEnabled = (config["indicator"] ?: "on") == "on"
  val dropProfileRaw = config["dropProfile"] ?: "2/4"
  val dropProfile =
    if (dropProfileRaw == "custom") "custom:${config["dropBase"] ?: "2"}" else dropProfileRaw
  val teams = GameDefinitions.isTeams(GameType.OKEY_CLASSIC, config)

  val scores =
    TileOkeyScoring.scoreClassic(
      finisherId = finisherId,
      finishType = finishType,
      // Gösterge kapalıysa seçim puanlamaya hiç geçmez.
      indicatorId = if (indicatorEnabled) indicatorId else null,
      seatPlayerIds = players.map { it.id },
      dropProfile = dropProfile,
      teams = teams,
      indicatorPoints = config["indicatorPoints"]?.toIntOrNull() ?: TileOkeyScoring.INDICATOR_PENALTY,
      // Anahtarı taşımayan eski oturumlar eski eşli hesapla devam eder;
      // yeni oyunlar takım başına bir kez düşer (defaultsFor "team" yazar).
      legacyTeamScoring = config["teamScoring"] != "team",
    )

  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Text(stringResource(R.string.okey_finisher_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
    PlayerChips(players, finisherId, noneLabel = stringResource(R.string.okey_no_finisher)) { finisherId = it }
    if (finisherId != null) {
      OptionChips(
        title = stringResource(R.string.okey101_finish_type_title),
        options =
          listOf(
            TileOkeyScoring.CLASSIC_NORMAL to stringResource(R.string.okey_finish_normal),
            TileOkeyScoring.CLASSIC_OK to stringResource(R.string.okey_finish_okey),
            TileOkeyScoring.CLASSIC_PAIRS to stringResource(R.string.okey_classic_finish_pairs),
            TileOkeyScoring.CLASSIC_PAIRS_OK to stringResource(R.string.okey_classic_finish_pairs_okey),
          ),
        selectedKey = finishType,
        onSelect = { finishType = it },
      )
    }
    if (indicatorEnabled) {
      Text(stringResource(R.string.okey_indicator_select), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
      PlayerChips(players, indicatorId, noneLabel = stringResource(R.string.generic_none)) { indicatorId = it }
    }
    BrandCard(modifier = Modifier.fillMaxWidth()) {
      Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        players.forEach { player ->
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(player.fullName)
            Text((scores[player.id] ?: 0).toString(), fontWeight = FontWeight.SemiBold)
          }
        }
      }
    }
    Button(
      onClick = {
        val meta =
          buildMap {
            finisherId?.let { put("finisher", it.toString()) }
            put("finishType", finishType)
            if (indicatorEnabled) indicatorId?.let { put("indicator", it.toString()) }
            put("dropProfile", dropProfile)
          }
        viewModel.saveHand(scores, meta)
      },
      enabled = !busy,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Icon(Icons.Rounded.Check, contentDescription = null)
      Text(stringResource(R.string.generic_save_hand), modifier = Modifier.padding(start = 8.dp))
    }
  }
}

@Composable
private fun KingPanel(viewModel: GenericGameViewModel, snapshot: GenericSessionSnapshot, roundIndex: Int) {
  val busy by viewModel.actionInProgress.collectAsStateWithLifecycle()
  val players = snapshot.playersSeatOrder
  val def = KingEngine.buildSequence(players.size).getOrNull(roundIndex - 1)
  if (def == null) return
  val threshold = snapshot.config["threshold"]?.toIntOrNull() ?: 10
  val mode = snapshot.config["kingMode"] ?: KingEngine.MODE_FIXED
  val kingMadeRule = snapshot.config["kingMadeRule"] ?: "celebrate"
  val playedSelections = snapshot.scoredRounds.flatMap { round ->
    val meta = round.meta
    val selector = meta["selector"]?.toIntOrNull() ?: return@flatMap emptyList<Pair<Int, String>>()
    listOf(selector to (meta["section"] ?: ""))
  }.filter { it.second.isNotEmpty() }
  val handIndexZeroBased = snapshot.scoredRoundCount
  val selectorSeat = KingEngine.selectorSeatForHand(handIndexZeroBased, players.size)
  val selector = players.getOrNull(selectorSeat)
  val firstFourPenaltyOnly = KingEngine.firstFourPenaltyOnly(snapshot.config)
  val availableSections =
    (if (mode == KingEngine.MODE_CHOICE) {
        KingEngine.choiceAvailableSections(
          selectorSeat,
          playedSelections,
          handIndexZeroBased,
          firstFourPenaltyOnly,
        )
      } else {
        listOf(def.section)
      })
      .map { KingEngine.sectionWithPoints(it, snapshot.config) }
  val restored = restoredFor(viewModel, snapshot, roundIndex)
  val restoredMeta = restored?.meta.orEmpty()
  val formInputs = formInputs(snapshot, roundIndex, restored)
  var selectedSectionKey by rememberSaveableNullableString(
    key = formKey(snapshot, "king", "section"), inputs = formInputs,
  ) { restoredMeta["section"] }
  val chosenSection =
    availableSections.firstOrNull { it.key == selectedSectionKey }
      ?: availableSections.firstOrNull()
      ?: KingEngine.sectionWithPoints(def.section, snapshot.config)
  val section = chosenSection
  val takerSeatForMeta = if (mode == KingEngine.MODE_CHOICE) selectorSeat else def.takerSeat

  val trumpOptions = listOf("spades", "hearts", "diamonds", "clubs")
  var trump by rememberSaveableFormValue(
    key = formKey(snapshot, "king", "trump"), inputs = formInputs,
  ) { restoredMeta["trump"] ?: "spades" }

  if (mode == KingEngine.MODE_CHOICE) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Text(
        stringResource(R.string.king_selector_format, selector?.fullName ?: "-"),
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
      )
      Text(
        stringResource(R.string.king_choose_section),
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
      )
      // Bütün cezalar sayaçlarıyla görünür; oyunda 2 kez oynanmış (ya da
      // seçenin zaten seçtiği) ceza pasif/işaretli durur, seçilemez.
      val playCounts = KingEngine.penaltyPlayCounts(playedSelections)
      val availableKeys = availableSections.map { it.key }.toSet()
      val kozBlockedByFirstFour =
        firstFourPenaltyOnly && handIndexZeroBased < 4 &&
          KingEngine.KOZ.key !in availableKeys
      val shownSections =
        KingEngine.penaltySections +
          if (kozBlockedByFirstFour) emptyList() else listOf(KingEngine.KOZ)
      Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.horizontalScroll(rememberScrollState()),
      ) {
        shownSections.forEach { shown ->
          val isSelected = shown.key == chosenSection.key
          val enabled = shown.key in availableKeys
          Surface(
            shape = RoundedCornerShape(50),
            color =
              when {
                isSelected -> MaterialTheme.colorScheme.primaryContainer
                enabled -> MaterialTheme.colorScheme.surfaceVariant
                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
              },
            modifier =
              Modifier.heightIn(min = 48.dp)
                .semantics {
                  role = Role.RadioButton
                  this.selected = isSelected
                }
                .clickable(enabled = enabled) { selectedSectionKey = shown.key },
          ) {
            Text(
              if (shown.key == KingEngine.KOZ.key) {
                stringResource(kingSectionRes(shown.key))
              } else {
                stringResource(
                  R.string.king_section_played_format,
                  stringResource(kingSectionRes(shown.key)),
                  playCounts[shown.key] ?: 0,
                )
              },
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
              style = MaterialTheme.typography.labelLarge,
              fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
              color =
                when {
                  isSelected -> MaterialTheme.colorScheme.onPrimaryContainer
                  enabled -> MaterialTheme.colorScheme.onSurfaceVariant
                  else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                },
            )
          }
        }
      }
    }
  }

  // Koz rengi seçimi Kaydet'ten önce gösterilir (kayıt sırasında unutulmasın).
  if (section.key == KingEngine.KOZ.key) {
    Text(stringResource(R.string.king_trump_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
    OptionChips(
      title = stringResource(R.string.king_trump_title),
      options =
        trumpOptions.map { it to stringResource(
          when (it) {
            "hearts" -> R.string.suit_hearts
            "diamonds" -> R.string.suit_diamonds
            "clubs" -> R.string.suit_clubs
            else -> R.string.suit_spades
          }
        ) },
      selectedKey = trump,
      onSelect = { trump = it },
    )
  }

  when (section.kind) {
    KingEngine.KingKind.COUNTS -> {
      val texts = rememberSaveablePlayerMap(
        key = formKey(snapshot, "king", "counts"), inputs = formInputs,
      ) {
        val saved = parseIdValueMap(restoredMeta["counts"])
        players.associate { it.id to (saved[it.id] ?: "0") }
      }
      val total = players.sumOf { (texts[it.id]?.toIntOrNull() ?: 0).coerceIn(0, 13) }
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        players.forEach { player ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            KutAvatar(player, sizeDp = 36)
            Text(player.fullName, modifier = Modifier.weight(1f), fontWeight = FontWeight.Medium)
            Stepper(
              value = (texts[player.id]?.toIntOrNull() ?: 0).coerceIn(0, 13),
              onChange = { texts[player.id] = it.coerceIn(0, 13).toString() },
              label = "${player.fullName} ${stringResource(kingSectionRes(section.key))}",
            )
          }
        }
        if (total != section.expectedTotal) {
          Text(
            stringResource(R.string.king_counts_expected, section.expectedTotal, total),
            color = MaterialTheme.colorScheme.error,
          )
        }
        var confirmMismatch by rememberSaveableFormValue(
          key = formKey(snapshot, "king", "confirmMismatch"),
          inputs = arrayOf<Any?>(snapshot.sessionId, roundIndex),
        ) { false }
        fun saveCounts() {
          val counts =
            players.associate { it.id to (texts[it.id]?.toIntOrNull() ?: 0).coerceIn(0, 13) }
          val scores = KingEngine.scoresForCounts(section, counts)
          val meta =
            buildMap {
              put("section", section.key)
              put("takerSeat", takerSeatForMeta.toString())
              put("counts", counts.entries.joinToString(",") { "${it.key}:${it.value}" })
              if (mode == KingEngine.MODE_CHOICE) put("selector", selectorSeat.toString())
              if (section.key == KingEngine.KOZ.key) put("trump", trump)
              if (section.key == KingEngine.KOZ.key && counts.values.any { it >= threshold }) {
                put("kingMade", "1")
              }
            }
          viewModel.saveHand(scores, meta)
        }
        Button(
          onClick = {
            // Sayı toplamı beklenenle uyuşmazsa sessizce kaydedilmez;
            // önce onay diyaloğu gösterilir.
            if (total != section.expectedTotal) confirmMismatch = true else saveCounts()
          },
          enabled = !busy,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Icon(Icons.Rounded.Check, contentDescription = null)
          Text(stringResource(R.string.generic_save_hand), modifier = Modifier.padding(start = 8.dp))
        }
        if (confirmMismatch) {
          AlertDialog(
            modifier = Modifier.dialogMaxWidth(),
            onDismissRequest = { confirmMismatch = false },
            title = { Text(stringResource(R.string.king_counts_mismatch_title)) },
            text = {
              Text(stringResource(R.string.king_counts_expected, section.expectedTotal, total))
            },
            confirmButton = {
              TextButton(
                onClick = {
                  confirmMismatch = false
                  saveCounts()
                }
              ) {
                Text(stringResource(R.string.king_save_anyway))
              }
            },
            dismissButton = {
              TextButton(onClick = { confirmMismatch = false }) {
                Text(stringResource(R.string.common_cancel))
              }
            },
          )
        }
      }
    }
    KingEngine.KingKind.SELECT_ONE -> {
      var selected by rememberSaveableNullablePlayerId(
        key = formKey(snapshot, "king", "rifki"), inputs = formInputs,
      ) { restoredMeta["rifki"]?.toLongOrNull() }
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.king_rifki_select), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        PlayerChips(players, selected, null) { selected = it }
        if (mode == KingEngine.MODE_CHOICE && selector != null) {
          Text(
            stringResource(R.string.king_selector_format, selector.fullName),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Button(
          onClick = {
            selected?.let { sel ->
              viewModel.saveHand(
                KingEngine.scoresForRifki(sel, players.map { it.id }, section.unitPoints),
                buildMap {
                  put("section", section.key)
                  put("takerSeat", takerSeatForMeta.toString())
                  put("rifki", sel.toString())
                  if (mode == KingEngine.MODE_CHOICE) put("selector", selectorSeat.toString())
                },
              )
            }
          },
          enabled = selected != null && !busy,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Icon(Icons.Rounded.Check, contentDescription = null)
          Text(stringResource(R.string.generic_save_hand), modifier = Modifier.padding(start = 8.dp))
        }
      }
    }
    KingEngine.KingKind.SELECT_TWO -> {
      var twelfth by rememberSaveableNullablePlayerId(
        key = formKey(snapshot, "king", "twelfth"), inputs = formInputs,
      ) { restoredMeta["twelfth"]?.toLongOrNull() }
      var thirteenth by rememberSaveableNullablePlayerId(
        key = formKey(snapshot, "king", "thirteenth"), inputs = formInputs,
      ) { restoredMeta["thirteenth"]?.toLongOrNull() }
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.king_soniki_12), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        PlayerChips(players, twelfth, null) { twelfth = it }
        Text(stringResource(R.string.king_soniki_13), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        PlayerChips(players, thirteenth, null) { thirteenth = it }
        if (mode == KingEngine.MODE_CHOICE) {
          Text(
            stringResource(R.string.king_selector_format, selector?.fullName ?: "-"),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Button(
          onClick = {
            if (twelfth != null && thirteenth != null) {
              viewModel.saveHand(
                KingEngine.scoresForSonIki(
                  twelfth!!,
                  thirteenth!!,
                  players.map { it.id },
                  section.unitPoints,
                ),
                buildMap {
                  put("section", section.key)
                  put("takerSeat", takerSeatForMeta.toString())
                  put("twelfth", twelfth.toString())
                  put("thirteenth", thirteenth.toString())
                  if (mode == KingEngine.MODE_CHOICE) put("selector", selectorSeat.toString())
                },
              )
            }
          },
          enabled = twelfth != null && thirteenth != null && !busy,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Icon(Icons.Rounded.Check, contentDescription = null)
          Text(stringResource(R.string.generic_save_hand), modifier = Modifier.padding(start = 8.dp))
        }
      }
    }
  }
}

@Composable
internal fun BatakPanel(viewModel: GenericGameViewModel, snapshot: GenericSessionSnapshot, roundIndex: Int) {
  val busy by viewModel.actionInProgress.collectAsStateWithLifecycle()
  val players = snapshot.playersSeatOrder
  val config = snapshot.config
  val mode = config["mode"] ?: BatakEngine.MODE_AUCTION
  val profile = config["profile"] ?: BatakEngine.PROFILE_EL_KADAR
  val zeroPenalty = (config["zeroPenalty"] ?: "on") == "on"
  val zeroMode = config["zeroMode"] ?: BatakEngine.ZERO_FIXED
  val kozSoz = (config["kozSoz"] ?: "on") == "on"
  // Anahtarsız eski oturumlarda 3+ fazla cezası kapalı devam eder;
  // yeni oyunlarda defaultsFor açık getirir.
  val kozOver = (config["kozOver"] ?: "off") == "on"
  // Eşlide savunan takım toplamı yalnız yeni oyunlarda (anahtar varsa);
  // eski oturumlar bireysel hesapla devam eder.
  val defenderTeamTotal = config["teamDefenderScoring"] == "team"
  val othersPerTrick = config["othersPerTrick"]?.toIntOrNull()
  val zeroFixedPoints = config["zeroFixedPoints"]?.toIntOrNull()
  val isTeamsMode = mode == BatakEngine.MODE_TEAMS
  val restored = restoredFor(viewModel, snapshot, roundIndex)
  val restoredMeta = restored?.meta.orEmpty()
  val formInputs = formInputs(snapshot, roundIndex, restored)
  val texts = rememberSaveablePlayerMap(
    key = formKey(snapshot, "batak", "hands"), inputs = formInputs,
  ) {
    val saved = parseIdValueMap(restoredMeta["hands"])
    players.associate { it.id to (saved[it.id] ?: "0") }
  }
  var bidderId by rememberSaveableNullablePlayerId(
    key = formKey(snapshot, "batak", "bidder"), inputs = formInputs,
  ) { restoredMeta["bidder"]?.toLongOrNull() }
  var bid by rememberSaveableFormValue(
    key = formKey(snapshot, "batak", "bid"), inputs = formInputs,
  ) { restoredMeta["bid"]?.toIntOrNull() ?: if (isTeamsMode) 90 else 70 }
  var trump by rememberSaveableFormValue(
    key = formKey(snapshot, "batak", "trump"), inputs = formInputs,
  ) { restoredMeta["trump"] ?: "spades" }
  // Sözlü Koz Maça: her oyuncu kendi sözünü söyler (1-13 el); önizleme ve kayıt bu haritadan türetilir.
  val contractsByPlayer = rememberSaveablePlayerMap(
    key = formKey(snapshot, "batak", "contracts"), inputs = formInputs,
  ) {
    val saved = parseIdValueMap(restoredMeta["contracts"])
    players.associate { it.id to (saved[it.id]?.toIntOrNull() ?: 3) }
  }
  val appliedContracts: Map<Long, Int> = players.associate { it.id to (contractsByPlayer[it.id] ?: 3) }

  val hands = players.associate { it.id to (texts[it.id]?.toIntOrNull() ?: 0) }
  val bidOptions = BatakEngine.bidOptions(mode)
  if (bid !in bidOptions) bid = bidOptions.first()

  val preview: Map<Long, Int> =
    when {
      mode == BatakEngine.MODE_KOZ_MACA ->
        if (kozSoz) {
          BatakEngine.scoreKozMacaSozlu(hands, appliedContracts, overPenalty = kozOver)
        } else {
          BatakEngine.scoreHand(
            mode, profile, null, bid, hands, zeroPenalty, zeroMode,
            othersPerTrick = othersPerTrick, zeroFixedPoints = zeroFixedPoints,
          )
        }
      isTeamsMode ->
        if (bidderId == null) {
          // Şu an hiç ihale yok: sadece el toplamları verir (önyüz).
          players.associate { it.id to (hands[it.id] ?: 0) }
        } else {
          val chosenBidder = bidderId!!
          BatakEngine.scoreTeamsHand(
            profile = profile,
            bidderId = chosenBidder,
            bidPoints = bid,
            elByPlayerId = hands,
            playerIdsSeatOrder = players.map { it.id },
            zeroPenaltyEnabled = zeroPenalty,
            zeroMode = zeroMode,
            defenderTeamTotal = defenderTeamTotal,
            othersPerTrick = othersPerTrick,
            zeroFixedPoints = zeroFixedPoints,
          )
        }
      bidderId == null ->
        // İhaleci seçilmeden eşlideki gibi ham el sayısı gösterilir;
        // el×10 ölçekli önizleme yanıltıcıydı.
        players.associate { it.id to (hands[it.id] ?: 0) }
      else -> {
        val chosenBidder = bidderId
        BatakEngine.scoreHand(
          mode, profile, chosenBidder, bid, hands, zeroPenalty, zeroMode,
          othersPerTrick = othersPerTrick, zeroFixedPoints = zeroFixedPoints,
        )
      }
    }
  val totalHands = hands.values.sum()
  val expected = BatakEngine.expectedHandTotal(mode)

  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    if (mode != BatakEngine.MODE_KOZ_MACA) {
      Text(stringResource(R.string.batak_bidder_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
      PlayerChips(players, bidderId, null) { bidderId = it }
      Text(stringResource(R.string.batak_bid_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
      Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        bidOptions.forEach { value ->
          Surface(
            shape = RoundedCornerShape(50),
            color =
              if (value == bid) MaterialTheme.colorScheme.primaryContainer
              else MaterialTheme.colorScheme.surfaceVariant,
            modifier =
              Modifier.heightIn(min = 48.dp)
                .semantics {
                  role = Role.RadioButton
                  selected = value == bid
                }
                .clickable { bid = value },
          ) {
            Text(
              value.toString(),
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
              fontWeight = if (value == bid) FontWeight.Bold else FontWeight.Normal,
            )
          }
        }
      }
      if (isTeamsMode) {
        val chosenBidder = bidderId
        if (chosenBidder != null) {
          val partnerIndex = (players.indexOfFirst { it.id == chosenBidder } + 2) % players.size
          val partner = players.getOrNull(partnerIndex)
          Text(
            stringResource(R.string.batak_teams_partner_hint, partner?.fullName ?: "-"),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
    if (mode == BatakEngine.MODE_KOZ_MACA && kozSoz) {
      Text(stringResource(R.string.batak_contract_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
      players.forEach { player ->
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          KutAvatar(player, sizeDp = 36)
          Text(player.fullName, modifier = Modifier.weight(1f), fontWeight = FontWeight.Medium)
          Stepper(
            value = contractsByPlayer[player.id] ?: 3,
            onChange = { value -> contractsByPlayer[player.id] = value.coerceIn(1, 13) },
            label = "${player.fullName} ${stringResource(R.string.batak_contract_title)}",
          )
        }
      }
      Text(
        stringResource(R.string.batak_koz_soz_note),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    if (mode != BatakEngine.MODE_KOZ_MACA) {
      // Koz Maça'da koz her zaman maçadır; seçici gösterilmez.
      Text(stringResource(R.string.batak_trump_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
      OptionChips(
        title = stringResource(R.string.batak_trump_title),
        options =
          listOf(
            "spades" to stringResource(R.string.suit_spades),
            "hearts" to stringResource(R.string.suit_hearts),
            "diamonds" to stringResource(R.string.suit_diamonds),
            "clubs" to stringResource(R.string.suit_clubs),
          ),
        selectedKey = trump,
        onSelect = { trump = it },
      )
    }
    Text(stringResource(R.string.batak_hands_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
    players.forEach { player ->
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        KutAvatar(player, sizeDp = 36)
        Text(player.fullName, modifier = Modifier.weight(1f), fontWeight = FontWeight.Medium)
        Stepper(
          value = hands[player.id] ?: 0,
          onChange = { texts[player.id] = it.coerceIn(0, expected).toString() },
          label = "${player.fullName} ${stringResource(R.string.batak_hands_title)}",
        )
      }
    }
    if (totalHands != expected) {
      Text(
        stringResource(R.string.king_counts_expected, expected, totalHands),
        color = MaterialTheme.colorScheme.error,
      )
    }
    BrandCard(modifier = Modifier.fillMaxWidth()) {
      Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(R.string.batak_preview_title), fontWeight = FontWeight.Bold)
        if (mode != BatakEngine.MODE_KOZ_MACA && bidderId != null) {
          val chosenBidder = bidderId
          val bidderEl = hands[chosenBidder] ?: 0
          val made = if (isTeamsMode) {
            val partnerId = players.getOrNull((players.indexOfFirst { it.id == chosenBidder } + 2) % players.size)?.id
            val teamEl = (hands[chosenBidder] ?: 0) + (hands[partnerId] ?: 0)
            teamEl >= bid / 10
          } else {
            bidderEl >= bid / 10
          }
          Text(
            if (made) stringResource(R.string.batak_made) else stringResource(R.string.batak_failed),
            color = if (made) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
          )
        }
        players.forEach { player ->
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(player.fullName)
            Text((preview[player.id] ?: 0).toString(), fontWeight = FontWeight.SemiBold)
          }
        }
      }
    }
    Button(
      onClick = {
        val meta =
          buildMap {
            put("mode", mode)
            put("trump", if (mode == BatakEngine.MODE_KOZ_MACA) "spades" else trump)
            if (isTeamsMode) put("teams", "1")
            bidderId?.let { put("bidder", it.toString()) }
            if (mode == BatakEngine.MODE_KOZ_MACA && kozSoz) {
              put("contracts", appliedContracts.entries.joinToString(",") { (p, v) -> "$p:$v" })
              put("kozSoz", "1")
              if (kozOver) put("kozOver", "1")
            }
            put("bid", bid.toString())
            put("hands", hands.entries.joinToString(",") { "${it.key}:${it.value}" })
          }
        viewModel.saveHand(preview, meta)
      },
      // İmkânsız el toplamı (13/16 değil) kaydedilemez.
      enabled =
        !busy && totalHands == expected && (mode == BatakEngine.MODE_KOZ_MACA || bidderId != null),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Icon(Icons.Rounded.Check, contentDescription = null)
      Text(stringResource(R.string.generic_save_hand), modifier = Modifier.padding(start = 8.dp))
    }
  }
}

@Composable
internal fun PistiPanel(viewModel: GenericGameViewModel, snapshot: GenericSessionSnapshot, roundIndex: Int) {
  val busy by viewModel.actionInProgress.collectAsStateWithLifecycle()
  val players = snapshot.playersSeatOrder
  val teams = GameDefinitions.isTeams(GameType.PISTI, snapshot.config)
  val sideCount = if (teams) 2 else players.size
  val sidePlayers: List<List<Player>> =
    if (teams) {
      listOf(
        players.filterIndexed { index, _ -> GameDefinitions.teamOf(index) == 0 },
        players.filterIndexed { index, _ -> GameDefinitions.teamOf(index) == 1 },
      )
    } else {
      players.map { listOf(it) }
    }

  val restored = restoredFor(viewModel, snapshot, roundIndex)
  val restoredSides = parsePistiSides(restored?.meta?.get("sides"), sideCount)
  val formInputs = formInputs(snapshot, roundIndex, restored)
  // Taraf girişleri meta'daki "sides" biçimiyle saklanır (undo ile aynı kodlama).
  val inputs = rememberSaveableFormList(
    key = formKey(snapshot, "pisti", "inputs"),
    inputs = formInputs,
    encode = ::encodePistiSide,
    decode = ::decodePistiSide,
  ) {
    List(sideCount) { restoredSides.getOrNull(it) ?: PistiEngine.SideInput() }
  }

  fun setSide(index: Int, side: PistiEngine.SideInput) {
    inputs[index] = side
  }

  val cardsTaken = rememberSaveableSideTextMap(
    key = formKey(snapshot, "pisti", "cardsTaken"), inputs = formInputs,
  ) {
    inputs.indices.associateWith { restoredSides.getOrNull(it)?.cardsTaken?.toString() ?: "" }
  }
  val takenBySide = inputs.indices.map { cardsTaken[it]?.toIntOrNull() }
  val bothTaken = sideCount == 2 && takenBySide.all { it != null }
  val resolvedMost =
    if (bothTaken) {
      PistiEngine.resolveMostCards(takenBySide[0]!!, takenBySide[1]!!)
    } else {
      null
    }
  val computedInputs =
    inputs.mapIndexed { index, input ->
      val taken = takenBySide[index]
      val withCards = if (taken != null) input.copy(cardsTaken = taken) else input
      if (resolvedMost != null) {
        withCards.copy(mostCards = if (index == 0) resolvedMost.first else resolvedMost.second)
      } else {
        withCards
      }
    }

  val pistiPoints = PistiEngine.pointsFromConfig(snapshot.config)

  // İmkânsız kayıt kaydedilemez: doğrulama hatası varken Kaydet kapalıdır.
  // Piştiler hariç toplam kontrolü pişti varken de çalışır (varsayılan 16,
  // kartlar eşitse 13).
  val validationErrors =
    if (sideCount == 2) {
      PistiEngine.validate(computedInputs[0], computedInputs[1], pistiPoints)
    } else {
      emptySet()
    }
  val cardsTotal = computedInputs.sumOf { it.cardsTaken ?: 0 }
  val tieCards = bothTaken && takenBySide[0] == takenBySide[1]
  val cardsPointsTotal =
    computedInputs.sumOf { side ->
      PistiEngine.scoreSide(side, pistiPoints) -
        side.pistiCount * pistiPoints.pisti -
        side.valePistiCount * pistiPoints.valePisti
    }
  val warningMessages = buildList {
    if (PistiEngine.ValidationError.CARDS_TOTAL in validationErrors) {
      add(stringResource(R.string.pisti_warn_cards, cardsTotal))
    }
    if (PistiEngine.ValidationError.ACE_JACK_TOTAL in validationErrors) {
      add(stringResource(R.string.pisti_warn_ace_jack))
    }
    if (
      PistiEngine.ValidationError.SPECIAL_CARD in validationErrors ||
        PistiEngine.ValidationError.MOST_CARDS_DUPLICATE in validationErrors
    ) {
      add(stringResource(R.string.pisti_warn_duplicate))
    }
    if (PistiEngine.ValidationError.VALE_PISTI_JACKS in validationErrors) {
      add(stringResource(R.string.pisti_warn_vale_jacks))
    }
    if (
      PistiEngine.ValidationError.COUNT_OUT_OF_RANGE in validationErrors ||
        PistiEngine.ValidationError.CARDS_TOO_FEW in validationErrors
    ) {
      add(stringResource(R.string.pisti_warn_count_range))
    }
    if (PistiEngine.ValidationError.POINTS_TOTAL in validationErrors) {
      add(
        stringResource(
          R.string.pisti_warn_total,
          pistiPoints.cardPointsTotal(mostCardsAwarded = !tieCards),
          cardsPointsTotal,
        ),
      )
    }
  }

  Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
    sidePlayers.forEachIndexed { sideIndex, side ->
      val input = inputs[sideIndex]
      val label =
        if (teams) stringResource(GameDefinitions.teamLabelRes(sideIndex))
        else side.first().fullName
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        StepperRow(stringResource(R.string.pisti_count), input.pistiCount) {
          setSide(sideIndex, input.copy(pistiCount = it.coerceIn(0, 26)))
        }
        StepperRow(stringResource(R.string.pisti_vale), input.valePistiCount) {
          setSide(sideIndex, input.copy(valePistiCount = it.coerceIn(0, 2)))
        }
        StepperRow(stringResource(R.string.pisti_aces), input.aceCount) {
          setSide(sideIndex, input.copy(aceCount = it.coerceIn(0, 4)))
        }
        StepperRow(stringResource(R.string.pisti_jacks), input.jackCount) {
          setSide(sideIndex, input.copy(jackCount = it.coerceIn(0, 4)))
        }
        CheckRow(stringResource(R.string.pisti_sinek2), input.hasSinek2) {
          setSide(sideIndex, input.copy(hasSinek2 = it))
        }
        CheckRow(stringResource(R.string.pisti_karo10), input.hasKaro10) {
          setSide(sideIndex, input.copy(hasKaro10 = it))
        }
        // Kart sayıları girilmişse en çok kart otomatik hesaplanır ve
        // salt-okunur gösterilir; onay kutusu çakışmayı önlemek için gizlenir.
        if (!bothTaken) {
          CheckRow(stringResource(R.string.pisti_most_cards), input.mostCards) {
            setSide(sideIndex, input.copy(mostCards = it))
          }
        }
        OutlinedTextField(
          value = cardsTaken[sideIndex] ?: "",
          onValueChange = { cardsTaken[sideIndex] = it.filter { c -> c.isDigit() }.take(2) },
          label = { Text(stringResource(R.string.pisti_cards_taken)) },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          modifier = Modifier.fillMaxWidth(),
        )
        if (resolvedMost != null) {
          val thisSideMost = if (sideIndex == 0) resolvedMost.first else resolvedMost.second
          Text(
            stringResource(
              R.string.pisti_most_cards_result,
              stringResource(if (thisSideMost) R.string.pisti_yes else R.string.pisti_no),
            ),
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
          )
        }
        Text(
          stringResource(
            R.string.pisti_side_score_format,
            PistiEngine.scoreSide(computedInputs[sideIndex], pistiPoints),
          ),
          fontWeight = FontWeight.SemiBold,
        )
      }
    }
    if (warningMessages.isNotEmpty()) {
      BrandCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            stringResource(R.string.pisti_warning_title),
            color = MaterialTheme.colorScheme.error,
            fontWeight = FontWeight.Bold,
          )
          warningMessages.forEach { Text(it) }
        }
      }
    }
    Button(
      onClick = {
        val scores = mutableMapOf<Long, Int>()
        computedInputs.forEachIndexed { index, input ->
          val score = PistiEngine.scoreSide(input, pistiPoints)
          sidePlayers[index].forEach { scores[it.id] = score }
        }
        val meta =
          computedInputs.mapIndexed { index, compInput ->
            "side$index=${compInput.pistiCount}:${compInput.valePistiCount}:${compInput.aceCount}:${compInput.jackCount}:" +
              "${if (compInput.hasSinek2) 1 else 0}:${if (compInput.hasKaro10) 1 else 0}:${if (compInput.mostCards) 1 else 0}:" +
              (compInput.cardsTaken?.let { "cards:$it" } ?: "cards:null")
          // Ayraç "|" olmalı: meta kodlaması ";" ile ayırır, ";" kullanılırsa
          // ikinci tarafın girişi kaybolur (undo geri yükleme hatasıydı).
          }.joinToString("|")
        viewModel.saveHand(scores, mapOf("sides" to meta))
      },
      enabled = validationErrors.isEmpty() && !busy,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Icon(Icons.Rounded.Check, contentDescription = null)
      Text(stringResource(R.string.generic_save_hand), modifier = Modifier.padding(start = 8.dp))
    }
  }
}

@Composable
private fun TavlaPanel(viewModel: GenericGameViewModel, snapshot: GenericSessionSnapshot, roundIndex: Int) {
  val busy by viewModel.actionInProgress.collectAsStateWithLifecycle()
  val players = snapshot.playersSeatOrder
  val config = snapshot.config
  // Kazanan preselect edilmez: önceki elin kazananının yanlışlıkla tekrar yazılmasını önler.
  val restored = restoredFor(viewModel, snapshot, roundIndex)
  val restoredMeta = restored?.meta.orEmpty()
  val formInputs = formInputs(snapshot, roundIndex, restored)
  var winnerId by rememberSaveableNullablePlayerId(
    key = formKey(snapshot, "tavla", "winner"), inputs = formInputs,
  ) { restoredMeta["winner"]?.toLongOrNull() }
  var type by rememberSaveableFormValue(
    key = formKey(snapshot, "tavla", "type"), inputs = formInputs,
  ) { restoredMeta["type"] ?: TavlaEngine.TYPE_NORMAL }
  var cube by rememberSaveableFormValue(
    key = formKey(snapshot, "tavla", "cube"), inputs = formInputs,
  ) { restoredMeta["cube"]?.toIntOrNull() ?: 1 }
  // Anahtarları taşımayan eski oturumlar eski varsayılanla (üçü de açık) açılır.
  val tavlaRules = TavlaEngine.rulesFromConfig(config)
  val cubeOn = tavlaRules.cube
  val katmerliOn = tavlaRules.katmerli
  // Crawford: bir oyuncu hedefe 1 kala ilk kez ulaştığında sonraki elde küp kullanılamaz.
  // O el oynanıp rakip kazanırsa küp geri döner (post-Crawford); meta'daki "crawford" işaretiyle izlenir.
  val crawfordOn = tavlaRules.crawford
  val tavlaPoints = TavlaEngine.pointsFromConfig(config)
  val target = if (config["endMode"] == "target") config["endValue"]?.toIntOrNull() ?: 0 else 0
  val totalsNow = snapshot.totalsByPlayerId
  val crawfordPlayed = snapshot.scoredRounds.any { it.meta["crawford"] == "1" }
  // Çift maç puanında (iki taraf da hedefe 1 kala) küp ölüdür: tek elde maç biter,
  // bu yüzden Crawford oynanmış olsa bile küp gösterilmez (USBGF dead cube kuralı).
  // Bu el Crawford eli değildir; etiketi de ayrıdır.
  val bothAtMatchPoint = target > 1 && totalsNow.values.count { it == target - 1 } >= 2
  val deadCubeGame = crawfordOn && cubeOn && bothAtMatchPoint
  val crawfordGame =
    crawfordOn && cubeOn && target > 1 && !bothAtMatchPoint &&
      !crawfordPlayed && totalsNow.values.any { it == target - 1 }
  val cubeLocked = crawfordGame || deadCubeGame
  val effectiveCube = if (cubeLocked) 1 else cube
  // Pas: pas veren, katlamadan önceki küp değeriyle normal oyun kaybeder;
  // seçilen küp değeri önceki değerdir, puan otomatik hesaplanır.
  val points =
    TavlaEngine.pointsFor(type, if (cubeOn) effectiveCube else 1, tavlaPoints)

  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Text(stringResource(R.string.tavla_winner_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
    PlayerChips(players, winnerId, null) { winnerId = it }
    val typeOptions =
      buildList {
        add(TavlaEngine.TYPE_NORMAL to stringResource(R.string.tavla_type_normal))
        add(TavlaEngine.TYPE_MARS to stringResource(R.string.tavla_type_mars))
        if (katmerliOn) add(TavlaEngine.TYPE_KATMERLI to stringResource(R.string.tavla_type_katmerli))
        // Pas yalnız küp varken ve küp kilitli değilken anlamlıdır.
        if (cubeOn && !cubeLocked) {
          add(TavlaEngine.TYPE_DROP to stringResource(R.string.tavla_type_drop))
        }
      }
    OptionChips(stringResource(R.string.tavla_type_title), typeOptions, type) { type = it }
    if (type == TavlaEngine.TYPE_DROP) {
      Text(
        stringResource(R.string.tavla_drop_hint),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    if (cubeLocked) {
      Text(
        stringResource(
          if (deadCubeGame) R.string.tavla_dead_cube_note else R.string.tavla_crawford_note
        ),
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.SemiBold,
      )
    } else if (cubeOn) {
      OptionChips(
        title =
          stringResource(
            if (type == TavlaEngine.TYPE_DROP) R.string.tavla_drop_cube_title
            else R.string.tavla_cube_title
          ),
        options = TavlaEngine.cubeValues.map { it.toString() to it.toString() },
        selectedKey = cube.toString(),
        onSelect = { cube = it.toIntOrNull() ?: 1 },
      )
    }
    Text(stringResource(R.string.tavla_points_format, points), fontWeight = FontWeight.Bold)
    Button(
      onClick = {
        val winner = winnerId ?: return@Button
        val scores = players.associate { it.id to if (it.id == winner) points else 0 }
        viewModel.saveHand(
          scores,
          buildMap {
            put("winner", winner.toString())
            put("type", type)
            put("cube", effectiveCube.toString())
            if (crawfordGame) put("crawford", "1")
            if (deadCubeGame) put("deadCube", "1")
          },
        )
      },
      enabled = winnerId != null && !busy,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Icon(Icons.Rounded.Check, contentDescription = null)
      Text(stringResource(R.string.generic_save_hand), modifier = Modifier.padding(start = 8.dp))
    }
  }
}

/* ------------------------------- Ortak ------------------------------- */

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
internal fun PlayerChips(
  players: List<Player>,
  selectedId: Long?,
  noneLabel: String?,
  onSelect: (Long?) -> Unit,
) {
  androidx.compose.foundation.layout.FlowRow(
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    if (noneLabel != null) {
      ChipItem(label = noneLabel, selected = selectedId == null) { onSelect(null) }
    }
    players.forEach { player ->
      ChipItem(label = player.fullName, selected = selectedId == player.id) { onSelect(player.id) }
    }
  }
}

@Composable
private fun ChipItem(label: String, selected: Boolean, onClick: () -> Unit) {
  val isSelected = selected
  Surface(
    shape = RoundedCornerShape(50),
    color =
      if (selected) MaterialTheme.colorScheme.primaryContainer
      else MaterialTheme.colorScheme.surfaceVariant,
    modifier =
      Modifier.heightIn(min = 48.dp)
        .semantics {
          role = Role.RadioButton
          this.selected = isSelected
        }
        .clickable(onClick = onClick),
  ) {
    Text(
      label,
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
      style = MaterialTheme.typography.labelLarge,
      fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
      color =
        if (selected) MaterialTheme.colorScheme.onPrimaryContainer
        else MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

@Composable
internal fun Stepper(value: Int, onChange: (Int) -> Unit, label: String? = null) {
  val valueLabel = label ?: stringResource(R.string.stepper_value_label)
  val decreaseDescription = stringResource(R.string.stepper_decrease_format, valueLabel)
  val increaseDescription = stringResource(R.string.stepper_increase_format, valueLabel)
  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
    IconButton(
      onClick = { onChange(value - 1) },
      modifier = Modifier.semantics { contentDescription = decreaseDescription },
    ) {
      Text("−", style = MaterialTheme.typography.titleLarge)
    }
    Text(value.toString(), modifier = Modifier.padding(horizontal = 4.dp), fontWeight = FontWeight.Bold)
    IconButton(
      onClick = { onChange(value + 1) },
      modifier = Modifier.semantics { contentDescription = increaseDescription },
    ) {
      Text("+", style = MaterialTheme.typography.titleLarge)
    }
  }
}

@Composable
private fun StepperRow(label: String, value: Int, onChange: (Int) -> Unit) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Text(label)
    Stepper(value, onChange, label = label)
  }
}

@Composable
private fun CheckRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
  Row(
    modifier = Modifier.fillMaxWidth().clickable { onChange(!checked) },
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Checkbox(checked = checked, onCheckedChange = onChange)
    Text(label)
  }
}

/* ------------------------------- Sonuç ------------------------------- */

@Composable
internal fun GenericResultContent(
  snapshot: GenericSessionSnapshot,
  kingMade: Boolean,
  onHome: () -> Unit,
  onRematch: () -> Unit,
  rematchEnabled: Boolean = true,
  onUndo: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  val type = snapshot.gameType
  val config = snapshot.config
  val totals = snapshot.totalsByPlayerId
  val winners = GameDefinitions.winners(type, config, snapshot.playersSeatOrder.map { it.id }, totals)
  val ranking = GameDefinitions.ranking(type, config, snapshot.playersSeatOrder.map { it.id }, totals)
  val byId = snapshot.playersSeatOrder.associateBy { it.id }
  val offset = startOffset(type, config)
  val appContext = LocalContext.current
  // King Tek Başına erken bitişi: bu oturumda da, geçmişten açıldığında da
  // config meta'sından anlaşılır.
  val kingEarlyFinish =
    type == GameType.KING && config.containsKey(GameDefinitions.KEY_KING_MADE_WINNER)
  val showKingMade = kingMade || kingEarlyFinish
  val isTeamsResult =
    GameDefinitions.isTeams(type, config) && snapshot.playersSeatOrder.size == 4

  LazyColumn(
    modifier = modifier.fillMaxHeight().adaptiveContent(),
    contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          Icons.Rounded.EmojiEvents,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(56.dp),
        )
        // Boş kazanan kümesi (101'de herkes eşit) da beraberliktir;
        // eşlide iki takım da kazanan kümesindeyse (tüm oyuncular) öyle.
        val isTie =
          winners.isEmpty() ||
            if (isTeamsResult) winners.size == snapshot.playersSeatOrder.size
            else winners.size > 1
        Text(
          stringResource(
            if (isTie) R.string.kut_tie_title else R.string.kut_winner_title
          ),
          style = MaterialTheme.typography.headlineSmall,
          fontWeight = FontWeight.Bold,
        )
        if (offset != 0) {
          Text(
            stringResource(R.string.generic_result_start_offset_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
          )
        }
        if (showKingMade) {
          Text(
            stringResource(R.string.king_made_banner),
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
          )
        }
        if (type == GameType.KING && kingEarlyFinish) {
          // Erken bitişte toplamlar ara toplamdır; denge uyarısı yerine bilgi.
          Text(
            stringResource(R.string.king_early_finish_note),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
          )
        } else if (type == GameType.KING) {
          // Beklenen toplam ayarlanan puanlardan türetilir (varsayılanlarla 0).
          val expectedTotal = KingEngine.expectedMatchTotal(config)
          val actualTotal = totals.values.sum()
          val balanced = actualTotal == expectedTotal
          Text(
            if (balanced) {
              stringResource(R.string.king_sum_ok_format, expectedTotal)
            } else {
              stringResource(R.string.king_sum_warn_format, expectedTotal, actualTotal)
            },
            color = if (balanced) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
            textAlign = TextAlign.Center,
          )
        }
      }
    }
    if (isTeamsResult) {
      // Eşli oyunda önce takım kartları: takım toplamı + üyeler, kazanan
      // takım vurgulu. Bireysel sıralama altında bilgi amaçlı kalır.
      val seatIds = snapshot.playersSeatOrder.map { it.id }
      val teamTotals = GameDefinitions.teamTotals(seatIds, totals)
      val teamOffset =
        if (type == GameType.OKEY_CLASSIC && config["teamScoring"] == "team") offset else 0
      val teamOrder =
        listOf(0, 1).sortedByDescending {
          val v = (teamTotals[it] ?: 0) + teamOffset
          if (GameDefinitions.winnerHighest(type, config)) v else -v
        }
      items(teamOrder, key = { "team-$it" }) { team ->
        val members =
          snapshot.playersSeatOrder.filterIndexed { index, _ ->
            GameDefinitions.teamOf(index) == team
          }
        val teamWon = members.any { it.id in winners }
        BrandCard(
          modifier = Modifier.fillMaxWidth(),
          colors =
            androidx.compose.material3.CardDefaults.cardColors(
              containerColor =
                if (teamWon) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surface,
            ),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Text(
                stringResource(GameDefinitions.teamLabelRes(team)),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
              if (teamWon) {
                Icon(
                  Icons.Rounded.EmojiEvents,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                )
              }
              Text(
                ((teamTotals[team] ?: 0) + teamOffset).toString(),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
              )
            }
            Text(
              members.joinToString(" · ") { it.fullName },
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }
    items(ranking, key = { it }) { playerId ->
      val player = byId[playerId] ?: return@items
      val isWinner = playerId in winners
      BrandCard(
        modifier = Modifier.fillMaxWidth(),
        colors =
          androidx.compose.material3.CardDefaults.cardColors(
            containerColor =
              if (isWinner) MaterialTheme.colorScheme.primaryContainer
              else MaterialTheme.colorScheme.surface,
          ),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          KutAvatar(player)
          Text(
            player.fullName,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
          )
          if (isWinner) {
            Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
          }
          if (type == GameType.KING) {
            val total = (totals[playerId] ?: 0) + offset
            // Batan sınırı config'ten; anahtarsız eski oturumlarda 0'ın altı.
            val status = KingEngine.statusFor(total, config["kingBatanRule"])
            Text(
              stringResource(
                when (status) {
                  KingEngine.KingStatus.OUT -> R.string.king_out
                  KingEngine.KingStatus.BETWEEN -> R.string.king_between
                  KingEngine.KingStatus.BATAN -> R.string.king_in
                }
              ),
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              color =
                when (status) {
                  KingEngine.KingStatus.OUT -> MaterialTheme.colorScheme.primary
                  KingEngine.KingStatus.BETWEEN -> MaterialTheme.colorScheme.onSurfaceVariant
                  KingEngine.KingStatus.BATAN -> MaterialTheme.colorScheme.error
                },
            )
          }
          Text(
            ((totals[playerId] ?: 0) + offset).toString(),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }
    item {
      Button(
        onClick = { shareScoreSnapshot(appContext, snapshot) },
        modifier = Modifier.fillMaxWidth(),
      ) {
        Icon(Icons.Rounded.Share, contentDescription = null)
        Text(stringResource(R.string.share_score_title), modifier = Modifier.padding(start = 8.dp))
      }
    }
    item {
      Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedButton(onClick = onHome, modifier = Modifier.weight(1f)) {
          Text(stringResource(R.string.generic_home_button))
        }
        Button(onClick = onRematch, enabled = rematchEnabled, modifier = Modifier.weight(1f)) {
          Text(stringResource(R.string.generic_rematch))
        }
      }
    }
    if (onUndo != null) {
      item {
        OutlinedButton(onClick = onUndo, modifier = Modifier.fillMaxWidth()) {
          Text(stringResource(R.string.common_undo))
        }
      }
    }
  }
}
