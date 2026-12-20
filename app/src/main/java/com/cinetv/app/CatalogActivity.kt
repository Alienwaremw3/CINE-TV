package com.cinetv.app

import android.os.Bundle
import android.view.View
import android.widget.Button
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.cinetv.app.data.Catalog
import com.cinetv.app.ui.FocusEffect
import com.cinetv.app.ui.MovieAdapter
import com.cinetv.app.ui.StatusView

/** Catálogo en cuadrícula, navegable con las flechas. */
class CatalogActivity : BaseActivity() {

    private lateinit var grid: RecyclerView
    private lateinit var status: StatusView
    private var focusedPosition = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_catalog)
        focusedPosition = savedInstanceState?.getInt(KEY_FOCUS) ?: 0

        val home = findViewById<Button>(R.id.homeButton)
        home.setOnClickListener { finish() }
        FocusEffect.apply(home)

        grid = findViewById(R.id.grid)
        grid.layoutManager = GridLayoutManager(this, columnCount())
        status = StatusView(this, onRetry = { showCatalog() }, onBack = { finish() })
        showCatalog()
    }

    /** Se adapta al ancho disponible: 4 columnas en un televisor típico (960 dp). */
    private fun columnCount(): Int =
        (resources.configuration.screenWidthDp / 210).coerceIn(2, 6)

    private fun showCatalog() {
        if (!isOnline()) {
            status.showError(R.string.error_offline)
            return
        }
        status.hide()
        grid.adapter = MovieAdapter(
            Catalog.load(this),
            onFocused = { focusedPosition = it },
            onSelected = { startActivity(PlayerActivity.intent(this, it.id)) }
        )
        restoreFocus()
    }

    private fun restoreFocus() {
        val target = focusedPosition
        // Se enfoca cuando la cuadrícula ya creó sus tarjetas.
        grid.addOnLayoutChangeListener(object : View.OnLayoutChangeListener {
            override fun onLayoutChange(
                v: View, l: Int, t: Int, r: Int, b: Int,
                oldL: Int, oldT: Int, oldR: Int, oldB: Int
            ) {
                grid.removeOnLayoutChangeListener(this)
                grid.post {
                    grid.findViewHolderForAdapterPosition(target)?.itemView?.requestFocus()
                }
            }
        })
        grid.scrollToPosition(target)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putInt(KEY_FOCUS, focusedPosition)
        super.onSaveInstanceState(outState)
    }

    override fun onDestroy() {
        grid.adapter = null
        super.onDestroy()
    }

    private companion object {
        const val KEY_FOCUS = "focused_position"
    }
}
