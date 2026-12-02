package com.example.wallet

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.coinbase.android.nativesdk.CoinbaseWalletSDK
import com.coinbase.android.nativesdk.message.request.Action
import com.coinbase.android.nativesdk.message.request.RequestContent
import com.coinbase.android.nativesdk.message.request.Web3JsonRPC
import com.coinbase.android.nativesdk.message.response.ActionResult
import org.json.JSONArray
import org.json.JSONObject

data class LinkedWalletAccount(
    val address: String,
    val chain: String,
    val networkId: Long,
)

interface WalletVerificationClient {
    fun isCoinbaseWalletInstalled(): Boolean
    fun isConnected(): Boolean
    fun handleDeepLinkResponse(uri: Uri): Boolean
    fun connectWallet(onResult: (Result<LinkedWalletAccount>) -> Unit)
    fun signPersonalMessage(
        address: String,
        message: String,
        onResult: (Result<String>) -> Unit,
    )
    fun sendTransaction(
        fromAddress: String,
        toAddress: String?,
        valueWeiHex: String = "0x0",
        dataHex: String = "0x",
        chainId: Long = LeonardGarciaRegistry.BASE_CHAIN_ID,
        onResult: (Result<String>) -> Unit,
    ) {
        onResult(Result.failure(UnsupportedOperationException("sendTransaction not implemented")))
    }
    fun watchAsset(
        contractAddress: String,
        symbol: String,
        decimals: Int,
        imageUrl: String? = null,
        onResult: (Result<Boolean>) -> Unit,
    ) {
        onResult(Result.failure(UnsupportedOperationException("watchAsset not implemented")))
    }
    fun switchToBaseChain(
        onResult: (Result<Boolean>) -> Unit,
    ) {
        onResult(Result.failure(UnsupportedOperationException("switchToBaseChain not implemented")))
    }
    fun openCoinbaseDappBrowser(targetUrl: String) {}
    fun disconnect()
}

