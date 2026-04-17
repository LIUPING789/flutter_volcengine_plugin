package com.taier.taiershor.plugin.flutter_volcengine_plugin

import android.Manifest
import android.app.Application
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.annotation.NonNull
import androidx.core.content.ContextCompat
import com.bytedance.speech.speechengine.SpeechEngine
import com.bytedance.speech.speechengine.SpeechEngineDefines
import com.bytedance.speech.speechengine.SpeechEngineGenerator
import io.flutter.embedding.engine.plugins.FlutterPlugin
import io.flutter.plugin.common.EventChannel
import io.flutter.plugin.common.MethodCall
import io.flutter.plugin.common.MethodChannel
import io.flutter.plugin.common.MethodChannel.MethodCallHandler
import io.flutter.plugin.common.MethodChannel.Result
import org.json.JSONObject
import kotlin.concurrent.thread

class FlutterVolcenginePlugin : FlutterPlugin, MethodCallHandler, EventChannel.StreamHandler,
    SpeechEngine.SpeechListener {
    private lateinit var appContext: Context
    private lateinit var methodChannel: MethodChannel
    private lateinit var eventChannel: EventChannel

    private var eventSink: EventChannel.EventSink? = null
    private var currentConfig: VolcengineAsrConfig? = null
    private var engine: SpeechEngine? = null
    private var recorder: PluginSpeechStreamRecorder? = null
    private var requestStartAt = 0L
    private val mainHandler = Handler(Looper.getMainLooper())

    override fun onAttachedToEngine(@NonNull binding: FlutterPlugin.FlutterPluginBinding) {
        appContext = binding.applicationContext
        SpeechEngineGenerator.PrepareEnvironment(
            appContext,
            appContext as Application,
        )
        methodChannel = MethodChannel(binding.binaryMessenger, "flutter_volcengine_plugin/methods")
        eventChannel = EventChannel(binding.binaryMessenger, "flutter_volcengine_plugin/events")
        methodChannel.setMethodCallHandler(this)
        eventChannel.setStreamHandler(this)
    }

    override fun onMethodCall(call: MethodCall, result: Result) {
        when (call.method) {
            "getPlatformVersion" -> result.success("Android ${Build.VERSION.RELEASE}")
            "configure" -> {
                currentConfig = parseConfig(call.arguments)
                val config = currentConfig
                if (config == null) {
                    result.error("invalid_config", "缺少 APPID、TOKEN、ASR_DEFAULT_CLUSTER。", null)
                    return
                }
                configure(config, result)
            }
            "startListening" -> {
                currentConfig = parseConfig(call.arguments) ?: currentConfig
                val config = currentConfig
                if (config == null) {
                    result.error("missing_config", "请先传入 APPID、TOKEN、ASR_DEFAULT_CLUSTER。", null)
                    return
                }
                startListening(config, result)
            }
            "stopListening" -> {
                stopListening()
                result.success(null)
            }
            "cancelListening" -> {
                cancelListening()
                result.success(null)
            }
            else -> result.notImplemented()
        }
    }

    override fun onListen(arguments: Any?, events: EventChannel.EventSink) {
        eventSink = events
        currentConfig = parseConfig(arguments) ?: currentConfig
    }

    override fun onCancel(arguments: Any?) {
        eventSink = null
    }

    override fun onDetachedFromEngine(@NonNull binding: FlutterPlugin.FlutterPluginBinding) {
        cancelListening()
        destroyEngine()
        methodChannel.setMethodCallHandler(null)
        eventChannel.setStreamHandler(null)
        eventSink = null
    }

    override fun onSpeechMessage(type: Int, data: ByteArray?, len: Int) {
        val raw = data?.let { String(it, 0, len.coerceAtMost(it.size)) }.orEmpty()
        when (type) {
            SpeechEngineDefines.MESSAGE_TYPE_ENGINE_START -> emitStatus("engine_started", raw)
            SpeechEngineDefines.MESSAGE_TYPE_ENGINE_STOP -> {
                recorder?.stop()
                emitStatus("engine_stopped", raw, true)
            }
            SpeechEngineDefines.MESSAGE_TYPE_ENGINE_ERROR -> {
                emitError("asr_engine_error", parseError(raw), raw)
            }
            SpeechEngineDefines.MESSAGE_TYPE_CONNECTION_CONNECTED -> emitStatus("connection_connected", raw)
            SpeechEngineDefines.MESSAGE_TYPE_PARTIAL_RESULT -> emitResult(raw, false)
            SpeechEngineDefines.MESSAGE_TYPE_FINAL_RESULT -> emitResult(raw, true)
            SpeechEngineDefines.MESSAGE_TYPE_VOLUME_LEVEL -> emitStatus("volume", raw)
        }
    }

    private fun configure(config: VolcengineAsrConfig, result: Result) {
        try {
            ensureRecordPermission()
            val speechEngine = ensureEngine()
            applyInitOptions(speechEngine, config)
            val ret = speechEngine.initEngine()
            if (ret != SpeechEngineDefines.ERR_NO_ERROR) {
                result.error("init_engine_failed", "SpeechEngine init failed: $ret", null)
                return
            }
            recorder = PluginSpeechStreamRecorder(speechEngine)
            emitStatus("engine_inited", "SpeechEngine initialized")
            result.success(null)
        } catch (t: Throwable) {
            result.error("configure_failed", t.message, null)
        }
    }

    private fun startListening(config: VolcengineAsrConfig, result: Result) {
        try {
            ensureRecordPermission()
            val speechEngine = ensureEngine()
            applyInitOptions(speechEngine, config)
            applyStartOptions(speechEngine)
            recorder = recorder ?: PluginSpeechStreamRecorder(speechEngine)
            speechEngine.sendDirective(SpeechEngineDefines.DIRECTIVE_SYNC_STOP_ENGINE, "")
            val ret = speechEngine.sendDirective(SpeechEngineDefines.DIRECTIVE_START_ENGINE, "")
            if (ret == SpeechEngineDefines.ERR_REC_CHECK_ENVIRONMENT_FAILED) {
                result.error("record_environment_failed", "请检查录音权限或录音环境。", null)
                return
            }
            if (ret != SpeechEngineDefines.ERR_NO_ERROR) {
                result.error("start_engine_failed", "SpeechEngine start failed: $ret", null)
                return
            }
            requestStartAt = System.currentTimeMillis()
            recorder?.start()
            result.success(null)
        } catch (t: Throwable) {
            result.error("start_listening_failed", t.message, null)
        }
    }

    private fun stopListening() {
        engine?.sendDirective(SpeechEngineDefines.DIRECTIVE_STOP_ENGINE, "")
        recorder?.stop()
    }

    private fun cancelListening() {
        recorder?.stop()
        engine?.sendDirective(SpeechEngineDefines.DIRECTIVE_SYNC_STOP_ENGINE, "")
        emitStatus("cancelled", "Recognition cancelled", true)
    }

    private fun ensureEngine(): SpeechEngine {
        engine?.let { return it }
        val created = SpeechEngineGenerator.getInstance()
        created.createEngine()
        created.setContext(appContext)
        created.setListener(this)
        engine = created
        return created
    }

    private fun destroyEngine() {
        recorder?.stop()
        recorder = null
        engine?.destroyEngine()
        engine = null
    }

    private fun applyInitOptions(speechEngine: SpeechEngine, config: VolcengineAsrConfig) {
        speechEngine.setOptionString(SpeechEngineDefines.PARAMS_KEY_ENGINE_NAME_STRING, SpeechEngineDefines.ASR_ENGINE)
        speechEngine.setOptionString(SpeechEngineDefines.PARAMS_KEY_APP_ID_STRING, config.appId)
        speechEngine.setOptionString(SpeechEngineDefines.PARAMS_KEY_APP_TOKEN_STRING, config.token)
        speechEngine.setOptionString(SpeechEngineDefines.PARAMS_KEY_ASR_CLUSTER_STRING, config.cluster)
        speechEngine.setOptionString(SpeechEngineDefines.PARAMS_KEY_ASR_ADDRESS_STRING, DEFAULT_ADDRESS)
        speechEngine.setOptionString(SpeechEngineDefines.PARAMS_KEY_ASR_URI_STRING, DEFAULT_ASR_URI)
        speechEngine.setOptionString(SpeechEngineDefines.PARAMS_KEY_UID_STRING, DEFAULT_UID)
        speechEngine.setOptionString(SpeechEngineDefines.PARAMS_KEY_RECORDER_TYPE_STRING, SpeechEngineDefines.RECORDER_TYPE_STREAM)
        speechEngine.setOptionInt(SpeechEngineDefines.PARAMS_KEY_SAMPLE_RATE_INT, SERVER_SAMPLE_RATE)
        speechEngine.setOptionInt(SpeechEngineDefines.PARAMS_KEY_CHANNEL_NUM_INT, STREAM_CHANNELS)
        speechEngine.setOptionInt(SpeechEngineDefines.PARAMS_KEY_UP_CHANNEL_NUM_INT, 1)
        speechEngine.setOptionBoolean(SpeechEngineDefines.PARAMS_KEY_ENABLE_RESAMPLER_BOOL, true)
        speechEngine.setOptionInt(SpeechEngineDefines.PARAMS_KEY_CUSTOM_SAMPLE_RATE_INT, STREAM_SAMPLE_RATE)
        speechEngine.setOptionInt(SpeechEngineDefines.PARAMS_KEY_CUSTOM_CHANNEL_INT, STREAM_CHANNELS)
        speechEngine.setOptionInt(SpeechEngineDefines.PARAMS_KEY_ASR_CONN_TIMEOUT_INT, 3000)
        speechEngine.setOptionInt(SpeechEngineDefines.PARAMS_KEY_ASR_RECV_TIMEOUT_INT, 5000)
        speechEngine.setOptionInt(SpeechEngineDefines.PARAMS_KEY_ASR_MAX_RETRY_TIMES_INT, 1)
    }

    private fun applyStartOptions(speechEngine: SpeechEngine) {
        speechEngine.setOptionBoolean(SpeechEngineDefines.PARAMS_KEY_ASR_ENABLE_DDC_BOOL, true)
        speechEngine.setOptionBoolean(SpeechEngineDefines.PARAMS_KEY_ASR_ENABLE_ITN_BOOL, true)
        speechEngine.setOptionBoolean(SpeechEngineDefines.PARAMS_KEY_ASR_SHOW_NLU_PUNC_BOOL, true)
        speechEngine.setOptionString(SpeechEngineDefines.PARAMS_KEY_ASR_LANGUAGE_STRING, DEFAULT_LANGUAGE)
        speechEngine.setOptionBoolean(SpeechEngineDefines.PARAMS_KEY_ASR_AUTO_STOP_BOOL, true)
        speechEngine.setOptionBoolean(SpeechEngineDefines.PARAMS_KEY_ASR_DISABLE_END_PUNC_BOOL, false)
        speechEngine.setOptionString(SpeechEngineDefines.PARAMS_KEY_ASR_RESULT_TYPE_STRING, ASR_RESULT_TYPE_FULL)
        speechEngine.setOptionInt(SpeechEngineDefines.PARAMS_KEY_ASR_VAD_START_SILENCE_TIME_INT, 3000)
        speechEngine.setOptionInt(SpeechEngineDefines.PARAMS_KEY_ASR_VAD_END_SILENCE_TIME_INT, 800)
        speechEngine.setOptionInt(SpeechEngineDefines.PARAMS_KEY_VAD_MAX_SPEECH_DURATION_INT, 60000)
        speechEngine.setOptionBoolean(SpeechEngineDefines.PARAMS_KEY_ENABLE_GET_VOLUME_BOOL, false)
    }

    private fun emitResult(rawJson: String, isFinal: Boolean) {
        try {
            val reader = JSONObject(rawJson)
            val result = reader.optJSONArray("result")
            if (result == null || result.length() == 0) {
                return
            }
            val text = result.getJSONObject(0).optString("text").trim()
            if (text.isBlank()) {
                return
            }
            val payload = hashMapOf<String, Any?>(
                "eventType" to "result",
                "text" to text,
                "isFinal" to isFinal,
                "rawJson" to rawJson,
                "reqid" to reader.optString("reqid"),
            )
            if (isFinal && requestStartAt > 0L) {
                payload["responseDelay"] = System.currentTimeMillis() - requestStartAt
                requestStartAt = 0L
            }
            emitEvent(payload)
        } catch (_: Throwable) {
            // Ignore non-result payloads. Flutter 侧只接收纯文本识别结果。
        }
    }

    private fun emitStatus(status: String, raw: String, isFinal: Boolean = false) {
        emitEvent(
            hashMapOf<String, Any?>(
                "eventType" to "status",
                "text" to raw,
                "isFinal" to isFinal,
                "status" to status,
                "rawJson" to raw,
            ),
        )
    }

    private fun emitEvent(payload: HashMap<String, Any?>) {
        val sink = eventSink ?: return
        if (Looper.myLooper() == Looper.getMainLooper()) {
            sink.success(payload)
        } else {
            mainHandler.post { eventSink?.success(payload) }
        }
    }

    private fun emitError(code: String, message: String, details: Any?) {
        val sink = eventSink ?: return
        if (Looper.myLooper() == Looper.getMainLooper()) {
            sink.error(code, message, details)
        } else {
            mainHandler.post { eventSink?.error(code, message, details) }
        }
    }

    private fun parseError(rawJson: String): String {
        return try {
            val reader = JSONObject(rawJson)
            val msg = reader.optString("err_msg")
            if (msg.isBlank()) rawJson else "${reader.optInt("err_code")}: $msg"
        } catch (_: Throwable) {
            rawJson
        }
    }

    private fun ensureRecordPermission() {
        val granted = ContextCompat.checkSelfPermission(appContext, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        check(granted) { "Android 录音权限未授权，请先在宿主 App 中申请 RECORD_AUDIO 权限。" }
    }

    @Suppress("UNCHECKED_CAST")
    private fun parseConfig(arguments: Any?): VolcengineAsrConfig? {
        val map = arguments as? Map<String, Any?> ?: return null
        val appId = map["appId"] as? String ?: return null
        val token = map["token"] as? String ?: return null
        val cluster = map["cluster"] as? String ?: return null
        return VolcengineAsrConfig(appId, token, cluster)
    }
}

private class PluginSpeechStreamRecorder(private val engine: SpeechEngine) {
    private var recorder: AudioRecord? = null
    private var worker: Thread? = null

    fun start() {
        if (worker?.isAlive == true) return
        val audioRecord = ensureRecorder()
        worker = thread(start = true, name = "volcengine-asr-recorder") {
            audioRecord.startRecording()
            val packetBytes = STREAM_SAMPLE_RATE * STREAM_CHANNELS * BYTES_PER_SAMPLE * PACKAGE_DURATION_MS / 1000
            while (!Thread.currentThread().isInterrupted) {
                val packet = ByteArray(packetBytes)
                var offset = 0
                while (offset < packet.size && !Thread.currentThread().isInterrupted) {
                    val read = audioRecord.read(packet, offset, packet.size - offset)
                    if (read <= 0) return@thread
                    offset += read
                }
                val ret = engine.feedAudio(packet, offset)
                if (ret != SpeechEngineDefines.ERR_NO_ERROR) return@thread
            }
        }
    }

    fun stop() {
        worker?.interrupt()
        worker?.join(300)
        worker = null
        recorder?.runCatching { stop() }
    }

    private fun ensureRecorder(): AudioRecord {
        recorder?.let { return it }
        val minBuffer = AudioRecord.getMinBufferSize(
            STREAM_SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        )
        val created = AudioRecord(
            MediaRecorder.AudioSource.MIC,
            STREAM_SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            minBuffer.coerceAtLeast(STREAM_SAMPLE_RATE * STREAM_CHANNELS * BYTES_PER_SAMPLE),
        )
        check(created.state != AudioRecord.STATE_UNINITIALIZED) { "AudioRecord 初始化失败" }
        recorder = created
        return created
    }
}

data class VolcengineAsrConfig(val appId: String, val token: String, val cluster: String)

private const val DEFAULT_ADDRESS = "wss://openspeech.bytedance.com"
private const val DEFAULT_ASR_URI = "/api/v2/asr"
private const val DEFAULT_UID = "flutter_volcengine_plugin"
private const val DEFAULT_LANGUAGE = "zh-CN"
private const val ASR_RESULT_TYPE_FULL = "full"
private const val SERVER_SAMPLE_RATE = 16000
private const val STREAM_SAMPLE_RATE = 44100
private const val STREAM_CHANNELS = 1
private const val BYTES_PER_SAMPLE = 2
private const val PACKAGE_DURATION_MS = 100
