package io.github.notshubham17.umbra.services

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.os.Build
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import io.github.notshubham17.umbra.core.DisplayGeometry
import io.github.notshubham17.umbra.core.IslandUiState
import io.github.notshubham17.umbra.core.IslandVisualState
import io.github.notshubham17.umbra.ui.island.DynamicIsland
import io.github.notshubham17.umbra.ui.island.IslandInteractionCallbacks
import io.github.notshubham17.umbra.ui.theme.UmbraTheme
import io.github.notshubham17.umbra.util.PermissionUtils
import kotlinx.coroutines.flow.StateFlow

/**
 * Single reusable `WindowManager` `TYPE_APPLICATION_OVERLAY` manager.
 *
 * Key battery & UX design:
 * - **Auto-detaches (`removeViewImmediate`) whenever state is HIDDEN or screen is OFF** —
 *   no permanent idle overlay window, no permanent "displaying over other apps" warning when idle.
 * - Uses `FLAG_WATCH_OUTSIDE_TOUCH` while EXPANDED so tapping outside collapses cleanly
 *   without blocking touches to the app underneath.
 * - Keeps `FLAG_NOT_FOCUSABLE` ON except when actively typing inside a Quick Reply box.
 * - Positions tightly around the real measured `DisplayCutout` anchor (portrait & landscape).
 */
