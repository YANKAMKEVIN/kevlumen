package dev.kevin.kevlumen.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import dev.kevin.kevlumen.resources.Res
import dev.kevin.kevlumen.resources.back
import dev.kevin.kevlumen.ui.theme.Dimens
import dev.kevin.kevlumen.ui.theme.LumenTheme
import dev.kevin.kevlumen.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

/**
 * Écran de menu (niveaux, aide, réglages) : fond du jeu, bouton retour en haut à gauche, titre en
 * Cormorant, contenu centré et défilant, à l'abri des bords du système.
 */
@Composable
fun MenuScaffold(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    chapter: Int = 0,
    maxWidth: Dp = Dimens.contentMaxWidth,
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(modifier.fillMaxSize()) {
        ChapterBackdrop(chapter)
        Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = Spacing.xl, vertical = Spacing.l)
                    .semantics { traversalIndex = 1f },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    title,
                    style = LumenTheme.type.title,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = Spacing.s).semantics { heading() },
                )
                Column(
                    Modifier.widthIn(max = maxWidth).fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    content = content,
                )
            }
            GlassIconButton(
                LumenIcons.Back,
                stringResource(Res.string.back),
                onBack,
                modifier = Modifier.padding(Spacing.m).semantics { traversalIndex = 0f }.testTag("retour"),
            )
        }
    }
}
