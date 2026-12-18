package ru.deltadelete.fastikvpn.ui.utils

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import ru.deltadelete.fastikvpn.R
import java.util.Locale
import kotlin.math.ln
import kotlin.math.pow

data class FormattedTraffic(
    val formattedValue: String,
    @StringRes val unitResId: Int
)

@Composable
fun Long.toReadableBytes(useBinaryUnits: Boolean = true): String {
    val formatted = toBytesSmart(useBinaryUnits)
    val unit = stringResource(formatted.unitResId)
    return stringResource(R.string.traffic_size_format, formatted.formattedValue, unit)
}

/** @see formatBytesSmart */
fun Long.toBytesSmart(useBinaryUnits: Boolean = true, locale: Locale = Locale.getDefault()) = formatBytesSmart(this, useBinaryUnits, locale)

/**
 * Вычисляет оптимальную единицу измерения и форматирует число.
 *
 * @param bytes Количество байт.
 * @param useBinaryUnits true — деление на 1024 (стандарт для памяти и многих VPN), false — на 1000 (стандарт СИ / Android Formatter).
 */
fun formatBytesSmart(
    bytes: Long,
    useBinaryUnits: Boolean = true,
    locale: Locale = Locale.getDefault(),
): FormattedTraffic {
    val safeBytes = bytes.coerceAtLeast(0L)
    val unitBase = if (useBinaryUnits) 1024.0 else 1000.0

    val unitResIds = intArrayOf(
        R.string.unit_bytes,
        R.string.unit_kilobytes,
        R.string.unit_megabytes,
        R.string.unit_gigabytes,
        R.string.unit_terabytes
    )

    if (safeBytes < unitBase) {
        return FormattedTraffic(
            formattedValue = safeBytes.toString(),
            unitResId = unitResIds[0]
        )
    }

    // порядок величины (1 -> КБ, 2 -> МБ, 3 -> ГБ, 4 -> ТБ)
    val exp = (ln(safeBytes.toDouble()) / ln(unitBase))
        .toInt()
        .coerceAtMost(unitResIds.lastIndex)

    val value = safeBytes / unitBase.pow(exp)

    // Умная точность: для мелких значений (например, 1.45 ГБ) оставляем 2 знака,
    // для средних (14.5 МБ) - 1 знак, для крупных (450 МБ) - целое число.
    val formattedNumber = when {
        value < 10.0 -> String.format(locale, "%.2f", value)
        value < 100.0 -> String.format(locale, "%.1f", value)
        else -> String.format(locale, "%.0f", value)
    }

    return FormattedTraffic(
        formattedValue = formattedNumber,
        unitResId = unitResIds[exp]
    )
}