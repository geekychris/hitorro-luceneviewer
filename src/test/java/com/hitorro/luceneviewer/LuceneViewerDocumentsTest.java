package com.hitorro.luceneviewer;

import org.apache.lucene.index.DirectoryReader;
import org.apache.lucene.index.IndexWriter;
import org.apache.lucene.store.ByteBuffersDirectory;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LuceneViewerDocumentsTest {

    @Test
    void listDocumentsPagesAndSkipsDeleted() throws Exception {
        try (ByteBuffersDirectory dir = new ByteBuffersDirectory();
             IndexWriter w = TestIndex.openWriter(dir)) {
            TestIndex.populate(w);
            try (DirectoryReader r = DirectoryReader.open(w)) {
                LuceneViewer.tryDeleteDocument(w, r, 1);
            }
            try (DirectoryReader r = DirectoryReader.open(w)) {
                assertThat(ids(LuceneViewer.listDocuments(r, 0, 10, false, false))).containsExactly(0, 2, 3, 4);
                assertThat(ids(LuceneViewer.listDocuments(r, 0, 10, false, true))).containsExactly(0, 1, 2, 3, 4);
                // window: start/limit apply to doc ids, deleted ones are skipped within it
                assertThat(ids(LuceneViewer.listDocuments(r, 1, 3, false, false))).containsExactly(2, 3);
                assertThat(ids(LuceneViewer.listDocuments(r, 4, 10, false, false))).containsExactly(4);
                assertThat(LuceneViewer.listDocuments(r, 5, 10, false, false)).isEmpty();
                assertThat(LuceneViewer.listDocuments(r, 0, 0, false, false)).isEmpty();
                // negative start is clamped to 0
                assertThat(ids(LuceneViewer.listDocuments(r, -5, 2, false, true))).containsExactly(0, 1);

                var withDeleted = LuceneViewer.listDocuments(r, 0, 3, true, true);
                assertThat(withDeleted.get(1).deleted()).isTrue();
                assertThat(withDeleted.get(1).storedFields()).isEmpty();
                assertThat(withDeleted.get(0).storedFields().get("id")).containsExactly("d0");

                // stored fields are omitted when not requested
                assertThat(LuceneViewer.listDocuments(r, 0, 1, false, false).get(0).storedFields()).isEmpty();
            }
        }
    }

    @Test
    void getStoredDocumentReturnsFieldsAndRejectsBadIds() throws Exception {
        try (ByteBuffersDirectory dir = new ByteBuffersDirectory();
             IndexWriter w = TestIndex.openWriter(dir)) {
            TestIndex.populate(w);
            try (DirectoryReader r = DirectoryReader.open(w)) {
                var doc = LuceneViewer.getStoredDocument(r, 3);
                assertThat(doc.docId()).isEqualTo(3);
                assertThat(doc.deleted()).isFalse();
                assertThat(doc.storedFields().get("id")).containsExactly("d3");
                assertThat(doc.storedFields().get("content")).containsExactly("apple date elderberry");
                // numeric stored fields come back as Numbers, not strings
                assertThat(doc.storedFields().get("n")).hasSize(1);
                assertThat(doc.storedFields().get("n").get(0)).isInstanceOf(Number.class);
                assertThat(((Number) doc.storedFields().get("n").get(0)).intValue()).isEqualTo(30);

                assertThatThrownBy(() -> LuceneViewer.getStoredDocument(r, 5))
                        .isInstanceOf(IllegalArgumentException.class);
                assertThatThrownBy(() -> LuceneViewer.getStoredDocument(r, -1))
                        .isInstanceOf(IllegalArgumentException.class);
            }
        }
    }

    private static List<Integer> ids(List<LuceneStoredDocument> docs) {
        return docs.stream().map(LuceneStoredDocument::docId).toList();
    }
}
