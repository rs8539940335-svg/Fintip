package com.example.data

import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class PricingStrategy(
    val myntraPrice: Double,
    val ajioPrice: Double,
    val amazonPrice: Double,
    val rationale: String
)

data class OptimizedListing(
    val title: String,
    val description: String,
    val tags: List<String>
)

object GeminiClient {
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    suspend fun generatePricingStrategy(
        productName: String,
        category: String,
        basePrice: Double,
        stockCount: Int
    ): PricingStrategy? = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") return@withContext null

        val prompt = """
            Suggest an optimized dynamic pricing strategy across three e-commerce platforms (Myntra, Ajio, Amazon) for the following product:
            Name: $productName
            Category: $category
            Base Retail Price: ₹$basePrice
            Total Current Stock: $stockCount

            Pricing strategy rules:
            - Myntra: Typically accepts brand-focused slightly higher pricing, but requires appealing discount metrics (e.g. 5-15% margin).
            - Ajio: Highly aggressive trend/fashion pricing. Good to offer slightly lower prices to compete.
            - Amazon: Super dynamic, price-sensitive, volume-driven. Needs to be competitive.
            
            Return the ideal optimized pricing for each of the three platforms, along with a 1-sentence analytical rationale for the price difference.
            The return format must be a raw JSON object with exactly these fields:
            {
               "myntraPrice": Double,
               "ajioPrice": Double,
               "amazonPrice": Double,
               "rationale": "String explanation"
            }
        """.trimIndent()

        val jsonRequest = JSONObject().apply {
            put("contents", JSONArray().put(
                JSONObject().put("parts", JSONArray().put(
                    JSONObject().put("text", prompt)
                ))
            ))
            put("generationConfig", JSONObject().apply {
                put("responseMimeType", "application/json")
            })
        }

        try {
            val requestBody = jsonRequest.toString().toRequestBody("application/json".toMediaType())
            val request = Request.Builder()
                .url("https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash:generateContent?key=$apiKey")
                .post(requestBody)
                .build()

            val response = client.newCall(request).execute()
            if (!response.isSuccessful) return@withContext null

            val bodyText = response.body?.string() ?: ""
            val jsonResponse = JSONObject(bodyText)
            val candidates = jsonResponse.getJSONArray("candidates")
            val text = candidates.getJSONObject(0)
                .getJSONObject("content")
                .getJSONArray("parts")
                .getJSONObject(0)
                .getString("text")

            val resultObj = JSONObject(text)
            PricingStrategy(
                myntraPrice = resultObj.getDouble("myntraPrice"),
                ajioPrice = resultObj.getDouble("ajioPrice"),
                amazonPrice = resultObj.getDouble("amazonPrice"),
                rationale = resultObj.getString("rationale")
            )
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    suspend fun generateOptimizedDescription(
        name: String,
        category: String,
        description: String
    ): OptimizedListing? = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") return@withContext null

        val prompt = """
            Optimize this e-commerce listing for a fashion marketplace (Myntra/AJIO style):
            Original Title: $name
            Category: $category
            Original Description: $description

            Please provide:
            1. An optimized, high-impact, catchy SEO title (maximum 50 characters).
            2. An engaging, stylish product description written for fashion buyers.
            3. A list of 4 relevant tags (like 'casual', 'slimfit', 'streetwear').

            Return a raw JSON object matching this schema:
            {
               "title": "String",
               "description": "String",
               "tags": ["String", "String", "String", "String"]
            }
        """.trimIndent()

        val jsonRequest = JSONObject().apply {
            put("contents", JSONArray().put(
                JSONObject().put("parts", JSONArray().put(
                    JSONObject().put("text", prompt)
                ))
            ))
            put("generationConfig", JSONObject().apply {
                put("responseMimeType", "application/json")
            })
        }

        try {
            val requestBody = jsonRequest.toString().toRequestBody("application/json".toMediaType())
            val request = Request.Builder()
                .url("https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash:generateContent?key=$apiKey")
                .post(requestBody)
                .build()

            val response = client.newCall(request).execute()
            if (!response.isSuccessful) return@withContext null

            val bodyText = response.body?.string() ?: ""
            val jsonResponse = JSONObject(bodyText)
            val candidates = jsonResponse.getJSONArray("candidates")
            val text = candidates.getJSONObject(0)
                .getJSONObject("content")
                .getJSONArray("parts")
                .getJSONObject(0)
                .getString("text")

            val resultObj = JSONObject(text)
            val tagsArr = resultObj.getJSONArray("tags")
            val tags = mutableListOf<String>()
            for (i in 0 until tagsArr.length()) {
                tags.add(tagsArr.getString(i))
            }

            OptimizedListing(
                title = resultObj.getString("title"),
                description = resultObj.getString("description"),
                tags = tags
            )
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}
