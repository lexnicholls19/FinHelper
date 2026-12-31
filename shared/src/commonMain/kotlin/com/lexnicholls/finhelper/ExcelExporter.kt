package com.lexnicholls.finhelper

import com.lexnicholls.finhelper.domain.AccountDetailState
import com.lexnicholls.finhelper.domain.DebtPlanSimulationResult
import com.lexnicholls.finhelper.domain.buildUnifiedObligations
import com.lexnicholls.finhelper.domain.calculateCdtProgressSummary
import com.lexnicholls.finhelper.domain.calculateFinancialSummary
import com.lexnicholls.finhelper.domain.calculateMonthlyEvolution
import com.lexnicholls.finhelper.domain.simulateDebtPayoff

/**
 * Genera un archivo .xlsx profesional de 5 hojas réplica del formato visual clásico
 * de FinHelper, compatible con Kotlin Multiplatform y estricto OOXML.
 */
fun generateMonthlyExcel(
    monthLabel: String,
    transactions: List<Transaction>,
    accountStates: List<AccountDetailState> = emptyList(),
    cdts: List<CdtItem> = emptyList(),
    allTransactions: List<Transaction> = transactions,
    currentYear: Int = 2026,
    currentMonth: Int = 3,
    user1Email: String = "user1@example.com",
    user2Email: String = "user2@example.com",
    personalDebts: List<PersonalDebt> = emptyList(),
    scheduledPayments: List<ScheduledPayment> = emptyList(),
    debtSimulationResult: DebtPlanSimulationResult? = null
): ByteArray {
    val sharedStrings = SharedStringsTable()

    val effectiveDebtResult = debtSimulationResult ?: run {
        val uObligations = buildUnifiedObligations(accountStates, personalDebts, scheduledPayments)
        simulateDebtPayoff(uObligations, 1_000_000L)
    }

    val sheet1Xml = buildResumenSheetXml(monthLabel, transactions, accountStates, cdts, allTransactions, currentYear, currentMonth, sharedStrings)
    val sheet2Xml = buildMovimientosSheetXml(transactions, sharedStrings)
    val sheet3Xml = buildCuentasSheetXml(accountStates, sharedStrings)
    val sheet4Xml = buildCdtsSheetXml(cdts, sharedStrings)
    val sheet5Xml = buildDebtPlanSheetXml(effectiveDebtResult, sharedStrings)

    val sharedStringsXml = sharedStrings.toXml()
    val workbookXml = buildWorkbookXml()
    val stylesXml = buildStylesXml()
    val contentTypesXml = buildContentTypesXml()
    val relsXml = buildRelsXml()
    val workbookRelsXml = buildWorkbookRelsXml()

    val entries = mapOf(
        "[Content_Types].xml" to contentTypesXml.toByteArray(Charsets.UTF_8),
        "_rels/.rels" to relsXml.toByteArray(Charsets.UTF_8),
        "xl/workbook.xml" to workbookXml.toByteArray(Charsets.UTF_8),
        "xl/_rels/workbook.xml.rels" to workbookRelsXml.toByteArray(Charsets.UTF_8),
        "xl/styles.xml" to stylesXml.toByteArray(Charsets.UTF_8),
        "xl/sharedStrings.xml" to sharedStringsXml.toByteArray(Charsets.UTF_8),
        "xl/worksheets/sheet1.xml" to sheet1Xml.toByteArray(Charsets.UTF_8),
        "xl/worksheets/sheet2.xml" to sheet2Xml.toByteArray(Charsets.UTF_8),
        "xl/worksheets/sheet3.xml" to sheet3Xml.toByteArray(Charsets.UTF_8),
        "xl/worksheets/sheet4.xml" to sheet4Xml.toByteArray(Charsets.UTF_8),
        "xl/worksheets/sheet5.xml" to sheet5Xml.toByteArray(Charsets.UTF_8)
    )

    return zipBytes(entries)
}

private class SharedStringsTable {
    private val stringList = mutableListOf<String>()
    private val stringMap = mutableMapOf<String, Int>()
    var totalCount = 0
        private set

    fun getOrInsert(text: String): Int {
        totalCount++
        return stringMap.getOrPut(text) {
            val idx = stringList.size
            stringList.add(text)
            idx
        }
    }

    val uniqueCount: Int
        get() = stringList.size

    fun toXml(): String {
        val sb = StringBuilder()
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n")
        sb.append("<sst xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" count=\"$totalCount\" uniqueCount=\"$uniqueCount\">\n")
        for (str in stringList) {
            sb.append("  <si><t xml:space=\"preserve\">${str.xmlEscape()}</t></si>\n")
        }
        sb.append("</sst>\n")
        return sb.toString()
    }
}

private class CellSpec(
    val value: String? = null,
    val text: String? = null,
    val formula: String? = null,
    val styleIndex: Int = 0
)

