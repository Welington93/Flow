package com.welington.flow.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.welington.flow.ui.theme.FlowTheme as ThemeFlowTheme
import com.welington.flow.ui.theme.Gold
import com.welington.flow.ui.theme.Leaf
import com.welington.flow.ui.theme.Marcellus

/**
 * Re-exporta o tema do Flow no pacote `com.welington.flow.ui`, que é o
 * pacote que o MainActivity importa (`com.welington.flow.ui.FlowTheme`).
 * O tema em si vive em `ui.theme.ThemeKt`.
 */
@Composable
fun FlowTheme(darkTheme: Boolean = false, content: @Composable () -> Unit) {
    ThemeFlowTheme(darkTheme, content)
}

/** Título de seção pequeno, em caixa alta, cor dourada, face Marcellus. */
@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelLarge,
        fontFamily = Marcellus,
        fontWeight = FontWeight.Normal,
        letterSpacing = 0.14.em,
        color = Gold,
        modifier = modifier.padding(bottom = 8.dp)
    )
}

/** Barra de atributo (HP, Mana, XP): rótulo + valor + barra colorida. */
@Composable
fun StatBar(
    label: String,
    value: Int,
    max: Int,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "$value / $max",
                style = MaterialTheme.typography.bodyMedium
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = if (max > 0) value.toFloat() / max.toFloat() else 0f,
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp),
            color = color,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )
    }
}

/**
 * Cartão padrão do Flow: superfície clara dentro da moldura dupla
 * dourada do Genshin — borda dourada por fora, linha dourada pálida
 * por dentro (theme.css: `.panel` / `.realm-card`).
 */
@Composable
fun FlowCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(8.dp, RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
            .padding(3.dp)
            .border(
                1.dp,
                MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
                RoundedCornerShape(14.dp)
            )
    ) {
        Column(modifier = Modifier.padding(13.dp)) {
            content()
        }
    }
}

/** Selo pequeno de status (ex.: Ativa, Concluída). */
@Composable
fun StatusChip(text: String, color: Color = Leaf, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.15f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = color,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

/** Linha "rótulo — valor" usada em fichas e resumos. */
@Composable
fun LabeledValue(label: String, value: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium)
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold
        )
    }
}

/** Timer com números tabulares (theme.css: `.font-timer`). */
@Composable
fun TimerText(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = TextStyle(
            fontFamily = MaterialTheme.typography.bodyLarge.fontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = MaterialTheme.typography.bodyLarge.fontSize,
            fontFeatureSettings = "tnum"
        ),
        modifier = modifier
    )
}

/** Cartão de missão concluída/cancelada: pálido e dessaturado. */
fun Modifier.fadedDone(done: Boolean): Modifier =
    if (done) this.alpha(0.55f) else this
