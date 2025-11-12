package com.example.farmconnect

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class BuyerDashboardActivity : AppCompatActivity() {

    private lateinit var listView: ListView
    private val db = FirebaseFirestore.getInstance()
    private val products = mutableListOf<Map<String, Any>>()
    private val auth = FirebaseAuth.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_buyer_dashboard)

        listView = findViewById(R.id.buyerProductList)
        fetchProducts()
    }

    private fun fetchProducts() {
        db.collection("products")
            .get()
            .addOnSuccessListener { result ->
                products.clear()
                for (document in result) {
                    val data = document.data.toMutableMap()
                    data["id"] = document.id  // ✅ ensure ID exists
                    products.add(data)
                }
                listView.adapter = ProductAdapter()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_LONG).show()
            }
    }

    inner class ProductAdapter : BaseAdapter() {
        override fun getCount(): Int = products.size
        override fun getItem(position: Int): Any = products[position]
        override fun getItemId(position: Int): Long = position.toLong()

        override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
            val view = convertView ?: LayoutInflater.from(this@BuyerDashboardActivity)
                .inflate(R.layout.item_buyer_product, parent, false)

            val title: TextView = view.findViewById(R.id.productTitle)
            val price: TextView = view.findViewById(R.id.productPrice)
            val image: ImageView = view.findViewById(R.id.productImage)
            val btnContact: Button = view.findViewById(R.id.btnContact)
            val btnBuy: Button = view.findViewById(R.id.btnBuy)
            val btnNotifications: Button = findViewById(R.id.btnNotifications)



            val product = products[position]

            title.text = product["title"].toString()
            price.text = "₹ ${product["price"].toString()}"
            Glide.with(this@BuyerDashboardActivity)
                .load(product["imageUrl"].toString())
                .into(image)

            // 📞 Contact farmer
            btnContact.setOnClickListener {
                val intent = Intent(Intent.ACTION_DIAL)
                intent.data = Uri.parse("tel:+911234567890") // later replace with farmer contact
                startActivity(intent)
            }

            btnNotifications.setOnClickListener {
                val intent = Intent(this@BuyerDashboardActivity, BuyerNotificationsActivity::class.java)
                startActivity(intent)
}
            // 🛒 Buy product
            btnBuy.setOnClickListener {
                val buyerId = auth.currentUser?.uid ?: "AnonymousBuyer"

                val buyRequest = hashMapOf(
                    "productId" to product["id"],
                    "productName" to product["title"],
                    "price" to product["price"],
                    "buyer" to "Buyer123",
                    "farmerId" to product["farmerId"], // 👈 ADD THIS
                    "status" to "Pending",
                    "timestamp" to System.currentTimeMillis()


                )

                db.collection("purchase_requests").add(buyRequest)
                    .addOnSuccessListener {
                        Toast.makeText(this@BuyerDashboardActivity, "✅ Request sent to farmer!", Toast.LENGTH_SHORT).show()
                    }
                    .addOnFailureListener {
                        Toast.makeText(this@BuyerDashboardActivity, "❌ Failed to send request", Toast.LENGTH_SHORT).show()
                    }
            }

            return view
        }
    }
}
