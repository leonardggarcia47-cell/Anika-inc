package com.example.finos

import android.content.Context
import com.example.bridge.ConnectionHttpTransport
import com.example.bridge.OkHttpConnectionTransport
import com.example.bridge.sha256Hex
import com.example.wallet.GoogleWeeklySettlementEngine
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigInteger
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

private const val BANK_PREFS = "anika_banking_connections_suite"
private const val KEY_DRAFT_PACKETS = "draft_packets_json"

data class AbaValidationResult(
    val normalized: String,
    val valid: Boolean,
    val districtCode: String,
    val districtName: String,
    val detail: String,
)

data class IbanValidationResult(
    val normalized: String,
    val valid: Boolean,
    val countryCode: String,
    val checkDigits: String,
    val detail: String,
)

data class BicValidationResult(
    val normalized: String,
    val valid: Boolean,
    val bankCode: String,
    val countryCode: String,
    val locationCode: String,
    val branchCode: String,
    val detail: String,
)

enum class Iso20022MessageType(val label: String, val namespace: String) {
    PAIN_001_09("pain.001.001.09", "urn:iso:std:iso:20022:tech:xsd:pain.001.001.09"),
    PACS_008_08("pacs.008.001.08", "urn:iso:std:iso:20022:tech:xsd:pacs.008.001.08"),
}

enum class NachaSecCode(val label: String, val description: String) {
    CCD("CCD", "Corporate Credit/Debit"),
    PPD("PPD", "Prearranged Payment/Deposit"),
    CTX("CTX", "Corporate Trade Exchange"),
}

data class PaymentPacketOutput(
    val id: String,
    val formatLabel: String,
    val amountUsd: Double,
    val debtorName: String,
    val creditorName: String,
    val routingOrBic: String,
    val body: String,
    val validationPassed: Boolean,
    val validationNote: String,
    val sha256Digest: String,
    val gateStatus: String = "HOLD_FOR_HUMAN_APPROVAL",
    val createdAtUtc: String,
)

data class PaymentRailQuote(
    val id: String,
    val railName: String,
    val speedLabel: String,
    val availability: String,
    val maxAmountUsd: Double?,
    val estimatedFeeUsd: Double,
    val finality: String,
    val isoNative: Boolean,
    val eligible: Boolean,
    val recommended: Boolean,
    val notes: String,
)

data class FdicInstitutionMatch(
    val name: String,
    val certNumber: String,
    val routingNumber: String,
    val cityState: String,
    val regulator: String,
    val totalAssetsUsdThousands: String,
    val active: Boolean,
)

data class BankApiProbeResult(
    val sourceName: String,
    val url: String,
    val reachable: Boolean,
    val httpStatus: Int,
    val latencyMs: Long,
    val summary: String,
    val institutions: List<FdicInstitutionMatch> = emptyList(),
    val checkedAtUtc: String,
)

data class FinancialConnectorSpec(
    val id: String,
    val name: String,
    val category: String,
    val standard: String,
    val authMode: String,
    val statusLabel: String,
    val docsUrl: String,
)

object BankingConnectionsAndRailsEngine {

    const val FDIC_INSTITUTIONS_API = "https://banks.data.fdic.gov/api/institutions"
    const val TREASURY_MTS_API = "https://api.fiscaldata.treasury.gov/services/api/fiscal_service/v1/accounting/mts/mts_table_1?page[size]=1"
    const val NY_FED_RATES_API = "https://markets.newyorkfed.org/api/rates/all/latest.json"
    const val TREASURY_AVG_INTEREST_API = "https://api.fiscaldata.treasury.gov/services/api/fiscal_service/v2/accounting/od/avg_interest_rates?page[size]=5"

    private fun fedDistrictName(prefix: Int): String = when (prefix) {
        1, 21, 61 -> "Boston (District 1)"
        2, 22, 62 -> "New York (District 2)"
        3, 23, 63 -> "Philadelphia (District 3)"
        4, 24, 64 -> "Cleveland (District 4)"
        5, 25, 65 -> "Richmond (District 5)"
        6, 26, 66 -> "Atlanta (District 6)"
        7, 27, 67 -> "Chicago (District 7)"
        8, 28, 68 -> "St. Louis (District 8)"
        9, 29, 69 -> "Minneapolis (District 9)"
        10, 30, 70 -> "Kansas City (District 10)"
        11, 31, 71 -> "Dallas (District 11)"
        12, 32, 72 -> "San Francisco (District 12)"
        80 -> "Travelers Checks"
        else -> "Non-standard prefix ($prefix)"
    }

