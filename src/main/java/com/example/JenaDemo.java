package com.example;

import org.apache.jena.query.*;
import org.apache.jena.rdf.model.*;
import org.apache.jena.riot.*;
import org.apache.jena.riot.system.StreamRDF;
import org.apache.jena.riot.system.StreamRDFWriter;
import org.apache.jena.update.*;
import java.io.*;
import java.nio.file.*;

public class JenaDemo {

    public static void main(String[] args) throws IOException {

        String trippleTermUpdateRequest = """
                PREFIX ex: <http://example.org/>
                PREFIX foaf: <http://xmlns.com/foaf/0.1/>
                
                INSERT DATA {
                   << ex:Alice foaf:familyName "Liddell" >> ex:source ex:Bob .
                   ex:msg ex:text "שלום"@he--rtl .
                }
                """;

        String directionalLiteral = """
                PREFIX ex: <http://example.org/> 
                PREFIX rdf: <http://www.w3.org/1999/02/22-rdf-syntax-ns#> 
                
                INSERT DATA {
                    ex:msg ex:text "שלום"@he--rtl .
                }
                """;

        Dataset dataset = DatasetFactory.createTxnMem();
        Model model = dataset.getDefaultModel();
        model.setNsPrefix("ex", "http://example.org/people#");
        insertData(dataset , directionalLiteral);
        Path outDir = Path.of("output");
        Files.createDirectories(outDir);
        exportAll(model, outDir);
    }

    // ── SPARQL INSERT DATA ───────────────────────────────────────────────────
    private static void insertData(Dataset dataset, String sparql) {


        dataset.begin(ReadWrite.WRITE);
        try {
            UpdateRequest req = UpdateFactory.create(sparql);
            UpdateProcessor proc = UpdateExecutionFactory.create(req, dataset);
            proc.execute();
            dataset.commit();
        } catch (Exception e) {
            System.out.println(e.getMessage());
        } finally {
            dataset.end();
        }
    }


     //── Export in every major RDF format ────────────────────────────────────
//    private static void exportAll(Model model, Path dir) throws IOException {
//        record Export(String filename, RDFFormat format) {}
//
//        Export[] exports = {
//                new Export("output.ttl", RDFFormat.TURTLE_BLOCKS),
//                new Export("output.nt", RDFFormat.NTRIPLES),
//                new Export("output.rdf", RDFFormat.RDFXML_ABBREV),
//                new Export("output.jsonld", RDFFormat.JSONLD_PRETTY),
//                new Export("output.rj", RDFFormat.RDFJSON)
//        };
//
//        Dataset ds = DatasetFactory.wrap(model);
//
//        for (Export e : exports) {
//            Path path = dir.resolve(e.filename());
//            try (OutputStream out = new BufferedOutputStream(new FileOutputStream(path.toFile()))) {
//                RDFDataMgr.write(out, model, e.format());
//                System.out.printf("Written: %s%n", path);
//            }
//        }
//
//        record QuadExport(String filename, Lang lang) {}
//        QuadExport[] quadExports = {
//                new QuadExport("output.trig", Lang.TRIG),
//                new QuadExport("output.nq", Lang.NQUADS)
//        };
//
//        for (QuadExport e : quadExports) {
//            Path path = dir.resolve(e.filename());
//            try (OutputStream out = new BufferedOutputStream(new FileOutputStream(path.toFile()))) {
//                RDFDataMgr.write(out, ds, e.lang());
//                System.out.printf("Written: %s%n", path);
//            }
//        }
//    }

    private static void exportAll(Model model, Path dir) throws IOException {
        Dataset ds = DatasetFactory.wrap(model);

        // Turtle with explicit version
        Path ttlPath = dir.resolve("output.ttl");
        try (OutputStream out = Files.newOutputStream(ttlPath)) {
            StreamRDF writer = StreamRDFWriter.getWriterStream(out, Lang.TURTLE);
            writer.start();
            writer.version("1.2");
            model.getNsPrefixMap().forEach((p, uri) -> writer.prefix(p, uri));
            //StreamRDFOps.graphToStream(model.getGraph(), writer);
            model.getGraph().find().forEachRemaining(writer::triple);
            writer.finish();
        }

        // TriG with explicit version
        Path trigPath = dir.resolve("output.trig");
        try (OutputStream out = Files.newOutputStream(trigPath)) {
            StreamRDF writer = StreamRDFWriter.getWriterStream(out, Lang.TRIG);
            writer.start();
            writer.version("1.2");
            model.getNsPrefixMap().forEach((p, uri) -> writer.prefix(p, uri));
            //StreamRDFOps.datasetToStream(ds.asDatasetGraph(), writer);
            model.getGraph().find().forEachRemaining(writer::triple);
            writer.finish();
        }
    }
}
