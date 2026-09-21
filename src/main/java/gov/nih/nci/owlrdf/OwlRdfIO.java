package gov.nih.nci.owlrdf;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.concurrent.locks.ReentrantReadWriteLock;

import org.semanticweb.owlapi.formats.RDFXMLDocumentFormat;
import org.semanticweb.owlapi.io.StreamDocumentSource;
import org.semanticweb.owlapi.model.OWLOntology;
import org.semanticweb.owlapi.model.OWLOntologyCreationException;
import org.semanticweb.owlapi.model.OWLOntologyLoaderConfiguration;
import org.semanticweb.owlapi.model.OWLOntologyManager;
import org.semanticweb.owlapi.model.OWLOntologyStorageException;
import org.semanticweb.owlapi.rdf.rdfxml.parser.RDFXMLParserFactory;
import org.semanticweb.owlapi.rdf.rdfxml.renderer.RDFXMLStorerFactory;

import uk.ac.manchester.cs.owl.owlapi.OWLDataFactoryImpl;
import uk.ac.manchester.cs.owl.owlapi.OWLOntologyFactoryImpl;
import uk.ac.manchester.cs.owl.owlapi.OWLOntologyImpl;
import uk.ac.manchester.cs.owl.owlapi.OWLOntologyManagerImpl;

/**
 * The single public contract of the OWL-RDF I/O layer: RDF/XML in, RDF/XML out.
 * Everything else in owlapi stays behind this seam and is on the delete list.
 */
public final class OwlRdfIO {

    private OwlRdfIO() {
    }

    /** Parse an RDF/XML OWL document into an in-memory ontology. */
    public static OWLOntology load(InputStream in) throws OWLOntologyCreationException {
        OWLOntologyManager manager = newManager();
        // Our molecules deliberately declare NCI predicates as annotation properties. owlapi's default
        // "repair illegal punnings" pass then rebuilds every axiom referencing such a property
        // (O(entities x referencing axioms)) and logs a domain-transform warning for each -- thousands
        // per schema/class-molecule load, dominating the parse. We render exactly the axioms we want,
        // so load them as-is.
        OWLOntologyLoaderConfiguration config =
            manager.getOntologyLoaderConfiguration().setRepairIllegalPunnings(false);
        return manager.loadOntologyFromOntologyDocument(new StreamDocumentSource(in), config);
    }

    /**
     * Minimal RDF/XML-only manager wired by hand from api + impl + parsers, so this
     * project needs neither apibinding nor its rio/oboformat/tools transitive footprint.
     * Package-private so tests can also use it to create empty ontologies.
     */
    static OWLOntologyManager newManager() {
        OWLOntologyManager manager =
            new OWLOntologyManagerImpl(new OWLDataFactoryImpl(), new ReentrantReadWriteLock());
        manager.getOntologyFactories().set(new OWLOntologyFactoryImpl(
            (om, id) -> new OWLOntologyImpl(om, id)));
        manager.getOntologyParsers().set(new RDFXMLParserFactory());
        manager.getOntologyStorers().set(new RDFXMLStorerFactory());
        return manager;
    }

    /** Render an ontology as RDF/XML to the given stream. */
    public static void save(OWLOntology ontology, OutputStream out) throws OWLOntologyStorageException {
        ontology.getOWLOntologyManager().saveOntology(ontology, new RDFXMLDocumentFormat(), out);
    }

    /** Render an ontology as RDF/XML bytes. */
    public static byte[] saveToBytes(OWLOntology ontology) throws OWLOntologyStorageException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        save(ontology, out);
        return out.toByteArray();
    }
}
