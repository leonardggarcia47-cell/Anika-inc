package com.example.wallet

import com.example.data.model.AnikaSeedData
import com.example.data.model.PartnershipAgreement
import com.example.data.model.TradingSkill
import java.util.Locale

object AnikaWebPortalBuilder {

    fun buildPortalHtml(
        operatorName: String,
        ensName: String,
        walletAddress: String,
        coinbaseInfra: CoinbaseInfrastructureSnapshot?,
        ethPriceUsd: Double?,
        agreements: List<PartnershipAgreement>,
        skills: List<TradingSkill>,
        publisherConfig: SelfPublisherConfig = SelfPublisherConfig(),
        bundleReport: SelfPublisherBundleReport? = null,
    ): String {
        val ethSpot = coinbaseInfra?.ethQuote?.spotUsd ?: ethPriceUsd ?: 0.0
        val btcSpot = coinbaseInfra?.btcSpotUsd ?: 0.0
        val solSpot = coinbaseInfra?.solSpotUsd ?: 0.0
        val blockNum = coinbaseInfra?.baseBlockNumber ?: 0L
        val gasGwei = coinbaseInfra?.baseGasGwei ?: 0.02
        val updatedUtc = coinbaseInfra?.fetchedAtUtc ?: "Live telemetry pending refresh"
        val resolvedReport = bundleReport ?: SelfPublisherEngine.buildBundleReport(
            context = null,
            config = publisherConfig,
            agreements = agreements,
            skills = skills,
            walletAddress = walletAddress,
        )

        val pillarsHtml = SelfPublisherEngine.ownershipPillars.joinToString("\n") { p ->
            """
            <div class="card">
              <div class="row">
                <strong>${escapeHtml(p.partnerTitle)}</strong>
                <span class="badge">${String.format(Locale.US, "%.1f%%", p.royaltyPercent)}</span>
              </div>
              <div class="meta">Ownership: ${escapeHtml(p.ownershipRetention)}</div>
              <p>${escapeHtml(p.technicalScope)}</p>
              <div class="meta">Settlement Rail: ${escapeHtml(p.settlementRail)}</div>
            </div>
            """.trimIndent()
        }

        val archHtml = SelfPublisherEngine.architectureLayers.joinToString("\n") { layer ->
            """
            <div class="card">
              <strong>${escapeHtml(layer.layerName)}</strong>
              <div class="meta">Standard Chatbox: ${escapeHtml(layer.standardChatbot)}</div>
              <p>Anika Agent Platform: ${escapeHtml(layer.anikaAgentPlatform)}</p>
            </div>
            """.trimIndent()
        }

        val agreementsHtml = if (agreements.isEmpty()) {
            "<div class=\"card\">No custom user-authored drafts synced yet; template 5-Pillar Ownership Charter is active above.</div>"
        } else {
            agreements.joinToString("\n") { ag ->
                val statusLabel = escapeHtml(ag.status)
                val sigInfo = if (ag.selfSignatureHex.isNotBlank()) {
                    "<div class=\"meta\">EIP-191 Self-Attestation: <code>${escapeHtml(ag.selfSignatureHex.take(26))}...</code></div>"
                } else {
                    ""
                }
                """
                <div class="card">
                  <div class="row">
                    <strong>${escapeHtml(ag.partnerName)}</strong>
                    <span class="badge">${String.format(Locale.US, "%.1f%%", ag.royaltyPercent)} ROYALTY</span>
                  </div>
                  <div class="meta">Beneficiary: ${escapeHtml(ag.beneficiary)} • Status: $statusLabel</div>
                  <p>${escapeHtml(ag.servicesGranted)}</p>
                  <div class="meta">Rail: ${escapeHtml(ag.settlementRail)}</div>
                  $sigInfo
                </div>
                """.trimIndent()
            }
        }

        val skillsHtml = if (skills.isEmpty()) {
            "<div class=\"card\">No Gen-5 Coinbase skills synced yet. Generate a skill from live Coinbase data to auto-convey to mobile AgentWallet.</div>"
        } else {
            skills.joinToString("\n") { sk ->
                val badge = if (sk.conveyedToPhone) "CONVEYED TO PHONE" else escapeHtml(sk.riskLevel)
                """
                <div class="card">
                  <div class="row">
                    <strong>${escapeHtml(sk.title)}</strong>
                    <span class="badge">$badge</span>
                  </div>
                  <div class="meta">Pair: ${escapeHtml(sk.pair)} • Cap: $${String.format(Locale.US, "%.0f", sk.maxTradeUsd)} • Slippage: ${sk.maxSlippageBps} bps</div>
                  <p>${escapeHtml(sk.strategySummary)}</p>
                  <div class="meta">Coinbase Trigger: ${escapeHtml(sk.coinbaseTriggerRule)}</div>
                  <div class="meta">Base L2 Condition: ${escapeHtml(sk.baseChainCondition)}</div>
                </div>
                """.trimIndent()
            }
        }

        return """
<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="UTF-8" />
<meta name="viewport" content="width=device-width, initial-scale=1.0" />
<title>ANIKA INC • SELF-PUBLISHED NEXUS PORTAL</title>
<style>
  :root {
    --bg: #070709;
    --surface: #0f131b;
    --border: #253042;
    --lime: #d4ff00;
    --gold: #c6a664;
    --emerald: #0a9b74;
    --text: #f3f6fc;
    --muted: #9aa7bd;
  }
  * { box-sizing: border-box; margin: 0; padding: 0; }
  body {
    background: radial-gradient(circle at top right, rgba(198,166,100,0.12), transparent 40%), var(--bg);
    color: var(--text);
    font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace;
    line-height: 1.5;
    padding: 16px;
  }
  .wrap { max-width: 960px; margin: 0 auto; }
  .hero {
    border: 2px solid var(--gold);
    background: linear-gradient(135deg, #0b0e14, #121826);
    border-radius: 14px;
    padding: 18px;
    margin-bottom: 16px;
  }
  .eyebrow { color: var(--lime); font-size: 11px; letter-spacing: 0.1em; }
  h1 { font-size: 24px; margin: 6px 0; color: #fff; }
  .sub { font-size: 12px; color: var(--muted); }
  .chips { display: flex; flex-wrap: wrap; gap: 8px; margin-top: 12px; }
  .chip {
    background: rgba(212,255,0,0.1);
    border: 1px solid rgba(212,255,0,0.4);
    color: var(--lime);
    font-size: 11px;
    padding: 4px 8px;
    border-radius: 6px;
  }
  .grid {
    display: grid;
    grid-template-columns: repeat(auto-fit, minmax(180px, 1fr));
    gap: 10px;
    margin-bottom: 16px;
  }
  .metric {
    background: var(--surface);
    border: 1px solid var(--border);
    border-radius: 12px;
    padding: 12px;
  }
  .metric-label { font-size: 11px; color: var(--muted); }
  .metric-val { font-size: 18px; font-weight: 800; color: var(--lime); margin-top: 4px; }
  h2 {
    font-size: 14px;
    text-transform: uppercase;
    letter-spacing: 0.08em;
    color: var(--gold);
    margin: 18px 0 10px;
  }
  .card {
    background: var(--surface);
    border: 1px solid var(--border);
    border-radius: 12px;
    padding: 14px;
    margin-bottom: 10px;
  }
  .row { display: flex; justify-content: space-between; align-items: center; gap: 8px; flex-wrap: wrap; }
  .badge {
    background: rgba(10,155,116,0.2);
    border: 1px solid var(--emerald);
    color: #5ef2c5;
    font-size: 10px;
    padding: 2px 7px;
    border-radius: 6px;
    font-weight: 700;
  }
  .meta { font-size: 11px; color: var(--muted); margin-top: 4px; word-break: break-all; }
  p { font-size: 12px; margin-top: 6px; color: #dce4f2; }
  .actions { display: flex; flex-wrap: wrap; gap: 8px; margin-top: 12px; }
  .btn {
    display: inline-block;
    background: var(--lime);
    color: #000;
    font-weight: 800;
    font-size: 12px;
    padding: 9px 14px;
    border-radius: 8px;
    text-decoration: none;
    border: none;
    cursor: pointer;
  }
  .btn-outline {
    background: transparent;
    color: var(--lime);
    border: 1px solid var(--lime);
  }
  footer {
    margin-top: 20px;
    padding-top: 12px;
    border-top: 1px solid var(--border);
    font-size: 11px;
    color: var(--muted);
    text-align: center;
  }
</style>
</head>
<body>
<div class="wrap">
  <div class="hero">
    <div class="eyebrow">GEMINI ANIKA INC 7.9 • SELF-PUBLISHER (${escapeHtml(publisherConfig.independentBundleId)})</div>
    <h1>NEXUS ENGINE • ${escapeHtml(operatorName)}</h1>
    <div class="sub">ENS: ${escapeHtml(ensName)} • Base L2 Treasury: ${escapeHtml(walletAddress)}</div>
    <div class="chips">
      <span class="chip">BUILD: GEMINI ANIKA INC 7.9 (${escapeHtml(publisherConfig.versionLabel)})</span>
      <span class="chip">CREDENTIAL: ${escapeHtml(publisherConfig.publisherCredentialId)}</span>
      <span class="chip">KEY ALIAS: ${escapeHtml(publisherConfig.keyAlias)}</span>
      <span class="chip">BASE MAINNET 8453</span>
      <span class="chip">4-TOOL AGENT PLATFORM</span>
    </div>
    <div class="meta">Charter Digest: ${escapeHtml(resolvedReport.charterSha256Digest)}</div>
    <div class="meta">Host APK Cert SHA-256: ${escapeHtml(resolvedReport.apkSigningSha256)}</div>
    <div class="actions">
      <a class="btn" href="https://basescan.org/address/${escapeHtml(walletAddress)}" target="_blank" rel="noopener">BaseScan Explorer</a>
      <a class="btn btn-outline" href="https://www.coinbase.com/price/ethereum" target="_blank" rel="noopener">Coinbase ETH Market</a>
      <a class="btn btn-outline" href="https://basescan.org/address/${AnikaSeedData.ANIKA_TOKEN_ADDRESS}" target="_blank" rel="noopener">${"$"}ANIKA Token Contract</a>
    </div>
  </div>

  <div class="grid">
    <div class="metric">
      <div class="metric-label">COINBASE ETH-USD</div>
      <div class="metric-val">${if (ethSpot > 0.0) String.format(Locale.US, "$%,.2f", ethSpot) else "Sync Pending"}</div>
    </div>
    <div class="metric">
      <div class="metric-label">COINBASE BTC-USD</div>
      <div class="metric-val">${if (btcSpot > 0.0) String.format(Locale.US, "$%,.2f", btcSpot) else "Sync Pending"}</div>
    </div>
    <div class="metric">
      <div class="metric-label">COINBASE SOL-USD</div>
      <div class="metric-val">${if (solSpot > 0.0) String.format(Locale.US, "$%,.2f", solSpot) else "Sync Pending"}</div>
    </div>
    <div class="metric">
      <div class="metric-label">BASE L2 BLOCK & GAS</div>
      <div class="metric-val">#$blockNum • ${String.format(Locale.US, "%.3f", gasGwei)} gwei</div>
    </div>
  </div>

  <h2>Full Ownership & Partnership Architecture (5 Pillars)</h2>
  $pillarsHtml

  <h2>Agent-Tool Platform vs. Standard Chatbox</h2>
  $archHtml

  <h2>Anika Gen-5 Coinbase Trading Skills (${skills.size})</h2>
  $skillsHtml

  <h2>Synced Partnership & Royalty Proposals (${agreements.size})</h2>
  $agreementsHtml

  <footer>
    Gemini Anika Inc 7.9 • Telemetry Updated: ${escapeHtml(updatedUtc)} • Standalone self-published bundle (${escapeHtml(publisherConfig.distributionChannel)}).
  </footer>
</div>
</body>
</html>
        """.trimIndent()
    }

    private fun escapeHtml(input: String): String {
        return input
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&#39;")
    }
}
