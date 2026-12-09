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
        val isLive = coinbaseInfra != null
        val ethSpot = coinbaseInfra?.ethQuote?.spotUsd ?: ethPriceUsd ?: 0.0
        val btcSpot = coinbaseInfra?.btcSpotUsd ?: 0.0
        val solSpot = coinbaseInfra?.solSpotUsd ?: 0.0
        val blockNum = coinbaseInfra?.baseBlockNumber ?: 0L
        val gasGwei = coinbaseInfra?.baseGasGwei ?: 0.006
        val updatedUtc = coinbaseInfra?.fetchedAtUtc ?: "NOT LIVE · Published Snapshot"
        val marketStatusBadge = if (isLive) {
            "LIVE TELEMETRY · ${escapeHtml(updatedUtc)}"
        } else {
            "NOT LIVE · PUBLISHED SNAPSHOT"
        }

        val resolvedReport = bundleReport ?: SelfPublisherEngine.buildBundleReport(
            context = null,
            config = publisherConfig,
            agreements = agreements,
            skills = skills,
            walletAddress = walletAddress,
        )

        val pillarsHtml = SelfPublisherEngine.ownershipPillars.mapIndexed { idx, p ->
            val indexLabel = String.format(Locale.US, "%02d", idx + 1)
            """
            <div class="card">
              <div class="row">
                <div class="row-left">
                  <span class="pillar-num">$indexLabel</span>
                  <strong>${escapeHtml(p.partnerTitle)}</strong>
                </div>
                <span class="badge">${String.format(Locale.US, "%.1f%%", p.royaltyPercent)}</span>
              </div>
              <div class="meta-accent">Ownership: ${escapeHtml(p.ownershipRetention)}</div>
              <p>${escapeHtml(p.technicalScope)}</p>
              <div class="meta">Settlement Rail: ${escapeHtml(p.settlementRail)}</div>
            </div>
            """.trimIndent()
        }.joinToString("\n")

        val archHtml = SelfPublisherEngine.architectureLayers.joinToString("\n") { layer ->
            """
            <div class="card">
              <div class="layer-title">${escapeHtml(layer.layerName)}</div>
              <div class="compare-grid">
                <div class="compare-col compare-legacy">
                  <div class="col-label">STANDARD CHATBOX</div>
                  <p>${escapeHtml(layer.standardChatbot)}</p>
                </div>
                <div class="compare-col compare-anika">
                  <div class="col-label col-label-anika">ANIKA AGENT PLATFORM</div>
                  <p>${escapeHtml(layer.anikaAgentPlatform)}</p>
                </div>
              </div>
            </div>
            """.trimIndent()
        }

        val agreementsHtml = if (agreements.isEmpty()) {
            """
            <div class="card">
              <div class="row">
                <strong>Self-Attested Partnership Charter Active (4 Partner Pillars)</strong>
                <span class="badge">SELF-ATTESTED / EIP-191</span>
              </div>
              <p>Publisher-submitted 5-Pillar ownership allocation is active above. Sign in and sync partner drafts in the Android portal to attach live EIP-191 attestation hashes.</p>
            </div>
            """.trimIndent()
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
                  <div class="meta">Status: $statusLabel • Beneficiary: ${escapeHtml(ag.beneficiary)}</div>
                  <p>${escapeHtml(ag.servicesGranted)}</p>
                  <div class="meta">Rail: ${escapeHtml(ag.settlementRail)}</div>
                  $sigInfo
                </div>
                """.trimIndent()
            }
        }

        val skillsHtml = if (skills.isEmpty()) {
            """
            <div class="card">
              <strong>No trading skills synced yet</strong>
              <p>No Gen-5 Coinbase skills were included in this published snapshot. Generate a skill from live Coinbase data to auto-convey to mobile AgentWallet.</p>
            </div>
            """.trimIndent()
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

        val proposalCount = if (agreements.isEmpty()) 4 else agreements.size

        return """
<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="UTF-8" />
<meta name="viewport" content="width=device-width, initial-scale=1.0" />
<title>ANIKA INC • SELF-PUBLISHER PORTAL</title>
<style>
  :root {
    --bg: #07090d;
    --surface: #10151f;
    --surface-alt: #161d2b;
    --border: #253042;
    --lime: #d4ff00;
    --gold: #c6a664;
    --emerald: #10b981;
    --cyan: #38bdf8;
    --amber: #f59e0b;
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
  .wrap { max-width: 980px; margin: 0 auto; }
  .portal-topbar {
    display: flex;
    justify-content: space-between;
    align-items: center;
    flex-wrap: wrap;
    gap: 10px;
    padding: 12px 16px;
    background: var(--surface);
    border: 1px solid var(--border);
    border-radius: 12px;
    margin-bottom: 14px;
  }
  .brand-title { font-size: 14px; font-weight: 800; color: #fff; letter-spacing: 0.06em; }
  .brand-sub { font-size: 11px; color: var(--gold); }
  /* Zero-JS CSS radio tab switching */
  .tab-radio { display: none; }
  .tab-nav { display: flex; flex-wrap: wrap; gap: 6px; margin-bottom: 14px; }
  .tab-label {
    padding: 8px 14px;
    border-radius: 8px;
    border: 1px solid var(--border);
    background: var(--surface);
    color: var(--muted);
    font-size: 12px;
    font-weight: 700;
    cursor: pointer;
    user-select: none;
  }
  #tab-overview:checked ~ .tab-nav label[for="tab-overview"],
  #tab-arch:checked ~ .tab-nav label[for="tab-arch"],
  #tab-agent:checked ~ .tab-nav label[for="tab-agent"],
  #tab-proposals:checked ~ .tab-nav label[for="tab-proposals"] {
    background: var(--lime);
    color: #07090d;
    border-color: var(--lime);
  }
  .tab-panel { display: none; }
  #tab-overview:checked ~ .panel-overview,
  #tab-arch:checked ~ .panel-arch,
  #tab-agent:checked ~ .panel-agent,
  #tab-proposals:checked ~ .panel-proposals {
    display: block;
  }
  .hero {
    border: 2px solid var(--gold);
    background: linear-gradient(135deg, #0b0e14, #131a29);
    border-radius: 14px;
    padding: 18px;
    margin-bottom: 16px;
  }
  .eyebrow { color: var(--lime); font-size: 11px; letter-spacing: 0.1em; }
  h1 { font-size: 22px; margin: 6px 0; color: #fff; }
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
  .section-hdr {
    display: flex;
    justify-content: space-between;
    align-items: center;
    flex-wrap: wrap;
    gap: 8px;
    margin: 18px 0 10px;
  }
  h2 {
    font-size: 13px;
    text-transform: uppercase;
    letter-spacing: 0.08em;
    color: var(--gold);
  }
  .status-pill {
    font-size: 10px;
    font-weight: 700;
    padding: 3px 8px;
    border-radius: 6px;
    border: 1px solid var(--amber);
    color: var(--amber);
    background: rgba(245,158,11,0.12);
  }
  .status-pill.live {
    border-color: var(--emerald);
    color: #5ef2c5;
    background: rgba(16,185,129,0.16);
  }
  .grid {
    display: grid;
    grid-template-columns: repeat(auto-fit, minmax(190px, 1fr));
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
  .metric-sub { font-size: 10px; color: var(--muted); margin-top: 3px; }
  .card {
    background: var(--surface);
    border: 1px solid var(--border);
    border-radius: 12px;
    padding: 14px;
    margin-bottom: 10px;
  }
  .row { display: flex; justify-content: space-between; align-items: center; gap: 8px; flex-wrap: wrap; }
  .row-left { display: flex; align-items: center; gap: 8px; }
  .pillar-num {
    font-size: 11px;
    font-weight: 800;
    color: var(--gold);
    background: rgba(198,166,100,0.15);
    padding: 2px 7px;
    border-radius: 6px;
  }
  .badge {
    background: rgba(16,185,129,0.18);
    border: 1px solid var(--emerald);
    color: #5ef2c5;
    font-size: 10px;
    padding: 2px 7px;
    border-radius: 6px;
    font-weight: 700;
  }
  .meta { font-size: 11px; color: var(--muted); margin-top: 5px; word-break: break-all; }
  .meta-accent { font-size: 11px; color: var(--cyan); margin-top: 5px; }
  p { font-size: 12px; margin-top: 6px; color: #dce4f2; }
  .layer-title { font-size: 13px; font-weight: 800; color: var(--cyan); margin-bottom: 8px; }
  .compare-grid {
    display: grid;
    grid-template-columns: repeat(auto-fit, minmax(240px, 1fr));
    gap: 10px;
  }
  .compare-col {
    background: var(--surface-alt);
    border: 1px solid var(--border);
    border-radius: 8px;
    padding: 10px;
  }
  .compare-anika { border-color: rgba(16,185,129,0.45); }
  .col-label { font-size: 10px; font-weight: 800; color: var(--muted); letter-spacing: 0.06em; }
  .col-label-anika { color: #5ef2c5; }
  .disclaimer {
    background: rgba(245,158,11,0.1);
    border: 1px solid rgba(245,158,11,0.4);
    border-radius: 10px;
    padding: 10px 12px;
    font-size: 11px;
    color: #fde68a;
    margin-bottom: 12px;
  }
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
  <div class="portal-topbar">
    <div>
      <div class="brand-title">ANIKA INC</div>
      <div class="brand-sub">SELF-PUBLISHER PORTAL · Standalone Web Portal · Outside AI Studio</div>
    </div>
    <span class="status-pill ${if (isLive) "live" else ""}">$marketStatusBadge</span>
  </div>

  <input class="tab-radio" type="radio" name="portal-tabs" id="tab-overview" checked />
  <input class="tab-radio" type="radio" name="portal-tabs" id="tab-arch" />
  <input class="tab-radio" type="radio" name="portal-tabs" id="tab-agent" />
  <input class="tab-radio" type="radio" name="portal-tabs" id="tab-proposals" />

  <div class="tab-nav">
    <label class="tab-label" for="tab-overview">Overview</label>
    <label class="tab-label" for="tab-arch">Architecture</label>
    <label class="tab-label" for="tab-agent">Agent platform</label>
    <label class="tab-label" for="tab-proposals">Proposals</label>
  </div>

  <div class="hero">
    <div class="eyebrow">ANIKA SELF-PUBLISHER / NEXUS AUTONOMOUS • GEMINI ANIKA INC 7.9 (${escapeHtml(publisherConfig.independentBundleId)})</div>
    <h1>NEXUS ENGINE • ${escapeHtml(operatorName)} / Independent owner &amp; publisher</h1>
    <div class="sub">${escapeHtml(ensName)} • Base L2 Treasury: ${escapeHtml(walletAddress)}</div>
    <div class="chips">
      <span class="chip">INDEPENDENT RELEASE</span>
      <span class="chip">BASE MAINNET 8453</span>
      <span class="chip">4-TOOL AGENT PLATFORM</span>
      <span class="chip">BUILD: GEMINI ANIKA INC 7.9 (${escapeHtml(publisherConfig.versionLabel)})</span>
      <span class="chip">CREDENTIAL: ${escapeHtml(publisherConfig.publisherCredentialId)}</span>
      <span class="chip">KEY ALIAS: ${escapeHtml(publisherConfig.keyAlias)}</span>
    </div>
    <div class="meta">Charter Digest: ${escapeHtml(resolvedReport.charterSha256Digest)}</div>
    <div class="meta">Host APK Cert SHA-256: ${escapeHtml(resolvedReport.apkSigningSha256)}</div>
    <div class="actions">
      <a class="btn" href="https://basescan.org/address/${escapeHtml(walletAddress)}" target="_blank" rel="noopener">BaseScan Explorer</a>
      <a class="btn btn-outline" href="https://www.coinbase.com/price/ethereum" target="_blank" rel="noopener">Coinbase ETH Market</a>
      <a class="btn btn-outline" href="https://basescan.org/address/${AnikaSeedData.ANIKA_TOKEN_ADDRESS}" target="_blank" rel="noopener">${"$"}ANIKA Token Contract</a>
    </div>
  </div>

  <div class="tab-panel panel-overview">
    <div class="section-hdr">
      <h2>Market snapshot</h2>
      <span class="status-pill ${if (isLive) "live" else ""}">$marketStatusBadge</span>
    </div>
    <div class="grid">
      <div class="metric">
        <div class="metric-label">&#926; COINBASE ETH-USD</div>
        <div class="metric-val">${if (ethSpot > 0.0) String.format(Locale.US, "$%,.2f", ethSpot) else "Sync Pending"}</div>
        <div class="metric-sub">USD / PUBLISHED SPOT QUOTE</div>
      </div>
      <div class="metric">
        <div class="metric-label">&#8383; COINBASE BTC-USD</div>
        <div class="metric-val">${if (btcSpot > 0.0) String.format(Locale.US, "$%,.2f", btcSpot) else "Sync Pending"}</div>
        <div class="metric-sub">USD / PUBLISHED SPOT QUOTE</div>
      </div>
      <div class="metric">
        <div class="metric-label">&#9678; COINBASE SOL-USD</div>
        <div class="metric-val">${if (solSpot > 0.0) String.format(Locale.US, "$%,.2f", solSpot) else "Sync Pending"}</div>
        <div class="metric-sub">USD / PUBLISHED SPOT QUOTE</div>
      </div>
      <div class="metric">
        <div class="metric-label">BASE L2 BLOCK &amp; GAS</div>
        <div class="metric-val">#$blockNum • ${String.format(Locale.US, "%.3f", gasGwei)} gwei</div>
        <div class="metric-sub">BASE MAINNET</div>
      </div>
    </div>

    <div class="section-hdr">
      <h2>Ownership &amp; partnership architecture</h2>
      <span class="badge">5 PILLARS / 100% ALLOCATION</span>
    </div>
    $pillarsHtml
  </div>

  <div class="tab-panel panel-arch">
    <div class="section-hdr">
      <h2>Ownership &amp; partnership architecture</h2>
      <span class="badge">5 PILLARS / 100% ALLOCATION</span>
    </div>
    $pillarsHtml
  </div>

  <div class="tab-panel panel-agent">
    <div class="section-hdr">
      <h2>Agent-tool platform vs. standard chatbox</h2>
      <span class="badge">PUBLISHED PLATFORM SPEC</span>
    </div>
    $archHtml

    <div class="section-hdr">
      <h2>Gen-5 Coinbase trading skills (${skills.size})</h2>
      <span class="badge">${skills.size} PUBLISHED SKILLS</span>
    </div>
    $skillsHtml
  </div>

  <div class="tab-panel panel-proposals">
    <div class="section-hdr">
      <h2>Partnership &amp; royalty proposals ($proposalCount)</h2>
      <span class="badge">SELF-ATTESTED / EIP-191</span>
    </div>
    <div class="disclaimer">
      Publisher-submitted proposals; not independently verified agreements or endorsements. Platform capabilities above describe the supplied specification, not connected services.
    </div>
    $agreementsHtml
  </div>

  <footer>
    ANIKA INC &middot; INDEPENDENT SELF-PUBLISHER &middot; GEMINI ANIKA INC 7.9 (${escapeHtml(publisherConfig.versionLabel)}) &middot; Telemetry: ${escapeHtml(updatedUtc)} &middot; ${escapeHtml(publisherConfig.distributionChannel)}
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
