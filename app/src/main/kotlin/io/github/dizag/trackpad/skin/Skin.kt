package io.github.dizag.trackpad.skin

import android.content.Context
import android.os.Process
import io.github.dizag.trackpad.R
import io.github.dizag.trackpad.audio.PcmSource
import io.github.dizag.trackpad.ports.Observed
import io.github.dizag.trackpad.ports.TouchInput

/** What a screen needs to show the skin. */
interface SkinHost {
    /** Null when there is nothing to show. */
    val skinLook: Observed<SkinLook?>

    /** A new one for each surface. */
    fun skinScene(look: SkinLook): SkinScene
}

/** The parts of the skin put together. [report] gets the kind of the error that turned it off. */
class Skin(
    private val context: Context,
    settings: () -> SkinSettings,
    report: (String) -> Unit,
) : SkinHost {
    private val config = SkinConfig()
    private val waker = Waker()
    private val fault = SkinFault(report, ::letGo)
    private val looks = SkinLooks(
        settings,
        motionAllowed(context, config.askMotionAgainMs),
        { fault.failed },
        context.mainExecutor,
    )
    private val touch = LatestTouch({ looks.look?.showGrid == true }, waker::wake)
    private val sound = LatestSound({ looks.look?.showVoice == true }, waker::wake)

    /** A finger from before a surface started is not on it. */
    private val threads = SkinThreads(
        waker,
        fault,
        config.pace,
        config.longestWaitMs,
        onThread = { Process.setThreadPriority(config.threadPriority) },
        beforeStart = touch::clear,
    )

    override val skinLook: Observed<SkinLook?> get() = looks

    /** The touches go to [touch] first; the skin only hears of them. */
    fun watching(touch: TouchInput): TouchInput = WatchedTouchInput(touch, this.touch, fault)

    /** The sound of one recording. */
    fun watching(source: PcmSource): PcmSource = watched(source, sound, fault)

    override fun skinScene(look: SkinLook) =
        SkinScene(threads, config, voiced = { look.showVoice && sound.recording }) { layers(look) }

    private fun layers(look: SkinLook): List<SkinLayer> {
        val shades = Shades(config)
        val grid = grid(look.background)
        val padInset = dp(R.dimen.pad_inset)
        return listOfNotNull(
            plate(if (grid == null) R.drawable.pad_background else R.drawable.pad_skin_background),
            grid?.let { GridLayer(it, touch, shades, config, padInset, dp(R.dimen.pad_corner)) },
            if (look.showVoice) voice(shades, padInset) else null,
        )
    }

    private fun voice(shades: Shades, padInset: Float): VoiceLayer {
        val state = VoiceState(sound, config)
        val parts = listOf(
            TurningPart(TraceRing(state, shades, config)) { state.turn.traceTurned },
            TurningPart(SecondRing(state, config)) { state.turn.turned },
            VoiceBars(state.bands, shades, config),
        )
        return VoiceLayer(state, parts, config, padInset)
    }

    private fun grid(background: Background): Grid? = when (background) {
        Background.PLAIN -> null
        Background.HEXAGONS -> HexagonGrid(config.cell)
        Background.TRIANGLES -> TriangleGrid(config.cell * config.triangleScale)
    }

    private fun plate(drawable: Int) = PlateLayer(
        requireNotNull(context.getDrawable(drawable)),
        context.getColor(R.color.screen),
        pxPerDp(),
    )

    private fun dp(size: Int) = context.resources.getDimension(size) / pxPerDp()

    private fun pxPerDp() = context.resources.displayMetrics.density

    /** After a failure, on any thread: nothing of the touches or the sound is kept. */
    private fun letGo() {
        touch.clear()
        sound.clear()
        looks.lookAgain()
    }
}