private class WorkSheetGrid(
    val columnWidths: Map<Int, Double> = emptyMap(),
    val freezeHeader: Boolean = true,
    val autoFilterRange: String? = null,
    val isFirstSheet: Boolean = false
) {
    val rows = mutableMapOf<Int, MutableMap<Int, CellSpec>>()
    val merges = mutableListOf<String>()

    fun setCell(row: Int, col: Int, cell: CellSpec) {
        rows.getOrPut(row) { mutableMapOf() }[col] = cell
    }

    fun merge(ref: String) {
        merges.add(ref)
    }

    fun toXml(sharedStrings: SharedStringsTable): String {
        val maxRow = rows.keys.maxOrNull() ?: 1
        val maxCol = rows.values.flatMap { it.keys }.maxOrNull() ?: 1
        val lastColLetter = colLetter(maxCol)

        val maxDimRow = maxOf(maxRow, 1)
        val sb = StringBuilder()
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n")
        sb.append("<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\">\n")

        sb.append("  <dimension ref=\"A1:${lastColLetter}${maxDimRow}\"/>\n")

        sb.append("  <sheetViews>\n")
        if (isFirstSheet) {
            sb.append("    <sheetView tabSelected=\"1\" workbookViewId=\"0\" showGridLines=\"1\">\n")
        } else {
            sb.append("    <sheetView workbookViewId=\"0\" showGridLines=\"1\">\n")
        }
        if (freezeHeader) {
            sb.append("      <pane ySplit=\"1\" topLeftCell=\"A2\" activePane=\"bottomLeft\" state=\"frozen\"/>\n")
            sb.append("      <selection pane=\"bottomLeft\" activeCell=\"A2\" sqref=\"A2\"/>\n")
        }
        sb.append("    </sheetView>\n")
        sb.append("  </sheetViews>\n")

        if (columnWidths.isNotEmpty()) {
            sb.append("  <cols>\n")
            for ((colIdx, width) in columnWidths.entries.sortedBy { it.key }) {
                sb.append("    <col min=\"$colIdx\" max=\"$colIdx\" width=\"$width\" customWidth=\"1\"/>\n")
            }
            sb.append("  </cols>\n")
        }

        sb.append("  <sheetData>\n")

        for (r in rows.keys.sorted()) {
            sb.append("    <row r=\"$r\">\n")
            val colMap = rows[r]!!
            for (c in colMap.keys.sorted()) {
                val cellRef = "${colLetter(c)}$r"
                val spec = colMap[c]!!
                if (spec.formula != null) {
                    val cachedVal = spec.value ?: "0"
                    sb.append("      <c r=\"$cellRef\" s=\"${spec.styleIndex}\"><f>${spec.formula.xmlEscape()}</f><v>$cachedVal</v></c>\n")
                } else if (spec.text != null) {
                    val strIdx = sharedStrings.getOrInsert(spec.text)
                    sb.append("      <c r=\"$cellRef\" t=\"s\" s=\"${spec.styleIndex}\"><v>$strIdx</v></c>\n")
                } else if (spec.value != null) {
                    sb.append("      <c r=\"$cellRef\" s=\"${spec.styleIndex}\"><v>${spec.value}</v></c>\n")
                } else {
                    sb.append("      <c r=\"$cellRef\" s=\"${spec.styleIndex}\"/>\n")
                }
            }
            sb.append("    </row>\n")
        }

        sb.append("  </sheetData>\n")

        if (autoFilterRange != null) {
            sb.append("  <autoFilter ref=\"$autoFilterRange\"/>\n")
        }

        if (merges.isNotEmpty()) {
            sb.append("  <mergeCells count=\"${merges.size}\">\n")
            for (m in merges) {
                sb.append("    <mergeCell ref=\"$m\"/>\n")
            }
            sb.append("  </mergeCells>\n")
        }

        sb.append("</worksheet>\n")
        return sb.toString()
    }
}

private fun colLetter(colNum: Int): String {
    var c = colNum
    val sb = StringBuilder()
    while (c > 0) {
        val rem = (c - 1) % 26
        sb.append(('A'.code + rem).toChar())
        c = (c - 1) / 26
    }
    return sb.reverse().toString()
}

// -----------------------------------------------------------------------------
// HELPER SUB-BLOQUES DE GASTOS
// -----------------------------------------------------------------------------
private enum class SubBlock {
    HOGAR, SALUD, DIA_A_DIA, OBLIGACIONES, AHORROS, SUSCRIPCIONES, TRANSPORTE
}

private fun classifyExpense(tx: Transaction): SubBlock {
    val text = "${tx.category} ${tx.description}".lowercase()

    return when {
        // 1. Evaluamos TRANSPORTE primero para asegurar prioridad en combustible/vehículos
        text.containsAny("transp", "moto", "carro", "gasolina", "peaje", "parqueadero", "seguro", "mantenimiento", "vehíc", "vehic", "uber", "didi", "cabify", "taxis", "mío", "mio") -> SubBlock.TRANSPORTE

        // 2. Hogar (evitando coincidencia con "gasolina" usando palabra completa gas)
        text.containsAny("hogar", "arriendo", "renta", "servicio", "internet", "mueble", "administración", "administracion", "luz", "agua") || text.containsRegex("""\bgas\b""") -> SubBlock.HOGAR

        // 3. Salud
        text.containsAny("salud", "medicina", "médico", "medico", "veterinari", "farmacia", "droguería", "drogueria", "hospital", "cita") -> SubBlock.SALUD

        // 4. Obligaciones
        text.containsAny("obligaci", "crédito", "credito", "tarjeta", "deuda", "cuota", "icetex", "banco", "préstamo", "prestamo") -> SubBlock.OBLIGACIONES

        // 5. Ahorros
        text.containsAny("ahorro", "bolsillo", "fiducia", "inversí", "inversion", "educaci", "cdt") -> SubBlock.AHORROS

        // 6. Suscripciones
        text.containsAny("suscrip", "google", "youtube", "claro", "streaming", "plan", "netflix", "spotify", "icloud", "disney", "prime", "hbo", "apple") -> SubBlock.SUSCRIPCIONES

        // 7. Fallback: Día a Día
        else -> SubBlock.DIA_A_DIA
    }
}

private fun String.containsAny(vararg keywords: String): Boolean {
    return keywords.any { this.contains(it) }
}

private fun String.containsRegex(pattern: String): Boolean {
    return Regex(pattern).containsMatchIn(this)
}

private data class SubBlockItem(val name: String, val amount: Double)

private fun getItemsForBlock(txs: List<Transaction>): List<SubBlockItem> {
    if (txs.isEmpty()) return listOf(SubBlockItem("Sin movimientos", 0.0))
    return txs.groupBy { it.description.ifBlank { it.category } }
        .map { (desc, items) -> SubBlockItem(desc, items.sumOf { it.amount }) }
        .sortedByDescending { it.amount }
}

