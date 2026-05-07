package com.heritage.core.ar

import kotlin.math.max

internal object ObjModelParser {
    fun parse(text: String): RenderableModel {
        val positions = mutableListOf<FloatArray>()
        val indices = mutableListOf<Int>()

        text.lineSequence()
            .map { it.substringBefore("#").trim() }
            .filter { it.isNotBlank() }
            .forEach { line ->
                val parts = line.split(Regex("\\s+"))
                when (parts.firstOrNull()) {
                    "v" -> if (parts.size >= 4) {
                        positions += floatArrayOf(
                            parts[1].toFloat(),
                            parts[2].toFloat(),
                            parts[3].toFloat()
                        )
                    }
                    "f" -> {
                        val refs = parts.drop(1)
                            .mapNotNull { token -> token.vertexIndexOrNull(positions.size) }
                        if (refs.size >= 3) {
                            for (index in 1 until refs.lastIndex) {
                                indices += refs[0]
                                indices += refs[index]
                                indices += refs[index + 1]
                            }
                        }
                    }
                }
            }

        require(positions.size >= 3 && indices.size >= 3) { "OBJ file does not contain renderable faces." }
        require(positions.size <= 65_535) { "OBJ file is too large for the lightweight AR renderer." }
        val vertices = FloatArray(positions.size * 3)
        positions.forEachIndexed { index, position ->
            val offset = index * 3
            vertices[offset] = position[0]
            vertices[offset + 1] = position[1]
            vertices[offset + 2] = position[2]
        }
        return RenderableModel.from(
            vertices = normalizeToAnchor(vertices),
            indices = indices.map { it.toShort() }.toShortArray()
        )
    }

    private fun String.vertexIndexOrNull(positionCount: Int): Int? {
        val raw = substringBefore("/").toIntOrNull() ?: return null
        val index = if (raw < 0) positionCount + raw else raw - 1
        return index.takeIf { it in 0 until positionCount }
    }

    private fun normalizeToAnchor(vertices: FloatArray): FloatArray {
        var minX = Float.POSITIVE_INFINITY
        var minY = Float.POSITIVE_INFINITY
        var minZ = Float.POSITIVE_INFINITY
        var maxX = Float.NEGATIVE_INFINITY
        var maxY = Float.NEGATIVE_INFINITY
        var maxZ = Float.NEGATIVE_INFINITY
        var index = 0
        while (index < vertices.size) {
            val x = vertices[index]
            val y = vertices[index + 1]
            val z = vertices[index + 2]
            minX = minOf(minX, x)
            minY = minOf(minY, y)
            minZ = minOf(minZ, z)
            maxX = maxOf(maxX, x)
            maxY = maxOf(maxY, y)
            maxZ = maxOf(maxZ, z)
            index += 3
        }

        val width = maxX - minX
        val height = maxY - minY
        val depth = maxZ - minZ
        val maxDimension = max(width, max(height, depth)).takeIf { it > 0f } ?: 1f
        val scale = if (maxDimension > 0.75f || maxDimension < 0.1f) 0.55f / maxDimension else 1f
        val centreX = (minX + maxX) / 2f
        val centreZ = (minZ + maxZ) / 2f

        val normalized = vertices.copyOf()
        index = 0
        while (index < normalized.size) {
            normalized[index] = (normalized[index] - centreX) * scale
            normalized[index + 1] = (normalized[index + 1] - minY) * scale
            normalized[index + 2] = (normalized[index + 2] - centreZ) * scale
            index += 3
        }
        return normalized
    }
}
