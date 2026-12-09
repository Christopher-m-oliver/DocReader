package com.christopher.docreader;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.List;

public class MarkdownTocTest {

    @Test
    public void parse_findsHeadingsWithLevelsAndOffsets() {
        String raw = "# Titulo\n\ntexto\n\n## Secao A\n\nmais texto\n\n### Detalhe";
        String rendered = "Titulo\n\ntexto\n\nSecao A\n\nmais texto\n\nDetalhe";

        List<TocEntry> toc = MarkdownToc.parse(raw, rendered);

        assertEquals(3, toc.size());
        assertEquals("Titulo", toc.get(0).title);
        assertEquals(1, toc.get(0).level);
        assertEquals(rendered.indexOf("Secao A"), toc.get(1).target);
        assertEquals(2, toc.get(1).level);
        assertEquals(3, toc.get(2).level);
    }

    @Test
    public void parse_ignoresHeadingsInsideCodeFences() {
        String raw = "# Real\n\n```\n# comentario\n```\n\n## Outro";
        String rendered = "Real\n\ncomentario\n\nOutro";

        List<TocEntry> toc = MarkdownToc.parse(raw, rendered);

        assertEquals(2, toc.size());
        assertEquals("Real", toc.get(0).title);
        assertEquals("Outro", toc.get(1).title);
    }

    @Test
    public void parse_stripsInlineMarkupAndLinks() {
        String raw = "## **Negrito** e [link](http://x.com)";
        String rendered = "Negrito e link";

        List<TocEntry> toc = MarkdownToc.parse(raw, rendered);

        assertEquals(1, toc.size());
        assertEquals("Negrito e link", toc.get(0).title);
    }

    @Test
    public void parse_skipsHeadingsMissingFromRenderedText() {
        List<TocEntry> toc = MarkdownToc.parse("# Sumiu", "outro conteudo");

        assertTrue(toc.isEmpty());
    }

    @Test
    public void parse_handlesTrailingHashes() {
        List<TocEntry> toc = MarkdownToc.parse("## Fechado ##", "Fechado");

        assertEquals(1, toc.size());
        assertEquals("Fechado", toc.get(0).title);
    }
}