private fun renderSubBlock(
    grid: WorkSheetGrid,
    colDesc: Int,
    colAmt: Int,
    title: String,
    items: List<SubBlockItem>,
    startRow: Int
): Int {
    val colAmtLetter = colLetter(colAmt)

    // Header sub-bloque
    grid.setCell(startRow, colDesc, CellSpec(text = title, styleIndex = 5))
    grid.setCell(startRow, colAmt, CellSpec(text = "MONTO", styleIndex = 5))

    val dataStart = startRow + 1
    var r = dataStart
    for (item in items) {
        grid.setCell(r, colDesc, CellSpec(text = item.name, styleIndex = 1))
        grid.setCell(r, colAmt, CellSpec(value = item.amount.toString(), styleIndex = 6))
        r++
    }
    val dataEnd = r - 1
    val totalRow = r

    grid.setCell(totalRow, colDesc, CellSpec(text = "Total $title", styleIndex = 8))
    grid.setCell(totalRow, colAmt, CellSpec(
        formula = "SUM($colAmtLetter$dataStart:$colAmtLetter$dataEnd)",
        value = items.sumOf { it.amount }.toString(),
        styleIndex = 9
    ))

    return totalRow
}

// -----------------------------------------------------------------------------
// HOJA 1: RESUMEN (LAYOUT TABLERO DE 3 COLUMNAS)
// -----------------------------------------------------------------------------
private fun buildResumenSheetXml(
    monthLabel: String,
    transactions: List<Transaction>,
    accountStates: List<AccountDetailState>,
    cdts: List<CdtItem>,
    allTransactions: List<Transaction>,
    currentYear: Int,
    currentMonth: Int,
    sharedStrings: SharedStringsTable
): String {
    // Columnas A..H (C y F como separadores angostos width=4)
    val widths = mapOf(1 to 30.0, 2 to 16.0, 3 to 4.0, 4 to 24.0, 5 to 16.0, 6 to 4.0, 7 to 24.0, 8 to 16.0)
    val grid = WorkSheetGrid(columnWidths = widths, freezeHeader = false, isFirstSheet = true)

    val financialSummary = calculateFinancialSummary(accountStates, cdts, transactions)

    // Fila 1 (A1:H1): Franja superior decorativa FF4400FF
    for (col in 1..8) grid.setCell(1, col, CellSpec(styleIndex = 2))
    grid.merge("A1:H1")

    // Fila 2 (A2:H2): Banner Presupuesto mensual — [Mes Año] en FFB4A7D6
    val bannerText = "Presupuesto mensual — $monthLabel"
    grid.setCell(2, 1, CellSpec(text = bannerText, styleIndex = 3))
    for (col in 2..8) grid.setCell(2, col, CellSpec(styleIndex = 3))
    grid.merge("A2:H2")

    // Bloque Izquierdo (A4:B...): INGRESOS
    val incomeTxs = transactions.filter { it.type == "INCOME" }
    val incomeItems = if (incomeTxs.isEmpty()) listOf(SubBlockItem("Sin ingresos registrados", 0.0))
                      else incomeTxs.groupBy { it.description.ifBlank { it.category } }
                          .map { (desc, list) -> SubBlockItem(desc, list.sumOf { it.amount }) }
                          .sortedByDescending { it.amount }

    grid.setCell(4, 1, CellSpec(text = "INGRESOS", styleIndex = 4))
    grid.setCell(4, 2, CellSpec(text = "MONTO", styleIndex = 4))

    var incRow = 5
    val incDataStart = incRow
    for (item in incomeItems) {
        grid.setCell(incRow, 1, CellSpec(text = item.name, styleIndex = 1))
        grid.setCell(incRow, 2, CellSpec(value = item.amount.toString(), styleIndex = 6))
        incRow++
    }
    val incDataEnd = incRow - 1
    val totalIngresosRow = incRow

    grid.setCell(totalIngresosRow, 1, CellSpec(text = "Total INGRESOS", styleIndex = 4))
    grid.setCell(totalIngresosRow, 2, CellSpec(formula = "SUM(B$incDataStart:B$incDataEnd)", value = financialSummary.monthlyIncome.toString(), styleIndex = 7))

    // Bloque Derecho (G4:H9): PATRIMONIO
    grid.setCell(4, 7, CellSpec(text = "PATRIMONIO", styleIndex = 4))
    grid.setCell(4, 8, CellSpec(text = "MONTO", styleIndex = 4))

    grid.setCell(5, 7, CellSpec(text = "Saldo Líquido", styleIndex = 1))
    grid.setCell(5, 8, CellSpec(value = financialSummary.liquidBalance.toString(), styleIndex = 6))

    grid.setCell(6, 7, CellSpec(text = "Bolsillos", styleIndex = 1))
    grid.setCell(6, 8, CellSpec(value = financialSummary.totalPockets.toString(), styleIndex = 6))

    grid.setCell(7, 7, CellSpec(text = "CDTs", styleIndex = 1))
    grid.setCell(7, 8, CellSpec(value = financialSummary.totalCdtsInvested.toString(), styleIndex = 6))

    grid.setCell(8, 7, CellSpec(text = "Crédito Utilizado", styleIndex = 1))
    grid.setCell(8, 8, CellSpec(value = financialSummary.totalUsedCredit.toString(), styleIndex = 6))

    grid.setCell(9, 7, CellSpec(text = "PATRIMONIO NETO", styleIndex = 4))
    grid.setCell(9, 8, CellSpec(formula = "SUM(H5:H7)-H8", value = financialSummary.totalNetWorth.toString(), styleIndex = 7))

    // Bloque Central (D4:E7): RESUMEN PRESUPUESTO MENSUAL
    grid.setCell(4, 4, CellSpec(text = "RESUMEN PRESUPUESTO MENSUAL", styleIndex = 4))
    grid.setCell(4, 5, CellSpec(styleIndex = 4))
    grid.merge("D4:E4")

    grid.setCell(5, 4, CellSpec(text = "Ingresos Totales", styleIndex = 11))
    grid.setCell(5, 5, CellSpec(formula = "B$totalIngresosRow", value = financialSummary.monthlyIncome.toString(), styleIndex = 12))

    // Clasificación de Gastos para los 7 Sub-bloques
    val expenseTxs = transactions.filter { it.type == "EXPENSE" }
    val groupedExpenses = expenseTxs.groupBy { classifyExpense(it) }

    val hogarItems = getItemsForBlock(groupedExpenses[SubBlock.HOGAR] ?: emptyList())
    val saludItems = getItemsForBlock(groupedExpenses[SubBlock.SALUD] ?: emptyList())
    val diaItems = getItemsForBlock(groupedExpenses[SubBlock.DIA_A_DIA] ?: emptyList())

    val obligItems = getItemsForBlock(groupedExpenses[SubBlock.OBLIGACIONES] ?: emptyList())
    val ahorrosItems = getItemsForBlock(groupedExpenses[SubBlock.AHORROS] ?: emptyList())

    val suscItems = getItemsForBlock(groupedExpenses[SubBlock.SUSCRIPCIONES] ?: emptyList())
    val transpItems = getItemsForBlock(groupedExpenses[SubBlock.TRANSPORTE] ?: emptyList())

    val topEndRow = maxOf(totalIngresosRow, 9)
    val startGridRow = topEndRow + 2

    // 1. Columna Izquierda (Cols A-B): Hogar -> Salud -> Día a Día
    var rLeft = startGridRow
    val hogarTotalRow = renderSubBlock(grid, 1, 2, "GASTOS DE HOGAR", hogarItems, rLeft)
    rLeft = hogarTotalRow + 2
    val saludTotalRow = renderSubBlock(grid, 1, 2, "SALUD", saludItems, rLeft)
    rLeft = saludTotalRow + 2
    val diaTotalRow = renderSubBlock(grid, 1, 2, "DIA A DIA", diaItems, rLeft)
    rLeft = diaTotalRow

    // 2. Columna Central (Cols D-E): Obligaciones -> Ahorros
    var rCenter = startGridRow
    val obligTotalRow = renderSubBlock(grid, 4, 5, "OBLIGACIONES", obligItems, rCenter)
    rCenter = obligTotalRow + 2
    val ahorrosTotalRow = renderSubBlock(grid, 4, 5, "AHORROS", ahorrosItems, rCenter)
    rCenter = ahorrosTotalRow

    // 3. Columna Derecha (Cols G-H): Suscripciones -> Transporte
    var rRight = startGridRow
    val suscTotalRow = renderSubBlock(grid, 7, 8, "SUSCRIPCIONES", suscItems, rRight)
    rRight = suscTotalRow + 2
    val transpTotalRow = renderSubBlock(grid, 7, 8, "TRANSPORTE", transpItems, rRight)
    rRight = transpTotalRow

    // Vincular Gastos Totales y NETO en el Cuadro de Resumen (D6 y D7)
    val gastosFormula = "B$hogarTotalRow+B$saludTotalRow+B$diaTotalRow+E$obligTotalRow+E$ahorrosTotalRow+H$suscTotalRow+H$transpTotalRow"
    grid.setCell(6, 4, CellSpec(text = "Gastos Totales", styleIndex = 11))
    grid.setCell(6, 5, CellSpec(formula = gastosFormula, value = financialSummary.monthlyExpenses.toString(), styleIndex = 12))

    grid.setCell(7, 4, CellSpec(text = "NETO", styleIndex = 11))
    grid.setCell(7, 5, CellSpec(formula = "E5-E6", value = financialSummary.monthlyNetFlow.toString(), styleIndex = 12))

    // Tabla de Evolución (6 Meses): Ubicada debajo del bloque más largo abarcando A:E con C y D combinados para GASTOS
    val maxGridRow = maxOf(rLeft, rCenter, rRight)
    val evStartRow = maxGridRow + 3
    val evolutionList = calculateMonthlyEvolution(allTransactions, currentYear, currentMonth, 6)

    grid.setCell(evStartRow, 1, CellSpec(text = "EVOLUCIÓN MENSUAL (6 MESES)", styleIndex = 5))
    grid.setCell(evStartRow, 2, CellSpec(text = "INGRESOS", styleIndex = 5))
    grid.setCell(evStartRow, 3, CellSpec(text = "GASTOS", styleIndex = 5))
    grid.setCell(evStartRow, 4, CellSpec(styleIndex = 5))
    grid.merge("C$evStartRow:D$evStartRow")
    grid.setCell(evStartRow, 5, CellSpec(text = "BALANCE NETO", styleIndex = 5))

    val evDataStart = evStartRow + 1
    var evRow = evDataStart
    for (item in evolutionList) {
        val netVal = item.income - item.expense
        grid.setCell(evRow, 1, CellSpec(text = item.label, styleIndex = 1))
        grid.setCell(evRow, 2, CellSpec(value = item.income.toString(), styleIndex = 13))
        grid.setCell(evRow, 3, CellSpec(value = item.expense.toString(), styleIndex = 13))
        grid.setCell(evRow, 4, CellSpec(styleIndex = 13))
        grid.merge("C$evRow:D$evRow")
        grid.setCell(evRow, 5, CellSpec(formula = "B$evRow-C$evRow", value = netVal.toString(), styleIndex = 13))
        evRow++
    }
    val evDataEnd = evRow - 1
    val evTotalRow = evRow

    grid.setCell(evTotalRow, 1, CellSpec(text = "Total 6 Meses", styleIndex = 8))
    grid.setCell(evTotalRow, 2, CellSpec(formula = "SUM(B$evDataStart:B$evDataEnd)", value = evolutionList.sumOf { it.income }.toString(), styleIndex = 9))
    grid.setCell(evTotalRow, 3, CellSpec(formula = "SUM(C$evDataStart:C$evDataEnd)", value = evolutionList.sumOf { it.expense }.toString(), styleIndex = 9))
    grid.setCell(evTotalRow, 4, CellSpec(styleIndex = 9))
    grid.merge("C$evTotalRow:D$evTotalRow")
    grid.setCell(evTotalRow, 5, CellSpec(formula = "B$evTotalRow-C$evTotalRow", value = (evolutionList.sumOf { it.income } - evolutionList.sumOf { it.expense }).toString(), styleIndex = 9))

    return grid.toXml(sharedStrings)
}

