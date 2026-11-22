package org.gemini.ui.forge

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import uiforge.composeapp.generated.resources.AlimamaShuHeiTi_Bold
import uiforge.composeapp.generated.resources.Res

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    ComposeViewport {
        WithFontResourcesLoaded(Res.font.AlimamaShuHeiTi_Bold) {
            App()
        }
    }
}
