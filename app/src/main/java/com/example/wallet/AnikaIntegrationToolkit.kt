package com.example.wallet

import com.example.lending.IpExchangeRuntimeConfig

enum class IntegrationStackTarget(val label: String, val language: String) {
    ANDROID_FIREBASE_AI("Android (Firebase.ai)", "Kotlin"),
    PYTHON_FASTAPI("Python / FastAPI", "Python"),
    NODE_JS("Node.js (Gemini Adapter)", "JavaScript"),
    SUNO_MCP_NODE_JS("Suno MCP (Node.js)", "JavaScript"),
    LENDING_ENGINE_NODE_JS("Lending Engine (Node/Express)", "JavaScript"),
    RUNTIME_CONFIG("IP Exchange Config", "Env"),
    TOOL_SCHEMAS("v0.2 JSON Schemas", "JSON"),
}

object AnikaIntegrationToolkit {

    fun generateSnippet(target: IntegrationStackTarget): String = when (target) {
        IntegrationStackTarget.ANDROID_FIREBASE_AI -> androidFirebaseSnippet()
        IntegrationStackTarget.PYTHON_FASTAPI -> pythonFastApiSnippet()
        IntegrationStackTarget.NODE_JS -> nodeJsSnippet()
        IntegrationStackTarget.SUNO_MCP_NODE_JS -> sunoMcpCombinedSnippet()
        IntegrationStackTarget.LENDING_ENGINE_NODE_JS -> lendingEngineCombinedSnippet()
        IntegrationStackTarget.RUNTIME_CONFIG -> IpExchangeRuntimeConfig.toRuntimeEnvString()
        IntegrationStackTarget.TOOL_SCHEMAS -> toolRegistrySchemasJson()
    }

    fun generateLendingEngineModules(): Map<String, String> = linkedMapOf(
        "/services/ip-registry/ipValuation.js" to ipValuationModule(),
        "/services/ledger/ledgerManager.js" to ledgerManagerModule(),
        "/services/disbursement/baasGateway.js" to baasGatewayModule(),
        "/services/web3-ai-auth/blockchainConnector.js" to blockchainConnectorModule(),
        "/middleware/routerHandler.js" to routerHandlerModule(),
        "app.js" to expressAppOrchestratorModule(),
    )

    private fun lendingEngineCombinedSnippet(): String {
        val header = """
// ============================================================================
// IP EXCHANGE PLATFORM — MODULAR NODE.JS / EXPRESS BACKEND
//   • SYSTEM_BUILD_ID: ${IpExchangeRuntimeConfig.SYSTEM_BUILD_ID}
//   • MASTER_KEY_CIPHER: ${IpExchangeRuntimeConfig.MASTER_KEY_CIPHER} (ZK Envelope=${IpExchangeRuntimeConfig.ZK_SECURITY_ENVELOPE_ACTIVE})
//   • AI_PROVIDER: ${IpExchangeRuntimeConfig.AI_PROVIDER} (Gemini Anika Inc 7.9 / 9-Pocket Scanner / Title OCR)
//   • DEFAULT_RISK_MULTIPLIER=${IpExchangeRuntimeConfig.DEFAULT_RISK_MULTIPLIER} | DEFAULT_ADVANCE_RATE=0.50
//   • DB: PostgreSQL / Supabase (process.env.DATABASE_URL)
//   • BaaS: Treasury Prime / Column / Unit (process.env.BAAS_API_KEY + BAAS_BASE_URL)
//   • RPC: Alchemy / Infura / Ankr Base 8453 (process.env.RPC_URL)
// ============================================================================
        """.trimIndent()
        return header + "\n\n" + generateLendingEngineModules().entries.joinToString("\n\n") { (path, code) ->
            "// --- FILE: $path ---\n$code"
        }
    }

