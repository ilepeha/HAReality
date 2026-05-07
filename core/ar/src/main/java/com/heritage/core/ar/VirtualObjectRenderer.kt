package com.heritage.core.ar

import android.opengl.GLES20
import android.opengl.Matrix

internal class VirtualObjectRenderer {
    private var program = 0
    private var positionAttribute = 0
    private var colorUniform = 0
    private var modelViewProjectionUniform = 0

    fun createOnGlThread() {
        program = createProgram(VERTEX_SHADER, FRAGMENT_SHADER)
        positionAttribute = GLES20.glGetAttribLocation(program, "a_Position")
        colorUniform = GLES20.glGetUniformLocation(program, "u_Color")
        modelViewProjectionUniform = GLES20.glGetUniformLocation(program, "u_ModelViewProjection")
    }

    fun draw(
        viewMatrix: FloatArray,
        projectionMatrix: FloatArray,
        modelMatrix: FloatArray,
        model: RenderableModel,
        color: FloatArray,
        scale: Float
    ) {
        if (program == 0) return
        val scaledModelMatrix = FloatArray(16)
        Matrix.setIdentityM(scaledModelMatrix, 0)
        Matrix.multiplyMM(scaledModelMatrix, 0, modelMatrix, 0, scaledModelMatrix, 0)
        Matrix.scaleM(scaledModelMatrix, 0, scale, scale, scale)
        val mvpMatrix = FloatArray(16)
        val mvMatrix = FloatArray(16)
        Matrix.multiplyMM(mvMatrix, 0, viewMatrix, 0, scaledModelMatrix, 0)
        Matrix.multiplyMM(mvpMatrix, 0, projectionMatrix, 0, mvMatrix, 0)

        GLES20.glUseProgram(program)
        GLES20.glUniform4fv(colorUniform, 1, color, 0)
        GLES20.glUniformMatrix4fv(modelViewProjectionUniform, 1, false, mvpMatrix, 0)

        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glDepthMask(true)
        model.vertexBuffer.position(0)
        GLES20.glEnableVertexAttribArray(positionAttribute)
        GLES20.glVertexAttribPointer(positionAttribute, 3, GLES20.GL_FLOAT, false, 0, model.vertexBuffer)

        val indices = model.indexBuffer
        if (indices != null && model.indexCount > 0) {
            indices.position(0)
            GLES20.glDrawElements(GLES20.GL_TRIANGLES, model.indexCount, GLES20.GL_UNSIGNED_SHORT, indices)
        } else {
            GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, model.vertexCount)
        }

        GLES20.glDisableVertexAttribArray(positionAttribute)
    }

    private fun createProgram(vertexSource: String, fragmentSource: String): Int {
        val vertexShader = loadShader(GLES20.GL_VERTEX_SHADER, vertexSource)
        val fragmentShader = loadShader(GLES20.GL_FRAGMENT_SHADER, fragmentSource)
        return GLES20.glCreateProgram().also { program ->
            GLES20.glAttachShader(program, vertexShader)
            GLES20.glAttachShader(program, fragmentShader)
            GLES20.glLinkProgram(program)
        }
    }

    private fun loadShader(type: Int, source: String): Int =
        GLES20.glCreateShader(type).also { shader ->
            GLES20.glShaderSource(shader, source)
            GLES20.glCompileShader(shader)
        }

    companion object {
        private const val VERTEX_SHADER = """
            uniform mat4 u_ModelViewProjection;
            attribute vec4 a_Position;
            void main() {
                gl_Position = u_ModelViewProjection * a_Position;
            }
        """

        private const val FRAGMENT_SHADER = """
            precision mediump float;
            uniform vec4 u_Color;
            void main() {
                gl_FragColor = u_Color;
            }
        """
    }
}