class CoinbaseWalletManager(
    context: Context,
    private val openIntent: (Intent) -> Unit,
) : WalletVerificationClient {

    private val sdk = CoinbaseWalletSDK(
        domain = Uri.parse(CALLBACK_URI),
        appContext = context.applicationContext,
        hostPackageName = COINBASE_WALLET_PACKAGE,
        openIntent = { intent -> openIntent(intent) },
    )

    override fun isCoinbaseWalletInstalled(): Boolean = sdk.isCoinbaseWalletInstalled

    override fun isConnected(): Boolean = sdk.isConnected

    override fun handleDeepLinkResponse(uri: Uri): Boolean = sdk.handleResponse(uri)

    override fun connectWallet(onResult: (Result<LinkedWalletAccount>) -> Unit) {
        if (!isCoinbaseWalletInstalled()) {
            onResult(
                Result.failure(
                    IllegalStateException(
                        "Coinbase Wallet (org.toshi) is not installed on this device."
                    )
                )
            )
            return
        }

        sdk.initiateHandshake(
            initialActions = listOf(Action(rpc = Web3JsonRPC.RequestAccounts())),
        ) { result, account ->
            result.fold(
                onSuccess = { actionResults ->
                    val firstError = actionResults.filterIsInstance<ActionResult.Error>().firstOrNull()
                    if (firstError != null) {
                        onResult(Result.failure(IllegalStateException(firstError.message)))
                    } else if (account != null) {
                        onResult(
                            Result.success(
                                LinkedWalletAccount(
                                    address = account.address,
                                    chain = account.chain,
                                    networkId = account.networkId,
                                )
                            )
                        )
                    } else {
                        val addressFromResult = actionResults
                            .filterIsInstance<ActionResult.Result>()
                            .firstOrNull()
                            ?.value
                        if (!addressFromResult.isNullOrBlank()) {
                            onResult(
                                Result.success(
                                    LinkedWalletAccount(
                                        address = addressFromResult,
                                        chain = "eth",
                                        networkId = LeonardGarciaRegistry.BASE_CHAIN_ID,
                                    )
                                )
                            )
                        } else {
                            onResult(Result.failure(IllegalStateException("No account returned by Coinbase Wallet.")))
                        }
                    }
                },
                onFailure = { err ->
                    onResult(Result.failure(err))
                },
            )
        }
    }

    override fun signPersonalMessage(
        address: String,
        message: String,
        onResult: (Result<String>) -> Unit,
    ) {
        if (!isCoinbaseWalletInstalled()) {
            onResult(
                Result.failure(
                    IllegalStateException(
                        "Coinbase Wallet (org.toshi) is not installed on this device."
                    )
                )
            )
            return
        }

        val request = RequestContent.Request(
            actions = listOf(
                Action(
                    rpc = Web3JsonRPC.PersonalSign(
                        address = address,
                        message = message,
                    )
                )
            )
        )

        sdk.makeRequest(request) { result ->
            result.fold(
                onSuccess = { actionResults ->
                    val firstError = actionResults.filterIsInstance<ActionResult.Error>().firstOrNull()
                    if (firstError != null) {
                        onResult(Result.failure(IllegalStateException(firstError.message)))
                    } else {
                        val signature = actionResults
                            .filterIsInstance<ActionResult.Result>()
                            .firstOrNull()
                            ?.value
                        if (!signature.isNullOrBlank()) {
                            onResult(Result.success(signature))
                        } else {
                            onResult(Result.failure(IllegalStateException("Empty signature returned by Coinbase Wallet.")))
                        }
                    }
                },
                onFailure = { err ->
                    onResult(Result.failure(err))
                },
            )
        }
    }

    override fun sendTransaction(
        fromAddress: String,
        toAddress: String?,
        valueWeiHex: String,
        dataHex: String,
        chainId: Long,
        onResult: (Result<String>) -> Unit,
    ) {
        if (!isCoinbaseWalletInstalled()) {
            onResult(
                Result.failure(
                    IllegalStateException(
                        "Coinbase Wallet (org.toshi) is not installed. Use Browser Wallet EIP-681 or install Coinbase Wallet."
                    )
                )
            )
            return
        }

        val txParams = JSONObject().apply {
            put("from", fromAddress)
            if (!toAddress.isNullOrBlank()) {
                put("to", toAddress)
            }
            put("value", valueWeiHex.ifBlank { "0x0" })
            put("data", dataHex.ifBlank { "0x" })
            put("chainId", "0x" + chainId.toString(16))
        }
        val paramsJson = JSONArray().put(txParams).toString()
        val request = RequestContent.Request(
            actions = listOf(
                Action(
                    method = "eth_sendTransaction",
                    paramsJson = paramsJson,
                )
            )
        )
        sdk.makeRequest(request) { result ->
            result.fold(
                onSuccess = { actionResults ->
                    val err = actionResults.filterIsInstance<ActionResult.Error>().firstOrNull()
                    if (err != null) {
                        onResult(Result.failure(IllegalStateException(err.message)))
                    } else {
                        val txHash = actionResults
                            .filterIsInstance<ActionResult.Result>()
                            .firstOrNull()
                            ?.value
                        if (!txHash.isNullOrBlank()) {
                            onResult(Result.success(txHash))
                        } else {
                            onResult(Result.failure(IllegalStateException("No transaction hash returned by Coinbase Wallet.")))
                        }
                    }
                },
                onFailure = { onResult(Result.failure(it)) },
            )
        }
    }

    override fun watchAsset(
        contractAddress: String,
        symbol: String,
        decimals: Int,
        imageUrl: String?,
        onResult: (Result<Boolean>) -> Unit,
    ) {
        if (!isCoinbaseWalletInstalled()) {
            onResult(
                Result.failure(
                    IllegalStateException(
                        "Coinbase Wallet (org.toshi) is not installed on this device."
                    )
                )
            )
            return
        }
        val options = JSONObject().apply {
            put("address", contractAddress)
            put("symbol", symbol.take(11))
            put("decimals", decimals)
            if (!imageUrl.isNullOrBlank()) {
                put("image", imageUrl)
            }
        }
        val watchParams = JSONObject().apply {
            put("type", "ERC20")
            put("options", options)
        }
        val request = RequestContent.Request(
            actions = listOf(
                Action(
                    method = "wallet_watchAsset",
                    paramsJson = watchParams.toString(),
                )
            )
        )
        sdk.makeRequest(request) { result ->
            result.fold(
                onSuccess = { actionResults ->
                    val err = actionResults.filterIsInstance<ActionResult.Error>().firstOrNull()
                    if (err != null) {
                        onResult(Result.failure(IllegalStateException(err.message)))
                    } else {
                        onResult(Result.success(true))
                    }
                },
                onFailure = { onResult(Result.failure(it)) },
            )
        }
    }

    override fun switchToBaseChain(onResult: (Result<Boolean>) -> Unit) {
        if (!isCoinbaseWalletInstalled()) {
            onResult(
                Result.failure(
                    IllegalStateException(
                        "Coinbase Wallet (org.toshi) is not installed on this device."
                    )
                )
            )
            return
        }
        val switchParams = JSONArray().put(
            JSONObject().put("chainId", LeonardGarciaRegistry.BASE_CHAIN_ID_HEX)
        ).toString()
        val request = RequestContent.Request(
            actions = listOf(
                Action(
                    method = "wallet_switchEthereumChain",
                    paramsJson = switchParams,
                )
            )
        )
        sdk.makeRequest(request) { result ->
            result.fold(
                onSuccess = { actionResults ->
                    val err = actionResults.filterIsInstance<ActionResult.Error>().firstOrNull()
                    if (err != null) {
                        onResult(Result.failure(IllegalStateException(err.message)))
                    } else {
                        onResult(Result.success(true))
                    }
                },
                onFailure = { onResult(Result.failure(it)) },
            )
        }
    }

    override fun openCoinbaseDappBrowser(targetUrl: String) {
        val clean = targetUrl.trim().ifBlank { "https://basescan.org/address/${LeonardGarciaRegistry.VALIDATOR_ADDRESS}" }
        val deepLink = "https://go.cb-w.com/dapp?cb_url=${Uri.encode(clean)}"
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(deepLink)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        openIntent(intent)
    }

    override fun disconnect() {
        sdk.resetSession()
    }

    companion object {
        const val CALLBACK_URI = "anikainc://wallet-callback"
        const val COINBASE_WALLET_PACKAGE = "org.toshi"
        const val COINBASE_WALLET_PLAY_STORE_URL =
            "https://play.google.com/store/apps/details?id=org.toshi"
    }
}
