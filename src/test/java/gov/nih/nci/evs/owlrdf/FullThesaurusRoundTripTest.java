package gov.nih.nci.evs.owlrdf;

import static org.junit.Assert.assertEquals;
import static org.junit.Assume.assumeTrue;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

import org.junit.Test;
import org.semanticweb.owlapi.model.OWLOntology;

/**
 * On-demand round-trip over the FULL NCI Thesaurus (~760 MB). Skipped unless a path is
 * supplied, since the file is far too large to commit as a fixture:
 *
 *   mvn test -DfullThesaurus=/Users/.../nci-protege5/data/Thesaurus-251229-25.12e.owl
 *
 * Needs a large heap (see the surefire argLine in pom.xml; override with
 * -Dowlrdf.test.argLine=-Xmx16g if needed). Compares axiom counts rather than full sets
 * to keep peak memory to roughly one ontology at a time.
 */
public class FullThesaurusRoundTripTest {

    @Test
    public void fullThesaurusRoundTripPreservesAxiomCount() throws Exception {
        String path = System.getProperty("fullThesaurus");
        assumeTrue("set -DfullThesaurus=<path> to run", path != null && !path.isEmpty());
        File source = new File(path);
        assumeTrue("fullThesaurus file not found: " + path, source.isFile());

        File rendered = File.createTempFile("thesaurus-roundtrip", ".owl");
        rendered.deleteOnExit();

        int axiomsBefore;
        // scope-limit `first` so it is collectable before the second parse
        {
            OWLOntology first;
            try (InputStream in = new BufferedInputStream(new FileInputStream(source))) {
                first = OwlRdfIO.load(in);
            }
            axiomsBefore = first.getAxiomCount();
            try (OutputStream out = new BufferedOutputStream(new FileOutputStream(rendered))) {
                OwlRdfIO.save(first, out);
            }
        }

        OWLOntology second;
        try (InputStream in = new BufferedInputStream(new FileInputStream(rendered))) {
            second = OwlRdfIO.load(in);
        }

        assertEquals(axiomsBefore, second.getAxiomCount());
    }
}
