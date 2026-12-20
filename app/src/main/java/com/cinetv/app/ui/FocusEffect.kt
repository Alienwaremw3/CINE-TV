package com.cinetv.app.ui

import android.view.View

/** Ampliación suave del elemento que tiene el foco del control remoto. */
object FocusEffect {
    fun apply(vararg views: View) {
        views.forEach { view ->
            view.setOnFocusChangeListener { target, focused -> animate(target, focused) }
        }
    }

    fun animate(view: View, focused: Boolean) {
        val scale = if (focused) 1.07f else 1f
        view.animate().scaleX(scale).scaleY(scale).setDuration(160).start()
    }
}
