package com.example.farmconnect

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth

class FarmerDashboardActivity : AppCompatActivity() {
    private lateinit var viewRequestsBtn: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_farmer_dashboard)

        val uploadBtn = findViewById<Button>(R.id.uploadProductBtn)
        val myProductsBtn = findViewById<Button>(R.id.myProductsBtn)
        val logoutBtn = findViewById<Button>(R.id.logoutBtn)
        val predictButton = findViewById<Button>(R.id.btnPredictDemand)
        val demandText = findViewById<TextView>(R.id.highDemandCrop)
        val aiBtn = findViewById<Button>(R.id.aiBtn)  // AI Price Prediction Button

        // Example static crops with demand scores
        val crops = mapOf("Garlic" to 742, "Tomato" to 680, "Onion" to 710)
        val highDemandCrop = crops.maxByOrNull { it.value }?.key

        demandText.text = "Predicted High-Demand Crop for Next Month"

        predictButton.setOnClickListener {
            val intent = Intent(this, DemandPredictionActivity::class.java)
            startActivity(intent)
        }

        viewRequestsBtn = findViewById(R.id.viewRequestsBtn)
        viewRequestsBtn.setOnClickListener {
            startActivity(Intent(this, FarmerRequestsActivity::class.java))
        }

        uploadBtn.setOnClickListener {
            startActivity(Intent(this, ProductUploadActivity::class.java))
        }

        myProductsBtn.setOnClickListener {
            startActivity(Intent(this, ProductListActivity::class.java))
        }

        aiBtn.setOnClickListener {
            startActivity(Intent(this, AiPricePredictionActivity::class.java))
        }


        logoutBtn.setOnClickListener {
            FirebaseAuth.getInstance().signOut()
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }
    }
}