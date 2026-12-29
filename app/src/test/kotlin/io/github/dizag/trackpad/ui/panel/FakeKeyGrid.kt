package io.github.dizag.trackpad.ui.panel

/** Keeps what a panel showed; [press] and [lift] are the fingers. */
class FakeKeyGrid : KeyGrid {
    lateinit var rows: List<KeyRow>
    private lateinit var listener: KeyListener
    val lit = mutableSetOf<String>()

    override fun show(rows: List<KeyRow>, listener: KeyListener) {
        this.rows = rows
        this.listener = listener
    }

    override fun setLit(id: Int, lit: Boolean) {
        val label = key(id).label
        if (lit) this.lit.add(label) else this.lit.remove(label)
    }

    override fun setLabel(id: Int, label: String) {
        rows = rows.map { row -> row.copy(keys = row.keys.map { if (it.id == id) it.copy(label = label) else it }) }
    }

    fun labels() = rows.map { row -> row.keys.map { it.label } }

    fun weights() = rows.map { row -> row.keys.map { it.weight } }

    fun press(label: String) = listener.keyDown(id(label))

    fun lift(label: String) = listener.keyUp(id(label))

    private fun key(id: Int) = rows.flatMap { it.keys }.single { it.id == id }

    private fun id(label: String) = rows.flatMap { it.keys }.single { it.label == label }.id
}
