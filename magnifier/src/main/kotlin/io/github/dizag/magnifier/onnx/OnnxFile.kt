package io.github.dizag.magnifier.onnx

import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import android.content.res.AssetManager
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.channels.FileChannel
import java.util.Collections
import java.util.WeakHashMap

/** A network stored in the APK without compression, so that it is mapped from there and not copied to the heap. */
class OnnxFile(private val assets: AssetManager, private val path: String) {
    /** One question to the network is worked on by [threads] threads. */
    fun open(threads: Int): OrtSession {
        val model = mapped()
        val session = OrtSession.SessionOptions().use { options ->
            options.setIntraOpNumThreads(threads)
            OrtEnvironment.getEnvironment().createSession(model, options)
        }
        MODELS[session] = model
        return session
    }

    /** The mapping stays after the file is closed. */
    private fun mapped(): ByteBuffer = assets.openFd(path).use { file ->
        FileInputStream(file.fileDescriptor).use {
            it.channel.map(FileChannel.MapMode.READ_ONLY, file.startOffset, file.length)
        }
    }

    private companion object {
        /** A session reads its model by address, which the garbage collector does not see. This keeps it as long. */
        val MODELS: MutableMap<OrtSession, ByteBuffer> = Collections.synchronizedMap(WeakHashMap())
    }
}
