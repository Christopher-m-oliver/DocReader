package com.christopher.docreader;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class DocumentTypeResolverTest {

    @Test
    public void resolve_knownExtensions() {
        assertEquals(DocumentTypeResolver.DocumentType.TEXT,
                DocumentTypeResolver.resolve("txt", null));
        assertEquals(DocumentTypeResolver.DocumentType.MARKDOWN,
                DocumentTypeResolver.resolve("md", null));
        assertEquals(DocumentTypeResolver.DocumentType.MARKDOWN,
                DocumentTypeResolver.resolve("markdown", null));
        assertEquals(DocumentTypeResolver.DocumentType.PDF,
                DocumentTypeResolver.resolve("pdf", null));
        assertEquals(DocumentTypeResolver.DocumentType.EPUB,
                DocumentTypeResolver.resolve("epub", null));
        assertEquals(DocumentTypeResolver.DocumentType.ODT,
                DocumentTypeResolver.resolve("odt", null));
        assertEquals(DocumentTypeResolver.DocumentType.XML,
                DocumentTypeResolver.resolve("xml", null));
    }

    @Test
    public void resolve_isCaseInsensitive() {
        assertEquals(DocumentTypeResolver.DocumentType.PDF,
                DocumentTypeResolver.resolve("PDF", null));
        assertEquals(DocumentTypeResolver.DocumentType.MARKDOWN,
                DocumentTypeResolver.resolve("Md", null));
    }

    @Test
    public void resolve_fallsBackToMimeType() {
        assertEquals(DocumentTypeResolver.DocumentType.TEXT,
                DocumentTypeResolver.resolve("", "text/plain"));
        assertEquals(DocumentTypeResolver.DocumentType.MARKDOWN,
                DocumentTypeResolver.resolve(null, "text/markdown"));
        assertEquals(DocumentTypeResolver.DocumentType.PDF,
                DocumentTypeResolver.resolve("", "application/pdf"));
        assertEquals(DocumentTypeResolver.DocumentType.EPUB,
                DocumentTypeResolver.resolve("", "application/epub+zip"));
        assertEquals(DocumentTypeResolver.DocumentType.XML,
                DocumentTypeResolver.resolve("", "text/xml"));
    }

    @Test
    public void resolve_extensionWinsOverMimeType() {
        assertEquals(DocumentTypeResolver.DocumentType.TEXT,
                DocumentTypeResolver.resolve("txt", "application/pdf"));
    }

    @Test
    public void resolve_unknownIsUnsupported() {
        assertEquals(DocumentTypeResolver.DocumentType.UNSUPPORTED,
                DocumentTypeResolver.resolve("docx", null));
        assertEquals(DocumentTypeResolver.DocumentType.UNSUPPORTED,
                DocumentTypeResolver.resolve(null, null));
        assertEquals(DocumentTypeResolver.DocumentType.UNSUPPORTED,
                DocumentTypeResolver.resolve("", "application/zip"));
    }
}