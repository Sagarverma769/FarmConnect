package com.example.farmconnect

import android.content.Intent
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class FarmerRequestsActivity : AppCompatActivity() {

    private lateinit var listView: ListView
    private lateinit var emptyView: TextView
    private val db = FirebaseFirestore.getInstance()
    private val requests = mutableListOf<Map<String, Any>>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_farmer_requests)

        listView = findViewById(R.id.requestListView)
        emptyView = findViewById(R.id.emptyText)
        listView.emptyView = emptyView

        fetchRequests()
    }

    // ✅ Fetch all requests for this logged-in farmer
    private fun fetchRequests() {
        val auth = FirebaseAuth.getInstance()
        val farmerId = auth.currentUser?.uid ?: return

        db.collection("purchase_requests")
            .whereEqualTo("farmerId", farmerId)
            .get()
            .addOnSuccessListener { result ->
                requests.clear()
                for (document in result) {
                    val data = document.data.toMutableMap()
                    data["id"] = document.id
                    requests.add(data)
                }
                if (requests.isEmpty()) {
                    emptyView.text = "No requests yet"
                } else {
                    listView.adapter = RequestAdapter()
                    emptyView.text = ""
                }
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "❌ Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    // ✅ Adapter for request list
    inner class RequestAdapter : BaseAdapter() {
        override fun getCount(): Int = requests.size
        override fun getItem(position: Int): Any = requests[position]
        override fun getItemId(position: Int): Long = position.toLong()

        override fun getView(position: Int, convertView: android.view.View?, parent: android.view.ViewGroup?): android.view.View {
            val view = convertView ?: layoutInflater.inflate(R.layout.item_request, parent, false)

            val req = requests[position] // ✅ Moved to top

            val productTitle: TextView = view.findViewById(R.id.productTitle)
            val buyerName: TextView = view.findViewById(R.id.buyerName)
            val status: TextView = view.findViewById(R.id.statusText)
            val btnAccept: Button = view.findViewById(R.id.btnAccept)
            val btnReject: Button = view.findViewById(R.id.btnReject)
            val btnChat: Button = view.findViewById(R.id.btnChat)

            productTitle.text = req["productName"].toString()
            buyerName.text = "Buyer: ${req["buyer"].toString()}"
            status.text = "Status: ${req["status"].toString()}"

            btnAccept.setOnClickListener {
                updateRequestStatus(req["id"].toString(), position, "Accepted")
            }

            btnReject.setOnClickListener {
                updateRequestStatus(req["id"].toString(), position, "Rejected")
            }

            btnChat.setOnClickListener {
                val req = requests[position]
                val currentFarmerId = FirebaseAuth.getInstance().currentUser?.uid ?: return@setOnClickListener
                val selectedBuyerId = req["buyerId"]?.toString() ?: return@setOnClickListener

                val intent = Intent(this@FarmerRequestsActivity, ChatActivity::class.java)
                intent.putExtra("buyerId", selectedBuyerId)
                intent.putExtra("farmerId", currentFarmerId)
                startActivity(intent)
            }


            return view
        }
    }


    // ✅ Update status & move accepted to confirmed orders
    private fun updateRequestStatus(requestId: String, position: Int, newStatus: String) {
        db.collection("purchase_requests")
            .document(requestId)
            .update("status", newStatus)
            .addOnSuccessListener {
                Toast.makeText(this, "✅ Status updated to $newStatus", Toast.LENGTH_SHORT).show()

                val req = requests[position]
                val updatedReq = req.toMutableMap()
                updatedReq["status"] = newStatus
                requests[position] = updatedReq

                (listView.adapter as BaseAdapter).notifyDataSetChanged()

                // 🚀 If accepted, move to Confirmed Orders page
                if (newStatus == "Accepted") {
                    moveToConfirmedOrders(req)
                }
            }
            .addOnFailureListener {
                Toast.makeText(this, "❌ Failed to update", Toast.LENGTH_SHORT).show()
            }
    }

    // ✅ Move accepted order to ConfirmedOrdersActivity
    private fun moveToConfirmedOrders(request: Map<String, Any>) {
        val intent = Intent(this, ConfirmedOrdersActivity::class.java)
        intent.putExtra("productName", request["productName"].toString())
        intent.putExtra("buyer", request["buyer"].toString())
        intent.putExtra("price", request["price"].toString())
        startActivity(intent)
    }
}
