package com.example.farmconnect

import android.Manifest
import android.content.pm.PackageManager
import android.location.Geocoder
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.core.app.ActivityCompat
import com.example.farmconnect.data.OpenRouterClient
import com.example.farmconnect.data.OpenRouterMessage
import com.example.farmconnect.data.OpenRouterRequest
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.material.textfield.TextInputEditText
import okhttp3.ResponseBody
import org.json.JSONObject
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.text.SimpleDateFormat
import java.util.*

class AiPricePredictionActivity : AppCompatActivity() {

    private lateinit var etCropName: TextInputEditText
    private lateinit var etRegion: TextInputEditText
    private lateinit var btnAiSuggest: Button
    private lateinit var btnPredict: Button
    private lateinit var progressBar: ProgressBar
    private lateinit var cardResults: CardView
    private lateinit var layoutActionButtons: LinearLayout
    private lateinit var btnViewHistory: Button
    private lateinit var btnExportData: Button

    // Result TextViews
    private lateinit var tvCropNameResult: TextView
    private lateinit var tvRegionResult: TextView
    private lateinit var tvLastUpdated: TextView
    private lateinit var tvCurrentPrice: TextView
    private lateinit var tvPredictedPriceMin: TextView
    private lateinit var tvPredictedPriceMax: TextView
    private lateinit var tvPriceTrend: TextView
    private lateinit var tvInsights: TextView
    private lateinit var tvWeatherImpact: TextView
    private lateinit var tvDemandTrend: TextView
    private lateinit var tvSupplyStatus: TextView
    private lateinit var tvRecommendation: TextView
    private lateinit var tvConfidence: TextView

    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private val LOCATION_PERMISSION_REQUEST = 100
    private val TAG = "AiPricePredictor"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_ai_price_prediction)

        initializeViews()
        setupLocationClient()
        setupClickListeners()
    }

    private fun initializeViews() {
        etCropName = findViewById(R.id.etCropName)
        etRegion = findViewById(R.id.etRegion)
        btnAiSuggest = findViewById(R.id.btnAiSuggest)
        btnPredict = findViewById(R.id.btnPredict)
        progressBar = findViewById(R.id.progressBar)
        cardResults = findViewById(R.id.cardResults)
        layoutActionButtons = findViewById(R.id.layoutActionButtons)
        btnViewHistory = findViewById(R.id.btnViewHistory)
        btnExportData = findViewById(R.id.btnExportData)

        // Result views
        tvCropNameResult = findViewById(R.id.tvCropNameResult)
        tvRegionResult = findViewById(R.id.tvRegionResult)
        tvLastUpdated = findViewById(R.id.tvLastUpdated)
        tvCurrentPrice = findViewById(R.id.tvCurrentPrice)
        tvPredictedPriceMin = findViewById(R.id.tvPredictedPriceMin)
        tvPredictedPriceMax = findViewById(R.id.tvPredictedPriceMax)
        tvPriceTrend = findViewById(R.id.tvPriceTrend)
        tvInsights = findViewById(R.id.tvInsights)
        tvWeatherImpact = findViewById(R.id.tvWeatherImpact)
        tvDemandTrend = findViewById(R.id.tvDemandTrend)
        tvSupplyStatus = findViewById(R.id.tvSupplyStatus)
        tvRecommendation = findViewById(R.id.tvRecommendation)
        tvConfidence = findViewById(R.id.tvConfidence)
    }

    private fun setupLocationClient() {
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
    }

    private fun setupClickListeners() {
        btnAiSuggest.setOnClickListener {
            getLocationAndSuggest()
        }

        btnPredict.setOnClickListener {
            val cropName = etCropName.text.toString().trim()
            val region = etRegion.text.toString().trim()

            if (cropName.isEmpty() || region.isEmpty()) {
                Toast.makeText(this, "Please enter both crop name and region", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            predictPrice(cropName, region)
        }

        btnViewHistory.setOnClickListener {
            Toast.makeText(this, "Historical price data coming soon!", Toast.LENGTH_SHORT).show()
        }

        btnExportData.setOnClickListener {
            Toast.makeText(this, "Export functionality coming soon!", Toast.LENGTH_SHORT).show()
        }
    }

    private fun getLocationAndSuggest() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
            != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION),
                LOCATION_PERMISSION_REQUEST
            )
            return
        }

        showLoading(true)
        fusedLocationClient.lastLocation.addOnSuccessListener { location ->
            if (location != null) {
                val geocoder = Geocoder(this, Locale.getDefault())
                try {
                    @Suppress("DEPRECATION")
                    val addresses = geocoder.getFromLocation(location.latitude, location.longitude, 1)
                    if (addresses?.isNotEmpty() == true) {
                        val city = addresses[0].locality ?: addresses[0].subAdminArea ?: "Ludhiana"
                        val state = addresses[0].adminArea ?: "Punjab"
                        getSuggestionFromAI(city, state)
                    } else {
                        showLoading(false)
                        Toast.makeText(this, "Could not determine location", Toast.LENGTH_SHORT).show()
                    }
                } catch (e: Exception) {
                    showLoading(false)
                    Log.e(TAG, "Location error: ${e.message}", e)
                    Toast.makeText(this, "Error getting location: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            } else {
                showLoading(false)
                Toast.makeText(this, "Location not available. Using default: Punjab", Toast.LENGTH_SHORT).show()
                getSuggestionFromAI("Ludhiana", "Punjab")
            }
        }.addOnFailureListener { e ->
            showLoading(false)
            Log.e(TAG, "Failed to get location: ${e.message}", e)
            Toast.makeText(this, "Could not get location", Toast.LENGTH_SHORT).show()
        }
    }

    private fun getSuggestionFromAI(city: String, state: String) {
        val currentMonth = SimpleDateFormat("MMMM", Locale.getDefault()).format(Date())

        val prompt = """You are an agricultural expert for India. Based on the location and current season, suggest the most profitable crop.

Location: $city, $state, India
Current Month: $currentMonth

Consider:
- Current season (Kharif, Rabi, Zaid)
- Regional soil conditions
- Market demand
- Weather patterns

Respond ONLY with a JSON object, no other text:
{
  "crop": "crop name",
  "region": "best market/mandi name"
}"""

        val messages = listOf(
            OpenRouterMessage(role = "user", content = prompt)
        )

        val request = OpenRouterRequest(
            model = "mistralai/mistral-7b-instruct:free",
            messages = messages
        )

        Log.d(TAG, "Requesting AI suggestion for $city, $state")

        val apiKey = BuildConfig.GEMINI_API_KEY
        val authToken = "Bearer $apiKey"
        val httpReferer = "https://github.com/farmconnect"

        OpenRouterClient.api.getChatCompletion(
            token = authToken,
            referer = httpReferer,
            request = request
        ).enqueue(object : Callback<ResponseBody> {
            override fun onResponse(call: Call<ResponseBody>, response: Response<ResponseBody>) {
                showLoading(false)
                Log.d(TAG, "Suggestion response code: ${response.code()}")

                if (response.isSuccessful) {
                    val responseBody = response.body()?.string()
                    Log.d(TAG, "Suggestion response: ${responseBody?.take(200)}")
                    parseAISuggestion(responseBody)
                } else {
                    val errorBody = response.errorBody()?.string()
                    Log.e(TAG, "Suggestion failed: ${response.code()} - $errorBody")
                    runOnUiThread {
                        Toast.makeText(this@AiPricePredictionActivity,
                            "Failed to get suggestion. Error: ${response.code()}",
                            Toast.LENGTH_SHORT).show()
                    }
                }
            }

            override fun onFailure(call: Call<ResponseBody>, t: Throwable) {
                showLoading(false)
                Log.e(TAG, "Suggestion network error: ${t.message}", t)
                runOnUiThread {
                    Toast.makeText(this@AiPricePredictionActivity,
                        "Network error: ${t.message}", Toast.LENGTH_SHORT).show()
                }
            }
        })
    }

    private fun parseAISuggestion(responseBody: String?) {
        try {
            if (responseBody.isNullOrEmpty()) {
                Log.e(TAG, "Empty response body")
                runOnUiThread {
                    Toast.makeText(this, "Empty response from AI", Toast.LENGTH_SHORT).show()
                }
                return
            }

            val jsonResponse = JSONObject(responseBody)
            val choices = jsonResponse.getJSONArray("choices")
            if (choices.length() == 0) {
                Log.e(TAG, "No choices in suggestion response")
                runOnUiThread { Toast.makeText(this, "AI suggestion was empty.", Toast.LENGTH_SHORT).show() }
                return
            }
            val message = choices.getJSONObject(0).getJSONObject("message")
            val content = message.getString("content")

            Log.d(TAG, "AI suggestion content: $content")

            // Extract JSON from response
            var jsonContent = content
            if (content.contains("```json")) {
                val start = content.indexOf("```json") + 7
                val end = content.indexOf("```", start)
                if (end > start) {
                    jsonContent = content.substring(start, end).trim()
                }
            }

            val jsonStart = jsonContent.indexOf("{")
            val jsonEnd = jsonContent.lastIndexOf("}") + 1
            if (jsonStart != -1 && jsonEnd > jsonStart) {
                val extracted = jsonContent.substring(jsonStart, jsonEnd)
                val suggestion = JSONObject(extracted)

                val crop = suggestion.optString("crop", "Wheat")
                val region = suggestion.optString("region", "Punjab")

                runOnUiThread {
                    etCropName.setText(crop)
                    etRegion.setText(region)
                    Toast.makeText(this, "✨ AI suggested: $crop in $region", Toast.LENGTH_LONG).show()
                }
            } else {
                Log.w(TAG, "No JSON found in suggestion response")
                runOnUiThread {
                    Toast.makeText(this, "Could not parse AI suggestion", Toast.LENGTH_SHORT).show()
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Parse suggestion error: ${e.message}", e)
            runOnUiThread {
                Toast.makeText(this, "Error parsing suggestion: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun predictPrice(cropName: String, region: String) {
        showLoading(true)
        cardResults.visibility = View.GONE
        layoutActionButtons.visibility = View.GONE

        val currentDate = Calendar.getInstance()
        val month = currentDate.getDisplayName(Calendar.MONTH, Calendar.LONG, Locale.getDefault())
        val year = currentDate.get(Calendar.YEAR)

        // Simplified prompt that works better with free models
        val prompt = """Analyze the agricultural market for:
Crop: $cropName
Region: $region, India
Date: $month $year

Provide a price prediction in JSON format only. No other text.

{
"current_price": <number>,
"predicted_min": <number>,
"predicted_max": <number>,
"trend_percentage": <number>,
"trend_direction": "up or down or stable",
"weather_impact": "Favorable or Neutral or Unfavorable",
"demand_trend": "High or Moderate or Low",
"supply_status": "Surplus or Moderate or Shortage",
"confidence_score": <number between 60-90>,
"insights": "Brief 2 sentence analysis",
"recommendation": "Brief 1 sentence advice for farmers"
}

Only return the JSON object, nothing else."""

        val messages = listOf(
            OpenRouterMessage(role = "user", content = prompt)
        )

        val request = OpenRouterRequest(
            model = "mistralai/mistral-7b-instruct:free",
            messages = messages
        )

        Log.d(TAG, "Requesting price prediction for $cropName in $region")

        val apiKey = BuildConfig.GEMINI_API_KEY
        val authToken = "Bearer $apiKey"
        val httpReferer = "https://github.com/farmconnect"

        OpenRouterClient.api.getChatCompletion(
            token = authToken,
            referer = httpReferer,
            request = request
        ).enqueue(object : Callback<ResponseBody> {
            override fun onResponse(call: Call<ResponseBody>, response: Response<ResponseBody>) {
                showLoading(false)
                Log.d(TAG, "Prediction response code: ${response.code()}")

                if (response.isSuccessful) {
                    val responseBody = response.body()?.string()
                    Log.d(TAG, "Full prediction response: $responseBody")
                    parsePrediction(responseBody, cropName, region)
                } else {
                    val errorBody = response.errorBody()?.string()
                    Log.e(TAG, "Prediction failed: ${response.code()} - $errorBody")
                    runOnUiThread {
                        Toast.makeText(this@AiPricePredictionActivity,
                            "Using estimated data due to API error",
                            Toast.LENGTH_LONG).show()
                        displayFallbackPrediction(cropName, region)
                    }
                }
            }

            override fun onFailure(call: Call<ResponseBody>, t: Throwable) {
                showLoading(false)
                Log.e(TAG, "Prediction network error: ${t.message}", t)
                runOnUiThread {
                    Toast.makeText(this@AiPricePredictionActivity,
                        "Network error. Using estimated data.",
                        Toast.LENGTH_LONG).show()
                    displayFallbackPrediction(cropName, region)
                }
            }
        })
    }

    private fun parsePrediction(responseBody: String?, cropName: String, region: String) {
        try {
            if (responseBody.isNullOrEmpty()) {
                Log.e(TAG, "Empty prediction response")
                runOnUiThread {
                    displayFallbackPrediction(cropName, region)
                }
                return
            }

            val jsonResponse = JSONObject(responseBody)
            val choices = jsonResponse.getJSONArray("choices")
            if (choices.length() == 0) {
                Log.e(TAG, "No choices found in AI response")
                runOnUiThread {
                    displayFallbackPrediction(cropName, region)
                }
                return
            }
            val message = choices.getJSONObject(0).getJSONObject("message")
            val content = message.getString("content")

            Log.d(TAG, "AI raw content: $content")
            Log.d(TAG, "Full content length: ${content.length}")

            try {
                // Method 1: Try to extract from markdown code blocks
                var jsonContent = content

                if (content.contains("```json")) {
                    val start = content.indexOf("```json") + 7
                    val end = content.indexOf("```", start)
                    if (end > start) {
                        jsonContent = content.substring(start, end).trim()
                        Log.d(TAG, "Extracted from ```json block")
                    }
                } else if (content.contains("```")) {
                    val start = content.indexOf("```") + 3
                    val end = content.indexOf("```", start)
                    if (end > start) {
                        jsonContent = content.substring(start, end).trim()
                        Log.d(TAG, "Extracted from ``` block")
                    }
                }

                // Method 2: Find JSON object by braces
                val jsonStart = jsonContent.indexOf('{')
                if (jsonStart == -1) {
                    Log.w(TAG, "No JSON object found, using fallback data")
                    runOnUiThread {
                        displayFallbackPrediction(cropName, region)
                    }
                    return
                }

                // Find matching closing brace
                var balance = 0
                var jsonEnd = -1
                for (i in jsonStart until jsonContent.length) {
                    when (jsonContent[i]) {
                        '{' -> balance++
                        '}' -> {
                            balance--
                            if (balance == 0) {
                                jsonEnd = i + 1
                                break
                            }
                        }
                    }
                }

                if (jsonEnd == -1 || jsonEnd <= jsonStart) {
                    Log.w(TAG, "No complete JSON object found, using fallback")
                    runOnUiThread {
                        displayFallbackPrediction(cropName, region)
                    }
                    return
                }

                val extractedJson = jsonContent.substring(jsonStart, jsonEnd)
                Log.d(TAG, "Extracted JSON: $extractedJson")

                // Try to parse the JSON
                try {
                    val prediction = JSONObject(extractedJson)

                    // Validate that we have essential fields
                    val hasPrice = prediction.has("current_price") || prediction.has("predicted_min") || prediction.has("predicted_max")

                    if (!hasPrice) {
                        Log.w(TAG, "JSON missing price fields, using fallback")
                        runOnUiThread {
                            displayFallbackPrediction(cropName, region)
                        }
                        return
                    }

                    runOnUiThread {
                        displayPrediction(prediction, cropName, region)
                    }
                } catch (parseError: Exception) {
                    Log.e(TAG, "JSON parse error: ${parseError.message}")
                    runOnUiThread {
                        displayFallbackPrediction(cropName, region)
                    }
                }

            } catch (extractError: Exception) {
                Log.e(TAG, "Extraction error: ${extractError.message}", extractError)
                runOnUiThread {
                    displayFallbackPrediction(cropName, region)
                }
            }

        } catch (e: Exception) {
            Log.e(TAG, "Parse prediction error: ${e.message}", e)
            runOnUiThread {
                displayFallbackPrediction(cropName, region)
            }
        }
    }

    // Fallback method to show estimated data when AI parsing fails
    private fun displayFallbackPrediction(cropName: String, region: String) {
        // Create a fallback prediction based on common crop prices in India
        val fallbackPrediction = JSONObject().apply {
            // Base prices for common crops (per quintal)
            val basePrice = when (cropName.lowercase()) {
                "wheat" -> 2500
                "rice", "paddy" -> 2200
                "cotton" -> 6500
                "sugarcane" -> 350
                "maize", "corn" -> 2000
                "potato" -> 1200
                "tomato" -> 1500
                "onion" -> 2000
                "soybean" -> 4500
                "mustard" -> 5500
                "bajra" -> 2300
                "jowar" -> 3000
                "chickpea", "chana" -> 5200
                "pigeon pea", "arhar", "tur" -> 6000
                "groundnut", "peanut" -> 5500
                "sunflower" -> 6200
                "barley" -> 1800
                "millets" -> 2500
                "green gram", "moong" -> 7000
                "black gram", "urad" -> 6500
                else -> 2000 // default
            }

            put("current_price", basePrice)
            put("predicted_min", (basePrice * 0.92).toInt()) // -8%
            put("predicted_max", (basePrice * 1.08).toInt()) // +8%
            put("trend_percentage", 5)
            put("trend_direction", "stable")
            put("weather_impact", "Neutral")
            put("demand_trend", "Moderate")
            put("supply_status", "Moderate")
            put("confidence_score", 65)
            put("insights", "Based on historical averages for $cropName in $region. Current market conditions suggest moderate demand with stable supply. Weather patterns are within normal ranges.")
            put("recommendation", "Monitor market prices over the next week. Consider selling if prices approach the maximum predicted range. Local mandi prices may vary.")
        }

        Toast.makeText(this,
            "📊 Using estimated data based on market averages",
            Toast.LENGTH_LONG).show()

        displayPrediction(fallbackPrediction, cropName, region)
    }

    private fun displayPrediction(prediction: JSONObject, cropName: String, region: String) {
        try {
            // Update timestamp
            val timeFormat = SimpleDateFormat("MMM dd, yyyy 'at' hh:mm a", Locale.getDefault())
            tvLastUpdated.text = "Updated: ${timeFormat.format(Date())}"

            // Display crop and region
            tvCropNameResult.text = cropName.replaceFirstChar {
                if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString()
            }
            tvRegionResult.text = "📍 $region"

            // Display prices with safe defaults
            val currentPrice = prediction.optInt("current_price", 2000)
            val predictedMin = prediction.optInt("predicted_min", (currentPrice * 0.9).toInt())
            val predictedMax = prediction.optInt("predicted_max", (currentPrice * 1.1).toInt())

            tvCurrentPrice.text = "₹${formatPrice(currentPrice)}/quintal"
            tvPredictedPriceMin.text = "₹${formatPrice(predictedMin)}"
            tvPredictedPriceMax.text = "₹${formatPrice(predictedMax)}"

            // Display trend
            val trendPercentage = prediction.optInt("trend_percentage", 5)
            val trendDirection = prediction.optString("trend_direction", "stable").lowercase()

            val trendIcon = when (trendDirection) {
                "up" -> "📈"
                "down" -> "📉"
                else -> "➡️"
            }

            val trendText = when (trendDirection) {
                "up" -> "rise"
                "down" -> "fall"
                else -> "remain stable"
            }

            val trendColor = when (trendDirection) {
                "up" -> android.R.color.holo_green_dark
                "down" -> android.R.color.holo_red_dark
                else -> android.R.color.darker_gray
            }

            tvPriceTrend.text = "$trendIcon Expected to $trendText by ${Math.abs(trendPercentage)}%"
            tvPriceTrend.setTextColor(getColor(trendColor))

            // Display market factors
            val weatherImpact = prediction.optString("weather_impact", "Neutral")
            val demandTrend = prediction.optString("demand_trend", "Moderate")
            val supplyStatus = prediction.optString("supply_status", "Moderate")

            tvWeatherImpact.text = weatherImpact
            tvDemandTrend.text = demandTrend
            tvSupplyStatus.text = supplyStatus

            setFactorColor(tvWeatherImpact, weatherImpact)
            setFactorColor(tvDemandTrend, demandTrend)
            setFactorColor(tvSupplyStatus, supplyStatus)

            // Display insights and recommendation with defaults
            val defaultInsights = "Market conditions for $cropName in $region show moderate activity. Prices are influenced by seasonal demand and local supply conditions."
            val defaultRecommendation = "Monitor local mandi prices and consider market timing for optimal returns."

            tvInsights.text = prediction.optString("insights", defaultInsights)
            tvRecommendation.text = prediction.optString("recommendation", defaultRecommendation)

            // Display confidence score
            val confidence = prediction.optInt("confidence_score", 70)
            tvConfidence.text = "$confidence%"

            val confidenceColor = when {
                confidence >= 80 -> android.R.color.holo_green_dark
                confidence >= 60 -> android.R.color.holo_orange_dark
                else -> android.R.color.holo_red_dark
            }
            tvConfidence.setTextColor(getColor(confidenceColor))

            // Show results
            cardResults.visibility = View.VISIBLE
            layoutActionButtons.visibility = View.VISIBLE

            Log.d(TAG, "Successfully displayed prediction for $cropName")

        } catch (e: Exception) {
            Log.e(TAG, "Display error: ${e.message}", e)
            Toast.makeText(this, "Error displaying results. Please try again.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun formatPrice(price: Int): String {
        return when {
            price >= 10000 -> String.format(Locale.getDefault(), "%,d", price)
            else -> price.toString()
        }
    }

    private fun setFactorColor(textView: TextView, value: String) {
        val color = when (value.lowercase()) {
            "high", "very high", "favorable", "good", "surplus" -> android.R.color.holo_green_dark
            "moderate", "medium", "neutral", "stable" -> android.R.color.holo_orange_dark
            "low", "very low", "unfavorable", "poor", "shortage" -> android.R.color.holo_red_dark
            else -> android.R.color.darker_gray
        }
        textView.setTextColor(getColor(color))
    }

    private fun showLoading(show: Boolean) {
        runOnUiThread {
            progressBar.visibility = if (show) View.VISIBLE else View.GONE
            btnPredict.isEnabled = !show
            btnAiSuggest.isEnabled = !show

            if (show) {
                btnPredict.alpha = 0.5f
                btnAiSuggest.alpha = 0.5f
            } else {
                btnPredict.alpha = 1.0f
                btnAiSuggest.alpha = 1.0f
            }
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == LOCATION_PERMISSION_REQUEST) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                getLocationAndSuggest()
            } else {
                Toast.makeText(this, "Location permission denied", Toast.LENGTH_SHORT).show()
            }
        }
    }
}