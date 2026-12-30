package com.chiki

import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private val bgColor = Color.parseColor("#0A1128")
    private val accent = Color.parseColor("#22D3EE")
    private val textColor = Color.WHITE

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val label = TextView(this)
        label.text = "Chiki"
        label.textSize = 34f
        label.setTextColor(accent)
        label.typeface = Typeface.DEFAULT_BOLD
        label.gravity = Gravity.CENTER
        label.setPadding(0, 48, 0, 8)

        val subtitle = TextView(this)
        subtitle.text = "आपका AI assistant"
        subtitle.textSize = 16f
        subtitle.setTextColor(Color.parseColor("#94A3B8"))
        subtitle.gravity = Gravity.CENTER
        subtitle.setPadding(0, 0, 0, 48)

        val status = TextView(this)
        status.textSize = 15f
        status.setTextColor(textColor)
        status.gravity = Gravity.CENTER
        status.setPadding(0, 0, 0, 24)

        val chatBtn = makeButton("💬  Chat")
        chatBtn.setOnClickListener {
            startActivity(Intent(this, ChatActivity::class.java))
        }

        val settingsBtn = makeButton("⚙  Settings")
        settingsBtn.setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }

        val accBtn = makeButton("📱  Screen control चालू करें")
        accBtn.setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }

        val backBtn = makeButton("◀  Test: Back")
        backBtn.setOnClickListener {
            val s = JarvisAccessibilityService.instance
            if (s == null) {
                status.text = "पहले Screen control चालू करें"
            } else {
                s.goBack()
                status.text = "Back किया"
            }
        }

        val homeBtn = makeButton("🏠  Test: Home")
        homeBtn.setOnClickListener {
            val s = JarvisAccessibilityService.instance
            if (s == null) {
                status.text = "पहले Screen control चालू करें"
            } else {
                s.goHome()
                status.text = "Home किया"
            }
        }

        val content = LinearLayout(this)
        content.orientation = LinearLayout.VERTICAL
        content.setPadding(48, 0, 48, 48)
        content.addView(label)
        content.addView(subtitle)
        content.addView(chatBtn)
        content.addView(settingsBtn)
        content.addView(accBtn)
        content.addView(backBtn)
        content.addView(homeBtn)
        content.addView(status)

        val scroll = ScrollView(this)
        scroll.setBackgroundColor(bgColor)
        scroll.addView(content)

        setContentView(scroll)
    }

    private fun makeButton(text: String): Button {
        val b = Button(this)
        b.text = text
        b.textSize = 16f
        b.setTextColor(bgColor)
        b.setBackgroundColor(accent)
        b.isAllCaps = false
        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        params.setMargins(0, 12, 0, 12)
        b.layoutParams = params
        return b
    }
}
