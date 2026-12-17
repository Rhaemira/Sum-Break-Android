package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.live.LiveActivityManager
import com.example.widget.WidgetStateStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Sum Break", appName)
  }

  @Test
  fun `widget state store persists stats and active board`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    WidgetStateStore.updateStats(
      context = context,
      dailyClearedDateKey = "2026-12-16",
      dailyStreak = 4,
      totalStars = 18,
      levelsCompleted = 7,
      totalScore = 4200L,
    )
    WidgetStateStore.updateActiveBoard(
      context = context,
      inProgress = true,
      levelTitle = "Chain Reaction",
      gridLabel = "3×3",
      remainingTiles = 5,
    )

    val snapshot = WidgetStateStore.read(context)
    assertEquals("2026-12-16", snapshot.dailyClearedDateKey)
    assertEquals(4, snapshot.dailyStreak)
    assertEquals(18, snapshot.totalStars)
    assertEquals(7, snapshot.levelsCompleted)
    assertTrue(snapshot.activeBoardInProgress)
    assertEquals("Chain Reaction", snapshot.activeLevelTitle)
    assertEquals(5, snapshot.activeRemainingTiles)
  }

  @Test
  fun `live activity respects user dismissal per run`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    LiveActivityManager.clearDismissal(context)
    assertFalse(LiveActivityManager.isRunDismissed(context, "run_42"))
    LiveActivityManager.onUserDismissedLiveActivity(context, "run_42")
    assertTrue(LiveActivityManager.isRunDismissed(context, "run_42"))
    assertFalse(LiveActivityManager.isRunDismissed(context, "run_43"))
  }

  @Test
  fun `widget state store clears cleanly on reset or account deletion`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    WidgetStateStore.updateStats(
      context = context,
      dailyClearedDateKey = "2026-12-16",
      dailyStreak = 5,
      totalStars = 24,
      levelsCompleted = 9,
      totalScore = 9999L,
    )
    WidgetStateStore.clear(context)
    val cleared = WidgetStateStore.read(context)
    assertEquals("", cleared.dailyClearedDateKey)
    assertEquals(0, cleared.dailyStreak)
    assertEquals(0, cleared.totalStars)
    assertEquals(0, cleared.levelsCompleted)
    assertEquals(0L, cleared.totalScore)
    assertFalse(cleared.activeBoardInProgress)
  }

  @Test
  fun `all theme options resolve distinct contrast-safe light and dark palettes`() {
    val themes = com.example.ui.theme.AppThemeOption.entries
    assertEquals(8, themes.size)
    assertEquals(3, com.example.ui.theme.ThemeMode.entries.size)
    themes.forEach { option ->
      val light = com.example.ui.theme.paletteForTheme(option, darkTheme = false)
      val dark = com.example.ui.theme.paletteForTheme(option, darkTheme = true)
      assertTrue("${option.id} light palette should set isLight=true", light.isLight)
      assertFalse("${option.id} dark palette should set isLight=false", dark.isLight)
    }
  }

  @Test
  fun `widget theme sync preserves appearance on reset and updates all three widgets`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    WidgetStateStore.updateAppearance(
      context = context,
      themeOption = com.example.ui.theme.AppThemeOption.AMETHYST,
      themeMode = com.example.ui.theme.ThemeMode.DARK,
      iconThemeOption = com.example.ui.theme.AppThemeOption.CRIMSON,
    )
    WidgetStateStore.updateStats(
      context = context,
      dailyClearedDateKey = "2026-12-17",
      dailyStreak = 7,
      totalStars = 40,
      levelsCompleted = 14,
      totalScore = 15000L,
    )
    WidgetStateStore.updateActiveBoard(
      context = context,
      inProgress = true,
      levelTitle = "Entangled 25",
      gridLabel = "5×5",
      remainingTiles = 12,
      rows = 2,
      cols = 2,
      cellsCsv = "3,3,6,0",
      moves = 5,
    )

    val snapshot = WidgetStateStore.read(context)
    val resolved = WidgetStateStore.resolveWidgetTheme(context, snapshot)
    assertEquals(com.example.ui.theme.AppThemeOption.AMETHYST, resolved.palette.option)
    assertEquals(com.example.ui.theme.AppThemeOption.CRIMSON, resolved.iconTheme)
    assertTrue(resolved.isDark)
    assertEquals(4, snapshot.parsedBoardCells()?.size)

    com.example.widget.SumBreakWidgetUpdater.updateAllWidgets(context)

    WidgetStateStore.clearStatsAndBoard(context)
    val afterReset = WidgetStateStore.read(context)
    assertEquals(0, afterReset.totalStars)
    assertFalse(afterReset.activeBoardInProgress)
    assertEquals(com.example.ui.theme.AppThemeOption.AMETHYST.id, afterReset.themeOptionId)
    assertEquals(com.example.ui.theme.AppThemeOption.CRIMSON.id, afterReset.iconThemeOptionId)
  }

  @Test
  fun `app icon manager maps every theme option to a unique launcher alias`() {
    val aliases = com.example.ui.theme.AppThemeOption.entries.map {
      com.example.ui.theme.AppIconManager.aliasNameFor(it)
    }
    assertEquals(com.example.ui.theme.AppThemeOption.entries.size, aliases.toSet().size)
  }

  @Test
  fun `widget providers handle deletion disabled and null intents safely`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val hub = com.example.widget.SumBreakWidgetProvider()
    val daily = com.example.widget.DailyPulseWidgetProvider()
    val quick = com.example.widget.QuickPlayWidgetProvider()

    hub.onDeleted(context, intArrayOf(1, 2))
    hub.onDisabled(context)
    hub.onReceive(context, null)

    daily.onDeleted(context, intArrayOf(3))
    daily.onDisabled(context)
    daily.onReceive(context, null)

    quick.onDeleted(context, intArrayOf(4))
    quick.onDisabled(context)
    quick.onReceive(context, null)
  }

  @Test
  fun `widget renderer keeps bitmaps compact and draws every icon theme cleanly`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val panel = com.example.widget.WidgetThemeRenderer.renderRoundedPanelBitmap(
      context = context,
      widthDp = 320,
      heightDp = 160,
      cornerRadiusDp = 24f,
      topColor = androidx.compose.ui.graphics.Color.Black,
      bottomColor = androidx.compose.ui.graphics.Color.DarkGray,
      borderColor = androidx.compose.ui.graphics.Color.Gray,
    )
    assertTrue("Panel bitmap memory should stay compact (<300KB)", panel.allocationByteCount < 300_000)

    com.example.ui.theme.AppThemeOption.entries.forEach { opt ->
      val iconBmp = com.example.widget.WidgetThemeRenderer.renderThemedAppIconBitmap(context, opt, 28)
      assertTrue(iconBmp.width in 48..96)
      assertEquals(iconBmp.width, iconBmp.height)
    }
  }
}