    private fun ipValuationModule(): String = """
// /services/ip-registry/ipValuation.js
const DEFAULT_RISK_MULTIPLIER = 8.5;
const BORROWING_BASE_ADVANCE_RATE = 0.50;

function computeCollateralValuation({
  assetId,
  annualRevenueUsd,
  riskMultiplier = DEFAULT_RISK_MULTIPLIER,
  existingLiensUsd = 0,
}) {
  const rev = Number(annualRevenueUsd);
  const mult = Number(riskMultiplier);
  const liens = Math.max(0, Number(existingLiensUsd) || 0);

  if (!Number.isFinite(rev) || rev <= 0) {
    throw new Error("annualRevenueUsd must be a positive finite number.");
  }
  if (!Number.isFinite(mult) || mult <= 0 || mult > 25) {
    throw new Error("riskMultiplier must be between 0.1 and 25.0.");
  }

  const assetValuationUsd = rev * mult;
  const borrowingBaseLimitUsd = assetValuationUsd * BORROWING_BASE_ADVANCE_RATE;
  const availableCollateralUsd = Math.max(0, borrowingBaseLimitUsd - liens);

  return {
    assetId,
    annualRevenueUsd: rev,
    riskMultiplier: mult,
    advanceRatePercent: 50,
    assetValuationUsd,
    borrowingBaseLimitUsd,
    existingLiensUsd: liens,
    availableCollateralUsd,
  };
}

module.exports = {
  DEFAULT_RISK_MULTIPLIER,
  BORROWING_BASE_ADVANCE_RATE,
  computeCollateralValuation,
};
    """.trimIndent()

    private fun ledgerManagerModule(): String = """
// /services/ledger/ledgerManager.js
const crypto = require("crypto");

class LedgerManager {
  constructor(pgPool = null) {
    this.pgPool = pgPool;
    this.accounts = new Map();
  }

  async getOrCreateAccount(assetId) {
    if (this.pgPool) {
      const { rows } = await this.pgPool.query(
        "SELECT asset_id, credit_limit_usd, drawn_amount_usd, active_credit_usd, active_liens_json FROM collateral_ledger WHERE asset_id = $1",
        [assetId]
      );
      if (rows[0]) {
        return {
          assetId: rows[0].asset_id,
          creditLimitUsd: Number(rows[0].credit_limit_usd),
          drawnAmountUsd: Number(rows[0].drawn_amount_usd),
          activeCreditUsd: Number(rows[0].active_credit_usd),
          activeLiens: rows[0].active_liens_json || [],
        };
      }
    }
    if (!this.accounts.has(assetId)) {
      this.accounts.set(assetId, {
        assetId,
        creditLimitUsd: 0,
        drawnAmountUsd: 0,
        activeCreditUsd: 0,
        activeLiens: [],
      });
    }
    return this.accounts.get(assetId);
  }

  async syncCreditLimit(assetId, borrowingBaseLimitUsd) {
    const state = await this.getOrCreateAccount(assetId);
    state.creditLimitUsd = Math.max(0, Number(borrowingBaseLimitUsd));
    state.activeCreditUsd = Math.max(0, state.creditLimitUsd - state.drawnAmountUsd);
    if (this.pgPool) {
      await this.pgPool.query(
        "INSERT INTO collateral_ledger (asset_id, credit_limit_usd, drawn_amount_usd, active_credit_usd, active_liens_json) VALUES ($1,$2,$3,$4,$5) ON CONFLICT (asset_id) DO UPDATE SET credit_limit_usd=$2, active_credit_usd=$4",
        [assetId, state.creditLimitUsd, state.drawnAmountUsd, state.activeCreditUsd, JSON.stringify(state.activeLiens)]
      );
    }
    return state;
  }

  async validateAndRecordDrawdown({ assetId, requestedAmountUsd, destinationAccount, transactionId }) {
    const amount = Number(requestedAmountUsd);
    if (!Number.isFinite(amount) || amount <= 0) {
      throw new Error("requestedAmountUsd must be positive.");
    }
    const state = await this.getOrCreateAccount(assetId);
    const available = Math.max(0, state.creditLimitUsd - state.drawnAmountUsd);
    if (amount > available) {
      const err = new Error(
        "Drawdown $" + amount.toFixed(2) + " exceeds available 50% collateral limit $" + available.toFixed(2) + "."
      );
      err.statusCode = 400;
      throw err;
    }
    state.drawnAmountUsd += amount;
    state.activeCreditUsd = Math.max(0, state.creditLimitUsd - state.drawnAmountUsd);
    const lien = {
      lienId: "LIEN-" + crypto.randomUUID().slice(0, 8).toUpperCase(),
      amountUsd: amount,
      destinationAccount,
      transactionId,
      createdAtUtc: new Date().toISOString(),
    };
    state.activeLiens.unshift(lien);
    if (this.pgPool) {
      await this.pgPool.query(
        "UPDATE collateral_ledger SET drawn_amount_usd=$2, active_credit_usd=$3, active_liens_json=$4 WHERE asset_id=$1",
        [assetId, state.drawnAmountUsd, state.activeCreditUsd, JSON.stringify(state.activeLiens)]
      );
    }
    return { state, lien };
  }
}

module.exports = { LedgerManager };
    """.trimIndent()