class IslandOverlayManager(
    private val context: Context,
    private val uiState: StateFlow<IslandUiState>,
    private val artworkProvider: (String?) -> Bitmap?,
    private val appIconProvider: (String) -> Bitmap?,
    private val callbacks: IslandInteractionCallbacks,
    private val onRequestExpand: () -> Unit,
    private val onRequestCollapse: () -> Unit,
    private val onRequestNext: () -> Unit,
    private val onRequestPrevious: () -> Unit,
    private val onRequestDismiss: () -> Unit,
    private val onOutsideTap: () -> Unit
) : LifecycleOwner, ViewModelStoreOwner, SavedStateRegistryOwner {

    private val windowManager = context.getSystemService(WindowManager::class.java)
    private val lifecycleRegistry = LifecycleRegistry(this)
    private val savedStateController = SavedStateRegistryController.create(this)
    override val viewModelStore: ViewModelStore = ViewModelStore()

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val savedStateRegistry: SavedStateRegistry get() = savedStateController.savedStateRegistry

    private var composeView: ComposeView? = null
    private var params: WindowManager.LayoutParams? = null
    private var isAttached: Boolean = false
    private var isLifecycleInitialized: Boolean = false
    private var liveGeometry: DisplayGeometry? = null

    fun updateGeometry(geometry: DisplayGeometry) {
        liveGeometry = geometry
        if (isAttached) {
            sync(uiState.value)
        }
    }

    fun isOverlayAttached(): Boolean = isAttached

    fun sync(state: IslandUiState) {
        val shouldAttach = state.shouldAttachOverlay && PermissionUtils.hasOverlayPermission(context)
        if (!shouldAttach) {
            detach()
            return
        }
        if (!isAttached) {
            if (!attach(state)) return
        }
        updateLayoutParamsIfNeeded(state)
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun attach(state: IslandUiState): Boolean {
        if (isAttached) return true
        if (!PermissionUtils.hasOverlayPermission(context)) return false

        if (!isLifecycleInitialized) {
            savedStateController.performRestore(null)
            lifecycleRegistry.currentState = Lifecycle.State.CREATED
            isLifecycleInitialized = true
        }

        val lp = buildLayoutParams(state)
        params = lp

        val view = ComposeView(context).apply {
            setViewTreeLifecycleOwner(this@IslandOverlayManager)
            setViewTreeViewModelStoreOwner(this@IslandOverlayManager)
            setViewTreeSavedStateRegistryOwner(this@IslandOverlayManager)
            setOnTouchListener { _, event ->
                if (event.action == MotionEvent.ACTION_OUTSIDE &&
                    uiState.value.visualState == IslandVisualState.EXPANDED
                ) {
                    onOutsideTap()
                }
                false
            }
            setContent {
                val current by uiState.collectAsState()
                val geo = liveGeometry ?: current.config.savedGeometry
                val expandedMax = (geo?.safeExpandedMaxWidthDp(current.config.expandedWidthDp)
                    ?: current.config.expandedWidthDp.coerceIn(260f, 360f)).dp
                UmbraTheme {
                    DynamicIsland(
                        state = current,
                        expandedMaxWidthDp = expandedMax,
                        artworkProvider = artworkProvider,
                        appIconProvider = appIconProvider,
                        callbacks = callbacks,
                        onRequestExpand = onRequestExpand,
                        onRequestCollapse = onRequestCollapse,
                        onRequestNext = onRequestNext,
                        onRequestPrevious = onRequestPrevious,
                        onRequestDismiss = onRequestDismiss
                    )
                }
            }
        }

        return runCatching {
            windowManager.addView(view, lp)
            composeView = view
            isAttached = true
            lifecycleRegistry.currentState = Lifecycle.State.RESUMED
            true
        }.getOrDefault(false)
    }

    private fun updateLayoutParamsIfNeeded(state: IslandUiState) {
        val view = composeView ?: return
        val lp = params ?: return
        if (!isAttached) return

        val desired = buildLayoutParams(state)
        if (lp.x != desired.x || lp.y != desired.y || lp.flags != desired.flags || lp.softInputMode != desired.softInputMode) {
            lp.x = desired.x
            lp.y = desired.y
            lp.flags = desired.flags
            lp.softInputMode = desired.softInputMode
            runCatching { windowManager.updateViewLayout(view, lp) }
        }
    }

    private fun buildLayoutParams(state: IslandUiState): WindowManager.LayoutParams {
        val geo = liveGeometry ?: state.config.savedGeometry ?: fallbackGeometry()
        val anchor = geo.computeOverlayAnchor(
            compactHeightDp = state.config.compactHeightDp,
            manualOffsetXDp = state.config.manualOffsetXDp,
            manualOffsetYDp = state.config.manualOffsetYDp,
            autoAlignCutout = state.config.autoAlignCutout
        )

        val wantFocusable = state.visualState == IslandVisualState.EXPANDED && state.isReplyFocused
        val wantOutsideWatch = state.visualState == IslandVisualState.EXPANDED && !state.isReplyFocused

        var flags = WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
            WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED
        if (!wantFocusable) {
            flags = flags or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
        }
        if (wantOutsideWatch) {
            flags = flags or WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH
        }

        return WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            flags,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            x = anchor.xPx
            y = anchor.yPx
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
            softInputMode = if (wantFocusable) {
                WindowManager.LayoutParams.SOFT_INPUT_ADJUST_PAN or WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE
            } else {
                WindowManager.LayoutParams.SOFT_INPUT_STATE_UNCHANGED
            }
            title = "UMBRA"
        }
    }

    private fun fallbackGeometry(): DisplayGeometry {
        val dm = context.resources.displayMetrics
        val statusBarId = context.resources.getIdentifier("status_bar_height", "dimen", "android")
        val statusBarH = if (statusBarId > 0) context.resources.getDimensionPixelSize(statusBarId) else 0
        return DisplayGeometry(
            windowWidthPx = dm.widthPixels,
            windowHeightPx = dm.heightPixels,
            density = dm.density,
            fontScale = context.resources.configuration.fontScale,
            statusBarHeightPx = statusBarH
        )
    }

    fun detach() {
        val view = composeView ?: return
        if (isAttached) {
            runCatching { windowManager.removeViewImmediate(view) }
            isAttached = false
        }
        composeView = null
        params = null
        if (isLifecycleInitialized) {
            lifecycleRegistry.currentState = Lifecycle.State.CREATED
        }
    }

    fun destroy() {
        detach()
        if (isLifecycleInitialized) {
            lifecycleRegistry.currentState = Lifecycle.State.DESTROYED
            viewModelStore.clear()
        }
    }
}
