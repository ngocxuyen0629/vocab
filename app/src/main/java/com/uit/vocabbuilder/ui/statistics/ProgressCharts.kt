package com.uit.vocabbuilder.ui.statistics

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.uit.vocabbuilder.R
import com.uit.vocabbuilder.domain.model.NewWords
import com.uit.vocabbuilder.domain.model.PeriodAccuracy
import com.uit.vocabbuilder.domain.study.Days
import com.uit.vocabbuilder.ui.common.FilterPill
import com.uit.vocabbuilder.ui.theme.VocabBuilderTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt

/** Một cột: [value] null là không có dữ liệu (không vẽ cột, khác với giá trị 0). */
internal data class Bar(val label: String, val value: Float?, val valueText: String)

/** Trục tung nguyên 0..đỉnh với tối đa 4 khoảng chẵn, để vạch chia không bao giờ là số lẻ từ. */
internal fun countTicks(max: Int): List<Int> {
    var step = 1
    var i = 0
    val factors = intArrayOf(2, 5, 10)
    var base = 1
    while (step * 4 < max) {
        step = base * factors[i]
        if (++i == factors.size) {
            i = 0
            base *= 10
        }
    }
    val steps = ((max + step - 1) / step).coerceAtLeast(1)
    return (0..steps).map { it * step }
}

/** [epochDay] đã là ngày địa phương nên định dạng theo UTC để không lệch ngày lần nữa. */
internal fun dayLabel(epochDay: Long): String =
    SimpleDateFormat("d/M", Locale.ROOT).apply { timeZone = TimeZone.getTimeZone("UTC") }.format(Date(epochDay * Days.DAY_MS))

