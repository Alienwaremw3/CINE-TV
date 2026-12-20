package com.cinetv.app.ui

import android.app.Activity
import android.view.View
import android.widget.Button
import android.widget.TextView
import com.cinetv.app.R

/** Controla la pantalla de carga y la de error de view_status.xml. */
class StatusView(activity: Activity, onRetry: () -> Unit, onBack: () -> Unit) {
    private val root: View = activity.findViewById(R.id.statusView)
    private val progress: View = activity.findViewById(R.id.statusProgress)
    private val text: TextView = activity.findViewById(R.id.statusText)
    private val buttons: View = activity.findViewById(R.id.statusButtons)
    private val retry: Button = activity.findViewById(R.id.retryButton)

    val isVisible: Boolean get() = root.visibility == View.VISIBLE

    init {
        retry.setOnClickListener { onRetry() }
        activity.findViewById<Button>(R.id.backButton).setOnClickListener { onBack() }
        FocusEffect.apply(retry, activity.findViewById(R.id.backButton))
    }

    fun showLoading() {
        root.visibility = View.VISIBLE
        progress.visibility = View.VISIBLE
        buttons.visibility = View.GONE
        text.setText(R.string.loading)
    }

    fun showError(message: Int) {
        root.visibility = View.VISIBLE
        progress.visibility = View.GONE
        buttons.visibility = View.VISIBLE
        text.setText(message)
        retry.requestFocus()
    }

    fun hide() {
        root.visibility = View.GONE
    }
}
