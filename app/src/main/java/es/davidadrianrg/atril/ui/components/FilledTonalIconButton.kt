package es.davidadrianrg.atril.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import es.davidadrianrg.atril.ui.focus.atrilFocusVisual

/**
 * Medidas del badge numérico de [FilledTonalIconButton].
 *
 * [height] fija el alto mínimo (y por tanto el ancho mínimo, para que un solo
 * dígito siga siendo un círculo) y [horizontalPadding] da aire a los lados
 * para que 1–4 cifras quepan sin recortarse: la píldora crece en horizontal.
 */
internal data class BadgeMetrics(
    val height: Dp,
    val horizontalPadding: Dp,
)

/** Calcula las medidas del badge a partir del tamaño del botón. */
internal fun badgeMetrics(buttonSize: Dp): BadgeMetrics {
    val height = (buttonSize * 0.45f).coerceAtLeast(16.dp)
    val horizontalPadding = (buttonSize * 0.10f).coerceAtLeast(4.dp)
    return BadgeMetrics(height = height, horizontalPadding = horizontalPadding)
}

/**
 * Botón circular con contenido centrado y contador opcional.
 * Pensado para toolbars compactas en portátiles: tamaño explícito (46dp en
 * ventanas compactas) y badge numérico en la esquina superior.
 */
@Composable
fun FilledTonalIconButton(
    onClick: () -> Unit,
    size: Dp = 48.dp,
    badge: String? = null,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(modifier = modifier.size(size)) {
        Box(
            modifier = Modifier
                .size(size)
                .background(MaterialTheme.colorScheme.secondaryContainer, CircleShape)
                .atrilFocusVisual(shape = CircleShape, scale = 1.10f)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            content()
        }
        if (badge != null) {
            val metrics = badgeMetrics(size)
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .heightIn(min = metrics.height)
                    .widthIn(min = metrics.height)
                    // Pill: el radio sigue siendo 50 % del lado corto, pero el
                    // ancho crece con el texto en vez de recortarlo.
                    .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(50))
                    .padding(horizontal = metrics.horizontalPadding),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimary,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}
