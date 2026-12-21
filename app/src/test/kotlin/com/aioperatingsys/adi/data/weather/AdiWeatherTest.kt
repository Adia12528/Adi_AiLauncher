package com.aioperatingsys.adi.data.weather

import org.junit.Assert.assertEquals
import org.junit.Test

class AdiWeatherTest {

  @Test
  fun formatCompact_formatsCelsiusAndFahrenheit() {
    val snap = WeatherSnapshot(
      tempC = 25.0,
      condition = "Clear",
      symbol = "☀️",
      city = "New Delhi",
      fetchedAtMs = 1L,
    )
    assertEquals("☀️ 25°C", snap.formatCompact(celsius = true))
    assertEquals("☀️ 77°F", snap.formatCompact(celsius = false))
  }

  @Test
  fun mapWmoCode_mapsKnownConditions() {
    assertEquals("☀️" to "Clear", AdiWeatherRepository.mapWmoCode(0))
    assertEquals("🌧" to "Rain", AdiWeatherRepository.mapWmoCode(61))
    assertEquals("⛈" to "Storm", AdiWeatherRepository.mapWmoCode(95))
  }
}
