package com.hitorro.luceneviewer;

import org.apache.lucene.index.DirectoryReader;
import org.apache.lucene.index.IndexWriter;
import org.apache.lucene.store.Directory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class LuceneViewerFsTest {

    @TempDir
    Path tmp;

    @Test
    void openDirectoryReadsOnDiskIndex() throws Exception {
        Path indexPath = tmp.resolve("index");
        try (Directory dir = LuceneViewer.openDirectory(indexPath);
             IndexWriter w = TestIndex.openWriter(dir)) {
            TestIndex.populate(w);
        }

        try (Directory dir = LuceneViewer.openDirectory(indexPath);
             DirectoryReader r = LuceneViewer.openReader(dir)) {
            assertThat(LuceneViewer.stats(r)).isEqualTo(new LuceneIndexStats(5, 5, false));
            assertThat(LuceneViewer.getStoredDocument(r, 4).storedFields().get("content")).containsExactly("fig");
        }
    }

    @Test
    void forceMergeLeavesOneSegment() throws Exception {
        Path indexPath = tmp.resolve("merge");
        try (Directory dir = LuceneViewer.openDirectory(indexPath);
             IndexWriter w = TestIndex.openWriter(dir)) {
            for (int i = 0; i < 3; i++) {
                TestIndex.addDoc(w, "s" + i, "segment " + i, i);
                w.commit();
            }
            try (DirectoryReader r = DirectoryReader.open(dir)) {
                assertThat(r.leaves()).hasSize(3);
            }

            LuceneViewer.forceMerge(w, 0); // values below 1 are clamped to 1
            w.commit();

            try (DirectoryReader r = DirectoryReader.open(dir)) {
                assertThat(r.leaves()).hasSize(1);
                assertThat(LuceneViewer.stats(r).numDocs()).isEqualTo(3);
            }
        }
    }
}