// -----------------------------------------------------------------------------
// HOJA 2: MOVIMIENTOS
// -----------------------------------------------------------------------------
private fun buildMovimientosSheetXml(
    transactions: List<Transaction>,
    sharedStrings: SharedStringsTable
): String {
    val widths = mapOf(1 to 14.0, 2 to 14.0, 3 to 22.0, 4 to 20.0, 5 to 34.0, 6 to 18.0)
    val lastDataRow = maxOf(2, transactions.size + 1)
    val grid = WorkSheetGrid(
        columnWidths = widths,
        freezeHeader = true,
        autoFilterRange = "A1:F$lastDataRow",
        isFirstSheet = false
    )

    grid.setCell(1, 1, CellSpec(text = "Fecha", styleIndex = 5))
    grid.setCell(1, 2, CellSpec(text = "Tipo", styleIndex = 5))
    grid.setCell(1, 3, CellSpec(text = "Categoría", styleIndex = 5))
    grid.setCell(1, 4, CellSpec(text = "Cuenta", styleIndex = 5))
    grid.setCell(1, 5, CellSpec(text = "Descripción", styleIndex = 5))
    grid.setCell(1, 6, CellSpec(text = "Monto", styleIndex = 5))

    if (transactions.isEmpty()) {
        grid.setCell(2, 1, CellSpec(text = "-", styleIndex = 1))
        grid.setCell(2, 2, CellSpec(text = "-", styleIndex = 1))
        grid.setCell(2, 3, CellSpec(text = "Sin movimientos", styleIndex = 1))
        grid.setCell(2, 4, CellSpec(text = "-", styleIndex = 1))
        grid.setCell(2, 5, CellSpec(text = "-", styleIndex = 1))
        grid.setCell(2, 6, CellSpec(value = "0", styleIndex = 13))
    } else {
        var r = 2
        for (tx in transactions) {
            grid.setCell(r, 1, CellSpec(text = tx.date, styleIndex = 1))
            grid.setCell(r, 2, CellSpec(text = tx.type, styleIndex = 1))
            grid.setCell(r, 3, CellSpec(text = tx.category, styleIndex = 1))
            grid.setCell(r, 4, CellSpec(text = tx.account, styleIndex = 1))
            grid.setCell(r, 5, CellSpec(text = tx.description, styleIndex = 1))
            grid.setCell(r, 6, CellSpec(value = tx.amount.toString(), styleIndex = 13))
            r++
        }
    }

    val totalRow = lastDataRow + 1
    val totalAmountSum = transactions.sumOf { it.amount }
    grid.setCell(totalRow, 1, CellSpec(text = "Total (${transactions.size} movimientos)", styleIndex = 8))
    grid.setCell(totalRow, 6, CellSpec(formula = "SUM(F2:F$lastDataRow)", value = totalAmountSum.toString(), styleIndex = 9))

    return grid.toXml(sharedStrings)
}

