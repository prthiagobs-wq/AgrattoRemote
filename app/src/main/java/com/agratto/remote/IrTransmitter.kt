package com.agratto.remote

import android.content.Context
import android.hardware.ConsumerIrManager

enum class AcProtocol(val label: String) {
    TCL_112AC("TCL / Agratto (Padrão)"),
    GREE("Gree (Alternativo 1)"),
    MIDEA_COOLIX("Midea / Coolix (Alternativo 2)")
}

enum class AcMode(val label: String) {
    AUTO("AUTO"),
    COOL("FRIO"),
    DRY("SECO"),
    FAN("VENT"),
    HEAT("QUENTE")
}

enum class FanSpeed(val label: String) {
    AUTO("AUTO"),
    LOW("BAIXA"),
    MED("MÉDIA"),
    HIGH("ALTA")
}

data class AcState(
    var power: Boolean = false,
    var tempC: Int = 24,
    var mode: AcMode = AcMode.COOL,
    var fan: FanSpeed = FanSpeed.AUTO,
    var turbo: Boolean = false,
    var sleep: Boolean = false,
    var uvc: Boolean = false,
    var iFeel: Boolean = false,
    var vSweep: Boolean = false,
    var hSweep: Boolean = false,
    var clean: Boolean = false,
    var displayOn: Boolean = true,
    var timerHours: Int = 0
)

class IrTransmitter(context: Context) {
    private val irManager =
        context.getSystemService(Context.CONSUMER_IR_SERVICE) as? ConsumerIrManager

    fun hasIrEmitter(): Boolean = irManager?.hasIrEmitter() == true

    fun sendState(protocol: AcProtocol, state: AcState): Boolean {
        val manager = irManager ?: return false
        if (!manager.hasIrEmitter()) return false

        val pattern = when (protocol) {
            AcProtocol.TCL_112AC -> encodeTcl112Ac(state)
            AcProtocol.GREE -> encodeGree(state)
            AcProtocol.MIDEA_COOLIX -> encodeCoolix(state)
        }

        manager.transmit(38000, pattern)
        return true
    }

    /**
     * TCL-112AC (14 bytes, LSB-first): usado na maioria dos splits Agratto.
     */
    private fun encodeTcl112Ac(state: AcState): IntArray {
        val bytes = IntArray(14)
        bytes[0] = 0x23
        bytes[1] = 0xCB
        bytes[2] = 0x26
        bytes[3] = 0x01
        bytes[4] = 0x00

        // Byte 5: Power (bit 2 = 0x04), Sleep (bit 5 = 0x20), Display (bit 6 = 0x40)
        var b5 = 0x00
        if (state.power) b5 = b5 or 0x04
        if (state.sleep) b5 = b5 or 0x20
        if (state.displayOn) b5 = b5 or 0x40
        bytes[5] = b5

        // Byte 6: Mode (lower 4 bits)
        bytes[6] = when (state.mode) {
            AcMode.HEAT -> 0x01
            AcMode.DRY -> 0x02
            AcMode.COOL -> 0x03
            AcMode.FAN -> 0x07
            AcMode.AUTO -> 0x08
        }

        // Byte 7: Temperatura (31 - tempC) nos 4 bits inferiores
        bytes[7] = (31 - state.tempC.coerceIn(16, 31)) and 0x0F

        // Byte 8: Fan speed (bits 0..2) + V-Sweep (bits 3..5)
        val fanBits = when (state.fan) {
            FanSpeed.AUTO -> 0x00
            FanSpeed.LOW -> 0x02
            FanSpeed.MED -> 0x03
            FanSpeed.HIGH -> 0x05
        }
        val vSweepBits = if (state.vSweep) 0x38 else 0x00
        bytes[8] = fanBits or vSweepBits

        // Byte 12: Turbo (0x40) + H-Sweep (0x08)
        var b12 = 0x00
        if (state.turbo) b12 = b12 or 0x40
        if (state.hSweep) b12 = b12 or 0x08
        bytes[12] = b12

        // Checksum: soma dos bytes 0..12
        bytes[13] = bytes.slice(0..12).sum() and 0xFF

        val pulses = ArrayList<Int>(2 + 14 * 16 + 1)
        pulses.add(3000)
        pulses.add(1650)

        for (b in bytes) {
            for (bit in 0 until 8) {
                pulses.add(500)
                val isOne = ((b shr bit) and 1) == 1
                pulses.add(if (isOne) 1050 else 325)
            }
        }
        pulses.add(500)
        pulses.add(10000)
        return pulses.toIntArray()
    }