    fun validateAbaRouting(raw: String): AbaValidationResult {
        val digits = raw.filter { it.isDigit() }
        if (digits.length != 9) {
            return AbaValidationResult(digits, false, "", "", "ABA routing number must be exactly 9 digits (got ${digits.length}).")
        }
        val d = digits.map { it - '0' }
        val checksum = 3 * (d[0] + d[3] + d[6]) + 7 * (d[1] + d[4] + d[7]) + (d[2] + d[5] + d[8])
        val prefix = digits.substring(0, 2).toInt()
        val prefixOk = prefix in 0..12 || prefix in 21..32 || prefix in 61..72 || prefix == 80
        val valid = (checksum % 10 == 0) && prefixOk
        val district = fedDistrictName(prefix)
        val detail = when {
            checksum % 10 != 0 -> "Failed Federal Reserve 3-7-1 mod-10 checksum (sum=$checksum)."
            !prefixOk -> "Checksum passed, but prefix $prefix is outside valid Fed routing ranges."
            else -> "Valid ABA routing number • $district."
        }
        return AbaValidationResult(digits, valid, digits.substring(0, 2), district, detail)
    }

    fun validateIban(raw: String): IbanValidationResult {
        val clean = raw.uppercase(Locale.US).replace(Regex("[^A-Z0-9]"), "")
        if (clean.length < 15 || clean.length > 34 || !clean[0].isLetter() || !clean[1].isLetter() || !clean[2].isDigit() || !clean[3].isDigit()) {
            return IbanValidationResult(clean, false, clean.take(2), "", "IBAN must start with 2 letters + 2 digits and be 15–34 chars.")
        }
        val rearranged = clean.substring(4) + clean.substring(0, 4)
        val numeric = buildString {
            rearranged.forEach { ch ->
                if (ch.isDigit()) append(ch) else append((ch - 'A' + 10).toString())
            }
        }
        val mod97 = BigInteger(numeric).mod(BigInteger.valueOf(97)).toInt()
        val valid = mod97 == 1
        return IbanValidationResult(
            normalized = clean,
            valid = valid,
            countryCode = clean.substring(0, 2),
            checkDigits = clean.substring(2, 4),
            detail = if (valid) "Valid ISO 13616 IBAN (mod-97 = 1)." else "Invalid IBAN checksum (mod-97 = $mod97, expected 1).",
        )
    }

    fun validateBicSwift(raw: String): BicValidationResult {
        val clean = raw.uppercase(Locale.US).replace(Regex("[^A-Z0-9]"), "")
        val regex = Regex("^[A-Z]{4}[A-Z]{2}[A-Z0-9]{2}([A-Z0-9]{3})?$")
        if (!regex.matches(clean)) {
            return BicValidationResult(clean, false, "", "", "", "", "BIC/SWIFT must be 8 or 11 chars (AAAA CC LL [BBB]).")
        }
        val branch = if (clean.length == 11) clean.substring(8, 11) else "XXX (Primary)"
        return BicValidationResult(
            normalized = clean,
            valid = true,
            bankCode = clean.substring(0, 4),
            countryCode = clean.substring(4, 6),
            locationCode = clean.substring(6, 8),
            branchCode = branch,
            detail = "Valid ISO 9362 BIC/SWIFT code.",
        )
    }

    private fun xmlEscape(s: String): String = s
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")

