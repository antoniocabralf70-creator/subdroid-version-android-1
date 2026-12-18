package com.subdroid.nativebridge

/** Ponte JNI para o lançador de processos nativo (libsubdroid_native.so). */
object NativeBridge {
    private var loaded = false

    init {
        try {
            System.loadLibrary("subdroid_native")
            loaded = true
        } catch (_: UnsatisfiedLinkError) {
            loaded = false
        }
    }

    val isLoaded: Boolean get() = loaded

    @JvmStatic external fun nativeSpawn(argv: Array<String>, envp: Array<String>, workDir: String, logPath: String): Int
    @JvmStatic external fun nativePoll(pid: Int): Int
    @JvmStatic external fun nativeKill(pid: Int, sig: Int): Int
    @JvmStatic external fun nativeAbi(): String

    fun abi(): String = if (loaded) nativeAbi() else "indisponível"
    fun spawn(argv: List<String>, env: Map<String, String>, workDir: String, logPath: String): Int =
        if (loaded) nativeSpawn(argv.toTypedArray(), env.map { "${it.key}=${it.value}" }.toTypedArray(), workDir, logPath) else -1
    fun poll(pid: Int): Int = if (loaded) nativePoll(pid) else -2
    fun kill(pid: Int, sig: Int = 15): Int = if (loaded) nativeKill(pid, sig) else -1
}
