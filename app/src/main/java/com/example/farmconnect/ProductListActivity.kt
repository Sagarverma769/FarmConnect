package com.example.farmconnect

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.google.firebase.firestore.FirebaseFirestore

class ProductListActivity : AppCompatActivity() {

    private lateinit var listView: ListView
    private val db = FirebaseFirestore.getInstance()
    private val products = mutableListOf<Map<String, Any>>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_product_list)

        listView = findViewById(R.id.productListView)
        fetchProducts()
    }

    private fun fetchProducts() {
        db.collection("products")
            .get()
            .addOnSuccessListener { result ->
                products.clear()
                for (document in result) {
                    // add document id to data so we can access later
                    val productData = document.data.toMutableMap()
                    productData["id"] = document.id
                    products.add(productData)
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
            val view = convertView ?: LayoutInflater.from(this@ProductListActivity)
                .inflate(R.layout.item_product, parent, false)

            val title: TextView = view.findViewById(R.id.productTitle)
            val price: TextView = view.findViewById(R.id.productPrice)
            val image: ImageView = view.findViewById(R.id.productImage)
            val btnEdit: Button = view.findViewById(R.id.btnEdit)
            val btnDelete: Button = view.findViewById(R.id.btnDelete)

            val product = products[position]
            val docId = product["id"].toString()

            title.text = product["title"].toString()
            price.text = "₹ ${product["price"].toString()}"
            Glide.with(this@ProductListActivity)
                .load(product["imageUrl"].toString())
                .into(image)

            // ✅ Click on image to open ProductDetailActivity
            image.setOnClickListener {
                val intent = Intent(this@ProductListActivity, ProductDetailActivity::class.java)
                intent.putExtra("title", product["title"].toString())
                intent.putExtra("price", product["price"].toString())
                intent.putExtra("description", product["description"].toString())
                intent.putExtra("imageUrl", product["imageUrl"].toString())
                startActivity(intent)
            }

            btnEdit.setOnClickListener { showEditDialog(docId, product) }
            btnDelete.setOnClickListener { confirmDelete(docId) }

            return view
        }
    }

    private fun showEditDialog(docId: String, product: Map<String, Any>) {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_edit_product, null)
        val titleField = dialogView.findViewById<EditText>(R.id.editTitle)
        val priceField = dialogView.findViewById<EditText>(R.id.editPrice)
        val descField = dialogView.findViewById<EditText>(R.id.editDescription)

        titleField.setText(product["title"].toString())
        priceField.setText(product["price"].toString())
        descField.setText(product["description"].toString())

        AlertDialog.Builder(this)
            .setTitle("Edit Product")
            .setView(dialogView)
            .setPositiveButton("Save") { _, _ ->
                val updated = mapOf(
                    "title" to titleField.text.toString(),
                    "price" to priceField.text.toString(),
                    "description" to descField.text.toString()
                )
                db.collection("products").document(docId).update(updated)
                    .addOnSuccessListener {
                        Toast.makeText(this, "✅ Product updated", Toast.LENGTH_SHORT).show()
                        fetchProducts()
                    }
                    .addOnFailureListener {
                        Toast.makeText(this, "❌ Failed to update", Toast.LENGTH_SHORT).show()
                    }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun confirmDelete(docId: String) {
        AlertDialog.Builder(this)
            .setTitle("Delete Product")
            .setMessage("Are you sure you want to delete this product?")
            .setPositiveButton("Yes") { _, _ ->
                db.collection("products").document(docId).delete()
                    .addOnSuccessListener {
                        Toast.makeText(this, "🗑️ Deleted successfully", Toast.LENGTH_SHORT).show()
                        fetchProducts()
                    }
                    .addOnFailureListener {
                        Toast.makeText(this, "❌ Failed to delete", Toast.LENGTH_SHORT).show()
                    }
            }
            .setNegativeButton("No", null)
            .show()
    }
}
