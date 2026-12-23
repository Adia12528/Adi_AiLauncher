package com.aioperatingsys.adi.ai.local

import android.provider.Settings
import com.aioperatingsys.adi.data.apps.AppInfo
import com.aioperatingsys.adi.data.contacts.ContactInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalIntentRouterTest {

  private val router = LocalIntentRouter()
  private val sampleApps = listOf(
    AppInfo("WhatsApp", "com.whatsapp", null),
    AppInfo("YouTube", "com.google.android.youtube", null),
    AppInfo("Google Maps", "com.google.android.apps.maps", null),
    AppInfo("Calendar", "com.google.android.calendar", null),
  )

  @Test
  fun matchSuggestions_ranksExactAndPrefixFirst() {
    val matches = router.matchSuggestions("you", sampleApps)
    assertEquals(1, matches.size)
    assertEquals("com.google.android.youtube", matches.first().packageName)
  }

  @Test
  fun matchSuggestions_stripsOpenPrefix() {
    val matches = router.matchSuggestions("open whats", sampleApps)
    assertEquals("com.whatsapp", matches.first().packageName)
  }

  @Test
  fun route_openAppCommandLaunchesMatchingApp() {
    val result = router.route("open youtube", sampleApps)
    assertTrue(result is LocalRouteResult.LaunchApp)
    assertEquals("com.google.android.youtube", (result as LocalRouteResult.LaunchApp).app.packageName)
  }

  @Test
  fun route_wifiRoutesToSystemIntent() {
    val result = router.route("Open Wi-Fi", sampleApps)
    assertTrue(result is LocalRouteResult.SystemIntent)
    assertEquals(Settings.ACTION_WIFI_SETTINGS, (result as LocalRouteResult.SystemIntent).action)
  }

  @Test
  fun route_multiStepPromptEscalatesToCloud() {
    val result = router.route(
      prompt = "Turn on DND and set alarm for 7 AM",
      apps = sampleApps,
    )
    assertTrue(result is LocalRouteResult.EscalateToCloud)
  }

  @Test
  fun route_simpleAlarmRoutesLocally() {
    val result = router.route("Set 7 AM alarm", sampleApps)
    assertTrue(result is LocalRouteResult.SetAlarm)
    val alarm = result as LocalRouteResult.SetAlarm
    assertEquals(7, alarm.hour)
    assertEquals(0, alarm.minute)
  }

  @Test
  fun route_youtubeAndWebSearchRouteLocally() {
    val yt = router.route("YouTube lo-fi beats", sampleApps)
    assertTrue(yt is LocalRouteResult.SearchYouTube)
    assertEquals("lo-fi beats", (yt as LocalRouteResult.SearchYouTube).query)

    val web = router.route("Search kotlin coroutines", sampleApps)
    assertTrue(web is LocalRouteResult.WebSearch)
    assertEquals("kotlin coroutines", (web as LocalRouteResult.WebSearch).query)
  }

  @Test
  fun route_callContactRoutesLocally() {
    val contacts = listOf(ContactInfo("Rahul Sharma", "+919876543210"))
    val result = router.route("Call Rahul", sampleApps, contacts)
    assertTrue(result is LocalRouteResult.DialContact)
    assertEquals("+919876543210", (result as LocalRouteResult.DialContact).contact.phoneNumber)
  }

  @Test
  fun route_uniqueLocalUtilitiesWorkOffline() {
    val calc = router.route("245 * 18", sampleApps)
    assertTrue(calc is LocalRouteResult.QuickCalc)
    assertEquals("4410", (calc as LocalRouteResult.QuickCalc).result)

    val pct = router.route("15% of 1200", sampleApps)
    assertTrue(pct is LocalRouteResult.QuickCalc)
    assertEquals("180", (pct as LocalRouteResult.QuickCalc).result)

    val note = router.route("note buy milk", sampleApps)
    assertTrue(note is LocalRouteResult.SaveNote)
    assertEquals("buy milk", (note as LocalRouteResult.SaveNote).text)

    val focus = router.route("focus mode", sampleApps)
    assertTrue(focus is LocalRouteResult.ToggleFocusMode)
    assertTrue((focus as LocalRouteResult.ToggleFocusMode).enabled)

    val eco = router.route("battery saver", sampleApps)
    assertTrue(eco is LocalRouteResult.ToggleBatterySaver)
    assertTrue((eco as LocalRouteResult.ToggleBatterySaver).enabled)

    val settings = router.route("adi settings", sampleApps)
    assertTrue(settings is LocalRouteResult.OpenAdiSettings)
  }

  @Test
  fun route_edgeCasesHandledSafely() {
    // Division by zero does not crash or return Infinity/NaN
    assertEquals(null, router.evaluateQuickMath("10 / 0"))

    // Decimals & negative numbers
    assertEquals("2.5", router.evaluateQuickMath("5 / 2"))
    assertEquals("-3", router.evaluateQuickMath("2 - 5"))

    // Non-math text returns null
    assertEquals(null, router.evaluateQuickMath("hello world"))

    // Invalid alarm hour escalates instead of crashing
    val invalidAlarm = router.route("set alarm 99:99", sampleApps)
    assertTrue(invalidAlarm is LocalRouteResult.EscalateToCloud)

    // Empty/whitespace prompt escalates cleanly
    assertTrue(router.route("   ", sampleApps) is LocalRouteResult.EscalateToCloud)

    // Alternative note & mode commands
    val rem = router.route("remember parking level B2", sampleApps)
    assertTrue(rem is LocalRouteResult.SaveNote)
    assertEquals("parking level B2", (rem as LocalRouteResult.SaveNote).text)

    val stopFocus = router.route("stop focus", sampleApps)
    assertTrue(stopFocus is LocalRouteResult.ToggleFocusMode)
    assertEquals(false, (stopFocus as LocalRouteResult.ToggleFocusMode).enabled)

    val normalPower = router.route("normal power", sampleApps)
    assertTrue(normalPower is LocalRouteResult.ToggleBatterySaver)
    assertEquals(false, (normalPower as LocalRouteResult.ToggleBatterySaver).enabled)

    // PM alarm conversion
    val pmAlarm = router.route("set 7:30 pm alarm", sampleApps)
    assertTrue(pmAlarm is LocalRouteResult.SetAlarm)
    assertEquals(19, (pmAlarm as LocalRouteResult.SetAlarm).hour)
    assertEquals(30, pmAlarm.minute)

    // 12 AM -> 00:00
    val midnight = router.route("set 12 am alarm", sampleApps)
    assertTrue(midnight is LocalRouteResult.SetAlarm)
    assertEquals(0, (midnight as LocalRouteResult.SetAlarm).hour)

    // Smart Routines
    val night = router.route("good night", sampleApps)
    assertTrue(night is LocalRouteResult.RunRoutine)
    assertEquals("good_night", (night as LocalRouteResult.RunRoutine).name)

    val work = router.route("work mode", sampleApps)
    assertTrue(work is LocalRouteResult.RunRoutine)
    assertEquals("work_mode", (work as LocalRouteResult.RunRoutine).name)

    val morning = router.route("normal mode", sampleApps)
    assertTrue(morning is LocalRouteResult.RunRoutine)
    assertEquals("normal_mode", (morning as LocalRouteResult.RunRoutine).name)

    // Unit conversions
    assertEquals("6.2137 mi", router.evaluateUnitConversion("10 km to miles"))
    assertEquals("37.7778 °C", router.evaluateUnitConversion("100 f to c"))
    assertEquals("11.0231 lb", router.evaluateUnitConversion("5 kg to lb"))
    assertEquals("120 min", router.evaluateUnitConversion("2 hours to min"))

    // Lock screen & instant theme commands
    assertTrue(router.route("lock screen", sampleApps) is LocalRouteResult.OpenAdiLockScreen)
    val sunset = router.route("theme sunset", sampleApps)
    assertTrue(sunset is LocalRouteResult.SetAccentTheme)
    assertEquals("SUNSET", (sunset as LocalRouteResult.SetAccentTheme).themeName)
  }

  @Test
  fun route_compoundOfflineCommandsRunWithoutCloud() {
    val result = router.route("focus mode and open youtube", sampleApps)
    assertTrue(result is LocalRouteResult.Compound)
    val steps = (result as LocalRouteResult.Compound).steps
    assertEquals(2, steps.size)
    assertTrue(steps[0] is LocalRouteResult.ToggleFocusMode)
    assertTrue(steps[1] is LocalRouteResult.LaunchApp)
    assertEquals("com.google.android.youtube", (steps[1] as LocalRouteResult.LaunchApp).app.packageName)

    val chain = router.route("flashlight on then eco mode", sampleApps)
    assertTrue(chain is LocalRouteResult.Compound)
    assertEquals(2, (chain as LocalRouteResult.Compound).steps.size)
  }

  @Test
  fun route_fuzzyTypoMatchingAndHardwareToggles() {
    val typo = router.route("open youtbe", sampleApps)
    assertTrue(typo is LocalRouteResult.LaunchApp)
    assertEquals("com.google.android.youtube", (typo as LocalRouteResult.LaunchApp).app.packageName)

    val typo2 = router.route("open whatsap", sampleApps)
    assertTrue(typo2 is LocalRouteResult.LaunchApp)
    assertEquals("com.whatsapp", (typo2 as LocalRouteResult.LaunchApp).app.packageName)

    val torchOn = router.route("flashlight on", sampleApps)
    assertTrue(torchOn is LocalRouteResult.ToggleFlashlight)
    assertTrue((torchOn as LocalRouteResult.ToggleFlashlight).enabled)

    val torchOff = router.route("torch off", sampleApps)
    assertTrue(torchOff is LocalRouteResult.ToggleFlashlight)
    assertEquals(false, (torchOff as LocalRouteResult.ToggleFlashlight).enabled)

    val volUp = router.route("volume up", sampleApps)
    assertTrue(volUp is LocalRouteResult.AdjustVolume)
    assertEquals("up", (volUp as LocalRouteResult.AdjustVolume).action)

    val mute = router.route("mute", sampleApps)
    assertTrue(mute is LocalRouteResult.AdjustVolume)
    assertEquals("mute", (mute as LocalRouteResult.AdjustVolume).action)
  }
}
