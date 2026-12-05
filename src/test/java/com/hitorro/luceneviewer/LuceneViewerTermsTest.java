package com.hitorro.luceneviewer;

import org.apache.lucene.index.DirectoryReader;
import org.apache.lucene.index.IndexWriter;
import org.apache.lucene.store.ByteBuffersDirectory;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class LuceneViewerTermsTest {

    @Test
    void listTermsPaginatesWithExclusiveCursor() throws Exception {
        try (ByteBuffersDirectory dir = new ByteBuffersDirectory();
             IndexWriter w = TestIndex.openWriter(dir)) {
            TestIndex.populate(w);
            try (DirectoryReader r = DirectoryReader.open(w)) {
                var first = LuceneViewer.listTerms(r, "content", null, 3);
                assertThat(first.terms()).containsExactly(
                        new LuceneTermSummary("apple", 2, 3),
                        new LuceneTermSummary("banana", 2, 2),
                        new LuceneTermSummary("cherry", 2, 2));
                assertThat(first.nextAfter()).isEqualTo("cherry");

                var second = LuceneViewer.listTerms(r, "content", first.nextAfter(), 3);
                assertThat(second.terms()).extracting(LuceneTermSummary::term)
                        .containsExactly("date", "elderberry", "fig");

                // cursor on a term that does not exist seeks to the next greater term
                var between = LuceneViewer.listTerms(r, "content", "b", 2);
                assertThat(between.terms()).extracting(LuceneTermSummary::term).containsExactly("banana", "cherry");

                // limit below 1 is clamped to 1
                assertThat(LuceneViewer.listTerms(r, "content", null, 0).terms()).hasSize(1);

                assertThat(LuceneViewer.listTerms(r, "content", "fig", 3).terms()).isEmpty();
                assertThat(LuceneViewer.listTerms(r, "content", "zzz", 3).terms()).isEmpty();
                var missing = LuceneViewer.listTerms(r, "nope", null, 3);
                assertThat(missing.terms()).isEmpty();
                assertThat(missing.nextAfter()).isNull();
            }
        }
    }
}
