package com.example.tokenization

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

interface TokenizationStore {
    fun loadProposals(): List<CreatorRightsProposalRecord>
    fun saveProposals(items: List<CreatorRightsProposalRecord>)
    fun loadTokenizedAssets(): List<TokenizedAssetDraft>
    fun saveTokenizedAssets(items: List<TokenizedAssetDraft>)
}

class InMemoryTokenizationStore : TokenizationStore {
    private var proposals: List<CreatorRightsProposalRecord> = emptyList()
    private var assets: List<TokenizedAssetDraft> = emptyList()

    override fun loadProposals(): List<CreatorRightsProposalRecord> = proposals
    override fun saveProposals(items: List<CreatorRightsProposalRecord>) {
        proposals = items
    }

    override fun loadTokenizedAssets(): List<TokenizedAssetDraft> = assets
    override fun saveTokenizedAssets(items: List<TokenizedAssetDraft>) {
        assets = items
    }
}

class PrefsTokenizationStore(context: Context) : TokenizationStore {
    private val prefs = context.applicationContext.getSharedPreferences(
        "anika_tokenization_studio",
        Context.MODE_PRIVATE,
    )

    override fun loadProposals(): List<CreatorRightsProposalRecord> {
        val raw = prefs.getString("proposals_json", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val action = ClankerRightsAction.entries.firstOrNull { it.name == o.optString("action") }
                        ?: ClankerRightsAction.PROPOSE_TRANSFER
                    val status = GovernanceProposalStatus.entries.firstOrNull { it.name == o.optString("status") }
                        ?: GovernanceProposalStatus.STAGED_LOCAL
                    add(
                        CreatorRightsProposalRecord(
                            id = o.optString("id"),
                            action = action,
                            chainId = o.optLong("chainId", 8453L),
                            tokenAddress = o.optString("tokenAddress"),
                            newAdminAddress = o.optString("newAdminAddress"),
                            calldataHex = o.optString("calldataHex"),
                            eip681Uri = o.optString("eip681Uri"),
                            status = status,
                            walletTxHash = o.optString("walletTxHash").ifBlank { null },
                            createdAtUtc = o.optString("createdAtUtc"),
                            notes = o.optString("notes"),
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    override fun saveProposals(items: List<CreatorRightsProposalRecord>) {
        val arr = JSONArray()
        items.take(100).forEach { p ->
            arr.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("action", p.action.name)
                    put("chainId", p.chainId)
                    put("tokenAddress", p.tokenAddress)
                    put("newAdminAddress", p.newAdminAddress)
                    put("calldataHex", p.calldataHex)
                    put("eip681Uri", p.eip681Uri)
                    put("status", p.status.name)
                    put("walletTxHash", p.walletTxHash.orEmpty())
                    put("createdAtUtc", p.createdAtUtc)
                    put("notes", p.notes)
                },
            )
        }
        prefs.edit().putString("proposals_json", arr.toString()).apply()
    }

    override fun loadTokenizedAssets(): List<TokenizedAssetDraft> {
        val raw = prefs.getString("assets_json", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val category = TokenizedAssetCategory.entries.firstOrNull { it.name == o.optString("category") }
                        ?: TokenizedAssetCategory.PATENT_DOCKET
                    val standard = TokenizedAssetStandard.entries.firstOrNull { it.name == o.optString("standard") }
                        ?: TokenizedAssetStandard.ERC721
                    add(
                        TokenizedAssetDraft(
                            id = o.optString("id"),
                            title = o.optString("title"),
                            category = category,
                            standard = standard,
                            contractAddress = o.optString("contractAddress"),
                            tokenId = o.optString("tokenId", "1"),
                            symbol = o.optString("symbol", "ANIKA-IP"),
                            ownerWallet = o.optString("ownerWallet"),
                            valuationUsd = o.optDouble("valuationUsd", 0.0),
                            borrowingBaseUsd = o.optDouble("borrowingBaseUsd", 0.0),
                            incomingRoyaltyBps = o.optInt("incomingRoyaltyBps", 1000),
                            provenanceSha256 = o.optString("provenanceSha256"),
                            metadataJson = o.optString("metadataJson"),
                            sentToCollateralWallet = o.optBoolean("sentToCollateralWallet", false),
                            createdAtUtc = o.optString("createdAtUtc"),
                            notes = o.optString("notes"),
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    override fun saveTokenizedAssets(items: List<TokenizedAssetDraft>) {
        val arr = JSONArray()
        items.take(100).forEach { a ->
            arr.put(
                JSONObject().apply {
                    put("id", a.id)
                    put("title", a.title)
                    put("category", a.category.name)
                    put("standard", a.standard.name)
                    put("contractAddress", a.contractAddress)
                    put("tokenId", a.tokenId)
                    put("symbol", a.symbol)
                    put("ownerWallet", a.ownerWallet)
                    put("valuationUsd", a.valuationUsd)
                    put("borrowingBaseUsd", a.borrowingBaseUsd)
                    put("incomingRoyaltyBps", a.incomingRoyaltyBps)
                    put("provenanceSha256", a.provenanceSha256)
                    put("metadataJson", a.metadataJson)
                    put("sentToCollateralWallet", a.sentToCollateralWallet)
                    put("createdAtUtc", a.createdAtUtc)
                    put("notes", a.notes)
                },
            )
        }
        prefs.edit().putString("assets_json", arr.toString()).apply()
    }
}
