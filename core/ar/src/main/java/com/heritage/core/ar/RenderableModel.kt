package com.heritage.core.ar

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.ShortBuffer
import kotlin.math.max
import kotlin.math.sqrt

internal data class RenderableModel(
    val vertexBuffer: FloatBuffer,
    val indexBuffer: ShortBuffer?,
    val vertexCount: Int,
    val indexCount: Int,
    val boundsRadiusMeters: Float
) {
    companion object {
        fun from(vertices: FloatArray, indices: ShortArray? = null): RenderableModel {
            require(vertices.size >= 9 && vertices.size % 3 == 0) { "Model requires at least one triangle." }
            val radius = calculateRadius(vertices)
            return RenderableModel(
                vertexBuffer = renderFloatBufferOf(*vertices),
                indexBuffer = indices?.let { renderShortBufferOf(*it) },
                vertexCount = vertices.size / 3,
                indexCount = indices?.size ?: 0,
                boundsRadiusMeters = radius
            )
        }

        fun defaultMarker(): RenderableModel = from(
            vertices = floatArrayOf(
                -0.05f, 0.00f,  0.05f,
                 0.05f, 0.00f,  0.05f,
                 0.05f, 0.10f,  0.05f,
                -0.05f, 0.10f,  0.05f,
                -0.05f, 0.00f, -0.05f,
                 0.05f, 0.00f, -0.05f,
                 0.05f, 0.10f, -0.05f,
                -0.05f, 0.10f, -0.05f
            ),
            indices = shortArrayOf(
                0, 1, 2, 0, 2, 3,
                1, 5, 6, 1, 6, 2,
                5, 4, 7, 5, 7, 6,
                4, 0, 3, 4, 3, 7,
                3, 2, 6, 3, 6, 7,
                4, 5, 1, 4, 1, 0
            )
        )

        private fun calculateRadius(vertices: FloatArray): Float {
            var radius = 0f
            var index = 0
            while (index < vertices.size) {
                val x = vertices[index]
                val y = vertices[index + 1]
                val z = vertices[index + 2]
                radius = max(radius, sqrt(x * x + y * y + z * z))
                index += 3
            }
            return radius
        }
    }
}

internal fun renderFloatBufferOf(vararg values: Float): FloatBuffer =
    ByteBuffer.allocateDirect(values.size * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
        .apply {
            put(values)
            position(0)
        }

internal fun renderShortBufferOf(vararg values: Short): ShortBuffer =
    ByteBuffer.allocateDirect(values.size * 2)
        .order(ByteOrder.nativeOrder())
        .asShortBuffer()
        .apply {
            put(values)
            position(0)
        }
