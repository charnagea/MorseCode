package com.charnagea.cwpractice

import android.app.Application
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.KeyEvent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.charnagea.cwpractice.audio.KeyerDriver
import com.charnagea.cwpractice.audio.ToneEngine
import com.charnagea.cwpractice.core.Drills
import com.charnagea.cwpractice.core.IambicKeyer
import com.charnagea.cwpractice.core.Morse
import com.charnagea.cwpractice.core.Segment
import com.charnagea.cwpractice.core.StraightKeyClassifier
import com.charnagea.cwpractice.core.Timing
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** Where a key press came from: the left/right pad (or the single straight key). */
enum class KeyInput { LEFT, RIGHT }

/** The last character decoded on the Key tab, with the pattern that produced it. */
data class Decoded(val text: String, val pattern: String)

data class ListenState(
    val target: String = "",
    val answer: String = "",
    /** Per-character result once checked; null while still copying. */
    val result: List<Boolean>? = null,
    val items: Int = 0,
    val charsRight: Int = 0,
    val charsTotal: Int = 0,
)

class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val store = SettingsStore(app)
    private val _settings = MutableStateFlow(store.load())
    val settings: StateFlow<Settings> = _settings.asStateFlow()

    val engine = ToneEngine()
    private val main = Handler(Looper.getMainLooper())

    // ---------- Key tab (you send, it decodes) ----------

    private val _decoded = MutableStateFlow("")
    val decoded: StateFlow<String> = _decoded.asStateFlow()

    private val _pattern = MutableStateFlow("")
    /** Dits and dahs of the character being keyed right now. */
    val pattern: StateFlow<String> = _pattern.asStateFlow()

    private val _lastChar = MutableStateFlow<Decoded?>(null)
    val lastChar: StateFlow<Decoded?> = _lastChar.asStateFlow()

    private val _toneOn = MutableStateFlow(false)
    val toneOn: StateFlow<Boolean> = _toneOn.asStateFlow()

    private val _pressed = MutableStateFlow<Set<KeyInput>>(emptySet())
    val pressed: StateFlow<Set<KeyInput>> = _pressed.asStateFlow()

    private val _sendWpm = MutableStateFlow<Int?>(null)
    /** Your measured straight-key speed. */
    val measuredWpm: StateFlow<Int?> = _sendWpm.asStateFlow()

    private val classifier = StraightKeyClassifier(_settings.value.sendWpm, _settings.value.adaptiveStraightKey)
    private var straightDownAt = 0L
    private var gapJob: Job? = null

    private val keyerListener = object : IambicKeyer.Listener {
        override fun tone(on: Boolean) {
            engine.keyDown = on
            _toneOn.value = on
        }

        override fun element(symbol: Char) {
            main.post {
                gapJob?.cancel()
                addSymbol(symbol)
            }
        }

        override fun idle(toneOffAt: Long) {
            main.post { scheduleGaps(toneOffAt, keyerUnitMs(), KEYER_CHAR_GAP_UNITS) }
        }
    }

    private val keyer = KeyerDriver(keyerListener) { keyerUnitMs() }

    private val _activeTab = MutableStateFlow(0)
    val activeTab: StateFlow<Int> = _activeTab.asStateFlow()

    // ---------- Type tab (you type, it shows and plays) ----------

    private val _typed = MutableStateFlow("")
    val typed: StateFlow<String> = _typed.asStateFlow()

    /** Index of the character being played (Type tab), or -1. */
    val playingIndex: StateFlow<Int> get() = engine.playingTag

    // ---------- Listen tab (it plays, you copy) ----------

    private val _listen = MutableStateFlow(ListenState())
    val listen: StateFlow<ListenState> = _listen.asStateFlow()

    init {
        applySettings(_settings.value, null)
    }

    // ---------- Lifecycle ----------

    fun onStart() {
        engine.start()
        keyer.start()
    }

    fun onStop() {
        releaseKeys()
        keyer.stop()
        engine.stop()
    }

    override fun onCleared() {
        keyer.stop()
        engine.stop()
    }

    fun selectTab(index: Int) {
        if (index != _activeTab.value) {
            releaseKeys()
            engine.stopPlayback()
        }
        _activeTab.value = index
    }

    // ---------- Settings ----------

    fun updateSettings(transform: (Settings) -> Settings) {
        val old = _settings.value
        val new = transform(old)
        if (new == old) return
        _settings.value = new
        store.save(new)
        applySettings(new, old)
    }

    private fun applySettings(s: Settings, old: Settings?) {
        engine.frequencyHz = s.toneHz.toDouble()
        engine.volume = s.volume
        keyer.mode = if (s.keyType == KeyType.IAMBIC_A) IambicKeyer.Mode.A else IambicKeyer.Mode.B
        classifier.adaptive = s.adaptiveStraightKey
        if (old != null) {
            if (old.sendWpm != s.sendWpm || old.adaptiveStraightKey != s.adaptiveStraightKey) {
                classifier.reset(s.sendWpm)
                _sendWpm.value = null
            }
            if (old.keyType != s.keyType || old.swapPaddles != s.swapPaddles) releaseKeys()
        }
    }

    private fun keyerUnitMs(): Double = Timing.unitMsFor(_settings.value.sendWpm)

    private fun listenTiming(): Timing = _settings.value.let { Timing(it.listenWpm, it.effectiveWpm) }

    // ---------- Keying ----------

    /** A pad, key or hardware button went down or up. [at] is the event's uptime in ms. */
    fun keyEvent(input: KeyInput, down: Boolean, at: Long = SystemClock.uptimeMillis()) {
        val before = _pressed.value
        val after = if (down) before + input else before - input
        if (after == before) return
        _pressed.value = after

        val s = _settings.value
        if (s.keyType == KeyType.STRAIGHT) {
            val wasDown = before.isNotEmpty()
            val isDown = after.isNotEmpty()
            if (isDown && !wasDown) {
                engine.keyDown = true
                _toneOn.value = true
                straightDownAt = at
                gapJob?.cancel()
            } else if (!isDown && wasDown) {
                engine.keyDown = false
                _toneOn.value = false
                val held = at - straightDownAt
                if (held >= MIN_PRESS_MS) {
                    addSymbol(classifier.classify(held))
                    _sendWpm.value = classifier.wpm.roundToInt()
                }
                scheduleGaps(at, classifier.unitMs, STRAIGHT_CHAR_GAP_UNITS)
            }
        } else {
            val isDit = (input == KeyInput.LEFT) != s.swapPaddles
            keyer.paddle(dit = isDit, down = down)
        }
    }

    /** Physical keys: [ ] , . Z X Space and left/right Ctrl, plus the volume buttons if enabled. */
    fun onHardwareKey(event: KeyEvent): Boolean {
        if (_activeTab.value != TAB_KEY) return false
        val s = _settings.value
        val input = when (event.keyCode) {
            KeyEvent.KEYCODE_CTRL_LEFT, KeyEvent.KEYCODE_LEFT_BRACKET, KeyEvent.KEYCODE_COMMA,
            KeyEvent.KEYCODE_Z, KeyEvent.KEYCODE_SPACE -> KeyInput.LEFT
            KeyEvent.KEYCODE_CTRL_RIGHT, KeyEvent.KEYCODE_RIGHT_BRACKET, KeyEvent.KEYCODE_PERIOD,
            KeyEvent.KEYCODE_X, KeyEvent.KEYCODE_SLASH -> KeyInput.RIGHT
            KeyEvent.KEYCODE_VOLUME_DOWN -> if (s.volumeKeysAsPaddles) KeyInput.LEFT else null
            KeyEvent.KEYCODE_VOLUME_UP -> if (s.volumeKeysAsPaddles) KeyInput.RIGHT else null
            else -> null
        } ?: return false
        when (event.action) {
            KeyEvent.ACTION_DOWN -> if (event.repeatCount == 0) keyEvent(input, true, event.eventTime)
            KeyEvent.ACTION_UP -> keyEvent(input, false, event.eventTime)
        }
        return true
    }

    private fun releaseKeys() {
        _pressed.value = emptySet()
        keyer.releaseAll()
        engine.keyDown = false
        _toneOn.value = false
    }

    private fun addSymbol(symbol: Char) {
        _pattern.update { it + symbol }
        if (_pattern.value.length >= MAX_PATTERN) flushChar()
    }

    private fun scheduleGaps(fromUptime: Long, unitMs: Double, charGapUnits: Double) {
        gapJob?.cancel()
        gapJob = viewModelScope.launch {
            delay(fromUptime + (charGapUnits * unitMs).toLong() - SystemClock.uptimeMillis())
            flushChar()
            delay(fromUptime + (WORD_GAP_UNITS * unitMs).toLong() - SystemClock.uptimeMillis())
            addWordSpace()
        }
    }

    private fun flushChar() {
        val p = _pattern.value
        if (p.isEmpty()) return
        _pattern.value = ""
        val text = Morse.decode(p)
        _lastChar.value = Decoded(text, p)
        _decoded.update { (it + text).takeLast(MAX_DECODED) }
    }

    private fun addWordSpace() {
        _decoded.update { if (it.isEmpty() || it.endsWith(" ")) it else "$it " }
    }

    fun clearDecoded() {
        gapJob?.cancel()
        _decoded.value = ""
        _pattern.value = ""
        _lastChar.value = null
        classifier.reset(_settings.value.sendWpm)
        _sendWpm.value = null
    }

    // ---------- Type tab ----------

    fun onTypedChange(new: String) {
        val text = new.uppercase()
        val old = _typed.value
        _typed.value = text
        if (!_settings.value.playAsYouType) return
        val common = old.commonPrefixWith(text).length
        if (text.length > common) {
            engine.enqueue(Morse.segments(text.substring(common), listenTiming(), tagOffset = common))
        }
    }

    fun playTyped() {
        play(_typed.value)
    }

    fun stopPlayback() = engine.stopPlayback()

    fun clearTyped() {
        engine.stopPlayback()
        _typed.value = ""
    }

    private fun play(text: String) {
        engine.stopPlayback()
        if (text.isBlank()) return
        engine.enqueue(listOf(Segment(false, LEAD_IN_MS, 0)) + Morse.segments(text, listenTiming()))
    }

    // ---------- Listen tab ----------

    fun nextDrill() {
        val s = _settings.value
        val target = Drills.next(s.drillKind, s.groupLength)
        _listen.update { it.copy(target = target, answer = "", result = null) }
        play(target)
    }

    fun replayDrill() {
        val t = _listen.value.target
        if (t.isNotEmpty()) play(t)
    }

    fun onAnswerChange(answer: String) {
        _listen.update { if (it.result == null) it.copy(answer = answer.uppercase()) else it }
    }

    fun checkAnswer() {
        val st = _listen.value
        if (st.target.isEmpty() || st.result != null) return
        val result = Drills.compare(st.target, st.answer)
        _listen.value = st.copy(
            result = result,
            items = st.items + 1,
            charsRight = st.charsRight + result.count { it },
            charsTotal = st.charsTotal + result.size,
        )
    }

    fun resetScore() {
        _listen.update { it.copy(items = 0, charsRight = 0, charsTotal = 0) }
    }

    companion object {
        const val TAB_KEY = 0
        const val TAB_TYPE = 1
        const val TAB_LISTEN = 2

        private const val MIN_PRESS_MS = 12L
        private const val STRAIGHT_CHAR_GAP_UNITS = 2.2
        private const val KEYER_CHAR_GAP_UNITS = 2.0
        private const val WORD_GAP_UNITS = 5.0
        private const val MAX_PATTERN = 10
        private const val MAX_DECODED = 4000
        private const val LEAD_IN_MS = 250.0
    }
}
