package com.example.util

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.VipGoldBorderBrush
import kotlin.math.abs

/**
 * Pure Kotlin ISO/IEC 18004 QR Code encoder (Byte mode, ECC Level M, Versions 1..12)
 * so EMVCo Pix BR Codes render as real, bank-scannable QR Codes with zero external dependencies.
 */
object QrCodeGenerator {

    private val EXP_TABLE = IntArray(512)
    private val LOG_TABLE = IntArray(256)

    init {
        var x = 1
        for (i in 0 until 255) {
            EXP_TABLE[i] = x
            LOG_TABLE[x] = i
            x = x shl 1
            if (x >= 256) x = x xor 0x11D
        }
        for (i in 255 until 512) {
            EXP_TABLE[i] = EXP_TABLE[i - 255]
        }
    }

    // Version -> (totalDataCodewords, ecCodewordsPerBlock, numBlocksGroup1, dataCwGroup1, numBlocksGroup2, dataCwGroup2)
    // All values strictly per ISO/IEC 18004 Table 9 for Error Correction Level M (15%)
    private data class VersionSpec(
        val version: Int,
        val totalDataCodewords: Int,
        val ecPerBlock: Int,
        val blocks1: Int,
        val data1: Int,
        val blocks2: Int,
        val data2: Int,
        val alignmentCenters: IntArray
    )

    private val SPECS_M = listOf(
        VersionSpec(1, 16, 10, 1, 16, 0, 0, intArrayOf()),
        VersionSpec(2, 28, 16, 1, 28, 0, 0, intArrayOf(6, 18)),
        VersionSpec(3, 44, 26, 1, 44, 0, 0, intArrayOf(6, 22)),
        VersionSpec(4, 64, 18, 2, 32, 0, 0, intArrayOf(6, 26)),
        VersionSpec(5, 86, 24, 2, 43, 0, 0, intArrayOf(6, 30)),
        VersionSpec(6, 108, 16, 4, 27, 0, 0, intArrayOf(6, 34)),
        VersionSpec(7, 124, 18, 4, 31, 0, 0, intArrayOf(6, 22, 38)),
        VersionSpec(8, 154, 22, 2, 38, 2, 39, intArrayOf(6, 24, 42)),
        VersionSpec(9, 182, 22, 3, 36, 2, 37, intArrayOf(6, 26, 46)),
        VersionSpec(10, 216, 26, 4, 43, 1, 44, intArrayOf(6, 28, 50)),
        VersionSpec(11, 254, 30, 1, 50, 4, 51, intArrayOf(6, 30, 54)),
        VersionSpec(12, 290, 22, 6, 36, 2, 37, intArrayOf(6, 32, 58))
    )

    fun encode(content: String): Array<BooleanArray>? {
        val dataBytes = content.toByteArray(Charsets.UTF_8)
        val spec = SPECS_M.firstOrNull { s ->
            val countBits = if (s.version <= 9) 8 else 16
            val neededBits = 4 + countBits + dataBytes.size * 8
            neededBits <= s.totalDataCodewords * 8
        } ?: return null

        val dataCodewords = buildDataCodewords(dataBytes, spec)
        val finalBits = interleaveWithEc(dataCodewords, spec)
        val size = spec.version * 4 + 17

        var bestMatrix: Array<BooleanArray>? = null
        var bestPenalty = Int.MAX_VALUE

        for (mask in 0 until 8) {
            val modules = Array(size) { BooleanArray(size) }
            val isFunction = Array(size) { BooleanArray(size) }

            drawFunctionPatterns(modules, isFunction, spec)
            drawCodewords(modules, isFunction, finalBits)
            applyMask(modules, isFunction, mask)
            drawFormatBits(modules, mask)
            if (spec.version >= 7) {
                drawVersionBits(modules, spec.version)
            }

            val penalty = computePenalty(modules)
            if (penalty < bestPenalty) {
                bestPenalty = penalty
                bestMatrix = modules
            }
        }
        return bestMatrix
    }

    private fun buildDataCodewords(bytes: ByteArray, spec: VersionSpec): IntArray {
        val bits = ArrayList<Int>(spec.totalDataCodewords * 8)
        fun appendBits(value: Int, length: Int) {
            for (i in length - 1 downTo 0) {
                bits.add((value ushr i) and 1)
            }
        }

        // Byte mode indicator = 0100
        appendBits(0b0100, 4)
        val countBits = if (spec.version <= 9) 8 else 16
        appendBits(bytes.size, countBits)
        for (b in bytes) {
            appendBits(b.toInt() and 0xFF, 8)
        }

        val maxBits = spec.totalDataCodewords * 8
        val terminator = minOf(4, maxBits - bits.size)
        appendBits(0, terminator)
        while (bits.size % 8 != 0) bits.add(0)

        var padToggle = true
        while (bits.size < maxBits) {
            appendBits(if (padToggle) 0xEC else 0x11, 8)
            padToggle = !padToggle
        }

        val cw = IntArray(spec.totalDataCodewords)
        for (i in cw.indices) {
            var v = 0
            for (b in 0 until 8) {
                v = (v shl 1) or bits[i * 8 + b]
            }
            cw[i] = v
        }
        return cw
    }

