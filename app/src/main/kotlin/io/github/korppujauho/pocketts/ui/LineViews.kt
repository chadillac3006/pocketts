package io.github.korppujauho.pocketts.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.korppujauho.pocketts.R
import io.github.korppujauho.pocketts.Session
import io.github.korppujauho.pocketts.proto.ConnectionInfo
import java.util.Locale

/** The line to the server beside its name: "24 ms", with the loss when there is any; green, amber or red. */
@Composable
internal fun LineText(line: State<Session.Line>) {
    val l = line.value
    val ping = l.pingMs
    val text = when {
        ping != null && l.lossPercent > 0 -> ltr("$ping ms") + " · " + stringResource(R.string.line_loss) + " " + ltr("${l.lossPercent} %")
        ping != null -> ltr("$ping ms")
        l.lossPercent > 0 -> stringResource(R.string.line_no_answer)
        else -> return
    }
    Text(text, color = lineColor(l), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, modifier = Modifier.padding(start = 8.dp))
}

internal enum class LineGrade { GOOD, FAIR, POOR }

internal fun lineGrade(l: Session.Line): LineGrade {
    val ping = l.pingMs ?: return LineGrade.POOR
    return when {
        l.lossPercent >= 10 || ping >= 300 -> LineGrade.POOR
        l.lossPercent > 0 || ping >= 120 -> LineGrade.FAIR
        else -> LineGrade.GOOD
    }
}

@Composable
private fun lineColor(l: Session.Line): Color = when (lineGrade(l)) {
    LineGrade.GOOD -> Ts.shareText
    LineGrade.FAIR -> Ts.amber
    LineGrade.POOR -> Ts.redText
}

/** Someone's connection, as their app reports it: asked for when their window opens, and again with the button. */
@Composable
internal fun LineCard(info: ConnectionInfo?, onAsk: () -> Unit) {
    LaunchedEffect(Unit) { onAsk() }
    PopCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.line_title), color = Ts.text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, modifier = Modifier.weight(1f))
            IconButton(onClick = onAsk, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Rounded.Refresh, contentDescription = stringResource(R.string.line_refresh), tint = Ts.accent, modifier = Modifier.size(20.dp))
            }
        }
        val rows = info?.let { lineRows(it) }
        if (rows.isNullOrEmpty()) Text(stringResource(if (rows == null) R.string.channel_info_loading else R.string.line_nothing), color = Ts.muted, fontSize = 13.sp)
        else for ((label, value) in rows) Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(stringResource(label), color = Ts.muted, fontSize = 13.sp)
            Text(ltr(value), color = Ts.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

/** The card's lines: a label and its value, for what was told. */
internal fun lineRows(i: ConnectionInfo): List<Pair<Int, String>> = listOfNotNull(
    i.pingMs?.let { R.string.line_ping to "${Math.round(it)} ms" },
    i.lossPercent?.let { R.string.line_loss to String.format(Locale.ROOT, "%.1f %%", it) },
    i.connectedSeconds?.let { R.string.line_connected to spanText(it) },
    i.sentPerSecond?.let { R.string.line_sending to sizeText(it) + "/s" },
    i.receivedPerSecond?.let { R.string.line_receiving to sizeText(it) + "/s" },
    i.bytesSent?.let { R.string.line_sent to sizeText(it) },
    i.bytesReceived?.let { R.string.line_received to sizeText(it) },
)

private fun spanText(s: Long) = when {
    s >= 3600 -> "${s / 3600} h ${s % 3600 / 60} min"
    s >= 60 -> "${s / 60} min ${s % 60} s"
    else -> "$s s"
}

private fun sizeText(bytes: Long) = when {
    bytes >= 1_000_000 -> String.format(Locale.ROOT, "%.1f MB", bytes / 1e6)
    bytes >= 1000 -> String.format(Locale.ROOT, "%.1f kB", bytes / 1e3)
    else -> "$bytes B"
}
