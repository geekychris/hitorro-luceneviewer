package com.hitorro.luceneviewer;

import org.apache.lucene.index.DirectoryReader;
import org.apache.lucene.index.IndexWriter;
import org.apache.lucene.queryparser.classic.ParseException;
import org.apache.lucene.search.IndexSearcher;
import org.apache.lucene.store.ByteBuffersDirectory;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LuceneViewerSearchTest {

    @Test
    void searchReturnsMatchesAndPages() throws Exception {
        try (ByteBuffersDirectory dir = new ByteBuffersDirectory();
             IndexWriter w = TestIndex.openWriter(dir)) {
            TestIndex.populate(w);
            try (DirectoryReader r = DirectoryReader.open(w)) {
                IndexSearcher s = new IndexSearcher(r);

                // blank default field falls back to "content"
                var page = LuceneViewer.search(s, "apple", " ", 10, null, true);
                assertThat(page.defaultField()).isEqualTo("content");
                assertThat(page.totalHits()).isEqualTo(2);
                assertThat(page.hits()).extracting(LuceneSearchHit::docId).containsExactlyInAnyOrder(0, 3);
                assertThat(page.hits()).allSatisfy(h ->
                        assertThat(h.storedFields().get("content").get(0).toString()).contains("apple"));

                var noStored = LuceneViewer.search(s, "apple", null, 10, null, false);
                assertThat(noStored.hits()).allSatisfy(h -> assertThat(h.storedFields()).isEmpty());

                // explicit field
                var byId = LuceneViewer.search(s, "d4", "id", 10, null, false);
                assertThat(byId.hits()).extracting(LuceneSearchHit::docId).containsExactly(4);

                // no matches: no hits and no next token
                var none = LuceneViewer.search(s, "zebra", null, 10, null, false);
                assertThat(none.totalHits()).isZero();
                assertThat(none.hits()).isEmpty();
                assertThat(none.nextPageToken()).isNull();
            }
        }
    }

    @Test
    void pageTokenContinuesWithoutOverlap() throws Exception {
        try (ByteBuffersDirectory dir = new ByteBuffersDirectory();
             IndexWriter w = TestIndex.openWriter(dir)) {
            TestIndex.populate(w);
            try (DirectoryReader r = DirectoryReader.open(w)) {
                IndexSearcher s = new IndexSearcher(r);
                // cherry: docs 1,2; date: docs 2,3 -> three distinct matches
                var p1 = LuceneViewer.search(s, "cherry OR date", null, 2, null, false);
                assertThat(p1.totalHits()).isEqualTo(3);
                assertThat(p1.hits()).hasSize(2);
                assertThat(p1.nextPageToken()).isNotBlank();

                var p2 = LuceneViewer.search(s, "cherry OR date", null, 2, p1.nextPageToken(), false);
                assertThat(p2.hits()).hasSize(1);

                List<Integer> all = new ArrayList<>();
                p1.hits().forEach(h -> all.add(h.docId()));
                p2.hits().forEach(h -> all.add(h.docId()));
                assertThat(all).containsExactlyInAnyOrder(1, 2, 3);

                var p3 = LuceneViewer.search(s, "cherry OR date", null, 2, p2.nextPageToken(), false);
                assertThat(p3.hits()).isEmpty();
            }
        }
    }

    @Test
    void invalidQueryThrows() throws Exception {
        try (ByteBuffersDirectory dir = new ByteBuffersDirectory();
             IndexWriter w = TestIndex.openWriter(dir)) {
            TestIndex.populate(w);
            try (DirectoryReader r = DirectoryReader.open(w)) {
                IndexSearcher s = new IndexSearcher(r);
                assertThatThrownBy(() -> LuceneViewer.search(s, "content:(", null, 10, null, false))
                        .isInstanceOf(ParseException.class);
            }
        }
    }
}
