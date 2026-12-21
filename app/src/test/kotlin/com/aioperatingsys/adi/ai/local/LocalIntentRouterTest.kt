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
}
