package es.davidadrianrg.atril.ui.focus

import android.view.KeyEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GamepadPagingTest {

    @Test
    fun `LB and RB are the paging keys`() {
        assertEquals(
            GamepadPaging.Direction.PREVIOUS,
            GamepadPaging.directionFor(KeyEvent.KEYCODE_BUTTON_L1),
        )
        assertEquals(
            GamepadPaging.Direction.NEXT,
            GamepadPaging.directionFor(KeyEvent.KEYCODE_BUTTON_R1),
        )
        assertNull(GamepadPaging.directionFor(KeyEvent.KEYCODE_DPAD_LEFT))
        assertNull(GamepadPaging.directionFor(KeyEvent.KEYCODE_DPAD_RIGHT))
        assertNull(GamepadPaging.directionFor(KeyEvent.KEYCODE_BUTTON_A))
        assertNull(GamepadPaging.directionFor(KeyEvent.KEYCODE_BUTTON_B))
    }

    @Test
    fun `LB and RB keep their tab contract in the key map`() {
        assertEquals(GamepadAction.PREVIOUS_TAB, GamepadKeyMap.actionFor(KeyEvent.KEYCODE_BUTTON_L1))
        assertEquals(GamepadAction.NEXT_TAB, GamepadKeyMap.actionFor(KeyEvent.KEYCODE_BUTTON_R1))
    }

    @Test
    fun `next and previous advance one page inside the range`() {
        assertEquals(2, GamepadPaging.targetPage(1, 4, GamepadPaging.Direction.NEXT))
        assertEquals(0, GamepadPaging.targetPage(1, 4, GamepadPaging.Direction.PREVIOUS))
    }

    @Test
    fun `paging clamps at both ends`() {
        assertEquals(0, GamepadPaging.targetPage(0, 4, GamepadPaging.Direction.PREVIOUS))
        assertEquals(3, GamepadPaging.targetPage(3, 4, GamepadPaging.Direction.NEXT))
    }

    @Test
    fun `a single screenshot or an empty list never goes out of range`() {
        assertEquals(0, GamepadPaging.targetPage(0, 1, GamepadPaging.Direction.PREVIOUS))
        assertEquals(0, GamepadPaging.targetPage(0, 1, GamepadPaging.Direction.NEXT))
        assertEquals(0, GamepadPaging.targetPage(0, 0, GamepadPaging.Direction.NEXT))
        assertEquals(0, GamepadPaging.targetPage(5, 0, GamepadPaging.Direction.PREVIOUS))
    }

    @Test
    fun `an out of range current page is clamped first`() {
        assertEquals(1, GamepadPaging.targetPage(99, 3, GamepadPaging.Direction.PREVIOUS))
        assertEquals(1, GamepadPaging.targetPage(-4, 3, GamepadPaging.Direction.NEXT))
    }
}
