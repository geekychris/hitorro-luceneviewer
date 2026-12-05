package com.hitorro.luceneviewer;

import org.apache.lucene.index.DirectoryReader;
import org.apache.lucene.index.IndexWriter;
import org.apache.lucene.store.ByteBuffersDirectory;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class LuceneViewerPostingsTest {

    @Test
    void termPostingsReportFreqAndPositions() throws Exception {
        try (ByteBuffersDirectory dir = new ByteBuffersDirectory();
             IndexWriter w = TestIndex.openWriter(dir)) {
            TestIndex.populate(w);
            try (DirectoryReader r = DirectoryReader.open(w)) {
                var page = LuceneViewer.listTermPostings(r, "content", "apple", 10);
                assertThat(page.message()).isNull();
                assertThat(page.totalDocsWithTerm()).isEqualTo(2);
                assertThat(page.docs()).extracting(LuceneTermPostingsPage.DocPostings::docId).containsExactly(0, 3);

                var doc0 = page.docs().get(0);
                assertThat(doc0.freq()).isEqualTo(2);
                // "apple banana apple": positions 0 and 2
                assertThat(doc0.positions()).extracting(LuceneTermPostingsPage.PositionInfo::position)
                        .containsExactly(0, 2);

                var doc3 = page.docs().get(1);
                assertThat(doc3.freq()).isEqualTo(1);
                assertThat(doc3.positions()).extracting(LuceneTermPostingsPage.PositionInfo::position)
                        .containsExactly(0);

                // limit caps the number of documents but not the total
                var capped = LuceneViewer.listTermPostings(r, "content", "apple", 1);
                assertThat(capped.docs()).hasSize(1);
                assertThat(capped.totalDocsWithTerm()).isEqualTo(2);
            }
        }
    }

    @Test
    void missingFieldOrTermIsReportedInMessage() throws Exception {
        try (ByteBuffersDirectory dir = new ByteBuffersDirectory();
             IndexWriter w = TestIndex.openWriter(dir)) {
            TestIndex.populate(w);
            try (DirectoryReader r = DirectoryReader.open(w)) {
                var noField = LuceneViewer.listTermPostings(r, "x", "apple", 10);
                assertThat(noField.message()).isEqualTo("Field not found: x");
                assertThat(noField.docs()).isEmpty();
                assertThat(noField.totalDocsWithTerm()).isZero();

                var noTerm = LuceneViewer.listTermPostings(r, "content", "zebra", 10);
                assertThat(noTerm.message()).isEqualTo("Term not found in field: zebra");
                assertThat(noTerm.docs()).isEmpty();
            }
        }
    }
}
