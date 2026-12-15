package com.example.model

import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.Inflater
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Normalized 3D triangle mesh parsed from an Autodesk FBX file (Binary <7500 / >=7500 or ASCII).
 *
 * [vertices] contains flattened normalized coordinates `[x0, y0, z0, x1, y1, z1, ...]`
 * centered around the origin inside `[-1f..1f]`.
 * [indices] contains flattened triangle vertex indices `[a0, b0, c0, ...]`.
 */
data class FbxMeshData(
    val vertices: FloatArray,
    val indices: IntArray,
    val formatLabel: String,
    val fbxVersion: Int,
    val geometryCount: Int
) {
    val vertexCount: Int get() = vertices.size / 3
    val triangleCount: Int get() = indices.size / 3

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is FbxMeshData) return false
        return vertices.contentEquals(other.vertices) &&
            indices.contentEquals(other.indices) &&
            formatLabel == other.formatLabel &&
            fbxVersion == other.fbxVersion &&
            geometryCount == other.geometryCount
    }

    override fun hashCode(): Int {
        var result = vertices.contentHashCode()
        result = 31 * result + indices.contentHashCode()
        result = 31 * result + formatLabel.hashCode()
        result = 31 * result + fbxVersion
        result = 31 * result + geometryCount
        return result
    }
}

sealed interface FbxParseResult {
    data class Success(val mesh: FbxMeshData) : FbxParseResult
    data class Failure(val reason: String) : FbxParseResult
}

/**
 * Pure-JVM Autodesk FBX mesh parser supporting both:
 * - Binary FBX (versions < 7500 with 32-bit offsets and >= 7500 with 64-bit offsets, including zlib arrays)
 * - ASCII FBX (`Vertices:` & `PolygonVertexIndex:` blocks)
 */
object FbxModelParser {
    private val BINARY_MAGIC = "Kaydara FBX Binary  \u0000".toByteArray(Charsets.US_ASCII)
    private const val MAX_TRIANGLES_SOFT_LIMIT = 90_000

    fun parseFile(file: File): FbxParseResult {
        if (!file.exists() || !file.isFile) {
            return FbxParseResult.Failure("File does not exist")
        }
        val length = file.length()
        if (length <= 0L) {
            return FbxParseResult.Failure("Empty FBX file")
        }
        if (length > 64L * 1024L * 1024L) {
            return FbxParseResult.Failure("FBX file exceeds 64 MB mobile safety limit")
        }
        return runCatching {
            parseBytes(file.readBytes())
        }.getOrElse { err ->
            FbxParseResult.Failure(err.message ?: "Failed to read FBX file")
        }
    }

    fun parseBytes(bytes: ByteArray): FbxParseResult {
        if (bytes.size < 16) {
            return FbxParseResult.Failure("Invalid FBX header")
        }
        return if (isBinaryFbx(bytes)) {
            parseBinary(bytes)
        } else {
            parseAscii(bytes)
        }
    }

    fun isBinaryFbx(bytes: ByteArray): Boolean {
        if (bytes.size < BINARY_MAGIC.size + 6) return false
        for (i in BINARY_MAGIC.indices) {
            if (bytes[i] != BINARY_MAGIC[i]) return false
        }
        return true
    }