// -----------------------------------------------------------------------------
// HOJA 3: CUENTAS Y BOLSILLOS
// -----------------------------------------------------------------------------
private fun buildCuentasSheetXml(
    accountStates: List<AccountDetailState>,
    sharedStrings: SharedStringsTable
): String {
    val widths = mapOf(1 to 24.0, 2 to 14.0, 3 to 20.0, 4 to 20.0, 5 to 20.0, 6 to 18.0, 7 to 18.0)
    val lastAccDataRow = maxOf(2, accountStates.size + 1)
    val grid = WorkSheetGrid(
        columnWidths = widths,
        freezeHeader = true,
        autoFilterRange = "A1:G$lastAccDataRow",
        isFirstSheet = false
    )

    grid.setCell(1, 1, CellSpec(text = "Cuenta", styleIndex = 5))
    grid.setCell(1, 2, CellSpec(text = "Tipo", styleIndex = 5))
    grid.setCell(1, 3, CellSpec(text = "Saldo Líquido", styleIndex = 5))
    grid.setCell(1, 4, CellSpec(text = "Total Bolsillos", styleIndex = 5))
    grid.setCell(1, 5, CellSpec(text = "Total Cuenta", styleIndex = 5))
    grid.setCell(1, 6, CellSpec(text = "Cupo Usado", styleIndex = 5))
    grid.setCell(1, 7, CellSpec(text = "Cupo Disponible", styleIndex = 5))

    if (accountStates.isEmpty()) {
        grid.setCell(2, 1, CellSpec(text = "Sin cuentas registradas", styleIndex = 1))
        grid.setCell(2, 2, CellSpec(text = "DEBIT", styleIndex = 1))
        grid.setCell(2, 3, CellSpec(value = "0", styleIndex = 13))
        grid.setCell(2, 4, CellSpec(value = "0", styleIndex = 13))
        grid.setCell(2, 5, CellSpec(formula = "C2+D2", value = "0", styleIndex = 14))
        grid.setCell(2, 6, CellSpec(value = "0", styleIndex = 13))
        grid.setCell(2, 7, CellSpec(value = "0", styleIndex = 13))
    } else {
        var r = 2
        for (state in accountStates) {
            grid.setCell(r, 1, CellSpec(text = state.account.name, styleIndex = 1))
            grid.setCell(r, 2, CellSpec(text = state.account.type, styleIndex = 1))
            grid.setCell(r, 3, CellSpec(value = state.accumulatedBalance.toString(), styleIndex = 13))
            grid.setCell(r, 4, CellSpec(value = state.pocketsTotal.toString(), styleIndex = 13))
            grid.setCell(r, 5, CellSpec(formula = "C$r+D$r", value = state.totalWithPockets.toString(), styleIndex = 14))
            grid.setCell(r, 6, CellSpec(value = state.usedCredit.toString(), styleIndex = 13))
            grid.setCell(r, 7, CellSpec(value = state.availableCredit.toString(), styleIndex = 13))
            r++
        }
    }

    val totalAccRow = lastAccDataRow + 1
    grid.setCell(totalAccRow, 1, CellSpec(text = "Total Cuentas", styleIndex = 8))
    grid.setCell(totalAccRow, 3, CellSpec(formula = "SUM(C2:C$lastAccDataRow)", value = accountStates.sumOf { it.accumulatedBalance }.toString(), styleIndex = 9))
    grid.setCell(totalAccRow, 4, CellSpec(formula = "SUM(D2:D$lastAccDataRow)", value = accountStates.sumOf { it.pocketsTotal }.toString(), styleIndex = 9))
    grid.setCell(totalAccRow, 5, CellSpec(formula = "SUM(E2:E$lastAccDataRow)", value = accountStates.sumOf { it.totalWithPockets }.toString(), styleIndex = 9))
    grid.setCell(totalAccRow, 6, CellSpec(formula = "SUM(F2:F$lastAccDataRow)", value = accountStates.sumOf { it.usedCredit }.toString(), styleIndex = 9))
    grid.setCell(totalAccRow, 7, CellSpec(formula = "SUM(G2:G$lastAccDataRow)", value = accountStates.sumOf { it.availableCredit }.toString(), styleIndex = 9))

    val pocketHeaderRow = totalAccRow + 3
    grid.setCell(pocketHeaderRow, 1, CellSpec(text = "CUENTA ORIGEN", styleIndex = 5))
    grid.setCell(pocketHeaderRow, 2, CellSpec(text = "NOMBRE BOLSILLO", styleIndex = 5))
    grid.setCell(pocketHeaderRow, 3, CellSpec(text = "SALDO", styleIndex = 5))

    val allPockets = accountStates.flatMap { state ->
        state.pockets.map { pocket -> Pair(state.account.name, pocket) }
    }

    var pocketRow = pocketHeaderRow + 1
    val pocketDataStart = pocketRow

    if (allPockets.isEmpty()) {
        grid.setCell(pocketRow, 1, CellSpec(text = "-", styleIndex = 1))
        grid.setCell(pocketRow, 2, CellSpec(text = "Sin bolsillos registrados", styleIndex = 1))
        grid.setCell(pocketRow, 3, CellSpec(value = "0", styleIndex = 13))
        pocketRow++
    } else {
        for ((accName, pocket) in allPockets) {
            grid.setCell(pocketRow, 1, CellSpec(text = accName, styleIndex = 1))
            grid.setCell(pocketRow, 2, CellSpec(text = pocket.name, styleIndex = 1))
            grid.setCell(pocketRow, 3, CellSpec(value = pocket.balance.toString(), styleIndex = 13))
            pocketRow++
        }
    }

    val pocketDataEnd = pocketRow - 1
    grid.setCell(pocketRow, 1, CellSpec(text = "Total Bolsillos", styleIndex = 8))
    grid.setCell(pocketRow, 3, CellSpec(formula = "SUM(C$pocketDataStart:C$pocketDataEnd)", value = allPockets.sumOf { it.second.balance }.toString(), styleIndex = 9))

    return grid.toXml(sharedStrings)
}

