package com.hitorro.luceneviewer;

import org.apache.lucene.analysis.standard.StandardAnalyzer;
import org.apache.lucene.document.Document;
import org.apache.lucene.document.StoredField;
import org.apache.lucene.document.StringField;
import org.apache.lucene.document.TextField;
import org.apache.lucene.index.IndexWriter;
import org.apache.lucene.index.IndexWriterConfig;
import org.apache.lucene.store.Directory;

import java.io.IOException;

/** Builds the small fixed index shared by the tests. */
final class TestIndex {

    static final String[] CONTENT = {
            "apple banana apple",       // 0
            "banana cherry",            // 1
            "cherry date",              // 2
            "apple date elderberry",    // 3
            "fig"                       // 4
    };

    private TestIndex() {
    }

    static IndexWriter openWriter(Directory dir) throws IOException {
        return new IndexWriter(dir, new IndexWriterConfig(new StandardAnalyzer()));
    }

    static void addDoc(IndexWriter w, String id, String content, int n) throws IOException {
        Document d = new Document();
        d.add(new StringField("id", id, StringField.Store.YES));
        d.add(new TextField("content", content, TextField.Store.YES));
        d.add(new StoredField("n", n));
        w.addDocument(d);
    }

    /** Adds the five documents (doc ids 0..4, ids "d0".."d4", n = 10*i) and commits. */
    static void populate(IndexWriter w) throws IOException {
        for (int i = 0; i < CONTENT.length; i++) {
            addDoc(w, "d" + i, CONTENT[i], i * 10);
        }
        w.commit();
    }
}
