package com.example.ui.components

import android.content.Context
import android.graphics.Rect
import android.view.View
import android.view.ViewTreeObserver
import android.view.inputmethod.InputMethodManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.SoftwareKeyboardController
import androidx.compose.ui.window.DialogProperties
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

fun isSoftKeyboardVisible(view: View): Boolean {
    val rootInsets = ViewCompat.getRootWindowInsets(view)
    if (rootInsets?.isVisible(WindowInsetsCompat.Type.ime()) == true) return true
    val rect = Rect()
    view.getWindowVisibleDisplayFrame(rect)
    val rootHeight = view.rootView?.height ?: 0
    return rootHeight > 0 && (rootHeight - rect.bottom) > (rootHeight * 0.14f)
}

fun dismissImeAndFocus(
    view: View,
    keyboardController: SoftwareKeyboardController?,
    focusManager: FocusManager
) {
    keyboardController?.hide()
    val imm = view.context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
    imm?.hideSoftInputFromWindow(view.windowToken, 0)
    imm?.hideSoftInputFromWindow(view.rootView?.windowToken, 0)
    focusManager.clearFocus(force = true)
}

@Composable
fun rememberIsImeVisible(): Boolean {
    val density = LocalDensity.current
    val view = LocalView.current
    val composeImeOpen = WindowInsets.ime.getBottom(density) > 0
    var viewImeOpen by remember(view) { mutableStateOf(isSoftKeyboardVisible(view)) }

    DisposableEffect(view) {
        val listener = ViewTreeObserver.OnGlobalLayoutListener {
            val visible = isSoftKeyboardVisible(view)
            if (visible != viewImeOpen) {
                viewImeOpen = visible
            }
        }
        view.viewTreeObserver.addOnGlobalLayoutListener(listener)
        onDispose {
            view.viewTreeObserver.removeOnGlobalLayoutListener(listener)
        }
    }

    return composeImeOpen || viewImeOpen
}

@Composable
fun ImeAwareBackHandler(
    enabled: Boolean = true,
    onBack: () -> Unit
) {
    val view = LocalView.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val imeVisible = rememberIsImeVisible()

    BackHandler(enabled = enabled) {
        if (imeVisible || isSoftKeyboardVisible(view)) {
            dismissImeAndFocus(view, keyboardController, focusManager)
        } else {
            onBack()
        }
    }
}

@Composable
fun ImeDismissOnBackEffect() {
    val view = LocalView.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val imeVisible = rememberIsImeVisible()

    BackHandler(enabled = imeVisible) {
        dismissImeAndFocus(view, keyboardController, focusManager)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun imeAwareModalSheetProperties(): ModalBottomSheetProperties {
    val imeVisible = rememberIsImeVisible()
    return ModalBottomSheetProperties(shouldDismissOnBackPress = !imeVisible)
}

@Composable
fun imeAwareDialogProperties(
    usePlatformDefaultWidth: Boolean = true,
    decorFitsSystemWindows: Boolean = true
): DialogProperties {
    val imeVisible = rememberIsImeVisible()
    return DialogProperties(
        dismissOnBackPress = !imeVisible,
        usePlatformDefaultWidth = usePlatformDefaultWidth,
        decorFitsSystemWindows = decorFitsSystemWindows
    )
}
