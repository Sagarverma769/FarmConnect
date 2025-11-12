package com.example.farmconnect

import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class ConfirmedOrdersActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_confirmed_orders)

        val productName = intent.getStringExtra("productName")
        val buyer = intent.getStringExtra("buyer")
        val price = intent.getStringExtra("price")

        val infoText: TextView = findViewById(R.id.confirmedOrderText)
        infoText.text = """
            ✅ Order Confirmed!
            Product: $productName
            Buyer: $buyer
            Price: ₹$price
        """.trimIndent()
    }
}