    private fun parseBinary(bytes: ByteArray): FbxParseResult {
        if (bytes.size < 27) {
            return FbxParseResult.Failure("Truncated binary FBX header")
        }
        val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        val version = bb.getInt(23)
        val is64Bit = version >= 7500
        var pos = 27L

        val geometries = mutableListOf<RawGeometry>()

        fun readBinaryArray(dataPos: Int, typeCode: Char): Pair<Any?, Int> {
            val arrayLen = bb.getInt(dataPos)
            val encoding = bb.getInt(dataPos + 4)
            val compressedLen = bb.getInt(dataPos + 8)
            var cursor = dataPos + 12
            val payloadBytes: ByteArray = if (encoding == 1) {
                val end = (cursor + compressedLen).coerceAtMost(bytes.size)
                val decompressed = inflateZlib(bytes, cursor, end - cursor)
                cursor = end
                decompressed
            } else {
                val elemSize = when (typeCode) {
                    'f', 'i' -> 4
                    'd', 'l' -> 8
                    'b' -> 1
                    else -> 4
                }
                val rawByteLen = arrayLen * elemSize
                val end = (cursor + rawByteLen).coerceAtMost(bytes.size)
                val slice = bytes.copyOfRange(cursor, end)
                cursor = end
                slice
            }
            val pbb = ByteBuffer.wrap(payloadBytes).order(ByteOrder.LITTLE_ENDIAN)
            val parsed: Any? = when (typeCode) {
                'd' -> {
                    val count = payloadBytes.size / 8
                    FloatArray(count) { i -> pbb.getDouble(i * 8).toFloat() }
                }
                'f' -> {
                    val count = payloadBytes.size / 4
                    FloatArray(count) { i -> pbb.getFloat(i * 4) }
                }
                'i' -> {
                    val count = payloadBytes.size / 4
                    IntArray(count) { i -> pbb.getInt(i * 4) }
                }
                'l' -> {
                    val count = payloadBytes.size / 8
                    IntArray(count) { i -> pbb.getLong(i * 8).toInt() }
                }
                else -> null
            }
            return parsed to cursor
        }

        fun skipOrReadProperty(dataPos: Int, readValues: Boolean): Pair<Any?, Int> {
            if (dataPos >= bytes.size) return null to bytes.size
            val code = bytes[dataPos].toInt().toChar()
            var p = dataPos + 1
            return when (code) {
                'Y' -> {
                    val v = if (readValues && p + 2 <= bytes.size) bb.getShort(p).toInt() else null
                    v to (p + 2)
                }
                'C' -> {
                    val v = if (readValues && p + 1 <= bytes.size) bytes[p].toInt() else null
                    v to (p + 1)
                }
                'I' -> {
                    val v = if (readValues && p + 4 <= bytes.size) bb.getInt(p) else null
                    v to (p + 4)
                }
                'F' -> {
                    val v = if (readValues && p + 4 <= bytes.size) bb.getFloat(p) else null
                    v to (p + 4)
                }
                'D' -> {
                    val v = if (readValues && p + 8 <= bytes.size) bb.getDouble(p) else null
                    v to (p + 8)
                }
                'L' -> {
                    val v = if (readValues && p + 8 <= bytes.size) bb.getLong(p) else null
                    v to (p + 8)
                }
                'S', 'R' -> {
                    if (p + 4 > bytes.size) return null to bytes.size
                    val len = bb.getInt(p).coerceAtLeast(0)
                    p += 4
                    val end = (p + len).coerceAtMost(bytes.size)
                    val v = if (readValues && code == 'S') String(bytes, p, end - p, Charsets.UTF_8) else null
                    v to end
                }
                'f', 'd', 'l', 'i', 'b' -> {
                    if (p + 12 > bytes.size) return null to bytes.size
                    if (readValues) {
                        readBinaryArray(p, code)
                    } else {
                        val arrayLen = bb.getInt(p)
                        val encoding = bb.getInt(p + 4)
                        val compressedLen = bb.getInt(p + 8)
                        val elemSize = when (code) {
                            'f', 'i' -> 4
                            'd', 'l' -> 8
                            else -> 1
                        }
                        val skipLen = if (encoding == 1) compressedLen else arrayLen * elemSize
                        null to (p + 12 + skipLen).coerceAtMost(bytes.size)
                    }
                }
                else -> null to bytes.size
            }
        }

        val sentinelSize = if (is64Bit) 25 else 13

        fun walkNodes(startOffset: Long, endLimit: Long, parentIsGeometry: Boolean, activeGeometry: RawGeometry?) {
            var cursor = startOffset
            while (cursor + sentinelSize <= endLimit && cursor + sentinelSize <= bytes.size) {
                val cInt = cursor.toInt()
                val endOffset: Long
                val numProps: Long
                val propListLen: Long
                var p = cInt
                if (is64Bit) {
                    endOffset = bb.getLong(p); p += 8
                    numProps = bb.getLong(p); p += 8
                    propListLen = bb.getLong(p); p += 8
                } else {
                    endOffset = bb.getInt(p).toLong() and 0xFFFFFFFFL; p += 4
                    numProps = bb.getInt(p).toLong() and 0xFFFFFFFFL; p += 4
                    propListLen = bb.getInt(p).toLong() and 0xFFFFFFFFL; p += 4
                }
                if (endOffset == 0L) {
                    // Null sentinel marks end of node list at this depth
                    break
                }
                val nameLen = bytes[p].toInt() and 0xFF
                p += 1
                if (p + nameLen > bytes.size) break
                val name = String(bytes, p, nameLen, Charsets.UTF_8)
                p += nameLen
                val propsStart = p
                val propsEnd = (propsStart.toLong() + propListLen).coerceAtMost(endLimit).toInt()

                val isGeometryNode = name == "Geometry"
                val wantArray = parentIsGeometry && (name == "Vertices" || name == "PolygonVertexIndex")
                if (wantArray) {
                    var propPos = propsStart
                    for (idx in 0 until numProps.toInt().coerceAtMost(16)) {
                        if (propPos >= propsEnd) break
                        val (valObj, nextPos) = skipOrReadProperty(propPos, readValues = true)
                        propPos = nextPos
                        if (name == "Vertices" && valObj is FloatArray && activeGeometry != null) {
                            activeGeometry.vertices = valObj
                        } else if (name == "PolygonVertexIndex" && valObj is IntArray && activeGeometry != null) {
                            activeGeometry.polygonIndices = valObj
                        }
                    }
                }

                val childrenStart = propsStart.toLong() + propListLen
                val currentGeom = if (isGeometryNode) RawGeometry().also { geometries.add(it) } else activeGeometry
                if (childrenStart < endOffset && endOffset <= endLimit) {
                    val shouldDescend = name == "Objects" ||
                        isGeometryNode ||
                        parentIsGeometry
                    if (shouldDescend) {
                        walkNodes(
                            startOffset = childrenStart,
                            endLimit = endOffset,
                            parentIsGeometry = isGeometryNode || parentIsGeometry,
                            activeGeometry = currentGeom
                        )
                    }
                }
                cursor = maxOf(endOffset, cursor + sentinelSize)
            }
        }

        walkNodes(startOffset = pos, endLimit = bytes.size.toLong(), parentIsGeometry = false, activeGeometry = null)
        return buildMeshFromGeometries(geometries, formatLabel = "Binary FBX", version = version)
    }

