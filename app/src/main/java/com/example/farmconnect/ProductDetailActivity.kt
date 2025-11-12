package com.example.farmconnect

import android.os.Bundle
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide

class ProductDetailActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_product_detail)

        val productImage: ImageView = findViewById(R.id.detailProductImage)
        val titleText: TextView = findViewById(R.id.detailTitle)
        val priceText: TextView = findViewById(R.id.detailPrice)
        val descText: TextView = findViewById(R.id.detailDescription)

        // Retrieve data from intent
        val title = intent.getStringExtra("title")
        val price = intent.getStringExtra("price")
        val description = intent.getStringExtra("description")
        val imageUrl = intent.getStringExtra("imageUrl")

        // Set values
        titleText.text = title
        priceText.text = "₹ $price"
        descText.text = description

        Glide.with(this).load(imageUrl).into(productImage)
    }
}
