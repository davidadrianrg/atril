package es.davidadrianrg.atril.ui.navigation

import org.junit.Assert.assertEquals
import org.junit.Test

class SystemBarInsetsTest {

    @Test
    fun `vertical shell with inner padding owns the system bar insets`() {
        assertEquals(
            SystemBarInsetsOwner.SHELL,
            systemBarInsetsOwner(hasOuterShellWithInsets = true),
        )
    }

    @Test
    fun `landscape without outer shell lets each screen apply its insets`() {
        assertEquals(
            SystemBarInsetsOwner.SCREEN,
            systemBarInsetsOwner(hasOuterShellWithInsets = false),
        )
    }
}
