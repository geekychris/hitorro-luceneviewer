package com.hitorro.luceneviewer;

import org.apache.lucene.index.DirectoryReader;
import org.apache.lucene.index.IndexWriter;
import org.apache.lucene.store.ByteBuffersDirectory;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LuceneViewerDocFieldTermsTest {

    @Test
    void docFieldTermsFallbackToStoredField() throws Exception {
        try (ByteBuffersDirectory dir = new ByteBuffersDirectory();
             IndexWriter w = TestIndex.openWriter(dir)) {
            TestIndex.populate(w);
            try (DirectoryReader r = DirectoryReader.open(w)) {
                var stored = LuceneViewer.getStoredDocument(r, 0).storedFields();

                var page = LuceneViewer.listDocFieldTerms(r, 0, "content", null, 10, stored);
                assertThat(page.source()).isEqualTo("analyzedStoredField");
                assertThat(page.terms()).containsExactly(
                        new LuceneDocFieldTermsPage.DocTerm("apple", 2),
                        new LuceneDocFieldTermsPage.DocTerm("banana", 1));
                assertThat(page.nextAfter()).isEqualTo("banana");

                // cursor is exclusive
                var after = LuceneViewer.listDocFieldTerms(r, 0, "content", "apple", 10, stored);
                assertThat(after.terms()).extracting(LuceneDocFieldTermsPage.DocTerm::term).containsExactly("banana");

                // limit
                var limited = LuceneViewer.listDocFieldTerms(r, 0, "content", null, 1, stored);
                assertThat(limited.terms()).hasSize(1);

                // no stored text for the field -> empty page with explanation
                var empty = LuceneViewer.listDocFieldTerms(r, 0, "content", null, 10, Map.of());
                assertThat(empty.terms()).isEmpty();
                assertThat(empty.message()).contains("no stored text");

                var nonString = LuceneViewer.listDocFieldTerms(r, 0, "n", null, 10, Map.of("n", List.of(5)));
                assertThat(nonString.terms()).isEmpty();
            }
        }
    }

    @Test
    void deletedAndOutOfRangeDocuments() throws Exception {
        try (ByteBuffersDirectory dir = new ByteBuffersDirectory();
             IndexWriter w = TestIndex.openWriter(dir)) {
            TestIndex.populate(w);
            try (DirectoryReader r = DirectoryReader.open(w)) {
                LuceneViewer.tryDeleteDocument(w, r, 2);
            }
            try (DirectoryReader r = DirectoryReader.open(w)) {
                var deleted = LuceneViewer.listDocFieldTerms(r, 2, "content", null, 10, Map.of());
                assertThat(deleted.terms()).isEmpty();
                assertThat(deleted.message()).isEqualTo("Document is deleted");

                assertThatThrownBy(() -> LuceneViewer.listDocFieldTerms(r, 5, "content", null, 10, Map.of()))
                        .isInstanceOf(IllegalArgumentException.class);
                assertThatThrownBy(() -> LuceneViewer.listDocFieldTerms(r, -1, "content", null, 10, Map.of()))
                        .isInstanceOf(IllegalArgumentException.class);
            }
        }
    }
}