    private fun parseAscii(bytes: ByteArray): FbxParseResult {
        val text = String(bytes, Charsets.UTF_8)
        if (!text.contains("Vertices:", ignoreCase = false) &&
            !text.contains("PolygonVertexIndex:", ignoreCase = false) &&
            !text.contains("FBXHeaderExtension", ignoreCase = false)
        ) {
            return FbxParseResult.Failure("Not a valid ASCII FBX mesh")
        }

        val version = Regex("""FBXVersion:\s*(\d+)""").find(text)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 7400
        val geometries = mutableListOf<RawGeometry>()

        var searchFrom = 0
        while (searchFrom < text.length) {
            val vertTagIdx = text.indexOf("Vertices:", startIndex = searchFrom)
            if (vertTagIdx < 0) break
            val vOpen = text.indexOf('{', startIndex = vertTagIdx)
            val vClose = if (vOpen >= 0) findMatchingBrace(text, vOpen) else -1
            if (vOpen < 0 || vClose < 0) break

            val verts = parseAsciiFloats(text, vOpen + 1, vClose)
            val polySearchEnd = (vClose + 2_000_000).coerceAtMost(text.length)
            val polyIdx = text.indexOf("PolygonVertexIndex:", startIndex = vClose)
            if (polyIdx in (vClose + 1) until polySearchEnd) {
                val pOpen = text.indexOf('{', startIndex = polyIdx)
                val pClose = if (pOpen >= 0) findMatchingBrace(text, pOpen) else -1
                if (pOpen >= 0 && pClose >= 0) {
                    val polys = parseAsciiInts(text, pOpen + 1, pClose)
                    if (verts.size >= 9 && polys.size >= 3) {
                        geometries.add(RawGeometry(vertices = verts, polygonIndices = polys))
                    }
                    searchFrom = pClose + 1
                    continue
                }
            }
            searchFrom = vClose + 1
        }

        return buildMeshFromGeometries(geometries, formatLabel = "ASCII FBX", version = version)
    }