    private fun baasGatewayModule(): String = """
// /services/disbursement/baasGateway.js
async function executeBaasPayout({ amountUsd, destinationAccount, assetId, walletAddress }) {
  const apiKey = process.env.BAAS_API_KEY;
  const baseUrl = process.env.BAAS_BASE_URL || "https://api.treasuryprime.com/v1";

  if (!apiKey) {
    const err = new Error("BAAS_API_KEY environment variable is required for live payouts.");
    err.statusCode = 503;
    throw err;
  }

  const endpoint = baseUrl.replace(/\/$/, "") + "/ach_transfers";
  const response = await fetch(endpoint, {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
      "Authorization": "Bearer " + apiKey,
    },
    body: JSON.stringify({
      amount_cents: Math.round(Number(amountUsd) * 100),
      currency: "USD",
      destination_account: destinationAccount,
      metadata: { assetId, walletAddress, network: "base-8453" },
    }),
  });

  const payload = await response.json().catch(() => ({}));
  if (!response.ok) {
    throw new Error(payload.error || ("BaaS Gateway HTTP " + response.status));
  }

  return {
    transactionId: payload.id || payload.transaction_id,
    railStatus: payload.status || "SUBMITTED",
    raw: payload,
  };
}

module.exports = { executeBaasPayout };
    """.trimIndent()

    private fun blockchainConnectorModule(): String = """
// /services/web3-ai-auth/blockchainConnector.js
const { ethers } = require("ethers");

const ERC721_ABI = [
  "function balanceOf(address owner) view returns (uint256)",
  "function ownerOf(uint256 tokenId) view returns (address)",
];
const ERC1155_ABI = [
  "function balanceOf(address account, uint256 id) view returns (uint256)",
];

async function verifyCollateralHolder({
  walletAddress,
  signature,
  message,
  contractAddress,
  tokenId = "1",
  standard = "ERC721",
}) {
  const rpcUrl = process.env.RPC_URL;
  if (!rpcUrl) {
    throw new Error("RPC_URL environment variable is required (Alchemy / Infura / Ankr).");
  }

  const recovered = ethers.verifyMessage(message, signature);
  if (recovered.toLowerCase() !== walletAddress.toLowerCase()) {
    const err = new Error("Cryptographic wallet signature mismatch.");
    err.statusCode = 401;
    throw err;
  }

  const provider = new ethers.JsonRpcProvider(rpcUrl);
  let tokenHolderVerified = false;
  let balance = "0";

  if (standard === "ERC1155") {
    const contract = new ethers.Contract(contractAddress, ERC1155_ABI, provider);
    const bal = await contract.balanceOf(walletAddress, BigInt(tokenId));
    balance = bal.toString();
    tokenHolderVerified = bal > 0n;
  } else {
    const contract = new ethers.Contract(contractAddress, ERC721_ABI, provider);
    const bal = await contract.balanceOf(walletAddress);
    balance = bal.toString();
    tokenHolderVerified = bal > 0n;
    if (!tokenHolderVerified && tokenId) {
      const owner = await contract.ownerOf(BigInt(tokenId)).catch(() => null);
      tokenHolderVerified = owner && owner.toLowerCase() === walletAddress.toLowerCase();
    }
  }

  return {
    verified: true,
    walletAddress: recovered,
    contractAddress,
    standard,
    balance,
    tokenHolderVerified,
    message: tokenHolderVerified
      ? "Signature & on-chain collateral verified on Base 8453."
      : "Signature verified; address holds 0 tokens on target contract.",
  };
}

module.exports = { verifyCollateralHolder };
    """.trimIndent()

