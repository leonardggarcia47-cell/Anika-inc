package com.example

import com.example.bridge.HttpClientCloudBridgeClient
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CloudBridgeClientRobolectricTest {

    @Test
    fun cloudBridgeClient_sendsBearerTokenAndParsesGeminiResponse() = runBlocking {
        val capturedHeaders = mutableListOf<Map<String, String>>()
        val capturedBodies = mutableListOf<String>()

        val mockOkHttpClient = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val req = chain.request()
                capturedHeaders.add(req.headers.toMultimap().mapValues { it.value.joinToString(",") })
                val bodyStr = when {
                    req.url.encodedPath == "/health" -> """
                        {"status":"HEALTHY","version":"0.2.0","bridge":{"gcp_project_id":"gen-lang-client-0783264732","cloud_run_region":"us-west2","keys_shipped_to_android":false}}
                    """.trimIndent()
                    req.url.encodedPath == "/api/v1/connectors/gemini/execute" -> {
                        req.body?.let {
                            val buffer = okio.Buffer()
                            it.writeTo(buffer)
                            capturedBodies.add(buffer.readUtf8())
                        }
                        """
                        {"module_id":"gemini","action":"research","permission_tier":"WRITE","scope_enforced":"gemini:analyze","result":{"text":"Cloud Run Gemini Bridge operational. Model gemini-3.8-flash verified."}}
                        """.trimIndent()
                    }
                    else -> "{}"
                }
                Response.Builder()
                    .request(req)
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body(bodyStr.toResponseBody())
                    .build()
            }
            .build()

        val client = HttpClientCloudBridgeClient(tokenProvider = null, customHttpClient = mockOkHttpClient)
        val baseUrl = "https://anika-google-bridge-706410201219.us-west2.run.app"

        val healthRes = client.healthCheck(baseUrl)
        assertTrue(healthRes.isSuccess)
        val health = healthRes.getOrThrow()
        assertEquals("HEALTHY", health.status)
        assertEquals("gen-lang-client-0783264732", health.projectId)

        val analysisRes = client.analyzeWithGemini(
            baseUrl = baseUrl,
            firebaseIdToken = "firebase-id-token-test-xyz",
            prompt = "Analyze Garcia Sounds asset provenance on Base 8453",
            modelId = "gemini-3.8-flash",
        )
        assertTrue(analysisRes.isSuccess)
        val analysis = analysisRes.getOrThrow()
        assertTrue(analysis.result.contains("Cloud Run Gemini Bridge operational"))
        assertEquals("gemini:analyze", analysis.scopeEnforced)

        assertEquals(2, capturedHeaders.size)
        val geminiHeaders = capturedHeaders[1]
        assertEquals("Bearer firebase-id-token-test-xyz", geminiHeaders["authorization"])
        assertEquals(1, capturedBodies.size)
        assertTrue(capturedBodies[0].contains("Analyze Garcia Sounds asset provenance"))
    }

    @Test
    fun tokenProviderInterceptor_automaticallyAttachesFirebaseToken() = runBlocking {
        val capturedHeaders = mutableListOf<Map<String, String>>()
        val customOkHttp = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val req = chain.request()
                capturedHeaders.add(req.headers.toMultimap().mapValues { it.value.joinToString(",") })
                Response.Builder()
                    .request(req)
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body("""{"module_id":"gemini","result":"ok"}""".toResponseBody())
                    .build()
            }
            .build()

        val client = HttpClientCloudBridgeClient(
            tokenProvider = { "auto-injected-firebase-token-999" },
            customHttpClient = customOkHttp,
        )
        val res = client.analyzeWithGemini(
            baseUrl = "https://anika-google-bridge.run.app",
            firebaseIdToken = "",
            prompt = "Test auto-token interceptor",
        )
        assertTrue(res.isSuccess)
        assertTrue(capturedHeaders.isNotEmpty())
        val authHeader = capturedHeaders.last()["authorization"]
        assertEquals("Bearer auto-injected-firebase-token-999", authHeader)
    }
}
