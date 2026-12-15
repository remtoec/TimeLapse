package com.dan.timelapse

import org.junit.Assert.*
import org.junit.Test

class GuideTest {
    @Test fun everyTopicHasBilingualCopy(){
        for((id,tip) in tips){
            assertTrue(id,tip.en.isNotBlank())
            assertTrue(id,tip.hk.any { it in '一'..'鿿' })
            assertNotEquals(id,id,translated(id,true))
        }
    }

    @Test fun allModesAndParametersHaveHelp(){
        val fields=listOf("FPS","Resolution","Codec","Mbps","Hold (s)","Frame stride","Trail style",
            "Trail frames","Trail blend","Meteor style","Duration (s)","Visible (ms)","Opacity %",
            "Noise","Reference","Sky %","Threshold","Gain %","Blend","Background","Format",
            "Recipe","Performance","Classification","Minimum %","Radius px","Scan","Choose merge",
            "Preview","Export MP4","Export photo")
        (fields+OutputMode.entries.map { it.title }).forEach { assertTrue(it,it in tips) }
    }
}