    private fun routerHandlerModule(): String = """
// /middleware/routerHandler.js
function routerHandler(req, res) {
  res.status(404).json({
    build: "${IpExchangeRuntimeConfig.SYSTEM_BUILD_ID}",
    status: "AUTO_FIX_ROUTE_MAP",
    error: "Unmapped route: " + req.method + " " + req.originalUrl,
    validRoutes: [
      { method: "GET", path: "/health", purpose: "Service & env readiness check" },
      { method: "POST", path: "/api/v1/blockchain/auth", purpose: "EIP-191 + ERC-721/1155 Base proof" },
      { method: "POST", path: "/api/v1/lending/withdraw", purpose: "IP valuation, ledger check & BaaS payout" },
    ],
  });
}

module.exports = { routerHandler };
    """.trimIndent()

    private fun expressAppOrchestratorModule(): String = """
// app.js (Core Express Orchestrator)
const express = require("express");
const { computeCollateralValuation } = require("./services/ip-registry/ipValuation");
const { LedgerManager } = require("./services/ledger/ledgerManager");
const { executeBaasPayout } = require("./services/disbursement/baasGateway");
const { verifyCollateralHolder } = require("./services/web3-ai-auth/blockchainConnector");
const { routerHandler } = require("./middleware/routerHandler");

const app = express();
app.use(express.json());
const ledger = new LedgerManager();

app.get("/health", (_req, res) => {
  res.json({
    systemBuildId: "${IpExchangeRuntimeConfig.SYSTEM_BUILD_ID}",
    executionEnv: "${IpExchangeRuntimeConfig.EXECUTION_ENV}",
    masterKeyCipher: "${IpExchangeRuntimeConfig.MASTER_KEY_CIPHER}",
    zkSecurityEnvelopeActive: ${IpExchangeRuntimeConfig.ZK_SECURITY_ENVELOPE_ACTIVE},
    aiProvider: "${IpExchangeRuntimeConfig.AI_PROVIDER}",
    defaultRiskMultiplier: ${IpExchangeRuntimeConfig.DEFAULT_RISK_MULTIPLIER},
    defaultAdvanceRate: 0.50,
    baasGatewayIntegration: ${IpExchangeRuntimeConfig.BAAS_GATEWAY_INTEGRATION},
  });
});

app.post("/api/v1/blockchain/auth", async (req, res, next) => {
  try {
    const proof = await verifyCollateralHolder(req.body);
    res.json(proof);
  } catch (err) {
    next(err);
  }
});

app.post("/api/v1/lending/withdraw", async (req, res, next) => {
  try {
    const { assetId, annualRevenueUsd, riskMultiplier, requestedAmountUsd, destinationAccount, walletAddress } = req.body;
    const current = await ledger.getOrCreateAccount(assetId);
    const valuation = computeCollateralValuation({
      assetId,
      annualRevenueUsd,
      riskMultiplier,
      existingLiensUsd: current.drawnAmountUsd,
    });
    await ledger.syncCreditLimit(assetId, valuation.borrowingBaseLimitUsd);
    if (Number(requestedAmountUsd) > valuation.availableCollateralUsd) {
      return res.status(400).json({ error: "Drawdown exceeds 50% borrowing base limit." });
    }
    const payout = await executeBaasPayout({ amountUsd: requestedAmountUsd, destinationAccount, assetId, walletAddress });
    const { state, lien } = await ledger.validateAndRecordDrawdown({
      assetId,
      requestedAmountUsd,
      destinationAccount,
      transactionId: payout.transactionId,
    });
    res.json({
      transactionId: payout.transactionId,
      railStatus: payout.railStatus,
      amountUsd: Number(requestedAmountUsd),
      remainingCreditUsd: state.activeCreditUsd,
      valuation,
      lien,
    });
  } catch (err) {
    next(err);
  }
});

app.use(routerHandler);
app.use((err, _req, res, _next) => {
  res.status(err.statusCode || 500).json({ error: err.message });
});

module.exports = app;
    """.trimIndent()


