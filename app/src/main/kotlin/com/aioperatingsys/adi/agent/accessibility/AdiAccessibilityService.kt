package com.aioperatingsys.adi.agent.accessibility

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Bitmap
import android.graphics.Path
import android.graphics.Rect
import android.os.Bundle
import android.view.Display
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

data class UiNodeSummary(
  val index: Int,
  val text: String,
  val contentDesc: String,
  val viewId: String,
  val className: String,
  val clickable: Boolean,
  val editable: Boolean,
  val bounds: Rect,
)

/**
 * Accessibility service powering Adi's UI-tree inspection, cross-app gestures,
 * and Android 14+ screenshot vision fallback.
 */
class AdiAccessibilityService : AccessibilityService() {

  override fun onServiceConnected() {
    super.onServiceConnected()
    instance = this
    _isConnected.value = true
  }

  override fun onAccessibilityEvent(event: AccessibilityEvent?) {
    val pkg = event?.packageName?.toString() ?: return
    _activePackage.value = pkg
  }

  override fun onInterrupt() {
    // Service remains bound until disabled by user.
  }

  override fun onDestroy() {
    super.onDestroy()
    if (instance === this) {
      instance = null
    }
    _isConnected.value = false
  }

  fun dumpInteractiveNodes(maxNodes: Int = 80): List<UiNodeSummary> {
    val root = rootInActiveWindow ?: return emptyList()
    val results = mutableListOf<UiNodeSummary>()
    collectNodes(root, results, maxNodes)
    return results
  }

  fun formatUiTreeForPrompt(maxNodes: Int = 80): String {
    val nodes = dumpInteractiveNodes(maxNodes)
    if (nodes.isEmpty()) return "No accessible UI nodes visible."
    return nodes.joinToString("\n") { n ->
      val label = listOfNotNull(
        n.text.takeIf { it.isNotBlank() }?.let { "text=\"$it\"" },
        n.contentDesc.takeIf { it.isNotBlank() }?.let { "desc=\"$it\"" },
        n.viewId.takeIf { it.isNotBlank() }?.let { "id=\"$it\"" },
      ).joinToString(" ")
      val flags = buildList {
        if (n.clickable) add("clickable")
        if (n.editable) add("editable")
      }.joinToString(",")
      "[${n.index}] $label ($flags) bounds=[${n.bounds.left},${n.bounds.top},${n.bounds.right},${n.bounds.bottom}]"
    }
  }

  fun clickByTextOrId(query: String): Boolean {
    val root = rootInActiveWindow ?: return false
    val target = findNode(root) { node ->
      val text = node.text?.toString().orEmpty()
      val desc = node.contentDescription?.toString().orEmpty()
      val id = node.viewIdResourceName.orEmpty()
      text.contains(query, ignoreCase = true) ||
        desc.contains(query, ignoreCase = true) ||
        id.endsWith(query, ignoreCase = true)
    } ?: return false

    var clickableNode: AccessibilityNodeInfo? = target
    while (clickableNode != null && !clickableNode.isClickable) {
      clickableNode = clickableNode.parent
    }
    if (clickableNode != null && clickableNode.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
      return true
    }

    val rect = Rect()
    target.getBoundsInScreen(rect)
    return if (!rect.isEmpty) {
      tapAt(rect.centerX().toFloat(), rect.centerY().toFloat())
    } else {
      false
    }
  }

