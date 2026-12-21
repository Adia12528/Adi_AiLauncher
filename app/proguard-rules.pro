# Keep app services and entrypoints referenced by AndroidManifest
-keep class com.aioperatingsys.adi.MainActivity { *; }
-keep class com.aioperatingsys.adi.agent.accessibility.AdiAccessibilityService { *; }
-keep class com.aioperatingsys.adi.agent.notifications.AdiNotificationListenerService { *; }
-keep class com.aioperatingsys.adi.ui.overlay.AdiOverlayService { *; }

# Keep org.json models & Kotlin metadata safe for R8
-keepattributes Signature, InnerClasses, EnclosingMethod
-keepattributes RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations

# Keep Navigation3 / Kotlinx serialization metadata if referenced
-dontwarn kotlinx.serialization.**
-dontwarn org.json.**
