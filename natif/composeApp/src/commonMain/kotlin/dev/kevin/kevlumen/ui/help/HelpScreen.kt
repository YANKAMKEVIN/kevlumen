package dev.kevin.kevlumen.ui.help

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import dev.kevin.kevlumen.domain.model.PieceKind
import dev.kevin.kevlumen.resources.Res
import dev.kevin.kevlumen.resources.help_crys
import dev.kevin.kevlumen.resources.help_crys_name
import dev.kevin.kevlumen.resources.help_dark
import dev.kevin.kevlumen.resources.help_dark_name
import dev.kevin.kevlumen.resources.help_drag
import dev.kevin.kevlumen.resources.help_flt
import dev.kevin.kevlumen.resources.help_flt_name
import dev.kevin.kevlumen.resources.help_marks
import dev.kevin.kevlumen.resources.help_mir
import dev.kevin.kevlumen.resources.help_mir_name
import dev.kevin.kevlumen.resources.help_ok
import dev.kevin.kevlumen.resources.help_pri
import dev.kevin.kevlumen.resources.help_pri_name
import dev.kevin.kevlumen.resources.help_rewards
import dev.kevin.kevlumen.resources.help_save
import dev.kevin.kevlumen.resources.help_spl
import dev.kevin.kevlumen.resources.help_spl_name
import dev.kevin.kevlumen.resources.help_src
import dev.kevin.kevlumen.resources.help_src_name
import dev.kevin.kevlumen.resources.help_tap
import dev.kevin.kevlumen.resources.how_to_play
import dev.kevin.kevlumen.ui.board.PieceLook
import dev.kevin.kevlumen.ui.board.PieceOpts
import dev.kevin.kevlumen.ui.board.angleFor
import dev.kevin.kevlumen.ui.board.drawPiece
import dev.kevin.kevlumen.ui.components.MenuScaffold
import dev.kevin.kevlumen.ui.components.PillButton
import dev.kevin.kevlumen.ui.theme.Dimens
import dev.kevin.kevlumen.ui.theme.LumenColors
import dev.kevin.kevlumen.ui.theme.LumenTheme
import dev.kevin.kevlumen.ui.theme.Spacing
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview

/** Une ligne de l'aide : la pièce dessinée, son nom, ce qu'elle fait. */
private class HelpPiece(
    val kind: PieceKind,
    val c: Int?,
    val name: StringResource,
    val text: StringResource,
)

/** Mêmes pièces et mêmes couleurs que l'aide du jeu web (source blanche, cristal jaune, filtre rouge). */
private val PIECES =
    listOf(
        HelpPiece(PieceKind.SRC, 7, Res.string.help_src_name, Res.string.help_src),
        HelpPiece(PieceKind.CRYS, 3, Res.string.help_crys_name, Res.string.help_crys),
        HelpPiece(PieceKind.MIR, null, Res.string.help_mir_name, Res.string.help_mir),
        HelpPiece(PieceKind.SPL, null, Res.string.help_spl_name, Res.string.help_spl),
        HelpPiece(PieceKind.PRI, null, Res.string.help_pri_name, Res.string.help_pri),
        HelpPiece(PieceKind.FLT, 1, Res.string.help_flt_name, Res.string.help_flt),
        HelpPiece(PieceKind.DARK, null, Res.string.help_dark_name, Res.string.help_dark),
    )

/** « Comment jouer » (`#help` du jeu web), en carte de verre ; les commandes clavier et manette n'y sont pas. */
@Composable
fun HelpScreen(onBack: () -> Unit) {
    MenuScaffold(stringResource(Res.string.how_to_play), onBack, Modifier.testTag("ecran-aide"), maxWidth = Dimens.cardMaxWidth) {
        val shape = RoundedCornerShape(Dimens.cardRadius)
        Column(
            Modifier
                .padding(top = Spacing.l)
                .fillMaxWidth()
                .background(LumenColors.Card, shape)
                .border(Dimens.border, LumenColors.Line, shape)
                .padding(start = Spacing.xl, end = Spacing.xl, top = Spacing.m, bottom = Spacing.l),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            PIECES.forEachIndexed { k, p -> PieceRow(p, divider = k > 0) }
            TextRow(stringResource(Res.string.help_drag))
            TextRow(stringResource(Res.string.help_tap))
            TextRow(stringResource(Res.string.help_marks))
            TextRow(stringResource(Res.string.help_rewards))
            TextRow(stringResource(Res.string.help_save))
            PillButton(stringResource(Res.string.help_ok), onBack, Modifier.padding(top = Spacing.l), main = true)
        }
    }
}

@Composable
private fun PieceRow(
    p: HelpPiece,
    divider: Boolean,
) {
    val name = stringResource(p.name)
    val text = stringResource(p.text)
    if (divider) RowDivider()
    Row(
        Modifier.fillMaxWidth().padding(vertical = Spacing.s).clearAndSetSemantics { contentDescription = "$name — $text" },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.l),
    ) {
        Canvas(Modifier.size(Dimens.helpIcon)) {
            val s = size.minDimension
            drawPiece(
                PieceLook(p.kind, p.c, angleFor(p.kind, 0)),
                size.width / 2,
                size.height / 2,
                s * ICON_FILL,
                PieceOpts(lit = 1f, noGlow = true, marks = true),
                u = density,
            )
        }
        Text(
            buildAnnotatedString {
                withStyle(SpanStyle(color = LumenColors.Ink, fontWeight = FontWeight.Medium)) { append(name) }
                append(" — ")
                append(text)
            },
            style = LumenTheme.type.bodyDim,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun TextRow(text: String) {
    RowDivider()
    Text(text, style = LumenTheme.type.bodyDim, modifier = Modifier.fillMaxWidth().padding(vertical = Spacing.s))
}

@Composable
private fun RowDivider() {
    HorizontalDivider(thickness = Dimens.border, color = LumenColors.GlassLight)
}

/** 46 px de pièce dans une icône de 52 (comme le jeu web). */
private const val ICON_FILL = 46f / 52f

@Preview
@Composable
private fun HelpPreview() {
    LumenTheme { HelpScreen {} }
}