    private fun interleaveWithEc(data: IntArray, spec: VersionSpec): BooleanArray {
        val dataBlocks = ArrayList<IntArray>()
        val ecBlocks = ArrayList<IntArray>()
        val genPoly = rsGeneratorPoly(spec.ecPerBlock)

        var offset = 0
        repeat(spec.blocks1) {
            val blk = data.copyOfRange(offset, offset + spec.data1)
            offset += spec.data1
            dataBlocks.add(blk)
            ecBlocks.add(rsComputeRemainder(blk, genPoly))
        }
        repeat(spec.blocks2) {
            val blk = data.copyOfRange(offset, offset + spec.data2)
            offset += spec.data2
            dataBlocks.add(blk)
            ecBlocks.add(rsComputeRemainder(blk, genPoly))
        }

        val maxDataLen = maxOf(spec.data1, spec.data2)
        val allCodewords = ArrayList<Int>()
        for (i in 0 until maxDataLen) {
            for (blk in dataBlocks) {
                if (i < blk.size) allCodewords.add(blk[i])
            }
        }
        for (i in 0 until spec.ecPerBlock) {
            for (ec in ecBlocks) {
                allCodewords.add(ec[i])
            }
        }

        val result = BooleanArray(allCodewords.size * 8)
        for (i in allCodewords.indices) {
            val cw = allCodewords[i]
            for (b in 0 until 8) {
                result[i * 8 + b] = ((cw ushr (7 - b)) and 1) != 0
            }
        }
        return result
    }

    private fun gfMul(a: Int, b: Int): Int {
        if (a == 0 || b == 0) return 0
        return EXP_TABLE[LOG_TABLE[a] + LOG_TABLE[b]]
    }

    private fun rsGeneratorPoly(degree: Int): IntArray {
        var poly = intArrayOf(1)
        for (i in 0 until degree) {
            val factor = intArrayOf(1, EXP_TABLE[i])
            val next = IntArray(poly.size + 1)
            for (a in poly.indices) {
                for (b in factor.indices) {
                    next[a + b] = next[a + b] xor gfMul(poly[a], factor[b])
                }
            }
            poly = next
        }
        return poly
    }

    private fun rsComputeRemainder(data: IntArray, genPoly: IntArray): IntArray {
        val ecLen = genPoly.size - 1
        val rem = IntArray(ecLen)
        for (b in data) {
            val factor = b xor rem[0]
            System.arraycopy(rem, 1, rem, 0, ecLen - 1)
            rem[ecLen - 1] = 0
            for (i in 0 until ecLen) {
                rem[i] = rem[i] xor gfMul(genPoly[i + 1], factor)
            }
        }
        return rem
    }

    private fun drawFunctionPatterns(
        modules: Array<BooleanArray>,
        isFunction: Array<BooleanArray>,
        spec: VersionSpec
    ) {
        val size = modules.size
        fun setFn(r: Int, c: Int, dark: Boolean) {
            if (r in 0 until size && c in 0 until size) {
                modules[r][c] = dark
                isFunction[r][c] = true
            }
        }

        // Timing patterns
        for (i in 0 until size) {
            setFn(6, i, i % 2 == 0)
            setFn(i, 6, i % 2 == 0)
        }

        // Finder patterns + separators
        fun drawFinder(centerR: Int, centerC: Int) {
            for (dr in -4..4) {
                for (dc in -4..4) {
                    val dist = maxOf(abs(dr), abs(dc))
                    val dark = dist != 2 && dist != 4
                    setFn(centerR + dr, centerC + dc, dark)
                }
            }
        }
        drawFinder(3, 3)
        drawFinder(3, size - 4)
        drawFinder(size - 4, 3)

        // Alignment patterns
        val centers = spec.alignmentCenters
        for (rCenter in centers) {
            for (cCenter in centers) {
                val overlapsFinder =
                    (rCenter == 6 && cCenter == 6) ||
                        (rCenter == 6 && cCenter == size - 7) ||
                        (rCenter == size - 7 && cCenter == 6)
                if (!overlapsFinder) {
                    for (dr in -2..2) {
                        for (dc in -2..2) {
                            val dist = maxOf(abs(dr), abs(dc))
                            setFn(rCenter + dr, cCenter + dc, dist != 1)
                        }
                    }
                }
            }
        }

        // Reserve format info areas & dark module
        for (i in 0..8) {
            if (i != 6) {
                setFn(8, i, false)
                setFn(i, 8, false)
            }
        }
        for (i in size - 8 until size) {
            setFn(8, i, false)
            setFn(i, 8, false)
        }
        setFn(size - 8, 8, true) // Dark module

        // Reserve version info areas for versions >= 7
        if (spec.version >= 7) {
            for (i in 0 until 6) {
                for (j in 0 until 3) {
                    setFn(size - 11 + j, i, false)
                    setFn(i, size - 11 + j, false)
                }
            }
        }
    }

