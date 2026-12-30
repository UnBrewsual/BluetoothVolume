package com.unbrewsual.bluetoothvolume

import org.junit.Assert.assertEquals
import org.junit.Test

class DeviceSortingTest {

    @Test
    fun connectedDevices_appearFirst() {
        val dev1 = PairedDeviceInfo(name = "Disconn New", address = "AA:11", isConnected = false, lastConnectedAt = 5000L)
        val dev2 = PairedDeviceInfo(name = "Conn Old", address = "AA:22", isConnected = true, lastConnectedAt = 1000L)

        val list = listOf(dev1, dev2).sortedWith(BluetoothDeviceHelper.pairedDeviceComparator)

        assertEquals("Conn Old", list[0].name)
        assertEquals("Disconn New", list[1].name)
    }

    @Test
    fun disconnectedDevices_sortedNewestToOldest() {
        val devOld = PairedDeviceInfo(name = "Old", address = "AA:11", isConnected = false, lastConnectedAt = 1000L)
        val devNewer = PairedDeviceInfo(name = "Newer", address = "AA:22", isConnected = false, lastConnectedAt = 5000L)
        val devNewest = PairedDeviceInfo(name = "Newest", address = "AA:33", isConnected = false, lastConnectedAt = 9000L)

        val list = listOf(devOld, devNewest, devNewer).sortedWith(BluetoothDeviceHelper.pairedDeviceComparator)

        assertEquals("Newest", list[0].name)
        assertEquals("Newer", list[1].name)
        assertEquals("Old", list[2].name)
    }

    @Test
    fun unrecordedDevices_sortAfterKnownDevices() {
        val devKnown = PairedDeviceInfo(name = "Known", address = "AA:11", isConnected = false, lastConnectedAt = 100L)
        val devUnrecorded = PairedDeviceInfo(name = "A-Unrecorded", address = "AA:22", isConnected = false, lastConnectedAt = 0L)

        val list = listOf(devUnrecorded, devKnown).sortedWith(BluetoothDeviceHelper.pairedDeviceComparator)

        assertEquals("Known", list[0].name)
        assertEquals("A-Unrecorded", list[1].name)
    }

    @Test
    fun unrecordedDevices_sortedAlphabetically() {
        val devZ = PairedDeviceInfo(name = "Zebra Speaker", address = "AA:11", isConnected = false, lastConnectedAt = 0L)
        val devA = PairedDeviceInfo(name = "Alpha Headset", address = "AA:22", isConnected = false, lastConnectedAt = 0L)
        val devM = PairedDeviceInfo(name = "Middle Earbuds", address = "AA:33", isConnected = false, lastConnectedAt = 0L)

        val list = listOf(devZ, devA, devM).sortedWith(BluetoothDeviceHelper.pairedDeviceComparator)

        assertEquals("Alpha Headset", list[0].name)
        assertEquals("Middle Earbuds", list[1].name)
        assertEquals("Zebra Speaker", list[2].name)
    }

    @Test
    fun comprehensiveSorting_allTiersCombined() {
        val devConn = PairedDeviceInfo(name = "Z-Connected", address = "11", isConnected = true, lastConnectedAt = 100L)
        val devNew = PairedDeviceInfo(name = "M-Recent", address = "22", isConnected = false, lastConnectedAt = 5000L)
        val devOld = PairedDeviceInfo(name = "A-Older", address = "33", isConnected = false, lastConnectedAt = 1000L)
        val devUnrecA = PairedDeviceInfo(name = "Alpha Printer", address = "44", isConnected = false, lastConnectedAt = 0L)
        val devUnrecB = PairedDeviceInfo(name = "Beta Scanner", address = "55", isConnected = false, lastConnectedAt = 0L)

        val list = listOf(devUnrecB, devOld, devConn, devUnrecA, devNew).sortedWith(BluetoothDeviceHelper.pairedDeviceComparator)

        assertEquals("Z-Connected", list[0].name)
        assertEquals("M-Recent", list[1].name)
        assertEquals("A-Older", list[2].name)
        assertEquals("Alpha Printer", list[3].name)
        assertEquals("Beta Scanner", list[4].name)
    }
}
