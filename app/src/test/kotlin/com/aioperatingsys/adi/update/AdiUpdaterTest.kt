package com.aioperatingsys.adi.update

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdiUpdaterTest {

  @Test
  fun isUpdateAvailable_comparesVersionCodesCorrectly() {
    assertTrue(AdiUpdater.isUpdateAvailable(currentVersionCode = 1, remoteVersionCode = 2))
    assertFalse(AdiUpdater.isUpdateAvailable(currentVersionCode = 2, remoteVersionCode = 2))
    assertFalse(AdiUpdater.isUpdateAvailable(currentVersionCode = 3, remoteVersionCode = 2))
  }
}
