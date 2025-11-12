package com.example.farmconnect

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.cloudinary.android.MediaManager
import com.cloudinary.android.callback.UploadCallback
import com.google.firebase.firestore.FirebaseFirestore
import com.cloudinary.android.callback.ErrorInfo



class ProductUploadActivity : AppCompatActivity() {

    private lateinit var titleField: EditText
    private lateinit var priceField: EditText
    private lateinit var descField: EditText
    private lateinit var productImage: ImageView
    private lateinit var uploadImageButton: Button
    private lateinit var saveProductButton: Button

    private var imageUri: Uri? = null
    private var uploadedImageUrl: String? = null

    private val PICK_IMAGE_REQUEST = 100
    private val db = FirebaseFirestore.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_product_upload)

        titleField = findViewById(R.id.titleField)
        priceField = findViewById(R.id.priceField)
        descField = findViewById(R.id.descField)
        productImage = findViewById(R.id.productImage)
        uploadImageButton = findViewById(R.id.uploadImageButton)
        saveProductButton = findViewById(R.id.saveProductButton)
        val viewProductsButton: Button = findViewById(R.id.viewProductsButton)
        viewProductsButton.setOnClickListener {
            startActivity(Intent(this, ProductListActivity::class.java))
        }

        initCloudinary()

        uploadImageButton.setOnClickListener {
            val intent = Intent(Intent.ACTION_PICK)
            intent.type = "image/*"
            startActivityForResult(intent, PICK_IMAGE_REQUEST)
        }

        saveProductButton.setOnClickListener {
            if (uploadedImageUrl == null) {
                Toast.makeText(this, "Please upload image first", Toast.LENGTH_SHORT).show()
            } else {
                saveProductToFirestore(uploadedImageUrl!!)
            }
        }
    }

    private fun initCloudinary() {
        val config: MutableMap<String, String> = HashMap()
        config["cloud_name"] = "dnakxnjo2"
        config["api_key"] = "648538572993683"
        config["api_secret"] = "NPshzRFQESkVHjtgez6TLhnrwJI"
        try {
            MediaManager.init(this, config)
        } catch (_: Exception) { }
    }


    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == PICK_IMAGE_REQUEST && resultCode == Activity.RESULT_OK && data != null) {
            imageUri = data.data
            productImage.setImageURI(imageUri)
            uploadImageToCloudinary()
        }
    }

    private fun uploadImageToCloudinary() {
        if (imageUri == null) return

        Toast.makeText(this, "⏳ Uploading image...", Toast.LENGTH_SHORT).show()

        MediaManager.get().upload(imageUri)
            .option("upload_preset", "unsigned_preset")
            .callback(object : UploadCallback {
                override fun onSuccess(requestId: String?, resultData: MutableMap<Any?, Any?>?) {
                    val imageUrl = resultData?.get("secure_url").toString()
                    saveProductToFirestore(imageUrl)
                }
                override fun onError(requestId: String?, error: ErrorInfo?) {
                    Toast.makeText(this@ProductUploadActivity, "Upload failed: ${error?.description}", Toast.LENGTH_SHORT).show()
                }
                override fun onProgress(requestId: String?, bytes: Long, totalBytes: Long) {}
                override fun onReschedule(requestId: String?, error: ErrorInfo?) {}
                override fun onStart(requestId: String?) {}
            })
            .dispatch()


    }

    private fun saveProductToFirestore(imageUrl: String) {
        val title = titleField.text.toString().trim()
        val price = priceField.text.toString().trim()
        val desc = descField.text.toString().trim()
        val farmerId = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid ?: "UnknownFarmer"

        if (title.isEmpty() || price.isEmpty() || desc.isEmpty() || imageUrl.isEmpty()) {
            Toast.makeText(this, "Please fill all fields and upload an image", Toast.LENGTH_SHORT).show()
            return
        }

        val ref = FirebaseFirestore.getInstance().collection("products").document()

            val product = hashMapOf(
                "title" to title,
        "price" to price,
        "description" to desc,
        "imageUrl" to imageUrl,
        "timestamp" to System.currentTimeMillis(),
        "farmerId" to "Farmer123wYHucBY0qRWZXITsVVKEgggYPLA3" // 🔥 Add this — replace with logged-in farmer ID later
        )
// ✅ NEW FIELD

        ref.set(product)
            .addOnSuccessListener {
                Toast.makeText(this, "✅ Product uploaded successfully!", Toast.LENGTH_SHORT).show()
                clearFields()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "❌ Firestore error: ${e.message}", Toast.LENGTH_LONG).show()
            }
    }




    private fun clearFields() {
        titleField.text.clear()
        priceField.text.clear()
        descField.text.clear()
        productImage.setImageResource(0)
        uploadedImageUrl = null
    }
}