// -----------------------------------------------------------------------------
// HOJA 4: CDTS
// -----------------------------------------------------------------------------
private fun buildCdtsSheetXml(
    cdts: List<CdtItem>,
    sharedStrings: SharedStringsTable
): String {
    val widths = mapOf(
        1 to 24.0, 2 to 18.0, 3 to 20.0, 4 to 14.0, 5 to 14.0,
        6 to 14.0, 7 to 14.0, 8 to 16.0, 9 to 14.0, 10 to 18.0, 11 to 20.0
    )
    val lastCdtDataRow = maxOf(2, cdts.size + 1)
    val grid = WorkSheetGrid(
        columnWidths = widths,
        freezeHeader = true,
        autoFilterRange = "A1:K$lastCdtDataRow",
        isFirstSheet = false
    )

    grid.setCell(1, 1, CellSpec(text = "Nombre / Entidad", styleIndex = 5))
    grid.setCell(1, 2, CellSpec(text = "Cuenta Origen", styleIndex = 5))
    grid.setCell(1, 3, CellSpec(text = "Principal Invertido", styleIndex = 5))
    grid.setCell(1, 4, CellSpec(text = "Tasa E.A.", styleIndex = 5))
    grid.setCell(1, 5, CellSpec(text = "Plazo (Días)", styleIndex = 5))
    grid.setCell(1, 6, CellSpec(text = "Días Transc.", styleIndex = 5))
    grid.setCell(1, 7, CellSpec(text = "Días Restantes", styleIndex = 5))
    grid.setCell(1, 8, CellSpec(text = "Progreso (%)", styleIndex = 5))
    grid.setCell(1, 9, CellSpec(text = "Estado", styleIndex = 5))
    grid.setCell(1, 10, CellSpec(text = "Ganancia Est.", styleIndex = 5))
    grid.setCell(1, 11, CellSpec(text = "Retorno Proyectado", styleIndex = 5))

    val cdtSummaries = cdts.map { calculateCdtProgressSummary(it) }

    if (cdtSummaries.isEmpty()) {
        grid.setCell(2, 1, CellSpec(text = "Sin CDTs registrados", styleIndex = 1))
        grid.setCell(2, 2, CellSpec(text = "-", styleIndex = 1))
        grid.setCell(2, 3, CellSpec(value = "0", styleIndex = 13))
        grid.setCell(2, 4, CellSpec(value = "0", styleIndex = 15))
        grid.setCell(2, 5, CellSpec(value = "0", styleIndex = 1))
        grid.setCell(2, 6, CellSpec(value = "0", styleIndex = 1))
        grid.setCell(2, 7, CellSpec(value = "0", styleIndex = 1))
        grid.setCell(2, 8, CellSpec(value = "0", styleIndex = 15))
        grid.setCell(2, 9, CellSpec(text = "Inactivo", styleIndex = 1))
        grid.setCell(2, 10, CellSpec(value = "0", styleIndex = 13))
        grid.setCell(2, 11, CellSpec(formula = "C2+J2", value = "0", styleIndex = 14))
    } else {
        var r = 2
        for (summary in cdtSummaries) {
            val cdt = summary.cdt
            val rateDec = cdt.annualRate / 100.0
            val statusStr = if (summary.isMatured) "Vencido" else "Activo"

            grid.setCell(r, 1, CellSpec(text = cdt.name, styleIndex = 1))
            grid.setCell(r, 2, CellSpec(text = cdt.accountName, styleIndex = 1))
            grid.setCell(r, 3, CellSpec(value = cdt.principalAmount.toString(), styleIndex = 13))
            grid.setCell(r, 4, CellSpec(value = rateDec.toString(), styleIndex = 15))
            grid.setCell(r, 5, CellSpec(value = cdt.termDays.toString(), styleIndex = 1))
            grid.setCell(r, 6, CellSpec(value = summary.elapsedDays.toString(), styleIndex = 1))
            grid.setCell(r, 7, CellSpec(value = summary.remainingDays.toString(), styleIndex = 1))
            grid.setCell(r, 8, CellSpec(value = summary.progressFraction.toString(), styleIndex = 15))
            grid.setCell(r, 9, CellSpec(text = statusStr, styleIndex = 1))
            grid.setCell(r, 10, CellSpec(value = summary.estimatedProfit.toString(), styleIndex = 13))
            grid.setCell(r, 11, CellSpec(formula = "C$r+J$r", value = summary.estimatedReturn.toString(), styleIndex = 14))
            r++
        }
    }

    val totalRow = lastCdtDataRow + 1
    val totalPrincipal = cdts.sumOf { it.principalAmount }
    val totalProfit = cdtSummaries.sumOf { it.estimatedProfit }
    val totalReturn = cdtSummaries.sumOf { it.estimatedReturn }

    grid.setCell(totalRow, 1, CellSpec(text = "Total CDTs (${cdts.size})", styleIndex = 8))
    grid.setCell(totalRow, 3, CellSpec(formula = "SUM(C2:C$lastCdtDataRow)", value = totalPrincipal.toString(), styleIndex = 9))
    grid.setCell(totalRow, 10, CellSpec(formula = "SUM(J2:J$lastCdtDataRow)", value = totalProfit.toString(), styleIndex = 9))
    grid.setCell(totalRow, 11, CellSpec(formula = "SUM(K2:K$lastCdtDataRow)", value = totalReturn.toString(), styleIndex = 9))

    return grid.toXml(sharedStrings)
}

