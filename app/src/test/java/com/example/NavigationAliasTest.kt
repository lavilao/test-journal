package com.example

import com.example.viewmodel.MainNavTab
import org.junit.Assert.assertEquals
import org.junit.Test

/** Old saved tabs resolve to one canonical destination; aliases aren't routes. */
class NavigationAliasTest {
    @Test
    fun `legacy timeline restores to notes home`() {
        val restored = AppScreenSaver.restore("main:TIMELINE")
        assertEquals(AppScreen.Main(MainNavTab.INICIO), restored)
    }

    @Test
    fun `legacy vault and search restore to universal search`() {
        assertEquals(AppScreen.Main(MainNavTab.BUSCAR), AppScreenSaver.restore("main:VAULT"))
        assertEquals(AppScreen.Main(MainNavTab.BUSCAR), AppScreenSaver.restore("main:SEARCH"))
    }

    @Test
    fun `new main state saves using canonical route`() {
        assertEquals("main:INICIO", AppScreenSaver.save(AppScreen.Main(MainNavTab.INICIO)))
        assertEquals("main:BUSCAR", AppScreenSaver.save(AppScreen.Main(MainNavTab.BUSCAR)))
    }
}
