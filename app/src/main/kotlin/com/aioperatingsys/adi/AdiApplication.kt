package com.aioperatingsys.adi

import android.app.Application
import com.aioperatingsys.adi.diagnostics.AdiErrorGuard

/**
 * Installs AdiErrorGuard globally before any Activity or Service launches
 * so crashes and runtime failures are safely captured, redacted, and diagnosed.
 */
class AdiApplication : Application() {
  override fun onCreate() {
    super.onCreate()
    AdiErrorGuard.install(this)
  }
}
