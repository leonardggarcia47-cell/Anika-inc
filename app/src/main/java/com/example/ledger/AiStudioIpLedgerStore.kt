package com.example.ledger

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

interface AiStudioIpLedgerStore {
    fun load(): AiStudioIpLedgerSnapshot
    fun save(snapshot: AiStudioIpLedgerSnapshot)
}

class InMemoryAiStudioIpLedgerStore(
    initial: AiStudioIpLedgerSnapshot = AiStudioIpLedgerSnapshot(
        entries = AiStudioIpLedgerEngine.defaultAiStudioIpEntries(),
        events = emptyList(),
    ),
) : AiStudioIpLedgerStore {
    private var snapshot: AiStudioIpLedgerSnapshot = initial

    override fun load(): AiStudioIpLedgerSnapshot = snapshot
    override fun save(snapshot: AiStudioIpLedgerSnapshot) {
        this.snapshot = snapshot
    }
}

class PrefsAiStudioIpLedgerStore(context: Context) : AiStudioIpLedgerStore {
    private val prefs = context.applicationContext.getSharedPreferences(
        "anika_ai_studio_ip_ledger",
        Context.MODE_PRIVATE,
    )

    override fun load(): AiStudioIpLedgerSnapshot {
        val entriesJson = prefs.getString(KEY_ENTRIES_JSON, null)
        val eventsJson = prefs.getString(KEY_EVENTS_JSON, null)
        val entries = if (entriesJson == null) {
            AiStudioIpLedgerEngine.defaultAiStudioIpEntries().also { seeded ->
                saveEntriesOnly(seeded)
            }
        } else {
            parseEntries(entriesJson)
        }
        val events = if (eventsJson.isNullOrBlank()) emptyList() else parseEvents(eventsJson)
        return AiStudioIpLedgerSnapshot(entries = entries, events = events)
    }

    override fun save(snapshot: AiStudioIpLedgerSnapshot) {
        prefs.edit()
            .putString(KEY_ENTRIES_JSON, encodeEntries(snapshot.entries))
            .putString(KEY_EVENTS_JSON, encodeEvents(snapshot.events))
            .apply()
    }

    private fun saveEntriesOnly(entries: List<AiStudioIpLedgerEntry>) {
        prefs.edit()
            .putString(KEY_ENTRIES_JSON, encodeEntries(entries))
            .apply()
    }

    private fun encodeEntries(entries: List<AiStudioIpLedgerEntry>): String {
        val arr = JSONArray()
        entries.forEach { e ->
            arr.put(
                JSONObject().apply {
                    put("id", e.id)
                    put("title", e.title)
                    put("description", e.description)
                    put("origin", e.origin.name)
                    put("sourceModule", e.sourceModule)
                    put("createdOnAiStudioUtc", e.createdOnAiStudioUtc)
                    put("updatedAtUtc", e.updatedAtUtc)
                    put("creatorAttribution", e.creatorAttribution)
                    put("contractOrRef", e.contractOrRef)
                    put("tokenStandard", e.tokenStandard)
                    put("valuationMethod", e.valuationMethod.name)
                    put("estimatedValueUsd", e.estimatedValueUsd)
                    put("aiAdvisoryValueUsd", e.aiAdvisoryValueUsd ?: JSONObject.NULL)
                    put("incomingRoyaltyRatePercent", e.incomingRoyaltyRatePercent)
                    put("creatorPayoutPercent", e.creatorPayoutPercent)
                    put("copyrightStatus", e.copyrightStatus)
                    put("linkedSourceId", e.linkedSourceId ?: JSONObject.NULL)
                    put("provenanceSha256", e.provenanceSha256)
                },
            )
        }
        return arr.toString()
    }