    private fun findMatchingBrace(text: String, openIdx: Int): Int {
        var depth = 0
        for (i in openIdx until text.length) {
            when (text[i]) {
                '{' -> depth++
                '}' -> {
                    depth--
                    if (depth == 0) return i
                }
            }
        }
        return -1
    }

    private fun parseAsciiFloats(text: String, start: Int, end: Int): FloatArray {
        val out = ArrayList<Float>(1024)
        val colon = text.indexOf("a:", startIndex = start)
        var i = if (colon in start until end) colon + 2 else start
        while (i < end) {
            while (i < end && (text[i] == ',' || text[i] <= ' ')) i++
            if (i >= end) break
            val numStart = i
            while (i < end && text[i] != ',' && text[i] > ' ') i++
            text.substring(numStart, i).toFloatOrNull()?.let { out.add(it) }
        }
        return out.toFloatArray()
    }

    private fun parseAsciiInts(text: String, start: Int, end: Int): IntArray {
        val out = ArrayList<Int>(1024)
        val colon = text.indexOf("a:", startIndex = start)
        var i = if (colon in start until end) colon + 2 else start
        while (i < end) {
            while (i < end && (text[i] == ',' || text[i] <= ' ')) i++
            if (i >= end) break
            val numStart = i
            while (i < end && text[i] != ',' && text[i] > ' ') i++
            text.substring(numStart, i).toIntOrNull()?.let { out.add(it) }
        }
        return out.toIntArray()
    }

