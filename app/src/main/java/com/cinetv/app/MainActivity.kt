package com.cinetv.app

import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import com.cinetv.app.data.Catalog
import com.cinetv.app.data.Prefs
import com.cinetv.app.ui.FocusEffect

/** Pantalla de inicio. */
class MainActivity : BaseActivity() {

    private var lastBack = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // "Cine" en blanco y "TV" en violeta.
        val name = SpannableString(getString(R.string.app_name))
        name.setSpan(
            ForegroundColorSpan(getColor(R.color.violet)),
            4, name.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        )
        findViewById<TextView>(R.id.wordmark).text = name

        val enter = findViewById<Button>(R.id.enterButton)
        val resume = findViewById<Button>(R.id.resumeButton)
        val exit = findViewById<Button>(R.id.exitButton)

        enter.setOnClickListener { startActivity(Intent(this, CatalogActivity::class.java)) }
        exit.setOnClickListener { finishAffinity() }
        FocusEffect.apply(enter, resume, exit)
        enter.requestFocus()

        findViewById<View>(R.id.content).apply {
            alpha = 0f
            animate().alpha(1f).setDuration(600).start()
        }
    }

    override fun onResume() {
        super.onResume()
        val prefs = Prefs(this)
        val movie = Catalog.load(this).firstOrNull { it.id == prefs.lastMovieId }
        val resume = findViewById<Button>(R.id.resumeButton)
        if (movie == null) {
            resume.visibility = View.GONE
        } else {
            resume.visibility = View.VISIBLE
            resume.text = getString(R.string.resume_last, movie.title)
            resume.setOnClickListener { startActivity(PlayerActivity.intent(this, movie.id)) }
        }
    }

    /** Doble pulsación para evitar cierres accidentales. */
    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        val now = SystemClock.elapsedRealtime()
        if (now - lastBack < 2500) {
            finishAffinity()
        } else {
            lastBack = now
            Toast.makeText(this, R.string.press_back_exit, Toast.LENGTH_SHORT).show()
        }
    }
}
