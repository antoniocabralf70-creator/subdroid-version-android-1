package com.subdroid.app

import android.os.Bundle
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.LinearLayout
import com.subdroid.app.ui.*
import com.subdroid.core.controls.ControlsStore

class ControlsActivity : BaseActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val store = ControlsStore(this)
        val view = TouchControlsView(this, store.load(), editMode = true)

        val bar = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        fun btn(t: String, a: () -> Unit) = NeonButton(this, t).apply { setOnClickListener { a() } }
        bar.addView(btn("MAIOR") { view.resizeSelected(0.01f) }, lp(WRAP, WRAP, 0f, dp(3)))
        bar.addView(btn("MENOR") { view.resizeSelected(-0.01f) }, lp(WRAP, WRAP, 0f, dp(3)))
        bar.addView(btn("SALVAR") { store.save(view.layout); toast("Layout salvo.") }, lp(WRAP, WRAP, 0f, dp(3)))
        bar.addView(btn("PADRÃO") {
            store.reset(); view.layout = store.load(); view.invalidate(); toast("Layout padrão restaurado (salve para manter).")
        }, lp(WRAP, WRAP, 0f, dp(3)))
        bar.addView(btn("VOLTAR") { finish() }, lp(WRAP, WRAP, 0f, dp(3)))

        val root = FrameLayout(this)
        root.addView(view, FrameLayout.LayoutParams(MATCH, MATCH))
        root.addView(label("Toque num controle para selecioná-lo e arraste para mover.", 13f, Theme.DIM),
            FrameLayout.LayoutParams(WRAP, WRAP, Gravity.CENTER).apply { topMargin = dp(40) })
        root.addView(bar, FrameLayout.LayoutParams(WRAP, WRAP, Gravity.TOP or Gravity.START).apply { leftMargin = dp(16); topMargin = dp(8) })
        setContentView(root)
    }
}
