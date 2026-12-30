package com.unbrewsual.bluetoothvolume

import org.junit.Assert.assertEquals
import org.junit.Test

class VolumeApplierTest {

    @Test
    fun zeroPercent_mapsToZeroIndex() {
        assertEquals(0, VolumeApplier.calculateStreamIndex(0, 15))
        assertEquals(0, VolumeApplier.calculateStreamIndex(0, 25))
        assertEquals(0, VolumeApplier.calculateStreamIndex(0, 10))
    }

    @Test
    fun hundredPercent_mapsToMaxIndex() {
        assertEquals(15, VolumeApplier.calculateStreamIndex(100, 15))
        assertEquals(25, VolumeApplier.calculateStreamIndex(100, 25))
        assertEquals(10, VolumeApplier.calculateStreamIndex(100, 10))
    }

    @Test
    fun fiftyPercent_mapsToNearestMiddleIndex() {
        // For max 15: 50% of 15 is 7.5 -> rounded to 8
        assertEquals(8, VolumeApplier.calculateStreamIndex(50, 15))
        // For max 10: 50% of 10 is 5
        assertEquals(5, VolumeApplier.calculateStreamIndex(50, 10))
        // For max 25: 50% of 25 is 12.5 -> rounded to 13
        assertEquals(13, VolumeApplier.calculateStreamIndex(50, 25))
    }

    @Test
    fun belowZeroPercent_clampsToZeroIndex() {
        assertEquals(0, VolumeApplier.calculateStreamIndex(-1, 15))
        assertEquals(0, VolumeApplier.calculateStreamIndex(-50, 15))
        assertEquals(0, VolumeApplier.calculateStreamIndex(Int.MIN_VALUE, 15))
    }

    @Test
    fun aboveHundredPercent_clampsToMaxIndex() {
        assertEquals(15, VolumeApplier.calculateStreamIndex(101, 15))
        assertEquals(15, VolumeApplier.calculateStreamIndex(150, 15))
        assertEquals(15, VolumeApplier.calculateStreamIndex(Int.MAX_VALUE, 15))
    }

    @Test
    fun edgeCases_maxIndexZeroOrNegative() {
        assertEquals(0, VolumeApplier.calculateStreamIndex(50, 0))
        assertEquals(0, VolumeApplier.calculateStreamIndex(50, -5))
    }
}
