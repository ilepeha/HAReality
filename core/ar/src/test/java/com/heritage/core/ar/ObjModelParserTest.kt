package com.heritage.core.ar

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ObjModelParserTest {
    @Test
    fun parsesQuadFaceAsTwoTrianglesAndNormalisesModel() {
        val model = ObjModelParser.parse(
            """
            o panel
            v -1.0 0.0 0.0
            v  1.0 0.0 0.0
            v  1.0 2.0 0.0
            v -1.0 2.0 0.0
            f 1 2 3 4
            """.trimIndent()
        )

        assertEquals(4, model.vertexCount)
        assertEquals(6, model.indexCount)
        assertTrue(model.boundsRadiusMeters in 0.2f..0.8f)
    }

    @Test
    fun supportsObjTokensWithTextureAndNormalIndices() {
        val model = ObjModelParser.parse(
            """
            v 0.0 0.0 0.0
            v 1.0 0.0 0.0
            v 0.0 1.0 0.0
            f 1/1/1 2/2/1 3/3/1
            """.trimIndent()
        )

        assertEquals(3, model.vertexCount)
        assertEquals(3, model.indexCount)
    }
}
