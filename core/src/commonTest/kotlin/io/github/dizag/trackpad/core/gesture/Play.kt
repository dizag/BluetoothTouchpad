package io.github.dizag.trackpad.core.gesture

/** Turns "time:finger@x,y;finger@x,y time:" into frames. */
fun frames(record: String): List<TouchFrame> = record.trim().split(" ").map { step ->
    val (time, fingers) = step.split(":", limit = 2)
    TouchFrame(
        time.toLong(),
        fingers.split(";").filter { it.isNotEmpty() }.map { finger ->
            val (id, position) = finger.split("@")
            val (x, y) = position.split(",")
            Finger(id.toInt(), x.toFloat(), y.toFloat())
        },
    )
}
