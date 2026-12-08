package com.cristo.scanf.features.voice

import com.cristo.scanf.features.voice.domain.usecase.SpokenItemsParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SpokenItemsParserTest {

    @Test
    fun `separa por comas y la conjuncion y`() {
        assertEquals(listOf("Leche", "Pan", "Huevos"), SpokenItemsParser.parse("leche, pan y huevos"))
    }

    @Test
    fun `quita muletillas iniciales`() {
        assertEquals(listOf("Arroz", "Frijoles"), SpokenItemsParser.parse("Agrega arroz y frijoles"))
        assertEquals(listOf("Atún"), SpokenItemsParser.parse("necesito quiero atún"))
    }

    @Test
    fun `maneja coma seguida de y y duplicados`() {
        assertEquals(listOf("Pan", "Leche"), SpokenItemsParser.parse("pan, y leche, pan"))
    }

    @Test
    fun `devuelve vacio si no hay articulos`() {
        assertTrue(SpokenItemsParser.parse("   ").isEmpty())
        assertTrue(SpokenItemsParser.parse("agrega").isEmpty())
    }
}