    /**
     * Protocolo Gree simplificado (67 bits).
     */
    private fun encodeGree(state: AcState): IntArray {
        val b = IntArray(8)
        val modeVal = when (state.mode) {
            AcMode.AUTO -> 0
            AcMode.COOL -> 1
            AcMode.DRY -> 2
            AcMode.FAN -> 3
            AcMode.HEAT -> 4
        }
        val fanVal = when (state.fan) {
            FanSpeed.AUTO -> 0
            FanSpeed.LOW -> 1
            FanSpeed.MED -> 2
            FanSpeed.HIGH -> 3
        }
        b[0] = modeVal or (if (state.power) 0x08 else 0x00) or (fanVal shl 4) or (if (state.sleep) 0x80 else 0x00)
        b[1] = (state.tempC.coerceIn(16, 30) - 16) and 0x0F
        b[2] = (if (state.turbo) 0x10 else 0x00) or (if (state.displayOn) 0x20 else 0x00)
        b[3] = 0x50
        b[4] = if (state.vSweep) 0x01 else 0x00
        b[5] = 0x20
        b[7] = (((b[0] and 0x0F) + (b[1] and 0x0F) + (b[2] and 0x0F) + (b[3] and 0x0F) +
                ((b[4] and 0xF0) shr 4) + ((b[5] and 0xF0) shr 4) + ((b[6] and 0xF0) shr 4) + 10) and 0x0F) shl 4

        val pulses = ArrayList<Int>()
        pulses.add(9000)
        pulses.add(4500)
        for (i in 0..3) {
            for (bit in 0 until 8) {
                pulses.add(620)
                pulses.add(if (((b[i] shr bit) and 1) == 1) 1600 else 540)
            }
        }
        // 3 bits fixos '010'
        pulses.addAll(listOf(620, 540, 620, 1600, 620, 540))
        pulses.add(620)
        pulses.add(20000)
        for (i in 4..7) {
            for (bit in 0 until 8) {
                pulses.add(620)
                pulses.add(if (((b[i] shr bit) and 1) == 1) 1600 else 540)
            }
        }
        pulses.add(620)
        pulses.add(10000)
        return pulses.toIntArray()
    }

    /**
     * Protocolo Coolix / Midea (24 bits).
     */
    private fun encodeCoolix(state: AcState): IntArray {
        val code: Int = if (!state.power) {
            0xB27BE0
        } else {
            val fanNibble = when (state.fan) {
                FanSpeed.AUTO -> 0xB
                FanSpeed.LOW -> 0x9
                FanSpeed.MED -> 0x5
                FanSpeed.HIGH -> 0x3
            }
            val modeNibble = when (state.mode) {
                AcMode.COOL -> 0x0
                AcMode.DRY -> 0x4
                AcMode.AUTO -> 0x8
                AcMode.HEAT -> 0xC
                AcMode.FAN -> 0x4
            }
            val tempTable = intArrayOf(
                0x0, 0x1, 0x3, 0x2, 0x6, 0x7, 0x5, 0x4,
                0xC, 0xD, 0x9, 0x8, 0xA, 0xB, 0xE
            )
            val tempIdx = (state.tempC.coerceIn(17, 30) - 17)
            val tempNibble = tempTable[tempIdx]
            (0xB2 shl 16) or (fanNibble shl 12) or (0xF shl 8) or (tempNibble shl 4) or modeNibble
        }

        val pulses = ArrayList<Int>()
        repeat(2) {
            pulses.add(4700)
            pulses.add(4400)
            for (bit in 23 downTo 0) {
                val isOne = ((code shr bit) and 1) == 1
                pulses.add(560)
                pulses.add(if (isOne) 1600 else 560)
            }
            pulses.add(560)
            pulses.add(5000)
        }
        return pulses.toIntArray()
    }
}
