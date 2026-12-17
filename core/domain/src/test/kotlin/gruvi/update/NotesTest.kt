package gruvi.update

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class NotesTest {
    private val body =
        """
        ## O que mudou

        ### Novo

        - Nova playlist com a capa ao lado do nome
        - Paleta de busca com resultados enquanto digita

        ### Corrigido

        - Fila não quebra ao trocar por uma fila menor

        ### Linux

        - Instale com uma linha

        ## What's Changed
        * Folhas pretas by @valb-mig
        """.trimIndent()

    @Test
    fun readsNewAndFixedUnderTheHeading() {
        val n = Notes.of(body)
        assertEquals(listOf("Nova playlist com a capa ao lado do nome", "Paleta de busca com resultados enquanto digita"), n.new)
        assertEquals(listOf("Fila não quebra ao trocar por uma fila menor"), n.fixed)
    }

    @Test
    fun aParagraphEndsTheSection() {
        val n = Notes.of("## O que mudou\n\n### Corrigido\n\n- Fila não quebra\n\nBaixe o apk\n\n- Pelo PC")
        assertEquals(listOf("Fila não quebra"), n.fixed)
    }

    @Test
    fun bodyWithoutTheHeadingHasNoNotes() {
        assertTrue(Notes.of("### Linux\n\n- Instale com uma linha\n\n## What's Changed\n* PR").empty)
        assertTrue(Notes.of("").empty)
    }

    @Test
    fun mineFindsTheReleaseOfTheRunningVersion() {
        val all = listOf(Release("v0.11.1", 0, "", emptyList()), Release("desktop-v0.5.2", 0, "", emptyList()))
        assertEquals("desktop-v0.5.2", Channel.Pc.mine(all, Version(0, 5, 2))?.tag)
        assertEquals(null, Channel.Pc.mine(all, Version(0, 5, 1)))
    }
}