@Composable
internal fun StreakCard(days: Int) {
    ChartCard(stringResource(R.string.home_streak)) {
        Text(
            if (days > 0) stringResource(R.string.home_streak_days, days) else stringResource(R.string.home_streak_none),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
internal fun NewWordsCard(weeks: List<NewWords>) {
    ChartCard(stringResource(R.string.stats_new_words)) {
        if (weeks.all { it.count == 0 }) {
            EmptyChart(R.string.stats_new_words_empty)
        } else {
            CountChart(
                bars = weeks.map { Bar(dayLabel(it.startDay), it.count.toFloat(), it.count.toString()) },
                axis = stringResource(R.string.stats_axis_week_words),
            )
        }
    }
}

@Composable
internal fun AccuracyCard(byDay: List<PeriodAccuracy>, byWeek: List<PeriodAccuracy>) {
    var weekly by rememberSaveable { mutableStateOf(false) }
    val periods = if (weekly) byWeek else byDay
    ChartCard(stringResource(R.string.stats_accuracy_over_time)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterPill(stringResource(R.string.stats_by_day), count = null, selected = !weekly) { weekly = false }
            FilterPill(stringResource(R.string.stats_by_week), count = null, selected = weekly) { weekly = true }
        }
        if (periods.all { it.total == 0 }) {
            EmptyChart(R.string.stats_accuracy_empty)
        } else {
            BarChart(
                bars = periods.map { p ->
                    val percent = p.ratio?.let { (it * 100).roundToInt() }
                    Bar(dayLabel(p.startDay), percent?.toFloat(), percent?.let { "$it%" }.orEmpty())
                },
                ticks = listOf(0, 50, 100),
                tickText = { "$it%" },
                axis = stringResource(if (weekly) R.string.stats_axis_week_accuracy else R.string.stats_axis_day_accuracy),
            )
        }
    }
}

@Composable
internal fun BoxesCard(wordsByBox: List<Int>) {
    ChartCard(stringResource(R.string.stats_boxes)) {
        if (wordsByBox.all { it == 0 }) {
            EmptyChart(R.string.stats_boxes_empty)
        } else {
            CountChart(
                bars = wordsByBox.mapIndexed { box, count -> Bar(box.toString(), count.toFloat(), count.toString()) },
                axis = stringResource(R.string.stats_axis_boxes),
            )
            Text(stringResource(R.string.stats_boxes_help), style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun ChartCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}

@Composable
private fun EmptyChart(text: Int) = Text(stringResource(text), style = MaterialTheme.typography.bodyMedium)

@Composable
private fun CountChart(bars: List<Bar>, axis: String) =
    BarChart(bars, countTicks(bars.maxOf { it.value ?: 0f }.roundToInt()), { it.toString() }, axis)

/**
 * Biểu đồ cột một dãy số vẽ bằng Canvas: vạch ngang mờ, số trên đầu cột, nhãn trục hoành. [axis] là chú thích
 * trục. TalkBack đọc toàn bộ số liệu qua contentDescription vì Canvas không có nội dung chữ.
 */
@Composable
private fun BarChart(bars: List<Bar>, ticks: List<Int>, tickText: (Int) -> String, axis: String) {
    val measurer = rememberTextMeasurer()
    val style = MaterialTheme.typography.labelSmall
    val barColor = MaterialTheme.colorScheme.primary
    val textColor = MaterialTheme.colorScheme.onSurface
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val noData = stringResource(R.string.stats_no_data)
    val description = axis + ". " + bars.joinToString { "${it.label}: ${it.valueText.ifEmpty { noData }}" }
    // Chữ lớn trong cài đặt máy thì vùng chữ cao lên, nên chiều cao biểu đồ tăng theo.
    val chartHeight = 130.dp + with(LocalDensity.current) { style.lineHeight.toDp() } * 2

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(chartHeight)
                .semantics { contentDescription = description },
        ) {
            val gap = 4.dp.toPx()
            val tickLabels = ticks.map { measurer.measure(tickText(it), style) }
            val textHeight = tickLabels.first().size.height.toFloat()
            val left = tickLabels.maxOf { it.size.width } + gap * 2
            // Chừa chỗ phía trên cho số của cột cao nhất, phía dưới cho nhãn trục hoành.
            val top = textHeight + gap
            val bottom = size.height - textHeight - gap
            val max = ticks.last().toFloat()
            fun y(value: Float) = bottom - (bottom - top) * (value / max)

            ticks.forEachIndexed { index, tick ->
                val lineY = y(tick.toFloat())
                val label = tickLabels[index]
                drawLine(gridColor, Offset(left, lineY), Offset(size.width, lineY), 1.dp.toPx())
                drawText(
                    label,
                    labelColor,
                    Offset(left - gap * 2 - label.size.width, (lineY - label.size.height / 2f)),
                )
            }

            val slot = (size.width - left) / bars.size
            val barWidth = minOf(24.dp.toPx(), slot * 0.6f)
            val labels = bars.map { measurer.measure(it.label, style) }
            // Nhãn không đủ chỗ (màn hẹp, chữ lớn) thì cách quãng, luôn giữ nhãn cuối là khoảng hiện tại.
            var every = 1
            while (labels.maxOf { it.size.width } + gap > slot * every && every < bars.size) every++

            bars.forEachIndexed { index, bar ->
                val center = left + slot * (index + 0.5f)
                if ((bars.lastIndex - index) % every == 0) {
                    val label = labels[index]
                    val x = (center - label.size.width / 2f).coerceAtMost(size.width - label.size.width)
                    drawText(label, labelColor, Offset(x, bottom + gap))
                }
                val value = bar.value ?: return@forEachIndexed
                val barTop = y(value)
                if (value > 0) {
                    val radius = CornerRadius(minOf(4.dp.toPx(), bottom - barTop))
                    val path = Path().apply {
                        addRoundRect(
                            RoundRect(
                                Rect(Offset(center - barWidth / 2, barTop), Size(barWidth, bottom - barTop)),
                                topLeft = radius,
                                topRight = radius,
                            ),
                        )
                    }
                    drawPath(path, barColor)
                }
                val number = measurer.measure(bar.valueText, style)
                if (number.size.width <= slot) {
                    drawText(number, textColor, Offset(center - number.size.width / 2f, barTop - number.size.height))
                }
            }
        }
        Text(axis, style = MaterialTheme.typography.bodySmall, color = labelColor)
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun ChartsPreview() {
    val monday = 20_440L
    VocabBuilderTheme {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            StreakCard(5)
            NewWordsCard(listOf(3, 0, 12, 7, 5, 0, 9, 4).mapIndexed { i, n -> NewWords(monday + i * 7, n) })
            AccuracyCard(listOf(8, 0, 10, 5, 0, 7, 9).mapIndexed { i, n -> PeriodAccuracy(monday + i, n, if (n == 0) 0 else 10) }, emptyList())
            BoxesCard(listOf(12, 8, 5, 3, 0, 1, 2))
        }
    }
}