    private fun buildMeshFromGeometries(
        geometries: List<RawGeometry>,
        formatLabel: String,
        version: Int
    ): FbxParseResult {
        val validGeoms = geometries.filter { g ->
            val v = g.vertices
            val p = g.polygonIndices
            v != null && p != null && v.size >= 9 && p.size >= 3
        }
        if (validGeoms.isEmpty()) {
            return FbxParseResult.Failure("FBX contains no polygon geometry")
        }

        val totalVertFloats = validGeoms.sumOf { it.vertices!!.size }
        val combinedVerts = FloatArray(totalVertFloats)
        val triList = ArrayList<Int>(totalVertFloats / 2)

        var vertBase = 0
        validGeoms.forEach { geom ->
            val verts = geom.vertices!!
            val polyIdx = geom.polygonIndices!!
            val geomVertCount = verts.size / 3
            System.arraycopy(verts, 0, combinedVerts, vertBase * 3, verts.size)

            val faceVerts = ArrayList<Int>(8)
            for (rawIdx in polyIdx) {
                if (rawIdx < 0) {
                    val finalIdx = rawIdx.inv()
                    if (finalIdx in 0 until geomVertCount) {
                        faceVerts.add(vertBase + finalIdx)
                    }
                    if (faceVerts.size >= 3) {
                        val v0 = faceVerts[0]
                        for (k in 1 until faceVerts.size - 1) {
                            triList.add(v0)
                            triList.add(faceVerts[k])
                            triList.add(faceVerts[k + 1])
                        }
                    }
                    faceVerts.clear()
                } else if (rawIdx in 0 until geomVertCount) {
                    faceVerts.add(vertBase + rawIdx)
                }
            }
            vertBase += geomVertCount
        }

        if (triList.size < 3) {
            return FbxParseResult.Failure("FBX mesh has 0 valid triangles")
        }

        // Normalize vertices into centered unit bounds [-1..1]
        var minX = Float.POSITIVE_INFINITY
        var minY = Float.POSITIVE_INFINITY
        var minZ = Float.POSITIVE_INFINITY
        var maxX = Float.NEGATIVE_INFINITY
        var maxY = Float.NEGATIVE_INFINITY
        var maxZ = Float.NEGATIVE_INFINITY
        val vCount = combinedVerts.size / 3
        for (i in 0 until vCount) {
            val x = combinedVerts[i * 3]
            val y = combinedVerts[i * 3 + 1]
            val z = combinedVerts[i * 3 + 2]
            if (!x.isFinite() || !y.isFinite() || !z.isFinite()) continue
            minX = min(minX, x); maxX = max(maxX, x)
            minY = min(minY, y); maxY = max(maxY, y)
            minZ = min(minZ, z); maxZ = max(maxZ, z)
        }
        val cx = (minX + maxX) * 0.5f
        val cy = (minY + maxY) * 0.5f
        val cz = (minZ + maxZ) * 0.5f
        val maxSpan = maxOf(abs(maxX - minX), abs(maxY - minY), abs(maxZ - minZ)).coerceAtLeast(1e-5f)
        val scale = 1.65f / maxSpan
        for (i in 0 until vCount) {
            val idx = i * 3
            val x = combinedVerts[idx]
            val y = combinedVerts[idx + 1]
            val z = combinedVerts[idx + 2]
            combinedVerts[idx] = if (x.isFinite()) (x - cx) * scale else 0f
            combinedVerts[idx + 1] = if (y.isFinite()) (y - cy) * scale else 0f
            combinedVerts[idx + 2] = if (z.isFinite()) (z - cz) * scale else 0f
        }

        // Keep software Z-buffer crisp and fast on mobile for huge high-poly scans
        val totalTris = triList.size / 3
        val finalIndices: IntArray = if (totalTris > MAX_TRIANGLES_SOFT_LIMIT) {
            val step = (totalTris + MAX_TRIANGLES_SOFT_LIMIT - 1) / MAX_TRIANGLES_SOFT_LIMIT
            val decimated = ArrayList<Int>(MAX_TRIANGLES_SOFT_LIMIT * 3)
            var t = 0
            while (t < totalTris) {
                val base = t * 3
                decimated.add(triList[base])
                decimated.add(triList[base + 1])
                decimated.add(triList[base + 2])
                t += step
            }
            decimated.toIntArray()
        } else {
            triList.toIntArray()
        }

        return FbxParseResult.Success(
            FbxMeshData(
                vertices = combinedVerts,
                indices = finalIndices,
                formatLabel = formatLabel,
                fbxVersion = version,
                geometryCount = validGeoms.size
            )
        )
    }

    private fun inflateZlib(src: ByteArray, offset: Int, length: Int): ByteArray {
        val inflater = Inflater()
        return try {
            inflater.setInput(src, offset, length)
            val out = ByteArrayOutputStream(length * 2)
            val buffer = ByteArray(16384)
            while (!inflater.finished()) {
                val count = inflater.inflate(buffer)
                if (count > 0) {
                    out.write(buffer, 0, count)
                } else if (inflater.needsInput() || inflater.needsDictionary()) {
                    break
                }
            }
            out.toByteArray()
        } finally {
            inflater.end()
        }
    }

    private class RawGeometry(
        var vertices: FloatArray? = null,
        var polygonIndices: IntArray? = null
    )
}
