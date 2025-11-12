package com.example.farmconnect

import android.content.Intent
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class BuyerNotificationsActivity : AppCompatActivity() {

    private lateinit var listView: ListView
    private lateinit var emptyView: TextView
    private val db = FirebaseFirestore.getInstance()
    private val notifications = mutableListOf<Map<String, Any>>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_buyer_notifications)

        listView = findViewById(R.id.notificationListView)
        emptyView = findViewById(R.id.emptyNotificationText)
        listView.emptyView = emptyView

        fetchNotifications()
    }

//Fetch all requests made by this buyer
    private fun fetchNotifications() {
        val auth = FirebaseAuth.getInstance()
        val buyerId = auth.currentUser?.uid ?: return

        db.collection("purchase_requests")
            .whereEqualTo("buyer", "Buyer123") // ✅ use correct field name from Firebase
            .get()
            .addOnSuccessListener { result ->
                notifications.clear()
                for (document in result) {
                    notifications.add(document.data)
                }

                if (notifications.isEmpty()) {
                    emptyView.text = "No requests yet"
                } else {
                    listView.adapter = NotificationAdapter()
                    emptyView.text = ""
                }
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "❌ Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    // ✅ Adapter for displaying notifications
    inner class NotificationAdapter : BaseAdapter() {
        override fun getCount(): Int = notifications.size
        override fun getItem(position: Int): Any = notifications[position]
        override fun getItemId(position: Int): Long = position.toLong()

        override fun getView(position: Int, convertView: android.view.View?, parent: android.view.ViewGroup?): android.view.View {
            val view = convertView ?: layoutInflater.inflate(R.layout.item_buyer_notification, parent, false)

            val productTitle: TextView = view.findViewById(R.id.productTitle)
            val farmerName: TextView = view.findViewById(R.id.farmerName)
            val status: TextView = view.findViewById(R.id.statusText)

            val notification = notifications[position]
            productTitle.text = notification["productName"].toString()
            farmerName.text = "Farmer: ${notification["farmerId"].toString()}" // ✅ shows farmer ID (can be changed to name later)
            status.text = "Status: ${notification["status"].toString()}"
            val btnChat: Button = view.findViewById(R.id.btnChat)

            btnChat.setOnClickListener {
                val currentBuyerId = FirebaseAuth.getInstance().currentUser?.uid ?: return@setOnClickListener
                val selectedFarmerId = notification["farmerId"].toString()

                val intent = Intent(this@BuyerNotificationsActivity, ChatActivity::class.java)
                intent.putExtra("buyerId", currentBuyerId)
                intent.putExtra("farmerId", selectedFarmerId)
                startActivity(intent)
            }

            // 🎨 Color-code status
            when (notification["status"].toString()) {
                "Accepted" -> status.setTextColor(resources.getColor(android.R.color.holo_green_dark))
                "Rejected" -> status.setTextColor(resources.getColor(android.R.color.holo_red_dark))
                else -> status.setTextColor(resources.getColor(android.R.color.darker_gray))
            }

            return view
        }
    }
}
