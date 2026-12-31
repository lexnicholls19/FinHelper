package com.lexnicholls.finhelper.util

import com.lexnicholls.finhelper.CategoryItem

val DEFAULT_ACCOUNTS = listOf(
    "Nequi",
    "Bancolombia",
    "Nu",
    "Lulo",
    "Daviplata",
    "Efectivo",
    "Tarjeta de Crédito"
)

val EXPENSE_CATEGORIES = listOf(
    "Mercado",
    "Restaurantes y Domicilios",
    "Hogar y Servicios",
    "Obligaciones",
    "Suscripciones",
    "Ahorros",
    "Transporte y Moto/Carro",
    "Mascotas",
    "Salud",
    "Ocio y Salidas",
    "Compras y Tech",
    "Otros"
)

val INCOME_CATEGORIES = listOf(
    "Nómina",
    "Freelance",
    "Rendimientos",
    "Otros"
)

val FIXED_CATEGORIES = listOf(
    "Hogar y Servicios",
    "Obligaciones",
    "Suscripciones",
    "Ahorros"
)

val MONTH_NAMES = listOf(
    "Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio",
    "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre"
)

val MONTH_SHORT_NAMES = listOf(
    "Ene", "Feb", "Mar", "Abr", "May", "Jun",
    "Jul", "Ago", "Sep", "Oct", "Nov", "Dic"
)

data class Tuple5<A, B, C, D, E>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D,
    val fifth: E
)

fun parseAmount(input: String): Double {
    val sanitized = input.replace("$", "").replace(" ", "").trim()
    if (sanitized.isBlank()) return 0.0
    val cleaned = sanitized.replace(".", "").replace(",", ".")
    return cleaned.toDoubleOrNull() ?: 0.0
}

fun Double.formatCop(): String {
    val isNegative = this < 0
    val absVal = if (isNegative) -this else this
    val rounded = (absVal + 0.5).toLong()
    val str = rounded.toString()

    val sb = StringBuilder()
    var count = 0
    for (i in str.length - 1 downTo 0) {
        if (count > 0 && count % 3 == 0) {
            sb.append('.')
        }
        sb.append(str[i])
        count++
    }
    val formattedDigits = sb.reverse().toString()
    val prefix = if (isNegative) "-$" else "$"
    return "$prefix$formattedDigits"
}

fun Long.formatCop(): String = this.toDouble().formatCop()

fun getCategoriesForType(type: String, categoryItems: List<CategoryItem> = emptyList()): List<String> {
    val filtered = categoryItems
        .filter { it.type.equals(type, ignoreCase = true) }
        .map { it.name.trim() }
        .filter { it.isNotBlank() }
        .distinctBy { it.lowercase() }
    if (filtered.isNotEmpty()) return filtered

    return when (type) {
        "INCOME" -> INCOME_CATEGORIES.map { it.trim() }.filter { it.isNotBlank() }.distinctBy { it.lowercase() }
        "TRANSFER" -> listOf("Transferencia", "Otros")
        else -> EXPENSE_CATEGORIES.map { it.trim() }.filter { it.isNotBlank() }.distinctBy { it.lowercase() }
    }
}

fun getPersonName(
    email: String?,
    currentUserEmail: String? = null,
    customDisplayName: String = ""
): String {
    if (email.isNullOrBlank()) return "Desconocido"

    val lowerEmail = email.lowercase().trim()
    val lowerCurrent = currentUserEmail?.lowercase()?.trim()

    if (!lowerCurrent.isNullOrBlank() && lowerEmail == lowerCurrent && customDisplayName.isNotBlank()) {
        return customDisplayName
    }

    val prefix = email.substringBefore("@")
    return prefix.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
}

fun formatPctOneDec(pct: Double): String {
    val rounded = (pct * 10).toLong()
    val whole = rounded / 10
    val dec = rounded % 10
    return "$whole.$dec"
}

fun Throwable.toCleanErrorMessage(fallback: String = "Error al guardar el movimiento"): String {
    val rawMsg = message?.trim() ?: return fallback
    val firstLine = rawMsg.lineSequence().firstOrNull { it.isNotBlank() }?.trim() ?: fallback
    val cleanLine = when {
        firstLine.contains("Exception:") -> firstLine.substringAfterLast("Exception:").trim()
        firstLine.contains("Error:") -> firstLine.substringAfterLast("Error:").trim()
        else -> firstLine
    }
    val finalMsg = if (cleanLine.isNotBlank()) cleanLine else firstLine
    return finalMsg.take(120)
}