    private fun parseEntries(raw: String): List<AiStudioIpLedgerEntry> = runCatching {
        val arr = JSONArray(raw)
        buildList {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(
                    AiStudioIpLedgerEntry(
                        id = o.getString("id"),
                        title = o.getString("title"),
                        description = o.optString("description"),
                        origin = IpAssetOrigin.entries.firstOrNull { it.name == o.optString("origin") } ?: IpAssetOrigin.AI_STUDIO_APP,
                        sourceModule = o.optString("sourceModule"),
                        createdOnAiStudioUtc = o.optString("createdOnAiStudioUtc"),
                        updatedAtUtc = o.optString("updatedAtUtc"),
                        creatorAttribution = o.optString("creatorAttribution", "Leonard Garcia / Anika Incorporated"),
                        contractOrRef = o.optString("contractOrRef"),
                        tokenStandard = o.optString("tokenStandard", "OFF-CHAIN DEED"),
                        valuationMethod = IpValuationMethod.entries.firstOrNull { it.name == o.optString("valuationMethod") } ?: IpValuationMethod.OWNER_DECLARED,
                        estimatedValueUsd = o.optDouble("estimatedValueUsd", 0.0),
                        aiAdvisoryValueUsd = if (o.isNull("aiAdvisoryValueUsd")) null else o.optDouble("aiAdvisoryValueUsd"),
                        incomingRoyaltyRatePercent = o.optDouble("incomingRoyaltyRatePercent", 10.0),
                        creatorPayoutPercent = o.optDouble("creatorPayoutPercent", 100.0),
                        copyrightStatus = o.optString("copyrightStatus", "Human-Authored / Trade Secret"),
                        linkedSourceId = if (o.isNull("linkedSourceId")) null else o.optString("linkedSourceId"),
                        provenanceSha256 = o.optString("provenanceSha256"),
                    ),
                )
            }
        }
    }.getOrElse { AiStudioIpLedgerEngine.defaultAiStudioIpEntries() }

    private fun encodeEvents(events: List<IpRoyaltyPayoutEvent>): String {
        val arr = JSONArray()
        events.forEach { ev ->
            arr.put(
                JSONObject().apply {
                    put("id", ev.id)
                    put("ipEntryId", ev.ipEntryId)
                    put("ipTitle", ev.ipTitle)
                    put("timestampUtc", ev.timestampUtc)
                    put("counterparty", ev.counterparty)
                    put("eventType", ev.eventType.name)
                    put("grossBaseUsd", ev.grossBaseUsd)
                    put("royaltyRatePercent", ev.royaltyRatePercent)
                    put("incomingRoyaltyUsd", ev.incomingRoyaltyUsd)
                    put("creatorPaidOutUsd", ev.creatorPaidOutUsd)
                    put("settlementRail", ev.settlementRail)
                    put("txOrInvoiceRef", ev.txOrInvoiceRef)
                    put("status", ev.status.name)
                    put("notes", ev.notes)
                    put("previousEventHash", ev.previousEventHash)
                    put("entryHashSha256", ev.entryHashSha256)
                },
            )
        }
        return arr.toString()
    }

    private fun parseEvents(raw: String): List<IpRoyaltyPayoutEvent> = runCatching {
        val arr = JSONArray(raw)
        buildList {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(
                    IpRoyaltyPayoutEvent(
                        id = o.getString("id"),
                        ipEntryId = o.getString("ipEntryId"),
                        ipTitle = o.optString("ipTitle"),
                        timestampUtc = o.optString("timestampUtc"),
                        counterparty = o.optString("counterparty"),
                        eventType = IpLedgerEventType.entries.firstOrNull { it.name == o.optString("eventType") } ?: IpLedgerEventType.ROYALTY_ACCRUED,
                        grossBaseUsd = o.optDouble("grossBaseUsd", 0.0),
                        royaltyRatePercent = o.optDouble("royaltyRatePercent", 0.0),
                        incomingRoyaltyUsd = o.optDouble("incomingRoyaltyUsd", 0.0),
                        creatorPaidOutUsd = o.optDouble("creatorPaidOutUsd", 0.0),
                        settlementRail = o.optString("settlementRail", "Local Accounting Entry"),
                        txOrInvoiceRef = o.optString("txOrInvoiceRef"),
                        status = IpPayoutStatus.entries.firstOrNull { it.name == o.optString("status") } ?: IpPayoutStatus.ACCRUED,
                        notes = o.optString("notes"),
                        previousEventHash = o.optString("previousEventHash", AiStudioIpLedgerEngine.GENESIS_HASH),
                        entryHashSha256 = o.optString("entryHashSha256"),
                    ),
                )
            }
        }
    }.getOrElse { emptyList() }

    companion object {
        private const val KEY_ENTRIES_JSON = "entries_json"
        private const val KEY_EVENTS_JSON = "events_json"
    }
}
