package com.nagerlabs.cetele

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable data object Main : NavKey

@Serializable data object Games : NavKey

@Serializable data object Players : NavKey

@Serializable data object History : NavKey

@Serializable data object Statistics : NavKey

@Serializable data object Tools : NavKey

@Serializable data object Guide : NavKey

@Serializable
data class PlayerProfile(val playerId: Long) : NavKey

@Serializable data object Settings : NavKey

@Serializable data object KutPlayersSelect : NavKey

@Serializable data object KutSetupOptions : NavKey

@Serializable data object KutSeatOrder : NavKey

@Serializable data object KutFirstSpeaker : NavKey

@Serializable data object KutReady : NavKey

@Serializable data class KutGame(val sessionId: Long = 0) : NavKey

@Serializable data object KutTaskSelection : NavKey

@Serializable data object KutScoreEntry : NavKey

@Serializable data object KutResult : NavKey

@Serializable data object KutFinish : NavKey

@Serializable data object KutCustomSeriesCreate : NavKey

@Serializable
data class GenericSetup(val gameType: String, val customGameId: Long = 0) : NavKey

@Serializable
data class GenericGame(val gameType: String, val customGameId: Long = 0, val sessionId: Long = 0) : NavKey

@Serializable data object CustomGames : NavKey

@Serializable data object CustomGameCreate : NavKey

@Serializable
data class HistoryDetail(val sessionId: Long) : NavKey

@Serializable data object Feedback : NavKey