    private fun drawCodewords(
        modules: Array<BooleanArray>,
        isFunction: Array<BooleanArray>,
        bits: BooleanArray
    ) {
        val size = modules.size
        var bitIdx = 0
        var col = size - 1
        var upward = true

        while (col >= 1) {
            if (col == 6) col-- // Skip vertical timing column
            for (step in 0 until size) {
                val r = if (upward) size - 1 - step else step
                for (dc in 0..1) {
                    val c = col - dc
                    if (!isFunction[r][c]) {
                        modules[r][c] = if (bitIdx < bits.size) bits[bitIdx] else false
                        bitIdx++
                    }
                }
            }
            upward = !upward
            col -= 2
        }
    }

    private fun applyMask(modules: Array<BooleanArray>, isFunction: Array<BooleanArray>, mask: Int) {
        val size = modules.size
        for (r in 0 until size) {
            for (c in 0 until size) {
                if (isFunction[r][c]) continue
                val invert = when (mask) {
                    0 -> (r + c) % 2 == 0
                    1 -> r % 2 == 0
                    2 -> c % 3 == 0
                    3 -> (r + c) % 3 == 0
                    4 -> ((r / 2) + (c / 3)) % 2 == 0
                    5 -> (r * c) % 2 + (r * c) % 3 == 0
                    6 -> ((r * c) % 2 + (r * c) % 3) % 2 == 0
                    7 -> ((r + c) % 2 + (r * c) % 3) % 2 == 0
                    else -> false
                }
                if (invert) modules[r][c] = !modules[r][c]
            }
        }
    }

    private fun drawFormatBits(modules: Array<BooleanArray>, mask: Int) {
        val size = modules.size
        // ECC Level M = 00 (2 bits), followed by 3-bit mask
        val data = (0b00 shl 3) or mask
        var rem = data
        repeat(10) {
            rem = (rem shl 1) xor ((rem ushr 9) * 0x537)
        }
        val bits = ((data shl 10) or rem) xor 0x5412

        fun bit(i: Int): Boolean = ((bits ushr i) and 1) != 0

        // Copy 1: around top-left finder
        for (i in 0..5) modules[8][i] = bit(14 - i)
        modules[8][7] = bit(8)
        modules[8][8] = bit(7)
        modules[7][8] = bit(6)
        for (i in 0..5) modules[5 - i][8] = bit(5 - i)

        // Copy 2: bottom-left & top-right
        for (i in 0..6) modules[size - 1 - i][8] = bit(14 - i)
        for (i in 0..7) modules[8][size - 8 + i] = bit(7 - i)
    }

    private fun drawVersionBits(modules: Array<BooleanArray>, version: Int) {
        val size = modules.size
        var rem = version
        repeat(12) {
            rem = (rem shl 1) xor ((rem ushr 11) * 0x1F25)
        }
        val bits = (version shl 12) or rem
        for (i in 0 until 18) {
            val dark = ((bits ushr i) and 1) != 0
            val a = size - 11 + (i % 3)
            val b = i / 3
            modules[a][b] = dark
            modules[b][a] = dark
        }
    }

    private fun computePenalty(modules: Array<BooleanArray>): Int {
        val size = modules.size
        var penalty = 0
        // Adjacent modules in row/col
        for (r in 0 until size) {
            var runLen = 1
            for (c in 1 until size) {
                if (modules[r][c] == modules[r][c - 1]) {
                    runLen++
                    if (runLen == 5) penalty += 3 else if (runLen > 5) penalty += 1
                } else {
                    runLen = 1
                }
            }
        }
        for (c in 0 until size) {
            var runLen = 1
            for (r in 1 until size) {
                if (modules[r][c] == modules[r - 1][c]) {
                    runLen++
                    if (runLen == 5) penalty += 3 else if (runLen > 5) penalty += 1
                } else {
                    runLen = 1
                }
            }
        }
        // 2x2 blocks
        for (r in 0 until size - 1) {
            for (c in 0 until size - 1) {
                val color = modules[r][c]
                if (color == modules[r][c + 1] && color == modules[r + 1][c] && color == modules[r + 1][c + 1]) {
                    penalty += 3
                }
            }
        }
        return penalty
    }
}

/**
 * High-contrast, bank-scannable Pix QR Code card framed in Aura Liquid Gold.
 */
@Composable
fun PixQrCodeCard(
    payload: String,
    size: Dp = 200.dp,
    modifier: Modifier = Modifier
) {
    val matrix = remember(payload) { QrCodeGenerator.encode(payload) }
    if (matrix == null) return

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White)
            .border(2.dp, VipGoldBorderBrush, RoundedCornerShape(18.dp))
            .padding(14.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size - 28.dp)) {
            val n = matrix.size
            val cellSize = this.size.width / n.toFloat()
            for (r in 0 until n) {
                for (c in 0 until n) {
                    if (matrix[r][c]) {
                        drawRect(
                            color = Color(0xFF0E0E10),
                            topLeft = Offset(c * cellSize, r * cellSize),
                            size = Size(cellSize + 0.4f, cellSize + 0.4f)
                        )
                    }
                }
            }
        }
    }
}
