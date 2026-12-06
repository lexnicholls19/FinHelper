package com.lexnicholls.finhelper

import com.lexnicholls.finhelper.domain.AccountDetailState
import java.io.ByteArrayInputStream
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class ExcelXmlValidationTest {

    @Test
    fun testGenerateMonthlyExcelAndValidateAllXmlEntries() {
        val monthLabel = "Julio 2026"

        val accountItem1 = AccountItem(id = 1L, ownerEmail = "user@test.com", name = "Nequi", type = "DEBIT", initialBalance = 500.0)
        val accountItem2 = AccountItem(id = 2L, ownerEmail = "user@test.com", name = "Tarjeta de Crédito", type = "CREDIT", creditLimit = 2000.0)
        val pocket1 = AccountPocket(id = 10L, accountId = 1L, name = "Ahorro", balance = 150.0)

        val accountState1 = AccountDetailState(
            account = accountItem1,
            accumulatedBalance = 800.0,
            pockets = listOf(pocket1),
            pocketsTotal = 150.0
        )
        val accountState2 = AccountDetailState(
            account = accountItem2,
            usedCredit = 300.0,
            availableCredit = 1700.0
        )

        val transactions = listOf(
            Transaction(id = 1L, description = "Salario", amount = 1000.0, category = "Nómina", type = "INCOME", account = "Nequi", date = "2026-07-01"),
            Transaction(id = 2L, description = "Supermercado", amount = 200.0, category = "Mercado", type = "EXPENSE", account = "Nequi", date = "2026-07-05"),
            Transaction(id = 3L, description = "Restaurante", amount = 50.0, category = "Restaurantes y Domicilios", type = "EXPENSE", account = "Nequi", date = "2026-07-10")
        )

        val cdts = listOf(
            CdtItem(
                id = 100L,
                name = "CDT Lulo 90d",
                accountName = "Lulo",
                principalAmount = 1000.0,
                annualRate = 10.5,
                termDays = 90,
                startDate = "2026-06-01",
                endDate = "2026-08-30",
                status = "ACTIVE"
            )
        )

        val excelBytes = generateMonthlyExcel(
            monthLabel = monthLabel,
            transactions = transactions,
            accountStates = listOf(accountState1, accountState2),
            cdts = cdts,
            allTransactions = transactions,
            currentYear = 2026,
            currentMonth = 7
        )

        assertNotNull(excelBytes)
        assertTrue(excelBytes.isNotEmpty())

        val factory = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = true
        }
        val builder = factory.newDocumentBuilder()

        val zipIn = ZipInputStream(ByteArrayInputStream(excelBytes))
        val entryNames = mutableSetOf<String>()

        var entry = zipIn.nextEntry
        while (entry != null) {
            val name = entry.name
            entryNames.add(name)

            val entryBytes = zipIn.readBytes()

            if (name.endsWith(".xml") || name.endsWith(".rels")) {
                val xmlString = String(entryBytes, Charsets.UTF_8)
                val doc = builder.parse(ByteArrayInputStream(entryBytes))
                assertNotNull(doc, "Failed to parse XML for entry: $name")
                assertNotNull(doc.documentElement, "Root element should exist in XML for entry: $name")

                if (name == "xl/styles.xml") {
                    assertTrue(xmlString.contains("<b/>"), "xl/styles.xml should use <b/> for bold font elements")
                    assertTrue(!xmlString.contains("<bold/>"), "xl/styles.xml MUST NOT contain invalid <bold/> tag")
                }

                if (name.startsWith("xl/worksheets/sheet") && name.endsWith(".xml")) {
                    assertTrue(xmlString.contains("showGridLines=\"1\""), "$name should use showGridLines=\"1\"")
                    assertTrue(!xmlString.contains("showGridLines=\"true\""), "$name MUST NOT use showGridLines=\"true\"")
                    if (name != "xl/worksheets/sheet1.xml") {
                        assertTrue(xmlString.contains("<selection pane=\"bottomLeft\" activeCell=\"A2\" sqref=\"A2\"/>"), "$name with freeze pane must include valid <selection> tag")
                    }
                }

                if (name == "xl/sharedStrings.xml") {
                    val countAttr = doc.documentElement.getAttribute("count").toIntOrNull()
                    val uniqueCountAttr = doc.documentElement.getAttribute("uniqueCount").toIntOrNull()
                    val stringItemsList = doc.documentElement.getElementsByTagName("si")
                    assertNotNull(countAttr, "sharedStrings.xml should have count attribute")
                    assertNotNull(uniqueCountAttr, "sharedStrings.xml should have uniqueCount attribute")
                    assertEquals(stringItemsList.length, uniqueCountAttr, "uniqueCount attribute should match number of <si> elements")
                    assertTrue(countAttr >= uniqueCountAttr, "count attribute should be >= uniqueCount attribute")
                }

                if (name.endsWith(".rels")) {
                    val rootNs = doc.documentElement.getAttribute("xmlns")
                    assertEquals("http://schemas.openxmlformats.org/package/2006/relationships", rootNs, "$name root namespace must be package/2006/relationships")
                }
            }

            zipIn.closeEntry()
            entry = zipIn.nextEntry
        }

        // Verify presence of mandatory OOXML components and 4 sheets
        assertTrue(entryNames.contains("[Content_Types].xml"), "Missing [Content_Types].xml")
        assertTrue(entryNames.contains("_rels/.rels"), "Missing _rels/.rels")
        assertTrue(entryNames.contains("xl/workbook.xml"), "Missing xl/workbook.xml")
        assertTrue(entryNames.contains("xl/styles.xml"), "Missing xl/styles.xml")
        assertTrue(entryNames.contains("xl/sharedStrings.xml"), "Missing xl/sharedStrings.xml")
        assertTrue(entryNames.contains("xl/worksheets/sheet1.xml"), "Missing sheet1.xml (Resumen)")
        assertTrue(entryNames.contains("xl/worksheets/sheet2.xml"), "Missing sheet2.xml (Movimientos)")
        assertTrue(entryNames.contains("xl/worksheets/sheet3.xml"), "Missing sheet3.xml (Cuentas y Bolsillos)")
        assertTrue(entryNames.contains("xl/worksheets/sheet4.xml"), "Missing sheet4.xml (CDTs)")
    }
}