    private fun toolRegistrySchemasJson(): String = """
{
  "build": "${IpExchangeRuntimeConfig.SYSTEM_BUILD_ID}",
  "registry_version": "anika-tools-v0.2",
  "owner": "Anika Incorporated (leonardg.base.eth)",
  "tools": [
    {
      "name": "get_coinbase_market_quote",
      "read_only": true,
      "input_schema": {
        "type": "object",
        "properties": {
          "pair": { "type": "string", "description": "Coinbase spot pair e.g. ETH-USD" }
        },
        "required": ["pair"]
      }
    },
    {
      "name": "check_base_wallet_status",
      "read_only": true,
      "input_schema": {
        "type": "object",
        "properties": {
          "address": { "type": "string", "pattern": "^(0x[a-fA-F0-9]{40}|.+\\.eth)$" }
        },
        "required": ["address"]
      }
    },
    {
      "name": "verify_base_transaction",
      "read_only": true,
      "input_schema": {
        "type": "object",
        "properties": {
          "tx_hash": { "type": "string", "pattern": "^0x[a-fA-F0-9]{64}$" }
        },
        "required": ["tx_hash"]
      }
    },
    {
      "name": "propose_trade",
      "read_only": false,
      "input_schema": {
        "type": "object",
        "properties": {
          "action": { "type": "string", "enum": ["swap"] },
          "token": { "type": "string" },
          "token_out": { "type": "string" },
          "amount": { "type": "string" },
          "to": { "type": "string", "pattern": "^0x[a-fA-F0-9]{40}$" },
          "slippage_bps": { "type": "integer", "minimum": 1, "maximum": 1000 },
          "reason": { "type": "string" }
        },
        "required": ["action", "token", "token_out", "amount", "to", "slippage_bps", "reason"]
      }
    }
  ]
}
    """.trimIndent()

    private fun pythonFastApiSnippet(): String = """
# ANIKA Google Bridge (Python / FastAPI) — Implemented in /backend/anika_google_bridge/
# Includes Firebase Auth middleware, Read/Write RBAC, Drive/Gmail/Sheets/Docs/Calendar/Gemini/PubSub connectors,
# IP-LIQUIDATOR & Garcia Sounds immutability guards, Cloud Run Dockerfile & unittest suite.
# providers/gemini_adapter.py — Gemini Anika Inc 7.9 Backend (Python / FastAPI)
# Install: pip install google-genai jsonschema fastapi uvicorn
# Env: export GEMINI_API_KEY="your-key-in-secret-manager"

import logging, os
from google import genai
from google.genai import types
from jsonschema import validate

logger = logging.getLogger("anika.gemini_adapter")

class GeminiAdapter:
    def __init__(self, tool_registry: dict, guardrail_dispatch):
        self.client = genai.Client(api_key=os.environ["GEMINI_API_KEY"])
        self.model = "gemini-3.8-flash"
        self.tool_registry = tool_registry
        self.guardrail_dispatch = guardrail_dispatch
        self.declarations = [
            types.FunctionDeclaration(
                name=name,
                description=spec["description"],
                parameters_json_schema=spec["input_schema"],
            )
            for name, spec in tool_registry.items()
        ]

    def run_tool_loop(self, prompt: str, read_only_smoke_test: bool = False) -> dict:
        config = types.GenerateContentConfig(
            tools=[types.Tool(function_declarations=self.declarations)],
            temperature=0.2,
        )
        contents = [types.Content(role="user", parts=[types.Part.from_text(text=prompt)])]
        for turn in range(6):
            resp = self.client.models.generate_content(model=self.model, contents=contents, config=config)
            if resp.usage_metadata:
                logger.info("usage_metadata turn=%d prompt=%s candidates=%s total=%s",
                    turn, resp.usage_metadata.prompt_token_count,
                    resp.usage_metadata.candidates_token_count, resp.usage_metadata.total_token_count)
            if not resp.function_calls:
                return {"text": resp.text, "usage": resp.usage_metadata}

            contents.append(resp.candidates[0].content)
            fn_parts = []
            for call in resp.function_calls:
                if read_only_smoke_test and call.name == "propose_trade":
                    raise PermissionError("propose_trade blocked during read-only smoke test")
                validate(instance=call.args, schema=self.tool_registry[call.name]["input_schema"])
                result = self.guardrail_dispatch(call.name, call.args)
                fn_parts.append(types.Part.from_function_response(name=call.name, response=result))
            contents.append(types.Content(role="user", parts=fn_parts))
        raise RuntimeError("Exceeded max Gemini tool loop turns")
    """.trimIndent()

