package gov.nih.nci.evs.owlrdf;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.Test;
import org.semanticweb.owlapi.model.OWLAxiom;
import org.semanticweb.owlapi.model.OWLOntology;

/**
 * The milestone-1 acceptance test: an RDF/XML parse -> render -> parse cycle must
 * preserve the axiom set exactly. A clean pass is the proof that the OWL 2 <-> RDF
 * mapping is non-lossy (ARCHITECTURE_REVIEW.md finding #1).
 */
public class RoundTripTest {

    private static final String FIXTURE = "/Thesaurus-test-small.owl";

    @Test
    public void rdfXmlRoundTripPreservesAxioms() throws Exception {
        OWLOntology first;
        try (InputStream in = getClass().getResourceAsStream(FIXTURE)) {
            assertNotNull("fixture " + FIXTURE + " must be on the test classpath", in);
            first = OwlRdfIO.load(in);
        }

        byte[] rendered = OwlRdfIO.saveToBytes(first);
        OWLOntology second = OwlRdfIO.load(new ByteArrayInputStream(rendered));

        Set<OWLAxiom> a1 = first.getAxioms();
        Set<OWLAxiom> a2 = second.getAxioms();

        Set<OWLAxiom> lost = new HashSet<>(a1);
        lost.removeAll(a2);
        Set<OWLAxiom> added = new HashSet<>(a2);
        added.removeAll(a1);

        assertTrue("axioms lost on round-trip (" + lost.size() + "): " + sample(lost), lost.isEmpty());
        assertTrue("axioms introduced on round-trip (" + added.size() + "): " + sample(added), added.isEmpty());
        assertEquals(a1.size(), a2.size());
    }

    private static String sample(Set<OWLAxiom> axioms) {
        return axioms.stream().limit(10).map(Object::toString).collect(Collectors.joining("\n  "));
    }
}
