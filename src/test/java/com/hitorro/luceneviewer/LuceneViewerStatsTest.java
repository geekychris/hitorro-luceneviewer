package com.hitorro.luceneviewer;

import org.apache.lucene.index.DirectoryReader;
import org.apache.lucene.index.IndexWriter;
import org.apache.lucene.store.ByteBuffersDirectory;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class LuceneViewerStatsTest {

    @Test
    void statsReflectDeletions() throws Exception {
        try (ByteBuffersDirectory dir = new ByteBuffersDirectory();
             IndexWriter w = TestIndex.openWriter(dir)) {
            TestIndex.populate(w);

            try (DirectoryReader r = DirectoryReader.open(w)) {
                assertThat(LuceneViewer.stats(r)).isEqualTo(new LuceneIndexStats(5, 5, false));

                long seq = LuceneViewer.tryDeleteDocument(w, r, 2);
                assertThat(LuceneViewer.wasDeleted(seq)).isTrue();
            }

            try (DirectoryReader r = DirectoryReader.open(w)) {
                assertThat(LuceneViewer.stats(r)).isEqualTo(new LuceneIndexStats(5, 4, true));
            }
        }
        assertThat(LuceneViewer.wasDeleted(-1)).isFalse();
        assertThat(LuceneViewer.wasDeleted(5)).isTrue();
    }

    @Test
    void listFieldsReportsIndexedFieldsSorted() throws Exception {
        try (ByteBuffersDirectory dir = new ByteBuffersDirectory();
             IndexWriter w = TestIndex.openWriter(dir)) {
            TestIndex.populate(w);
            try (DirectoryReader r = DirectoryReader.open(w)) {
                var fields = LuceneViewer.listFields(r);
                assertThat(fields).extracting(LuceneFieldSummary::name).containsExactly("content", "id", "n");
                var content = fields.get(0);
                assertThat(content.indexOptions()).isEqualTo("DOCS_AND_FREQS_AND_POSITIONS");
                assertThat(content.hasNorms()).isTrue();
                assertThat(fields.get(1).indexOptions()).isEqualTo("DOCS");
                assertThat(fields.get(2).indexOptions()).isEqualTo("NONE");
            }
        }
    }
}