// -----------------------------------------------------------------------------
// HOJA 5: PLAN DE PAGOS DE DEUDAS
// -----------------------------------------------------------------------------
private fun buildDebtPlanSheetXml(
    debtSimulationResult: DebtPlanSimulationResult?,
    sharedStrings: SharedStringsTable
): String {
    val widths = mapOf(
        1 to 14.0, 2 to 28.0, 3 to 18.0, 4 to 18.0, 5 to 18.0, 6 to 22.0, 7 to 30.0
    )
    val snapshots = debtSimulationResult?.monthlySnapshots ?: emptyList()
    val lastRow = maxOf(2, snapshots.size + 1)
    val grid = WorkSheetGrid(
        columnWidths = widths,
        freezeHeader = true,
        autoFilterRange = "A1:G$lastRow",
        isFirstSheet = false
    )

    grid.setCell(1, 1, CellSpec(text = "Mes", styleIndex = 5))
    grid.setCell(1, 2, CellSpec(text = "Objetivo en Ataque", styleIndex = 5))
    grid.setCell(1, 3, CellSpec(text = "Pago Total Mes", styleIndex = 5))
    grid.setCell(1, 4, CellSpec(text = "Abono a Capital", styleIndex = 5))
    grid.setCell(1, 5, CellSpec(text = "Intereses del Mes", styleIndex = 5))
    grid.setCell(1, 6, CellSpec(text = "Saldo Restante Total", styleIndex = 5))
    grid.setCell(1, 7, CellSpec(text = "Deudas Liquidadas", styleIndex = 5))

    if (snapshots.isEmpty()) {
        grid.setCell(2, 1, CellSpec(text = "-", styleIndex = 1))
        grid.setCell(2, 2, CellSpec(text = "Sin deudas en simulación", styleIndex = 1))
        grid.setCell(2, 3, CellSpec(value = "0", styleIndex = 13))
        grid.setCell(2, 4, CellSpec(value = "0", styleIndex = 13))
        grid.setCell(2, 5, CellSpec(value = "0", styleIndex = 13))
        grid.setCell(2, 6, CellSpec(value = "0", styleIndex = 13))
        grid.setCell(2, 7, CellSpec(text = "-", styleIndex = 1))
    } else {
        var r = 2
        for (snap in snapshots) {
            val paidOffStr = if (snap.debtsPaidOffThisMonth.isNotEmpty()) snap.debtsPaidOffThisMonth.joinToString(", ") else "-"

            grid.setCell(r, 1, CellSpec(text = snap.monthIso, styleIndex = 1))
            grid.setCell(r, 2, CellSpec(text = snap.targetInAttackName, styleIndex = 1))
            grid.setCell(r, 3, CellSpec(value = snap.totalPaymentMonth.toString(), styleIndex = 13))
            grid.setCell(r, 4, CellSpec(value = snap.totalCapitalPaid.toString(), styleIndex = 13))
            grid.setCell(r, 5, CellSpec(value = snap.totalInterestMonth.toString(), styleIndex = 13))
            grid.setCell(r, 6, CellSpec(value = snap.totalRemainingBalance.toString(), styleIndex = 13))
            grid.setCell(r, 7, CellSpec(text = paidOffStr, styleIndex = 1))
            r++
        }
    }

    return grid.toXml(sharedStrings)
}

// -----------------------------------------------------------------------------
// ESTILOS DE LIBRO ARIAL CON PALETA CLÁSICA
// -----------------------------------------------------------------------------
private fun buildWorkbookXml(): String {
    return """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
          <sheets>
            <sheet name="Resumen" sheetId="1" r:id="rId1"/>
            <sheet name="Movimientos" sheetId="2" r:id="rId2"/>
            <sheet name="Cuentas y Bolsillos" sheetId="3" r:id="rId3"/>
            <sheet name="CDTs" sheetId="4" r:id="rId4"/>
            <sheet name="Plan de Pagos" sheetId="5" r:id="rId5"/>
          </sheets>
          <calcPr calcId="191029" fullCalcOnLoad="1"/>
        </workbook>
    """.trimIndent()
}

