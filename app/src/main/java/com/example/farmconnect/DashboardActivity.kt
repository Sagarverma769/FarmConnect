package com.example.farmconnect

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth

class DashboardActivity : AppCompatActivity() {
    private lateinit var logoutBtn: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_dashboard)

        logoutBtn = findViewById(R.id.btnLogout)
        val uploadButton = findViewById<Button>(R.id.uploadButton)
        val buyerBtn: Button = findViewById(R.id.buyerButton)
        buyerBtn.setOnClickListener {
            startActivity(Intent(this, FarmerDashboardActivity::class.java))
        }

        uploadButton.setOnClickListener {
            startActivity(Intent(this, BuyerDashboardActivity::class.java))
        }

        logoutBtn.setOnClickListener {
            FirebaseAuth.getInstance().signOut()
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }
    }
}
