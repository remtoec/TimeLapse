package com.dan.timelapse

import org.junit.Assert.*
import org.junit.Test

class ScanSettingsTest {
    private val settings=ScanSettings(DETECTOR_VERSION,0,3)
    private val photos=listOf("a","b","c")
    private fun check(saved:ScanSettings?=settings, next:ScanSettings=settings,active:List<String> = photos,
        line:SkyLine=SkyLine(),size:Int=2048,currentChanged:Boolean=true)=
        scanChanges(saved,next,photos,active,SkyLine(),line,2048,size,currentChanged)

    @Test fun selectionAndOrderAreIndependent(){
        assertTrue(check().isEmpty())
        assertEquals(listOf(ScanChange.SELECTION),check(active=listOf("a","c")))
        assertEquals(listOf(ScanChange.ORDER),check(active=photos.reversed()))
        assertEquals(listOf(ScanChange.SELECTION,ScanChange.ORDER),check(active=listOf("c","a","d")))
    }
    @Test fun controlsAndVersion(){
        assertEquals(listOf(ScanChange.LEGACY),check(saved=null))
        assertEquals(listOf(ScanChange.REVISION),check(saved=settings.copy(version=DETECTOR_VERSION-1)))
        assertEquals(listOf(ScanChange.THRESHOLD,ScanChange.LINE,ScanChange.SIZE),
            check(next=settings.copy(threshold=2),line=SkyLine(.75,.12),size=4096))
        val manual=settings.copy(choice=4)
        assertTrue(check(manual,manual,currentChanged=false).isEmpty())
        assertEquals(listOf(ScanChange.REFERENCE),check(manual,manual))
        assertEquals(listOf(ScanChange.REFERENCE),check(next=manual))
    }
}
