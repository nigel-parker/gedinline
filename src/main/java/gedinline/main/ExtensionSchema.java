package gedinline.main;

import gedinline.lexical.InputLine;
import gedinline.lexical.InputRecord;
import gedinline.lexical.Tag;
import gedinline.main.RecordResult.Warning;
import gedinline.tagtree.TagTree;
import gedinline.tagtree.TagTreeGrammar;
import gedinline.util.StringUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The GEDCOM 7 extension schema of one document: the TAG definitions found under SCHMA in the header. An extension
 * tag whose URI names a standard structure is a relocated standard structure and is validated with that structure's
 * grammar. The schema is built once, before any record is validated, and is read-only after that.
 */
public class ExtensionSchema {

    public static final String G7_PREFIX = "https://gedcom.io/terms/v7/";

    private static final String SCHMA = "SCHMA";
    private static final String TAG = "TAG";
    private static final String RECORD_PREFIX = "record-";

    private final Map<String, String> uris = new HashMap<>();
    private final Map<String, TagTree> relocatedStructures = new HashMap<>();
    private final List<Warning> warnings = new ArrayList<>();

    private ExtensionSchema() {
    }

    public static ExtensionSchema empty() {
        return new ExtensionSchema();
    }

    public ExtensionSchema(InputRecord header, TagTreeGrammar tagTreeGrammar) {
        for (InputRecord schema : header.getInputRecords()) {
            if (schema.getInputLine().getTag().toString().equals(SCHMA)) {
                for (InputRecord definition : schema.getInputRecords()) {
                    if (definition.getInputLine().getTag().toString().equals(TAG)) {
                        define(definition.getInputLine(), tagTreeGrammar);
                    }
                }
            }
        }
    }

    private void define(InputLine inputLine, TagTreeGrammar tagTreeGrammar) {
        String value = inputLine.getValue();
        String tag = StringUtils.substringBefore(value, " ");
        String uri = StringUtils.substringAfter(value, " ");

        if (!tag.startsWith("_") || uri.isEmpty()) {
            return; // malformed definitions are reported by the grammar
        }

        if (uris.containsKey(tag)) {
            warnings.add(new Warning(inputLine.getLineNumber(), "Extension tag " + tag + " is defined more than once in SCHMA"));
            return;
        }

        uris.put(tag, uri);

        if (uri.startsWith(G7_PREFIX)) {
            String structureId = "g7:" + uri.substring(G7_PREFIX.length());

            if (structureId.startsWith("g7:" + RECORD_PREFIX)) {
                warnings.add(new Warning(inputLine.getLineNumber(), "Extension tag " + tag + " is defined as the standard record type "
                        + structureId + ", but standard records cannot be relocated"));
            } else {
                TagTree tagTree = tagTreeGrammar.getStructure(structureId);

                if (tagTree != null) {
                    relocatedStructures.put(tag, tagTree);
                }
            }
        }
    }

    /**
     * @return the URI the schema gives this extension tag, or null if the tag is undocumented
     */
    public String getUri(Tag tag) {
        return uris.get(tag.toString());
    }

    /**
     * @return the grammar of the standard structure this extension tag is defined to be, or null if it is not a
     * relocated standard structure
     */
    public TagTree getRelocatedStructure(Tag tag) {
        return relocatedStructures.get(tag.toString());
    }

    /**
     * @return warnings about the schema itself, with the line numbers of the offending TAG definitions
     */
    public List<Warning> getWarnings() {
        return Collections.unmodifiableList(warnings);
    }
}