  fun inputText(query: String?, textToType: String): Boolean {
    val root = rootInActiveWindow ?: return false
    val target = if (!query.isNullOrBlank()) {
      findNode(root) { node ->
        node.isEditable && (
          node.text?.toString().orEmpty().contains(query, ignoreCase = true) ||
            node.hintText?.toString().orEmpty().contains(query, ignoreCase = true) ||
            node.contentDescription?.toString().orEmpty().contains(query, ignoreCase = true) ||
            node.viewIdResourceName.orEmpty().endsWith(query, ignoreCase = true)
          )
      }
    } else {
      findNode(root) { it.isEditable && it.isFocused }
        ?: findNode(root) { it.isEditable }
    } ?: return false

    target.performAction(AccessibilityNodeInfo.ACTION_FOCUS)
    val args = Bundle().apply {
      putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, textToType)
    }
    return target.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
  }

  fun scroll(forward: Boolean = true): Boolean {
    val root = rootInActiveWindow ?: return false
    val scrollable = findNode(root) { it.isScrollable } ?: return false
    val action = if (forward) {
      AccessibilityNodeInfo.ACTION_SCROLL_FORWARD
    } else {
      AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD
    }
    return scrollable.performAction(action)
  }

  fun tapAt(x: Float, y: Float): Boolean {
    val path = Path().apply { moveTo(x, y) }
    val stroke = GestureDescription.StrokeDescription(path, 0L, 60L)
    val gesture = GestureDescription.Builder().addStroke(stroke).build()
    return dispatchGesture(gesture, null, null)
  }

  fun pressBack(): Boolean = performGlobalAction(GLOBAL_ACTION_BACK)

  fun pressHome(): Boolean = performGlobalAction(GLOBAL_ACTION_HOME)

  fun openNotificationShade(): Boolean = performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS)

  fun lockScreen(): Boolean = performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)

  suspend fun captureScreenBitmap(): Bitmap? = suspendCancellableCoroutine { cont ->
    takeScreenshot(
      Display.DEFAULT_DISPLAY,
      mainExecutor,
      object : TakeScreenshotCallback {
        override fun onSuccess(screenshot: ScreenshotResult) {
          val hardwareBuffer = screenshot.hardwareBuffer
          val colorSpace = screenshot.colorSpace
          val bitmap = Bitmap.wrapHardwareBuffer(hardwareBuffer, colorSpace)
          val copy = bitmap?.copy(Bitmap.Config.ARGB_8888, false)
          hardwareBuffer.close()
          if (cont.isActive) cont.resume(copy)
        }

        override fun onFailure(errorCode: Int) {
          if (cont.isActive) cont.resume(null)
        }
      },
    )
  }

  private fun collectNodes(
    node: AccessibilityNodeInfo,
    out: MutableList<UiNodeSummary>,
    maxNodes: Int,
  ) {
    if (out.size >= maxNodes) return
    val text = node.text?.toString()?.trim().orEmpty()
    val desc = node.contentDescription?.toString()?.trim().orEmpty()
    val id = node.viewIdResourceName?.substringAfterLast('/')?.trim().orEmpty()
    if (text.isNotEmpty() || desc.isNotEmpty() || node.isClickable || node.isEditable) {
      val rect = Rect()
      node.getBoundsInScreen(rect)
      if (!rect.isEmpty) {
        out += UiNodeSummary(
          index = out.size,
          text = text,
          contentDesc = desc,
          viewId = id,
          className = node.className?.toString()?.substringAfterLast('.').orEmpty(),
          clickable = node.isClickable,
          editable = node.isEditable,
          bounds = rect,
        )
      }
    }
    for (i in 0 until node.childCount) {
      val child = node.getChild(i) ?: continue
      collectNodes(child, out, maxNodes)
      if (out.size >= maxNodes) break
    }
  }

  private fun findNode(
    node: AccessibilityNodeInfo,
    predicate: (AccessibilityNodeInfo) -> Boolean,
  ): AccessibilityNodeInfo? {
    if (predicate(node)) return node
    for (i in 0 until node.childCount) {
      val child = node.getChild(i) ?: continue
      val match = findNode(child, predicate)
      if (match != null) return match
    }
    return null
  }

  companion object {
    @Volatile
    var instance: AdiAccessibilityService? = null
      private set

    private val _isConnected = MutableStateFlow(false)
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    private val _activePackage = MutableStateFlow<String?>(null)
    val activePackage: StateFlow<String?> = _activePackage.asStateFlow()
  }
}
