package es.davidadrianrg.atril.ui.focus

import android.view.KeyEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GamepadRepeatStickTest {

    @Test
    fun `holding a direction waits then repeats slower before accelerating`() {
        assertEquals(GamepadRepeat.INITIAL_DELAY_MS, GamepadRepeat.delayBefore(0))
        for (i in 1 until GamepadRepeat.ACCELERATE_AFTER_REPEATS) {
            assertEquals(GamepadRepeat.SLOW_INTERVAL_MS, GamepadRepeat.delayBefore(i))
        }
        assertEquals(
            GamepadRepeat.FAST_INTERVAL_MS,
            GamepadRepeat.delayBefore(GamepadRepeat.ACCELERATE_AFTER_REPEATS),
        )
        assertEquals(
            GamepadRepeat.FAST_INTERVAL_MS,
            GamepadRepeat.delayBefore(GamepadRepeat.ACCELERATE_AFTER_REPEATS + 20),
        )
    }

    @Test
    fun `repeat delay never grows and negative indexes count as the first repeat`() {
        assertEquals(GamepadRepeat.INITIAL_DELAY_MS, GamepadRepeat.delayBefore(-3))
        var previous = Long.MAX_VALUE
        for (i in 0..30) {
            val delay = GamepadRepeat.delayBefore(i)
            assertTrue("delay[$i]=$delay > $previous", delay <= previous)
            previous = delay
        }
        assertTrue(GamepadRepeat.FAST_INTERVAL_MS < GamepadRepeat.SLOW_INTERVAL_MS)
        assertTrue(GamepadRepeat.SLOW_INTERVAL_MS < GamepadRepeat.INITIAL_DELAY_MS)
    }

    @Test
    fun `hat axes map to the four directions`() {
        assertEquals(GamepadAction.RIGHT, GamepadStick.actionFor(hatX = 1f, hatY = 0f, stickX = 0f, stickY = 0f))
        assertEquals(GamepadAction.LEFT, GamepadStick.actionFor(hatX = -1f, hatY = 0f, stickX = 0f, stickY = 0f))
        assertEquals(GamepadAction.DOWN, GamepadStick.actionFor(hatX = 0f, hatY = 1f, stickX = 0f, stickY = 0f))
        assertEquals(GamepadAction.UP, GamepadStick.actionFor(hatX = 0f, hatY = -1f, stickX = 0f, stickY = 0f))
    }

    @Test
    fun `analog stick maps past the deadzone and ignores drift inside it`() {
        assertEquals(GamepadAction.RIGHT, GamepadStick.actionFor(0f, 0f, stickX = 0.9f, stickY = 0.1f))
        assertEquals(GamepadAction.LEFT, GamepadStick.actionFor(0f, 0f, stickX = -0.9f, stickY = 0.1f))
        assertEquals(GamepadAction.DOWN, GamepadStick.actionFor(0f, 0f, stickX = 0.1f, stickY = 0.8f))
        assertEquals(GamepadAction.UP, GamepadStick.actionFor(0f, 0f, stickX = 0.1f, stickY = -0.8f))
        assertNull(GamepadStick.actionFor(0f, 0f, stickX = 0.3f, stickY = 0.3f))
        assertNull(GamepadStick.actionFor(0f, 0f, stickX = -0.5f, stickY = 0.5f))
        assertEquals(
            GamepadAction.RIGHT,
            GamepadStick.actionFor(0f, 0f, stickX = GamepadStick.DEADZONE + 0.01f, stickY = 0f),
        )
        assertNull(GamepadStick.actionFor(0f, 0f, stickX = GamepadStick.DEADZONE - 0.01f, stickY = 0f))
    }

    @Test
    fun `dominant axis wins on diagonals and the hat overrides the stick`() {
        assertEquals(GamepadAction.RIGHT, GamepadStick.actionFor(0f, 0f, 0.9f, 0.6f))
        assertEquals(GamepadAction.DOWN, GamepadStick.actionFor(0f, 0f, 0.6f, 0.9f))
        assertEquals(GamepadAction.LEFT, GamepadStick.actionFor(0f, 0f, -0.9f, -0.6f))
        assertEquals(GamepadAction.UP, GamepadStick.actionFor(0f, 0f, -0.6f, -0.9f))
        assertEquals(GamepadAction.LEFT, GamepadStick.actionFor(hatX = -1f, hatY = 0f, stickX = 1f, stickY = 0f))
        assertEquals(
            GamepadAction.DOWN,
            GamepadStick.actionFor(hatX = 0f, hatY = 1f, stickX = -1f, stickY = 0f),
        )
    }

    @Test
    fun `key map resolves directions to gamepad actions`() {
        assertEquals(GamepadAction.UP, GamepadKeyMap.directionFor(KeyEvent.KEYCODE_DPAD_UP))
        assertEquals(GamepadAction.DOWN, GamepadKeyMap.directionFor(KeyEvent.KEYCODE_DPAD_DOWN))
        assertEquals(GamepadAction.LEFT, GamepadKeyMap.directionFor(KeyEvent.KEYCODE_DPAD_LEFT))
        assertEquals(GamepadAction.RIGHT, GamepadKeyMap.directionFor(KeyEvent.KEYCODE_DPAD_RIGHT))
        assertNull(GamepadKeyMap.directionFor(KeyEvent.KEYCODE_BUTTON_A))
        assertNull(GamepadKeyMap.directionFor(KeyEvent.KEYCODE_BUTTON_B))
        assertNull(GamepadKeyMap.directionFor(KeyEvent.KEYCODE_BUTTON_START))
    }
}
