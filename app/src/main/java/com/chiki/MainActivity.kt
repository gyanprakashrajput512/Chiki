package com.chiki

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val label = TextView(this)
        label.text = "Chiki चल रहा है"
        label.textSize = 22f
        label.setPadding(48, 96, 48, 48)

        val chatBtn = Button(this)
        chatBtn.text = "Chat"
        chatBtn.setOnClickListener {
            startActivity(Intent(this, ChatActivity::class.java))
        }

        val settingsBtn = Button(this)
        settingsBtn.text = "Settings"
        settingsBtn.setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }

        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL
        layout.addView(label)
        layout.addView(chatBtn)
        layout.addView(settingsBtn)

        setContentView(layout)
    }
}