private fun buildStylesXml(): String {
    return """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
          <numFmts count="2">
            <numFmt numFmtId="164" formatCode="&quot;$&quot;#,##0"/>
            <numFmt numFmtId="165" formatCode="0.0%"/>
          </numFmts>
          <fonts count="6">
            <font><sz val="9"/><color rgb="FF000000"/><name val="Arial"/></font>
            <font><b/><sz val="9"/><color rgb="FF000000"/><name val="Arial"/></font>
            <font><b/><sz val="9"/><color rgb="FFFFFFFF"/><name val="Arial"/></font>
            <font><b/><sz val="18"/><color rgb="FF0E024C"/><name val="Arial"/></font>
            <font><b/><sz val="10"/><color rgb="FF000000"/><name val="Arial"/></font>
            <font><b/><sz val="10"/><color rgb="FF0E024C"/><name val="Arial"/></font>
          </fonts>
          <fills count="9">
            <fill><patternFill patternType="none"/></fill>
            <fill><patternFill patternType="gray125"/></fill>
            <fill><patternFill patternType="solid"><fgColor rgb="FF4400FF"/><bgColor indexed="64"/></patternFill></fill>
            <fill><patternFill patternType="solid"><fgColor rgb="FFB4A7D6"/><bgColor indexed="64"/></patternFill></fill>
            <fill><patternFill patternType="solid"><fgColor rgb="FF0E024C"/><bgColor indexed="64"/></patternFill></fill>
            <fill><patternFill patternType="solid"><fgColor rgb="FF8E7CC3"/><bgColor indexed="64"/></patternFill></fill>
            <fill><patternFill patternType="solid"><fgColor rgb="FFFFE599"/><bgColor indexed="64"/></patternFill></fill>
            <fill><patternFill patternType="solid"><fgColor rgb="FFF4F4F4"/><bgColor indexed="64"/></patternFill></fill>
            <fill><patternFill patternType="solid"><fgColor rgb="FFB7E1CD"/><bgColor indexed="64"/></patternFill></fill>
          </fills>
          <borders count="3">
            <border><left/><right/><top/><bottom/><diagonal/></border>
            <border>
              <left style="thin"><color rgb="FF000000"/></left>
              <right style="thin"><color rgb="FF000000"/></right>
              <top style="thin"><color rgb="FF000000"/></top>
              <bottom style="thin"><color rgb="FF000000"/></bottom>
              <diagonal/>
            </border>
            <border>
              <left style="thin"><color rgb="FF000000"/></left>
              <right style="thin"><color rgb="FF000000"/></right>
              <top style="thin"><color rgb="FF000000"/></top>
              <bottom style="double"><color rgb="FF000000"/></bottom>
              <diagonal/>
            </border>
          </borders>
          <cellStyleXfs count="1">
            <xf numFmtId="0" fontId="0" fillId="0" borderId="0"/>
          </cellStyleXfs>
          <cellXfs count="17">
            <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
            <xf numFmtId="0" fontId="0" fillId="0" borderId="1" xfId="0" applyFont="1" applyBorder="1"/>
            <xf numFmtId="0" fontId="2" fillId="2" borderId="0" xfId="0" applyFont="1" applyFill="1"/>
            <xf numFmtId="0" fontId="3" fillId="3" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1"/>
            <xf numFmtId="0" fontId="2" fillId="2" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1"/>
            <xf numFmtId="0" fontId="2" fillId="4" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1"/>
            <xf numFmtId="164" fontId="0" fillId="6" borderId="1" xfId="0" applyNumberFormat="1" applyFont="1" applyFill="1" applyBorder="1"/>
            <xf numFmtId="164" fontId="1" fillId="6" borderId="1" xfId="0" applyNumberFormat="1" applyFont="1" applyFill="1" applyBorder="1"/>
            <xf numFmtId="0" fontId="4" fillId="5" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1"/>
            <xf numFmtId="164" fontId="4" fillId="5" borderId="2" xfId="0" applyNumberFormat="1" applyFont="1" applyFill="1" applyBorder="1"/>
            <xf numFmtId="165" fontId="4" fillId="5" borderId="2" xfId="0" applyNumberFormat="1" applyFont="1" applyBorder="1"/>
            <xf numFmtId="0" fontId="1" fillId="7" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1"/>
            <xf numFmtId="164" fontId="1" fillId="8" borderId="1" xfId="0" applyNumberFormat="1" applyFont="1" applyFill="1" applyBorder="1"/>
            <xf numFmtId="164" fontId="0" fillId="0" borderId="1" xfId="0" applyNumberFormat="1" applyFont="1" applyBorder="1"/>
            <xf numFmtId="164" fontId="1" fillId="0" borderId="1" xfId="0" applyNumberFormat="1" applyFont="1" applyBorder="1"/>
            <xf numFmtId="165" fontId="0" fillId="0" borderId="1" xfId="0" applyNumberFormat="1" applyBorder="1"/>
            <xf numFmtId="165" fontId="1" fillId="0" borderId="1" xfId="0" applyNumberFormat="1" applyFont="1" applyBorder="1"/>
          </cellXfs>
          <cellStyles count="1">
            <cellStyle name="Normal" xfId="0" builtinId="0"/>
          </cellStyles>
          <dxfs count="0"/>
          <tableStyles count="0" defaultTableStyle="TableStyleMedium9" defaultPivotStyle="PivotStyleLight16"/>
        </styleSheet>
    """.trimIndent()
}

private fun buildContentTypesXml(): String {
    return """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
          <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
          <Default Extension="xml" ContentType="application/xml"/>
          <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
          <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
          <Override PartName="/xl/worksheets/sheet2.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
          <Override PartName="/xl/worksheets/sheet3.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
          <Override PartName="/xl/worksheets/sheet4.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
          <Override PartName="/xl/worksheets/sheet5.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
          <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
          <Override PartName="/xl/sharedStrings.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sharedStrings+xml"/>
        </Types>
    """.trimIndent()
}

private fun buildRelsXml(): String {
    return """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
          <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
        </Relationships>
    """.trimIndent()
}

private fun buildWorkbookRelsXml(): String {
    return """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
          <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
          <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet2.xml"/>
          <Relationship Id="rId3" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet3.xml"/>
          <Relationship Id="rId4" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet4.xml"/>
          <Relationship Id="rId5" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet5.xml"/>
          <Relationship Id="rId6" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
          <Relationship Id="rId7" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/sharedStrings" Target="sharedStrings.xml"/>
        </Relationships>
    """.trimIndent()
}

private fun String.xmlEscape(): String {
    return this.replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")
}
