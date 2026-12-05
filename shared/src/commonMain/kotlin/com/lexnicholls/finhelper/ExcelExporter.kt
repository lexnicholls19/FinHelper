package com.lexnicholls.finhelper

import com.lexnicholls.finhelper.domain.calculateFinancialSummary

/**
 * Genera un archivo .xlsx válido en memoria (ByteArray) con la estructura visual
 * y fórmula estricta OpenXML de la plantilla histórica de FinHelper usando sharedStrings.xml.
 */
fun generateMonthlyExcel(
    monthLabel: String,
    transactions: List<Transaction>,
    user1Email: String = "user1@example.com",
    user2Email: String = "user2@example.com"
): ByteArray {
    val sharedStrings = SharedStringsTable()
    val sheetXml = buildSheetXml(monthLabel, transactions, user1Email, user2Email, sharedStrings)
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
        "xl/worksheets/sheet1.xml" to sheetXml.toByteArray(Charsets.UTF_8)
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

private class WorkSheetGrid {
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
        val maxCol = rows.values.flatMap { it.keys }.maxOrNull() ?: 8
        val lastColLetter = when (maxCol) { 1 -> "A"; 2 -> "B"; 3 -> "C"; 4 -> "D"; 5 -> "E"; 6 -> "F"; 7 -> "G"; 8 -> "H"; else -> "H" }

        val maxDimRow = maxOf(maxRow, 20)
        val sb = StringBuilder()
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n")
        sb.append("<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\">\n")

        sb.append("  <dimension ref=\"A1:${lastColLetter}${maxDimRow}\"/>\n")

        sb.append("  <sheetViews>\n")
        sb.append("    <sheetView workbookViewId=\"0\" showGridLines=\"true\"/>\n")
        sb.append("  </sheetViews>\n")

        sb.append("  <cols>\n")
        sb.append("    <col min=\"1\" max=\"1\" width=\"28\" customWidth=\"1\"/>\n") // A
        sb.append("    <col min=\"2\" max=\"2\" width=\"15\" customWidth=\"1\"/>\n") // B
        sb.append("    <col min=\"3\" max=\"3\" width=\"15\" customWidth=\"1\"/>\n") // C
        sb.append("    <col min=\"4\" max=\"4\" width=\"26\" customWidth=\"1\"/>\n") // D
        sb.append("    <col min=\"5\" max=\"5\" width=\"24\" customWidth=\"1\"/>\n") // E
        sb.append("    <col min=\"6\" max=\"6\" width=\"16\" customWidth=\"1\"/>\n") // F
        sb.append("    <col min=\"7\" max=\"7\" width=\"30\" customWidth=\"1\"/>\n") // G
        sb.append("    <col min=\"8\" max=\"8\" width=\"15\" customWidth=\"1\"/>\n") // H
        sb.append("  </cols>\n")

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

    private fun colLetter(colNum: Int): String {
        return when (colNum) {
            1 -> "A"
            2 -> "B"
            3 -> "C"
            4 -> "D"
            5 -> "E"
            6 -> "F"
            7 -> "G"
            8 -> "H"
            else -> "A"
        }
    }
}

private fun buildSheetXml(
    monthLabel: String,
    transactions: List<Transaction>,
    user1Email: String,
    user2Email: String,
    sharedStrings: SharedStringsTable
): String {
    val grid = WorkSheetGrid()

    // Fila 1: Barra superior azul rey (A1:H1)
    for (col in 1..8) {
        grid.setCell(1, col, CellSpec(styleIndex = 1))
    }
    grid.merge("A1:H1")

    // Fila 2: Título en lavanda (A2:H2)
    val titleText = "Presupuesto mensual - $monthLabel"
    grid.setCell(2, 1, CellSpec(text = titleText, styleIndex = 2))
    for (col in 2..8) {
        grid.setCell(2, col, CellSpec(styleIndex = 2))
    }
    grid.merge("A2:H2")

    // BLOQUE SUPERIOR: INGRESOS (A4:C7) Y RESUMEN (E4:F7)
    val incomeTxs = transactions.filter { it.type == "INCOME" }

    // Fila 4 Headers
    grid.setCell(4, 1, CellSpec(text = "INGRESOS", styleIndex = 1))
    grid.setCell(4, 2, CellSpec(text = "Usuario 1", styleIndex = 1))
    grid.setCell(4, 3, CellSpec(text = "Usuario 2", styleIndex = 1))

    grid.setCell(4, 5, CellSpec(text = "RESUMEN PRESUPUESTO MENSUAL", styleIndex = 1))
    grid.setCell(4, 6, CellSpec(styleIndex = 1))
    grid.merge("E4:F4")

    var rIng = 5
    var user1Sum = 0.0
    var user2Sum = 0.0

    if (incomeTxs.isEmpty()) {
        grid.setCell(rIng, 1, CellSpec(text = "Ingresos del mes", styleIndex = 4))
        grid.setCell(rIng, 2, CellSpec(value = "0", styleIndex = 5))
        grid.setCell(rIng, 3, CellSpec(value = "0", styleIndex = 5))
    } else {
        for (tx in incomeTxs) {
            val creator = (tx.createdBy ?: "").lowercase()
            val isUser1 = creator == user1Email.lowercase()
            val isUser2 = creator == user2Email.lowercase()

            val user1Val = if (isUser1) tx.amount else 0.0
            val user2Val = if (isUser2) tx.amount else if (!isUser1) tx.amount else 0.0
            val label = tx.description.ifBlank { tx.category }

            user1Sum += user1Val
            user2Sum += user2Val

            grid.setCell(rIng, 1, CellSpec(text = label, styleIndex = 4))
            grid.setCell(rIng, 2, CellSpec(value = user1Val.toString(), styleIndex = 5))
            grid.setCell(rIng, 3, CellSpec(value = user2Val.toString(), styleIndex = 5))
            rIng++
        }
        rIng--
    }

    val lastIncomeDataRow = rIng
    val totalIngresosRow = lastIncomeDataRow + 1
    val totalIncomeSum = user1Sum + user2Sum

    grid.setCell(totalIngresosRow, 1, CellSpec(text = "Total INGRESOS", styleIndex = 1))
    grid.setCell(totalIngresosRow, 2, CellSpec(formula = "SUM(B5:B$lastIncomeDataRow)", value = user1Sum.toString(), styleIndex = 7))
    grid.setCell(totalIngresosRow, 3, CellSpec(formula = "SUM(C5:C$lastIncomeDataRow)", value = user2Sum.toString(), styleIndex = 7))

    // Resumen Filas 5, 6, 7 (E y F)
    grid.setCell(5, 5, CellSpec(text = "Ingresos Totales", styleIndex = 10))
    grid.setCell(5, 6, CellSpec(formula = "SUM(B$totalIngresosRow:C$totalIngresosRow)", value = totalIncomeSum.toString(), styleIndex = 9))

    grid.setCell(6, 5, CellSpec(text = "Gastos Totales", styleIndex = 10))

    grid.setCell(7, 5, CellSpec(text = "NETO", styleIndex = 11))

    val maxTopRow = maxOf(totalIngresosRow, 8)

    // BLOQUES DE GASTOS POR CATEGORÍA
    val expenseTxs = transactions.filter { it.type == "EXPENSE" }

    fun filterCat(vararg keywords: String): List<Transaction> {
        return expenseTxs.filter { tx ->
            val cat = tx.category.lowercase()
            keywords.any { cat.contains(it) }
        }
    }

    val hogars = filterCat("hogar", "servicio")
    val obligacioness = filterCat("obligacio", "deuda", "cuota")
    val suscripcioness = filterCat("suscrip", "entretenim")
    val saluds = filterCat("salud", "farmacia", "medico")
    val ahorross = filterCat("ahorro", "invers")
    val transportes = filterCat("transp", "moto", "carro", "vehic", "gasolina")
    val diaaDias = filterCat("día", "dia", "mercado", "comida", "restaurante")

    val usedTxs = (hogars + obligacioness + suscripcioness + saluds + ahorross + transportes + diaaDias).toSet()
    val otross = expenseTxs.filterNot { it in usedTxs }

    val totalExpenseCellRefs = mutableListOf<String>()
    var currentStartRow = maxTopRow + 2

    fun renderBlockSet(
        leftColStart: Int, leftTitle: String, leftList: List<Transaction>,
        centerColStart: Int?, centerTitle: String?, centerList: List<Transaction>?,
        rightColStart: Int?, rightTitle: String?, rightList: List<Transaction>?
    ) {
        val startR = currentStartRow
        val maxItems = maxOf(
            maxOf(leftList.size, 1),
            if (centerList != null) maxOf(centerList.size, 1) else 0,
            if (rightList != null) maxOf(rightList.size, 1) else 0
        )

        val headerR = startR
        val firstDataR = startR + 1
        val lastDataR = startR + maxItems
        val totalR = lastDataR + 1

        grid.setCell(headerR, leftColStart, CellSpec(text = leftTitle, styleIndex = 3))
        grid.setCell(headerR, leftColStart + 1, CellSpec(text = "Total", styleIndex = 3))

        if (centerTitle != null && centerColStart != null) {
            grid.setCell(headerR, centerColStart, CellSpec(text = centerTitle, styleIndex = 3))
            grid.setCell(headerR, centerColStart + 1, CellSpec(text = "Total", styleIndex = 3))
        }

        if (rightTitle != null && rightColStart != null) {
            grid.setCell(headerR, rightColStart, CellSpec(text = rightTitle, styleIndex = 3))
            grid.setCell(headerR, rightColStart + 1, CellSpec(text = "Total", styleIndex = 3))
        }

        for (i in 0 until maxItems) {
            val r = firstDataR + i

            val leftTx = leftList.getOrNull(i)
            if (leftTx != null) {
                grid.setCell(r, leftColStart, CellSpec(text = leftTx.description.ifBlank { leftTx.category }, styleIndex = 4))
                grid.setCell(r, leftColStart + 1, CellSpec(value = leftTx.amount.toString(), styleIndex = 5))
            } else if (i == 0 && leftList.isEmpty()) {
                grid.setCell(r, leftColStart, CellSpec(text = "Sin registros", styleIndex = 4))
                grid.setCell(r, leftColStart + 1, CellSpec(value = "0", styleIndex = 5))
            }

            if (centerList != null && centerColStart != null) {
                val centerTx = centerList.getOrNull(i)
                if (centerTx != null) {
                    grid.setCell(r, centerColStart, CellSpec(text = centerTx.description.ifBlank { centerTx.category }, styleIndex = 4))
                    grid.setCell(r, centerColStart + 1, CellSpec(value = centerTx.amount.toString(), styleIndex = 5))
                } else if (i == 0 && centerList.isEmpty()) {
                    grid.setCell(r, centerColStart, CellSpec(text = "Sin registros", styleIndex = 4))
                    grid.setCell(r, centerColStart + 1, CellSpec(value = "0", styleIndex = 5))
                }
            }

            if (rightList != null && rightColStart != null) {
                val rightTx = rightList.getOrNull(i)
                if (rightTx != null) {
                    grid.setCell(r, rightColStart, CellSpec(text = rightTx.description.ifBlank { rightTx.category }, styleIndex = 4))
                    grid.setCell(r, rightColStart + 1, CellSpec(value = rightTx.amount.toString(), styleIndex = 5))
                } else if (i == 0 && rightList.isEmpty()) {
                    grid.setCell(r, rightColStart, CellSpec(text = "Sin registros", styleIndex = 4))
                    grid.setCell(r, rightColStart + 1, CellSpec(value = "0", styleIndex = 5))
                }
            }
        }

        val leftSum = leftList.sumOf { it.amount }
        val leftColLetter = when (leftColStart + 1) { 2 -> "B"; 5 -> "E"; 8 -> "H"; else -> "B" }
        grid.setCell(totalR, leftColStart, CellSpec(text = "Total $leftTitle", styleIndex = 6))
        grid.setCell(totalR, leftColStart + 1, CellSpec(formula = "SUM($leftColLetter$firstDataR:$leftColLetter$lastDataR)", value = leftSum.toString(), styleIndex = 7))
        totalExpenseCellRefs.add("$leftColLetter$totalR")

        if (centerList != null && centerColStart != null) {
            val centerSum = centerList.sumOf { it.amount }
            val centerColLetter = when (centerColStart + 1) { 2 -> "B"; 5 -> "E"; 8 -> "H"; else -> "E" }
            grid.setCell(totalR, centerColStart, CellSpec(text = "Total $centerTitle", styleIndex = 6))
            grid.setCell(totalR, centerColStart + 1, CellSpec(formula = "SUM($centerColLetter$firstDataR:$centerColLetter$lastDataR)", value = centerSum.toString(), styleIndex = 7))
            totalExpenseCellRefs.add("$centerColLetter$totalR")
        }

        if (rightList != null && rightColStart != null) {
            val rightSum = rightList.sumOf { it.amount }
            val rightColLetter = when (rightColStart + 1) { 2 -> "B"; 5 -> "E"; 8 -> "H"; else -> "H" }
            grid.setCell(totalR, rightColStart, CellSpec(text = "Total $rightTitle", styleIndex = 6))
            grid.setCell(totalR, rightColStart + 1, CellSpec(formula = "SUM($rightColLetter$firstDataR:$rightColLetter$lastDataR)", value = rightSum.toString(), styleIndex = 7))
            totalExpenseCellRefs.add("$rightColLetter$totalR")
        }

        currentStartRow = totalR + 2
    }

    // Set 1: Hogar (A-B), Obligaciones (D-E), Suscripciones (G-H)
    renderBlockSet(
        leftColStart = 1, leftTitle = "GASTOS DE HOGAR", leftList = hogars,
        centerColStart = 4, centerTitle = "OBLIGACIONES", centerList = obligacioness,
        rightColStart = 7, rightTitle = "SUSCRIPCIONES", rightList = suscripcioness
    )

    // Set 2: Salud (A-B), Ahorros (D-E), Transporte (G-H)
    renderBlockSet(
        leftColStart = 1, leftTitle = "SALUD", leftList = saluds,
        centerColStart = 4, centerTitle = "AHORROS", centerList = ahorross,
        rightColStart = 7, rightTitle = "TRANSPORTE Y MOTO/CARRO", rightList = transportes
    )

    // Set 3: Dia a Dia (A-B), Otros (G-H)
    renderBlockSet(
        leftColStart = 1, leftTitle = "DIA A DIA", leftList = diaaDias,
        centerColStart = null, centerTitle = null, centerList = null,
        rightColStart = 7, rightTitle = "OTROS GASTOS", rightList = otross
    )

    val financialSummary = calculateFinancialSummary(
        accountStates = emptyList(),
        cdts = emptyList(),
        monthTransactions = transactions
    )
    val totalExpensesSum = financialSummary.monthlyExpenses
    val netBalanceSum = financialSummary.monthlyNetFlow

    val gastosFormulaStr = if (totalExpenseCellRefs.isNotEmpty()) "SUM(${totalExpenseCellRefs.joinToString(",")})" else "0"
    grid.setCell(6, 6, CellSpec(formula = gastosFormulaStr, value = totalExpensesSum.toString(), styleIndex = 9))
    grid.setCell(7, 6, CellSpec(formula = "F5-F6", value = netBalanceSum.toString(), styleIndex = 8))

    return grid.toXml(sharedStrings)
}

private fun buildWorkbookXml(): String {
    return """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
          <sheets>
            <sheet name="Presupuesto mensual Recomendado" sheetId="1" r:id="rId1"/>
          </sheets>
          <calcPr calcId="191029" fullCalcOnLoad="1"/>
        </workbook>
    """.trimIndent()
}

private fun buildStylesXml(): String {
    return """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
          <numFmts count="1">
            <numFmt numFmtId="164" formatCode="&quot;$&quot;#,##0"/>
          </numFmts>
          <fonts count="4">
            <font><sz val="11"/><color rgb="FF000000"/><name val="Calibri"/></font>
            <font><bold/><sz val="11"/><color rgb="FF000000"/><name val="Calibri"/></font>
            <font><bold/><sz val="11"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font>
            <font><bold/><sz val="16"/><color rgb="FF000000"/><name val="Calibri"/></font>
          </fonts>
          <fills count="9">
            <fill><patternFill patternType="none"/></fill>
            <fill><patternFill patternType="gray125"/></fill>
            <fill><patternFill patternType="solid"><fgColor rgb="FF2800E6"/><bgColor indexed="64"/></patternFill></fill>
            <fill><patternFill patternType="solid"><fgColor rgb="FFB4A7D6"/><bgColor indexed="64"/></patternFill></fill>
            <fill><patternFill patternType="solid"><fgColor rgb="FF0A0A4A"/><bgColor indexed="64"/></patternFill></fill>
            <fill><patternFill patternType="solid"><fgColor rgb="FFFFE599"/><bgColor indexed="64"/></patternFill></fill>
            <fill><patternFill patternType="solid"><fgColor rgb="FF8E7CC3"/><bgColor indexed="64"/></patternFill></fill>
            <fill><patternFill patternType="solid"><fgColor rgb="FFB6D7A8"/><bgColor indexed="64"/></patternFill></fill>
            <fill><patternFill patternType="solid"><fgColor rgb="FFFFFFFF"/><bgColor indexed="64"/></patternFill></fill>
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
              <right/><top/><bottom/><diagonal/>
            </border>
          </borders>
          <cellStyleXfs count="1">
            <xf numFmtId="0" fontId="0" fillId="0" borderId="0"/>
          </cellStyleXfs>
          <cellXfs count="12">
            <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
            <xf numFmtId="0" fontId="2" fillId="2" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1"/>
            <xf numFmtId="0" fontId="3" fillId="3" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1"/>
            <xf numFmtId="0" fontId="2" fillId="4" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1"/>
            <xf numFmtId="0" fontId="0" fillId="8" borderId="2" xfId="0" applyFont="1" applyFill="1" applyBorder="1"/>
            <xf numFmtId="164" fontId="0" fillId="5" borderId="1" xfId="0" applyNumberFormat="1" applyFont="1" applyFill="1" applyBorder="1"/>
            <xf numFmtId="0" fontId="1" fillId="6" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1"/>
            <xf numFmtId="164" fontId="1" fillId="6" borderId="1" xfId="0" applyNumberFormat="1" applyFont="1" applyFill="1" applyBorder="1"/>
            <xf numFmtId="164" fontId="1" fillId="7" borderId="1" xfId="0" applyNumberFormat="1" applyFont="1" applyFill="1" applyBorder="1"/>
            <xf numFmtId="164" fontId="0" fillId="7" borderId="1" xfId="0" applyNumberFormat="1" applyFont="1" applyFill="1" applyBorder="1"/>
            <xf numFmtId="0" fontId="0" fillId="8" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1"/>
            <xf numFmtId="0" fontId="1" fillId="8" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1"/>
          </cellXfs>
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
        <Relationships xmlns="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
          <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
          <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
          <Relationship Id="rId3" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/sharedStrings" Target="sharedStrings.xml"/>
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
