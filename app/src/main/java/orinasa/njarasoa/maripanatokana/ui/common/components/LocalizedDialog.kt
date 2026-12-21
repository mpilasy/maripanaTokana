// SPDX-FileCopyrightText: Orinasa Njarasoa
// SPDX-License-Identifier: AGPL-3.0-or-later

package orinasa.njarasoa.maripanatokana.ui.common.components

import android.content.Context
import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.window.Dialog

/**
 * [Dialog] that keeps the app language. A dialog gets its own window, whose root resets
 * LocalContext/LocalConfiguration to the Activity's — and the Activity keeps the language it
 * was launched with — so strings would ignore a language switched mid-session.
 */
@Composable
fun LocalizedDialog(onDismissRequest: () -> Unit, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    Dialog(onDismissRequest = onDismissRequest) {
        CompositionLocalProvider(
            LocalContext provides context,
            LocalConfiguration provides configuration,
            content = content,
        )
    }
}

/**
 * The app language for the content of a popup or dropdown menu. A popup has its own window, which resets
 * LocalContext/LocalConfiguration as a dialog does. Get this outside the popup, then call [Provide] inside it.
 */
class PopupLocale(private val context: Context, private val configuration: Configuration) {
    @Composable
    fun Provide(content: @Composable () -> Unit) {
        CompositionLocalProvider(
            LocalContext provides context,
            LocalConfiguration provides configuration,
            content = content,
        )
    }
}

@Composable
fun rememberPopupLocale(): PopupLocale = PopupLocale(LocalContext.current, LocalConfiguration.current)
