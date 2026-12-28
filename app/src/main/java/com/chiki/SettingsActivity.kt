package com.chiki

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class SettingsActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val input = EditText(this).apply {
            hint = "Gemini API key यहाँ डालें"
            setText(ApiKeyStore.get(this@SettingsActivity) ?: "")
        }

        val saveBtn = Button(this).apply {
            text = "Save"
            setOnClickListener {
                ApiKeyStore.save(this@SettingsActivity, input.text.toString())
                Toast.makeText(this@SettingsActivity, "Key save हो गई", Toast.LENGTH_SHORT).show()
                finish()
            }
        }

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 48, 48, 48)
            addView(TextView(this@SettingsActivity).apply { text = "Settings"; textSize = 22f })
            addView(input)
            addView(saveBtn)
        }

        setContentView(layout)
    }
}