    private fun nodeJsSnippet(): String = """
// providers/geminiAdapter.mjs — Gemini Anika Inc 7.9 Backend (Node.js)
// Install: npm install @google/genai ajv
// Env: process.env.GEMINI_API_KEY

import { GoogleGenAI } from "@google/genai";
import Ajv from "ajv";

const ajv = new Ajv();

export class GeminiAdapter {
  constructor(toolRegistry, guardrailDispatch) {
    this.ai = new GoogleGenAI({ apiKey: process.env.GEMINI_API_KEY });
    this.model = "gemini-3.8-flash";
    this.toolRegistry = toolRegistry;
    this.guardrailDispatch = guardrailDispatch;
  }

  async runToolLoop(prompt, { readOnlySmokeTest = false } = {}) {
    const functionDeclarations = Object.entries(this.toolRegistry).map(([name, spec]) => ({
      name,
      description: spec.description,
      parametersJsonSchema: spec.input_schema,
    }));
    const contents = [{ role: "user", parts: [{ text: prompt }] }];

    for (let turn = 0; turn < 6; turn++) {
      const resp = await this.ai.models.generateContent({
        model: this.model,
        contents,
        config: { tools: [{ functionDeclarations }] },
      });
      if (resp.usageMetadata) {
        console.info("[usage_metadata]", resp.usageMetadata);
      }
      if (!resp.functionCalls?.length) {
        return { text: resp.text, usageMetadata: resp.usageMetadata };
      }
      contents.push(resp.candidates[0].content);
      const responseParts = [];
      for (const call of resp.functionCalls) {
        if (readOnlySmokeTest && call.name === "propose_trade") {
          throw new Error("propose_trade blocked in read-only smoke test");
        }
        const valid = ajv.validate(this.toolRegistry[call.name].input_schema, call.args);
        if (!valid) throw new Error("Schema validation failed: " + ajv.errorsText());
        const result = await this.guardrailDispatch(call.name, call.args);
        responseParts.push({ functionResponse: { name: call.name, response: result } });
      }
      contents.push({ role: "user", parts: responseParts });
    }
    throw new Error("Exceeded max tool turns");
  }
}
    """.trimIndent()

    private fun androidFirebaseSnippet(): String = """
// Gemini Anika Inc 7.9 • Android Zero-Key Production Runtime (Firebase AI Logic + App Check)
// No GEMINI_API_KEY needed on Android — authenticated by Firebase App Check
val model = Firebase.ai.generativeModel(
    modelName = "gemini-3.8-flash",
    tools = listOf(Tool.functionDeclarations(listOf(
        getCoinbaseMarketQuoteDeclaration,
        checkBaseWalletStatusDeclaration,
        verifyBaseTransactionDeclaration,
        proposeTradeDeclaration,
    )))
)
// Every tool call in FirebaseAiTradeAgent.kt:
// 1. Validates arguments against schema (validateToolArguments)
// 2. Logs usage_metadata (promptTokenCount / candidatesTokenCount / totalTokenCount)
// 3. Dispatches through AgentWalletEngine guardrails & sends FunctionResponsePart
// 4. Verified by BaseRpcPingWorker (15m WorkManager + Room rpc_node_ping_status)
    """.trimIndent()

