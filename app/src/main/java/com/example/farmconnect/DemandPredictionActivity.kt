package com.example.farmconnect

import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import org.tensorflow.lite.Interpreter
import java.nio.ByteBuffer
import com.google.firebase.auth.FirebaseAuth

import java.nio.ByteOrder
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import android.graphics.Color

class DemandPredictionActivity : AppCompatActivity() {

    private lateinit var chart: LineChart
    private val demandData = mutableListOf<Entry>()
    private lateinit var interpreter: Interpreter
    private lateinit var monthInput: EditText
    private lateinit var predictButton: Button
    private lateinit var resultView: TextView

    // Month labels for chart X-axis
    private val monthLabels = arrayOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_demand_prediction)

        monthInput = findViewById(R.id.monthInput)
        predictButton = findViewById(R.id.predictButton)
        resultView = findViewById(R.id.resultView)
        chart = findViewById(R.id.demandChart)

        // Load the model
        val model = assets.open("demand_model.tflite").readBytes()
        val buffer = ByteBuffer.allocateDirect(model.size).order(ByteOrder.nativeOrder())
        buffer.put(model)
        interpreter = Interpreter(buffer)

        setupChart()

        predictButton.setOnClickListener {
            val month = monthInput.text.toString().toFloatOrNull()
            if (month == null || month !in 1f..12f) {
                Toast.makeText(this, "Enter valid month (1–12)", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // ✅ Model expects 2 floats (8 bytes)
            val input = ByteBuffer.allocateDirect(8).order(ByteOrder.nativeOrder())
            input.putFloat(month)
            input.putFloat(1.0f) // Dummy trend factor

            val output = ByteBuffer.allocateDirect(4).order(ByteOrder.nativeOrder())
            interpreter.run(input, output)
            output.rewind()
            val predictedSales = output.float

            resultView.text = "📈 Predicted Demand: ${predictedSales.toInt()} units"
            val currentUser = FirebaseAuth.getInstance().currentUser
            val farmerEmail = currentUser?.email ?: "default@gmail.com"

            // Send email to farmer
            val email = farmerEmail
            // 🔹 replace with farmer’s email or fetch dynamically
                            val subject = "AI Demand Forecast Report"
                            val messageBody = """
                    Hello Farmer,
                    
                    The predicted demand for your crop in month ${month.toInt()} 
                    is approximately ${predictedSales.toInt()} units.
                
                    Regards,
                    FarmConnect AI System
                """.trimIndent()

            EmailSender.sendEmail(email, subject, messageBody) { success ->
                runOnUiThread {
                    if (success)
                        Toast.makeText(this, "📩 Email sent successfully!", Toast.LENGTH_SHORT).show()
                    else
                        Toast.makeText(this, "❌ Failed to send email", Toast.LENGTH_SHORT).show()
                }
            }

            // Add new entry to chart
            demandData.add(Entry(month, predictedSales))
            updateChart()
        }
    }

    private fun setupChart() {
        chart.apply {
            description.isEnabled = false
            setTouchEnabled(true)
            setPinchZoom(true)
            axisRight.isEnabled = false
            xAxis.position = XAxis.XAxisPosition.BOTTOM
            xAxis.valueFormatter = IndexAxisValueFormatter(monthLabels)
            xAxis.labelRotationAngle = -45f
            animateX(1000)
        }
    }

    private fun updateChart() {
        val dataSet = LineDataSet(demandData, "Demand Trend").apply {
            color = Color.parseColor("#4CAF50") // Green
            setCircleColor(Color.parseColor("#2E7D32"))
            lineWidth = 2f
            setDrawValues(false)
            setDrawCircles(true)
            mode = LineDataSet.Mode.CUBIC_BEZIER // smooth curve
        }
        chart.data = LineData(dataSet)
        chart.invalidate()
        chart.animateX(1000)
    }
}