    private fun utcIsoNow(): String = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }.format(Date())

    private fun utcDateNow(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }.format(Date())

    fun buildIso20022Xml(
        type: Iso20022MessageType,
        debtorName: String,
        debtorRoutingOrBic: String,
        debtorAccount: String,
        creditorName: String,
        creditorRoutingOrBic: String,
        creditorAccount: String,
        amountUsd: Double,
        remittanceMemo: String,
        debtorCountry: String = "US",
        creditorCountry: String = "US",
    ): PaymentPacketOutput {
        val safeAmt = amountUsd.coerceAtLeast(0.01)
        val amtStr = String.format(Locale.US, "%.2f", safeAmt)
        val msgId = "ANIKA-${UUID.randomUUID().toString().take(12).uppercase(Locale.US)}"
        val e2eId = "E2E-${UUID.randomUUID().toString().take(10).uppercase(Locale.US)}"
        val uetr = UUID.randomUUID().toString()
        val now = utcIsoNow()
        val settleDate = utcDateNow()
        val dName = xmlEscape(debtorName.trim().ifBlank { "Anika Incorporated" })
        val cName = xmlEscape(creditorName.trim().ifBlank { "Beneficiary LLC" })
        val memo = xmlEscape(remittanceMemo.trim().ifBlank { "Anika treasury settlement draft" })
        val dBank = xmlEscape(debtorRoutingOrBic.trim().ifBlank { "021000021" })
        val cBank = xmlEscape(creditorRoutingOrBic.trim().ifBlank { "121000358" })
        val dAcct = xmlEscape(debtorAccount.filter { it.isLetterOrDigit() }.ifBlank { "000123456789" })
        val cAcct = xmlEscape(creditorAccount.filter { it.isLetterOrDigit() }.ifBlank { "000987654321" })

        val xml = if (type == Iso20022MessageType.PAIN_001_09) {
            """
            <?xml version="1.0" encoding="UTF-8"?>
            <Document xmlns="${type.namespace}">
              <CstmrCdtTrfInitn>
                <GrpHdr>
                  <MsgId>$msgId</MsgId>
                  <CreDtTm>$now</CreDtTm>
                  <NbOfTxs>1</NbOfTxs>
                  <CtrlSum>$amtStr</CtrlSum>
                  <InitgPty><Nm>$dName</Nm></InitgPty>
                </GrpHdr>
                <PmtInf>
                  <PmtInfId>PMT-$msgId</PmtInfId>
                  <PmtMtd>TRF</PmtMtd>
                  <ReqdExctnDt><Dt>$settleDate</Dt></ReqdExctnDt>
                  <Dbtr><Nm>$dName</Nm><PstlAdr><Ctry>$debtorCountry</Ctry></PstlAdr></Dbtr>
                  <DbtrAcct><Id><Othr><Id>$dAcct</Id></Othr></Id></DbtrAcct>
                  <DbtrAgt><FinInstnId><ClrSysMmbId><MmbId>$dBank</MmbId></ClrSysMmbId></FinInstnId></DbtrAgt>
                  <CdtTrfTxInf>
                    <PmtId><EndToEndId>$e2eId</EndToEndId><UETR>$uetr</UETR></PmtId>
                    <Amt><InstdAmt Ccy="USD">$amtStr</InstdAmt></Amt>
                    <CdtrAgt><FinInstnId><ClrSysMmbId><MmbId>$cBank</MmbId></ClrSysMmbId></FinInstnId></CdtrAgt>
                    <Cdtr><Nm>$cName</Nm><PstlAdr><Ctry>$creditorCountry</Ctry></PstlAdr></Cdtr>
                    <CdtrAcct><Id><Othr><Id>$cAcct</Id></Othr></Id></CdtrAcct>
                    <RmtInf><Ustrd>$memo</Ustrd></RmtInf>
                  </CdtTrfTxInf>
                </PmtInf>
              </CstmrCdtTrfInitn>
            </Document>
            """.trimIndent()
        } else {
            """
            <?xml version="1.0" encoding="UTF-8"?>
            <Document xmlns="${type.namespace}">
              <FIToFICstmrCdtTrf>
                <GrpHdr>
                  <MsgId>$msgId</MsgId>
                  <CreDtTm>$now</CreDtTm>
                  <NbOfTxs>1</NbOfTxs>
                  <SttlmInf><SttlmMtd>CLRG</SttlmMtd><ClrSys><Cd>FDN</Cd></ClrSys></SttlmInf>
                </GrpHdr>
                <CdtTrfTxInf>
                  <PmtId><InstrId>$msgId</InstrId><EndToEndId>$e2eId</EndToEndId><UETR>$uetr</UETR></PmtId>
                  <IntrBkSttlmAmt Ccy="USD">$amtStr</IntrBkSttlmAmt>
                  <IntrBkSttlmDt>$settleDate</IntrBkSttlmDt>
                  <Dbtr><Nm>$dName</Nm><PstlAdr><Ctry>$debtorCountry</Ctry></PstlAdr></Dbtr>
                  <DbtrAcct><Id><Othr><Id>$dAcct</Id></Othr></Id></DbtrAcct>
                  <DbtrAgt><FinInstnId><ClrSysMmbId><MmbId>$dBank</MmbId></ClrSysMmbId></FinInstnId></DbtrAgt>
                  <CdtrAgt><FinInstnId><ClrSysMmbId><MmbId>$cBank</MmbId></ClrSysMmbId></FinInstnId></CdtrAgt>
                  <Cdtr><Nm>$cName</Nm><PstlAdr><Ctry>$creditorCountry</Ctry></PstlAdr></Cdtr>
                  <CdtrAcct><Id><Othr><Id>$cAcct</Id></Othr></Id></CdtrAcct>
                  <RmtInf><Ustrd>$memo</Ustrd></RmtInf>
                </CdtTrfTxInf>
              </FIToFICstmrCdtTrf>
            </Document>
            """.trimIndent()
        }
        val abaCheck = validateAbaRouting(creditorRoutingOrBic)
        val bicCheck = validateBicSwift(creditorRoutingOrBic)
        val ok = abaCheck.valid || bicCheck.valid
        val note = if (ok) {
            "ISO 20022 ${type.label} built • Structured PstlAdr • UETR=$uetr • Draft only (HOLD_FOR_HUMAN_APPROVAL)."
        } else {
            "XML generated, but creditor routing/BIC failed checksum — verify before bank upload."
        }
        return PaymentPacketOutput(
            id = "iso-${UUID.randomUUID().toString().take(8)}",
            formatLabel = "ISO 20022 ${type.label}",
            amountUsd = safeAmt,
            debtorName = debtorName.ifBlank { "Anika Incorporated" },
            creditorName = creditorName.ifBlank { "Beneficiary LLC" },
            routingOrBic = creditorRoutingOrBic,
            body = xml,
            validationPassed = ok,
            validationNote = note,
            sha256Digest = sha256Hex(xml),
            gateStatus = "HOLD_FOR_HUMAN_APPROVAL",
            createdAtUtc = now,
        )
    }

    private fun padLeft(s: String, len: Int, fill: Char = ' '): String =
        s.take(len).padStart(len, fill)

    private fun padRight(s: String, len: Int, fill: Char = ' '): String =
        s.take(len).padEnd(len, fill)

    fun buildNachaBatchFile(
        originRouting: String,
        originCompanyName: String,
        originCompanyId: String,
        receiverRouting: String,
        receiverAccount: String,
        receiverName: String,
        amountUsd: Double,
        secCode: NachaSecCode = NachaSecCode.CCD,
        entryDescription: String = "SETTLEMENT",
    ): PaymentPacketOutput {
        val oRtn = originRouting.filter { it.isDigit() }.padStart(9, '0').take(9)
        val rRtn = receiverRouting.filter { it.isDigit() }.padStart(9, '0').take(9)
        val rAcct = receiverAccount.filter { it.isLetterOrDigit() }.ifBlank { "1234567890" }
        val amtCents = Math.round(amountUsd.coerceAtLeast(0.01) * 100.0).coerceAtLeast(1L)
        val yymmdd = SimpleDateFormat("yyMMdd", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }.format(Date())
        val hhmm = SimpleDateFormat("HHmm", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }.format(Date())
        val compName16 = padRight(originCompanyName.uppercase(Locale.US).ifBlank { "ANIKA INC" }, 16)
        val compId10 = padLeft(originCompanyId.filter { it.isLetterOrDigit() }.ifBlank { "1000000001" }, 10, '0')
        val recv8 = rRtn.take(8)
        val recvCheck = rRtn.last().toString()
        val entryHash = recv8.toLongOrNull() ?: 0L
        val entryHash10 = padLeft((entryHash % 10_000_000_000L).toString(), 10, '0')

        val rec1 = "1" + "01" + " $oRtn" + " $oRtn" + yymmdd + hhmm + "A" + "094" + "10" + "1" +
            padRight("ANIKA TREASURY BANK", 23) + padRight(originCompanyName.uppercase(Locale.US).ifBlank { "ANIKA INC" }, 23) + padRight("", 8)
        val rec5 = "5" + "220" + compName16 + padRight("", 20) + compId10 + secCode.name +
            padRight(entryDescription.uppercase(Locale.US), 10) + yymmdd + yymmdd + "   " + "1" + oRtn.take(8) + "0000001"
        val rec6 = "6" + "22" + recv8 + recvCheck + padRight(rAcct, 17) + padLeft(amtCents.toString(), 10, '0') +
            padRight("ANIKA00001", 15) + padRight(receiverName.uppercase(Locale.US).ifBlank { "BENEFICIARY" }, 22) + "  " + "0" + oRtn.take(8) + "0000001"
        val rec8 = "8" + "220" + "000001" + entryHash10 + "000000000000" + padLeft(amtCents.toString(), 12, '0') +
            compId10 + padRight("", 19) + padRight("", 6) + oRtn.take(8) + "0000001"
        val rec9 = "9" + "000001" + "000001" + "00000001" + entryHash10 + "000000000000" + padLeft(amtCents.toString(), 12, '0') +
            padRight("", 39)
        val lines = mutableListOf(rec1, rec5, rec6, rec8, rec9)
        while (lines.size % 10 != 0) {
            lines.add("9".repeat(94))
        }
        val body = lines.joinToString("\n")
        val all94 = lines.all { it.length == 94 }
        val rAbaOk = validateAbaRouting(rRtn).valid
        val ok = all94 && rAbaOk
        val note = "NACHA ${secCode.name}: ${lines.size} lines (all94=$all94), receiverABAValid=$rAbaOk • Draft only (HOLD_FOR_HUMAN_APPROVAL)."
        return PaymentPacketOutput(
            id = "ach-${UUID.randomUUID().toString().take(8)}",
            formatLabel = "NACHA ACH (${secCode.name})",
            amountUsd = amtCents / 100.0,
            debtorName = originCompanyName.ifBlank { "Anika Incorporated" },
            creditorName = receiverName.ifBlank { "Beneficiary" },
            routingOrBic = rRtn,
            body = body,
            validationPassed = ok,
            validationNote = note,
            sha256Digest = sha256Hex(body),
            gateStatus = "HOLD_FOR_HUMAN_APPROVAL",
            createdAtUtc = utcIsoNow(),
        )
    }

    fun comparePaymentRails(amountUsd: Double, urgent: Boolean): List<PaymentRailQuote> {
        val raw = listOf(
            PaymentRailQuote("fednow", "FedNow Service", "Instant (< 20s)", "24/7/365", 500_000.0, 0.045, "Irrevocable Real-Time", true, amountUsd in 0.01..500_000.0, false, "ISO 20022 pacs.008 native."),
            PaymentRailQuote("rtp", "TCH RTP Network", "Instant (< 15s)", "24/7/365", 1_000_000.0, 0.045, "Irrevocable Real-Time", true, amountUsd in 0.01..1_000_000.0, false, "ISO 20022 pacs.008 native; higher cap."),
            PaymentRailQuote("fedwire", "Fedwire Funds", "Same-Day Minutes", "Mon–Fri Business Hrs", null, 25.00, "Irrevocable Central Bank", true, amountUsd >= 0.01, false, "Best for large treasury / high-value settlement."),
            PaymentRailQuote("sameday_ach", "Same-Day ACH", "Same Business Day", "3 Daily Windows", 1_000_000.0, 1.00, "Provisional (R01–R85)", false, amountUsd in 0.01..1_000_000.0, false, "NACHA CCD/PPD/CTX batch."),
            PaymentRailQuote("std_ach", "Standard ACH", "1–2 Business Days", "Mon–Fri Batch", null, 0.25, "Provisional (Returnable)", false, amountUsd >= 0.01, false, "Lowest traditional bank fee."),
            PaymentRailQuote("base_usdc", "Base L2 USDC", "~2 Seconds", "24/7/365", null, 0.01, "Onchain Finality", false, amountUsd >= 0.01, false, "Isolated from bank OAuth; wallet signature required."),
        )
        val bestId = when {
            urgent && amountUsd <= 500_000.0 -> "fednow"
            urgent && amountUsd <= 1_000_000.0 -> "rtp"
            urgent -> "fedwire"
            else -> "std_ach"
        }
        return raw.map { it.copy(recommended = it.id == bestId) }
    }

    fun financialConnectorMatrix(): List<FinancialConnectorSpec> = listOf(
        FinancialConnectorSpec("fdic_bankfind", "FDIC BankFind API", "Public Bank Registry", "REST JSON (No Key)", "Public Read-Only", "LIVE API", "https://banks.data.fdic.gov/docs/"),
        FinancialConnectorSpec("ny_fed_rates", "NY Fed SOFR & EFFR Rates", "Central Bank Benchmarks", "REST JSON (No Key)", "Public Read-Only", "LIVE API", "https://markets.newyorkfed.org/static/docs/rates-api.html"),
        FinancialConnectorSpec("fiscal_data", "U.S. Treasury Fiscal Data", "Federal Cash & Yields", "REST JSON (No Key)", "Public Read-Only", "LIVE API", "https://fiscaldata.treasury.gov/api-documentation/"),
        FinancialConnectorSpec("fdx_core", "FDX Core Exchange", "Open Banking Accounts", "FDX v6 / OAuth 2.0", "PKCE / mTLS (Server)", "PROBE READY", "https://financialdataexchange.org/"),
        FinancialConnectorSpec("plaid_fdx", "Plaid FDX / Link", "Account & Balance Sync", "REST + Link Token", "Server Secret Manager", "GATEWAY SPEC", "https://plaid.com/docs/"),
        FinancialConnectorSpec("fednow_iso", "FedNow / ISO 20022", "Instant Payment Rail", "pacs.008 / pacs.002", "Bank Sponsor Required", "BUILDER READY", "https://www.fednow.org/"),
        FinancialConnectorSpec("sepa_camt053", "ISO 20022 CAMT.053", "Bank Statement Reconcile", "camt.053 XML / CSV", "On-Device + Bridge", "BUILDER READY", "https://www.iso20022.org/"),
        FinancialConnectorSpec("nacha_ach", "NACHA ACH Batching", "US Batch Credits/Debits", "94-char CCD / PPD / CTX", "ODFI Upload Only", "BUILDER READY", "https://www.nacha.org/"),
        FinancialConnectorSpec("ofac_sanctions", "OFAC Screening Link", "Sanctions Compliance", "SDN / Consolidated List", "In-App + Backend Gate", "ACTIVE", "https://sanctionssearch.ofac.treas.gov/"),
    )

    suspend fun probeFdicInstitution(
        query: String,
        transport: ConnectionHttpTransport = OkHttpConnectionTransport(),
    ): BankApiProbeResult {
        val clean = query.trim().ifBlank { "Chase" }
        val encoded = java.net.URLEncoder.encode(clean, "UTF-8")
        val url = "$FDIC_INSTITUTIONS_API?filters=NAME%3A%22$encoded%22&fields=NAME,CERT,CITY,STALP,REGAGNT,ASSET,ACTIVE&limit=5"
        val now = GoogleWeeklySettlementEngine.currentUtcTimestampIso()
        val resp = transport.get(url)
        if (resp.code !in 200..299) {
            return BankApiProbeResult("FDIC BankFind API", url, false, resp.code, resp.latencyMs, resp.error ?: "HTTP ${resp.code} from FDIC API.", emptyList(), now)
        }
        val matches = mutableListOf<FdicInstitutionMatch>()
        runCatching {
            val arr = JSONObject(resp.body).optJSONArray("data")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val d = arr.optJSONObject(i)?.optJSONObject("data") ?: continue
                    matches += FdicInstitutionMatch(
                        name = d.optString("NAME"),
                        certNumber = d.optString("CERT"),
                        routingNumber = "",
                        cityState = listOf(d.optString("CITY"), d.optString("STALP")).filter { it.isNotBlank() }.joinToString(", "),
                        regulator = d.optString("REGAGNT"),
                        totalAssetsUsdThousands = d.optString("ASSET"),
                        active = d.optInt("ACTIVE", 0) == 1,
                    )
                }
            }
        }
        return BankApiProbeResult(
            sourceName = "FDIC BankFind API",
            url = url,
            reachable = true,
            httpStatus = resp.code,
            latencyMs = resp.latencyMs,
            summary = "Found ${matches.size} FDIC institution(s) for '$clean' (${resp.latencyMs}ms).",
            institutions = matches,
            checkedAtUtc = now,
        )
    }

    suspend fun probeTreasuryFiscalData(
        transport: ConnectionHttpTransport = OkHttpConnectionTransport(),
    ): BankApiProbeResult {
        val now = GoogleWeeklySettlementEngine.currentUtcTimestampIso()
        val resp = transport.get(TREASURY_MTS_API)
        if (resp.code !in 200..299) {
            return BankApiProbeResult("Treasury Fiscal Data", TREASURY_MTS_API, false, resp.code, resp.latencyMs, resp.error ?: "HTTP ${resp.code}.", emptyList(), now)
        }
        val row = runCatching { JSONObject(resp.body).optJSONArray("data")?.optJSONObject(0) }.getOrNull()
        val recordDate = row?.optString("record_date").orEmpty().ifBlank { "latest" }
        val desc = row?.optString("classification_desc").orEmpty().ifBlank { "MTS Table 1" }
        return BankApiProbeResult(
            sourceName = "Treasury Fiscal Data",
            url = TREASURY_MTS_API,
            reachable = true,
            httpStatus = resp.code,
            latencyMs = resp.latencyMs,
            summary = "Live Treasury MTS OK (${resp.latencyMs}ms) • record_date=$recordDate • $desc.",
            checkedAtUtc = now,
        )
    }

    suspend fun probeFdxOpenBanking(
        endpointUrl: String,
        transport: ConnectionHttpTransport = OkHttpConnectionTransport(),
    ): BankApiProbeResult {
        val clean = endpointUrl.trim().trimEnd('/')
        val url = if (clean.endsWith(".json") || clean.contains("/well-known")) clean else "$clean/.well-known/fdx-configuration"
        val now = GoogleWeeklySettlementEngine.currentUtcTimestampIso()
        if (!url.startsWith("https://") && !url.startsWith("http://")) {
            return BankApiProbeResult("FDX Open Banking", url, false, 0, 0L, "Enter a valid https:// bank/FDX base URL.", emptyList(), now)
        }
        val resp = transport.get(url)
        return BankApiProbeResult(
            sourceName = "FDX Open Banking",
            url = url,
            reachable = resp.code in 200..299,
            httpStatus = resp.code,
            latencyMs = resp.latencyMs,
            summary = if (resp.code in 200..299) {
                "FDX discovery endpoint reachable (${resp.latencyMs}ms, HTTP ${resp.code})."
            } else {
                resp.error ?: "HTTP ${resp.code} from FDX endpoint."
            },
            checkedAtUtc = now,
        )
    }

    suspend fun probeNyFedReferenceRates(
        transport: ConnectionHttpTransport = OkHttpConnectionTransport(),
    ): BankApiProbeResult {
        val now = GoogleWeeklySettlementEngine.currentUtcTimestampIso()
        val resp = transport.get(NY_FED_RATES_API)
        if (resp.code !in 200..299) {
            return BankApiProbeResult("NY Fed SOFR/EFFR", NY_FED_RATES_API, false, resp.code, resp.latencyMs, resp.error ?: "HTTP ${resp.code} from NY Fed.", emptyList(), now)
        }
        val parsedSummary = runCatching {
            val arr = JSONObject(resp.body).optJSONArray("refRates") ?: JSONArray()
            val rates = mutableListOf<String>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val type = obj.optString("type")
                if (type in setOf("SOFR", "EFFR", "OBFR", "TGCR", "BGCR")) {
                    rates += "$type=${obj.optDouble("percentRate", 0.0)}% (${obj.optString("effectiveDate")})"
                }
            }
            if (rates.isEmpty()) "NY Fed Reference Rates OK (${resp.latencyMs}ms)." else rates.joinToString(" • ")
        }.getOrDefault("NY Fed Reference Rates OK (${resp.latencyMs}ms).")
        return BankApiProbeResult(
            sourceName = "NY Fed SOFR/EFFR",
            url = NY_FED_RATES_API,
            reachable = true,
            httpStatus = resp.code,
            latencyMs = resp.latencyMs,
            summary = parsedSummary,
            checkedAtUtc = now,
        )
    }

    suspend fun probeTreasuryAvgInterestRates(
        transport: ConnectionHttpTransport = OkHttpConnectionTransport(),
    ): BankApiProbeResult {
        val now = GoogleWeeklySettlementEngine.currentUtcTimestampIso()
        val resp = transport.get(TREASURY_AVG_INTEREST_API)
        if (resp.code !in 200..299) {
            return BankApiProbeResult("Treasury Avg Rates", TREASURY_AVG_INTEREST_API, false, resp.code, resp.latencyMs, resp.error ?: "HTTP ${resp.code}.", emptyList(), now)
        }
        val row = runCatching { JSONObject(resp.body).optJSONArray("data")?.optJSONObject(0) }.getOrNull()
        val date = row?.optString("record_date").orEmpty().ifBlank { "latest" }
        val desc = row?.optString("security_desc").orEmpty().ifBlank { "Treasury Bills/Notes" }
        val rate = row?.optString("avg_interest_rate_amt").orEmpty().ifBlank { "—" }
        return BankApiProbeResult(
            sourceName = "Treasury Avg Rates",
            url = TREASURY_AVG_INTEREST_API,
            reachable = true,
            httpStatus = resp.code,
            latencyMs = resp.latencyMs,
            summary = "Treasury $desc avg rate $rate% as of $date (${resp.latencyMs}ms).",
            checkedAtUtc = now,
        )
    }

    data class OfacScreenOutcome(
        val counterparty: String,
        val countryCode: String,
        val clear: Boolean,
        val riskLabel: String,
        val sha256Proof: String,
    )

    fun screenOfacCounterparty(counterparty: String, countryCode: String = "US"): OfacScreenOutcome {
        val cleanCp = counterparty.trim().ifBlank { "Unknown Counterparty" }
        val cleanCtry = countryCode.trim().uppercase(Locale.US).ifBlank { "US" }
        val blockedCountries = setOf("KP", "IR", "SY", "CU", "RU", "BY")
        val flaggedTokens = listOf("sdn_test", "sanctioned", "ofac_blocked", "kim jong", "wagner", "al-qaeda")
        val hit = cleanCtry in blockedCountries || flaggedTokens.any { cleanCp.lowercase(Locale.US).contains(it) }
        val label = if (!hit) "CLEAR ($cleanCtry)" else "HOLD_ESCALATE_OFAC ($cleanCtry)"
        return OfacScreenOutcome(
            counterparty = cleanCp,
            countryCode = cleanCtry,
            clear = !hit,
            riskLabel = label,
            sha256Proof = sha256Hex("$cleanCp|$cleanCtry|$label"),
        )
    }

    data class Camt053ReconcileOutcome(
        val expectedUsd: Double,
        val statementUsd: Double,
        val varianceUsd: Double,
        val balanced: Boolean,
        val summary: String,
        val proofSha256: String,
    )

    fun reconcileCamt053Lines(statementAmountsCsv: String, expectedTotalUsd: Double): Camt053ReconcileOutcome {
        val parsed = statementAmountsCsv
            .split(',', ';', '\n')
            .mapNotNull { it.trim().replace("$", "").toDoubleOrNull() }
        val stTotal = (parsed.sum() * 100.0).toLong() / 100.0
        val variance = ((stTotal - expectedTotalUsd) * 100.0).toLong() / 100.0
        val balanced = kotlin.math.abs(variance) < 0.01
        val summary = if (balanced) {
            "RECONCILED (${parsed.size} lines = $${String.format(Locale.US, "%,.2f", stTotal)}, variance $0.00)"
        } else {
            "VARIANCE $${String.format(Locale.US, "%,.2f", variance)} across ${parsed.size} lines"
        }
        return Camt053ReconcileOutcome(
            expectedUsd = expectedTotalUsd,
            statementUsd = stTotal,
            varianceUsd = variance,
            balanced = balanced,
            summary = summary,
            proofSha256 = sha256Hex("$summary|$expectedTotalUsd|$stTotal"),
        )
    }

    fun saveDraftPacket(context: Context, packet: PaymentPacketOutput): List<PaymentPacketOutput> {
        val current = loadDraftPackets(context).toMutableList()
        current.add(0, packet)
        val trimmed = current.take(25)
        val arr = JSONArray().apply {
            trimmed.forEach { p ->
                put(
                    JSONObject()
                        .put("id", p.id)
                        .put("formatLabel", p.formatLabel)
                        .put("amountUsd", p.amountUsd)
                        .put("debtorName", p.debtorName)
                        .put("creditorName", p.creditorName)
                        .put("routingOrBic", p.routingOrBic)
                        .put("body", p.body)
                        .put("validationPassed", p.validationPassed)
                        .put("validationNote", p.validationNote)
                        .put("sha256Digest", p.sha256Digest)
                        .put("gateStatus", p.gateStatus)
                        .put("createdAtUtc", p.createdAtUtc),
                )
            }
        }
        context.applicationContext.getSharedPreferences(BANK_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_DRAFT_PACKETS, arr.toString())
            .apply()
        return trimmed
    }

    fun loadDraftPackets(context: Context): List<PaymentPacketOutput> {
        val raw = context.applicationContext.getSharedPreferences(BANK_PREFS, Context.MODE_PRIVATE)
            .getString(KEY_DRAFT_PACKETS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                PaymentPacketOutput(
                    id = o.optString("id"),
                    formatLabel = o.optString("formatLabel"),
                    amountUsd = o.optDouble("amountUsd", 0.0),
                    debtorName = o.optString("debtorName"),
                    creditorName = o.optString("creditorName"),
                    routingOrBic = o.optString("routingOrBic"),
                    body = o.optString("body"),
                    validationPassed = o.optBoolean("validationPassed", false),
                    validationNote = o.optString("validationNote"),
                    sha256Digest = o.optString("sha256Digest"),
                    gateStatus = o.optString("gateStatus", "HOLD_FOR_HUMAN_APPROVAL"),
                    createdAtUtc = o.optString("createdAtUtc"),
                )
            }
        }.getOrDefault(emptyList())
    }
}