    fun sunoMcpPackageJson(): String = """
{
  "name": "anika-suno-mcp-gemini",
  "version": "1.0.0",
  "description": "Anika Inc Node.js Gemini API client connected to the official Suno MCP server",
  "type": "module",
  "main": "suno-mcp-gemini.mjs",
  "scripts": {
    "start": "node suno-mcp-gemini.mjs"
  },
  "dependencies": {
    "@google/genai": "^1.12.0",
    "@modelcontextprotocol/sdk": "^1.23.0",
    "dotenv": "^16.4.7"
  }
}
    """.trimIndent()

    fun sunoMcpScriptMjs(): String = """
import 'dotenv/config';
import fs from 'node:fs/promises';
import http from 'node:http';
import path from 'node:path';
import { stdin as input, stdout as output } from 'node:process';
import * as readline from 'node:readline/promises';
import { GoogleGenAI, mcpToTool } from '@google/genai';
import { Client } from '@modelcontextprotocol/sdk/client/index.js';
import { UnauthorizedError } from '@modelcontextprotocol/sdk/client/auth.js';
import { StreamableHTTPClientTransport } from '@modelcontextprotocol/sdk/client/streamableHttp.js';

const SUNO_MCP_URL = 'https://api.suno.com/mcp';
const OAUTH_PORT = Number(process.env.OAUTH_CALLBACK_PORT || 8787);
const REDIRECT_URL = `http://127.0.0.1:${'$'}{OAUTH_PORT}/oauth/callback`;
const TOKEN_STORE_PATH = path.resolve(process.cwd(), '.suno-oauth-tokens.json');

class FileOAuthProvider {
  constructor(redirectUrl, storePath) {
    this._redirectUrl = redirectUrl;
    this._storePath = storePath;
    this._state = {
      clientInformation: undefined,
      tokens: undefined,
      codeVerifier: undefined,
    };
    this._pendingAuthResolve = null;
  }

  async init() {
    try {
      const raw = await fs.readFile(this._storePath, 'utf8');
      this._state = { ...this._state, ...JSON.parse(raw) };
    } catch {
      // First run: no saved OAuth state yet
    }
  }

  async _persist() {
    await fs.writeFile(this._storePath, JSON.stringify(this._state, null, 2), {
      mode: 0o600,
    });
  }

  get redirectUrl() {
    return this._redirectUrl;
  }

  get clientMetadata() {
    return {
      client_name: 'Anika Inc Suno Gemini Client',
      redirect_uris: [this._redirectUrl],
      grant_types: ['authorization_code', 'refresh_token'],
      response_types: ['code'],
      token_endpoint_auth_method: 'none',
    };
  }

  clientInformation() {
    return this._state.clientInformation;
  }

  async saveClientInformation(info) {
    this._state.clientInformation = info;
    await this._persist();
  }

  tokens() {
    return this._state.tokens;
  }

  async saveTokens(tokens) {
    this._state.tokens = tokens;
    await this._persist();
  }

  async redirectToAuthorization(authorizationUrl) {
    console.log('\nAuthorize Suno MCP for Anika Inc in your browser:');
    console.log(authorizationUrl.toString());
    console.log(`Waiting for OAuth callback on ${'$'}{this._redirectUrl} ...\n`);
  }

  async saveCodeVerifier(codeVerifier) {
    this._state.codeVerifier = codeVerifier;
    await this._persist();
  }

  codeVerifier() {
    if (!this._state.codeVerifier) {
      throw new Error('Missing PKCE code verifier in OAuth state.');
    }
    return this._state.codeVerifier;
  }

  waitForAuthorizationCode() {
    return new Promise((resolve) => {
      this._pendingAuthResolve = resolve;
    });
  }

  resolveAuthorizationCode(code) {
    if (this._pendingAuthResolve) {
      this._pendingAuthResolve(code);
      this._pendingAuthResolve = null;
    }
  }
}

function startCallbackServer(authProvider) {
  const server = http.createServer((req, res) => {
    const reqUrl = new URL(req.url || '/', `http://127.0.0.1:${'$'}{OAUTH_PORT}`);
    if (reqUrl.pathname !== '/oauth/callback') {
      res.writeHead(404).end('Not found');
      return;
    }

    const code = reqUrl.searchParams.get('code');
    const error = reqUrl.searchParams.get('error');

    if (error || !code) {
      res.writeHead(400, { 'Content-Type': 'text/plain' });
      res.end(`Suno OAuth failed: ${'$'}{error || 'missing authorization code'}`);
      return;
    }

    res.writeHead(200, { 'Content-Type': 'text/html' });
    res.end('<h2>Suno MCP connected for Anika Inc.</h2><p>You can close this tab and return to your terminal.</p>');
    authProvider.resolveAuthorizationCode(code);
  });

  return new Promise((resolve) => {
    server.listen(OAUTH_PORT, '127.0.0.1', () => resolve(server));
  });
}

async function connectSunoMcp() {
  const authProvider = new FileOAuthProvider(REDIRECT_URL, TOKEN_STORE_PATH);
  await authProvider.init();
  const callbackServer = await startCallbackServer(authProvider);

  const client = new Client(
    { name: 'anika-inc-suno-gemini', version: '1.0.0' },
    { capabilities: {} },
  );

  let transport = new StreamableHTTPClientTransport(new URL(SUNO_MCP_URL), {
    authProvider,
  });

  try {
    await client.connect(transport);
  } catch (err) {
    if (err instanceof UnauthorizedError) {
      const code = await authProvider.waitForAuthorizationCode();
      await transport.finishAuth(code);
      transport = new StreamableHTTPClientTransport(new URL(SUNO_MCP_URL), {
        authProvider,
      });
      await client.connect(transport);
    } else {
      callbackServer.close();
      throw err;
    }
  }

  callbackServer.close();
  return client;
}

async function main() {
  const apiKey = process.env.GEMINI_API_KEY || process.env.GOOGLE_API_KEY;
  if (!apiKey) {
    console.error('Error: Set GEMINI_API_KEY (from Google AI Studio) in your environment or .env file.');
    process.exit(1);
  }

  const ai = new GoogleGenAI({ apiKey });
  console.log(`Connecting to Suno MCP (${'$'}{SUNO_MCP_URL})...`);
  const mcpClient = await connectSunoMcp();

  const { tools } = await mcpClient.listTools();
  console.log(`Connected. Loaded ${'$'}{tools.length} Suno MCP tools.`);

  const chat = ai.chats.create({
    model: process.env.GEMINI_MODEL || 'gemini-4-hydrogen',
    config: {
      systemInstruction:
        'You are the Anika Inc (@anikainc / @anikaai) music production assistant. ' +
        'Use the connected Suno MCP tools to generate tracks, split stems, export MIDI, and manage the catalog. ' +
        'Align style defaults with Anika Inc releases (industrial-trap, dark trap, noir-luxury rap) and confirm before running multi-track batches or 12-stem splits that consume extra credits.',
      tools: [mcpToTool(mcpClient)],
    },
  });

  const rl = readline.createInterface({ input, output });
  console.log('\nAnika Inc Suno MCP + Gemini session ready. Type "exit" to quit.\n');

  while (true) {
    const userInput = (await rl.question('Anika Studio > ')).trim();
    if (!userInput) continue;
    if (['exit', 'quit'].includes(userInput.toLowerCase())) break;

    try {
      const response = await chat.sendMessage({ message: userInput });
      console.log(`\nGemini > ${'$'}{response.text}\n`);
    } catch (err) {
      console.error('Request error:', err);
    }
  }

  rl.close();
  await mcpClient.close();
}

main().catch((err) => {
  console.error('Fatal error:', err);
  process.exit(1);
});
    """.trimIndent()

    private fun sunoMcpCombinedSnippet(): String = """
// ============================================================================
// ANIKA INC (${IpExchangeRuntimeConfig.SYSTEM_BUILD_ID}) — SUNO MCP + GEMINI CLIENT
//   • Server: https://api.suno.com/mcp (StreamableHTTP + OAuth PKCE)
//   • SDKs: @google/genai + @modelcontextprotocol/sdk
//   • Install & Run:
//       npm install
//       export GEMINI_API_KEY="your_ai_studio_api_key"
//       npm start
// ============================================================================

// --- FILE: package.json ---
${sunoMcpPackageJson()}

// --- FILE: suno-mcp-gemini.mjs ---
${sunoMcpScriptMjs()}
    """.trimIndent()
}
