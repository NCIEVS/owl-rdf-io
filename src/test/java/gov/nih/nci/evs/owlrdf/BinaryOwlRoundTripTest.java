package gov.nih.nci.evs.owlrdf;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.InputStream;

import org.junit.Test;
import org.semanticweb.binaryowl.BinaryOWLOntologyDocumentSerializer;
import org.semanticweb.binaryowl.owlapi.BinaryOWLOntologyBuildingHandler;
import org.semanticweb.binaryowl.owlapi.OWLOntologyWrapper;
import org.semanticweb.owlapi.model.OWLOntology;
import org.semanticweb.owlapi.model.OWLOntologyManager;

/**
 * Exercises the other serialization the migration keeps: RDF/XML in, binaryowl out and
 * back. The in-memory model produced by {@link OwlRdfIO} must survive a binaryowl
 * write/read cycle with its axiom set intact, since binaryowl is the history-snapshot
 * format on the server side.
 */
public class BinaryOwlRoundTripTest {

    @Test
    public void binaryOwlRoundTripPreservesAxioms() throws Exception {
        OWLOntology source;
        try (InputStream in = getClass().getResourceAsStream("/Thesaurus-test-small.owl")) {
            assertNotNull("fixture must be on the test classpath", in);
            source = OwlRdfIO.load(in);
        }

        BinaryOWLOntologyDocumentSerializer serializer = new BinaryOWLOntologyDocumentSerializer();
        ByteArrayOutputStream binary = new ByteArrayOutputStream();
        serializer.write(new OWLOntologyWrapper(source), new DataOutputStream(binary));

        OWLOntologyManager manager = OwlRdfIO.newManager();
        OWLOntology target = manager.createOntology();
        serializer.read(new ByteArrayInputStream(binary.toByteArray()),
                new BinaryOWLOntologyBuildingHandler(target), manager.getOWLDataFactory());

        assertEquals(source.getAxioms(), target.getAxioms());
    }
}
