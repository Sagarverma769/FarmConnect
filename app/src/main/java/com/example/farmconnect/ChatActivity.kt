package com.example.farmconnect

import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import java.util.*

class ChatActivity : AppCompatActivity() {

    private lateinit var sendButton: Button
    private lateinit var messageInput: EditText
    private lateinit var chatListView: ListView
    private val db = FirebaseFirestore.getInstance()
    private val messages = mutableListOf<Map<String, Any>>()

    private lateinit var chatId: String
    private lateinit var currentUserId: String
    private lateinit var otherUserId: String

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_chat)

        sendButton = findViewById(R.id.sendButton)
        messageInput = findViewById(R.id.messageInput)
        chatListView = findViewById(R.id.chatListView)

        // ✅ Step 1: Ensure user is logged in
        currentUserId = FirebaseAuth.getInstance().currentUser?.uid ?: run {
            Toast.makeText(this, "User not logged in", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        // ✅ Step 2: Safely fetch buyer and farmer IDs
        val buyerId = intent.getStringExtra("buyerId")
        val farmerId = intent.getStringExtra("farmerId")

        if (buyerId.isNullOrEmpty() && farmerId.isNullOrEmpty()) {
            Toast.makeText(this, "Chat user info missing", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        // ✅ Step 3: Determine who the other person is
        otherUserId = if (currentUserId == farmerId) {
            buyerId ?: ""
        } else {
            farmerId ?: ""
        }

        if (otherUserId.isEmpty()) {
            Toast.makeText(this, "Chat user not found", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        // ✅ Step 4: Create shared chat ID
        chatId = if (currentUserId < otherUserId) {
            "${currentUserId}_$otherUserId"
        } else {
            "${otherUserId}_$currentUserId"
        }

        // ✅ Step 5: Load chat messages
        loadMessages()

        // ✅ Step 6: Send button
        sendButton.setOnClickListener {
            val text = messageInput.text.toString().trim()
            if (text.isNotEmpty()) {
                sendMessage(text)
                messageInput.setText("")
            }
        }
    }

    private fun sendMessage(text: String) {
        val message = hashMapOf(
            "senderId" to currentUserId,
            "receiverId" to otherUserId,
            "text" to text,
            "timestamp" to Date()
        )

        db.collection("chats").document(chatId)
            .collection("messages")
            .add(message)
            .addOnFailureListener {
                Toast.makeText(this, "Failed to send message", Toast.LENGTH_SHORT).show()
            }
    }

    private fun loadMessages() {
        db.collection("chats").document(chatId)
            .collection("messages")
            .orderBy("timestamp", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Toast.makeText(this, "Error loading chat", Toast.LENGTH_SHORT).show()
                    return@addSnapshotListener
                }

                if (snapshot != null) {
                    messages.clear()
                    for (doc in snapshot.documents) {
                        doc.data?.let { messages.add(it) }
                    }

                    chatListView.adapter = ChatAdapter()
                    chatListView.setSelection(messages.size - 1)
                }
            }
    }

    // ✅ Inner adapter for displaying chat bubbles
    inner class ChatAdapter : BaseAdapter() {
        override fun getCount(): Int = messages.size
        override fun getItem(position: Int): Any = messages[position]
        override fun getItemId(position: Int): Long = position.toLong()

        override fun getView(position: Int, convertView: android.view.View?, parent: android.view.ViewGroup?): android.view.View {
            val msg = messages[position]
            val isSentByMe = msg["senderId"] == currentUserId

            val layout = if (isSentByMe)
                R.layout.item_message_sender
            else
                R.layout.item_message_receiver

            val view = layoutInflater.inflate(layout, parent, false)
            val textView = view.findViewById<TextView>(R.id.messageText)
            textView.text = msg["text"].toString()
            return view
        }
    }
}
