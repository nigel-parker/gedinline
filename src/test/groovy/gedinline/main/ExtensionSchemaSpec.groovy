package gedinline.main

import gedinline.lexical.*
import gedinline.tagtree.*
import spock.lang.*

import static gedinline.lexical.GedcomVersion.*

class ExtensionSchemaSpec extends Specification {

    static final GRAMMAR = new TagTreeGrammar(V_70)

    private ExtensionSchema schema(String header) {
        def gedcom = header + '0 TRLR\n'
        def records = new RecordCollector(new ByteArrayInputStream(gedcom.bytes)).inputRecords
        new ExtensionSchema(records[0], GRAMMAR)
    }

    void 'tag definitions map extension tags to URIs'() {

        given:

            def schema = schema('''0 HEAD
1 GEDC
2 VERS 7.0
1 SCHMA
2 TAG _SKYPEID http://xmlns.com/foaf/0.1/skypeID
2 TAG _DATE https://gedcom.io/terms/v7/DATE
''')

        expect:

            schema.getUri(new Tag('_SKYPEID')) == 'http://xmlns.com/foaf/0.1/skypeID'
            schema.getUri(new Tag('_OTHER')) == null
            schema.warnings.isEmpty()
    }

    void 'an extension tag with a gedcom.io structure URI is a relocated standard structure'() {

        given:

            def schema = schema('''0 HEAD
1 GEDC
2 VERS 7.0
1 SCHMA
2 TAG _DATE https://gedcom.io/terms/v7/DATE
2 TAG _SKYPEID http://xmlns.com/foaf/0.1/skypeID
2 TAG _NOPE https://gedcom.io/terms/v7/NO-SUCH-STRUCTURE
''')
            def relocated = schema.getRelocatedStructure(new Tag('_DATE'))

        expect:

            relocated.syntaxTreeNode.getTag().tag == 'DATE'
            relocated.syntaxTreeNode.syntaxElementId == 'g7:DATE'
            relocated.subTags*.tag.contains('PHRASE')

            schema.getRelocatedStructure(new Tag('_SKYPEID')) == null
            schema.getRelocatedStructure(new Tag('_NOPE')) == null
            schema.warnings.isEmpty()
    }

    void 'duplicate tag definitions and relocated records are reported'() {

        given:

            def schema = schema('''0 HEAD
1 GEDC
2 VERS 7.0
1 SCHMA
2 TAG _DATE https://gedcom.io/terms/v7/DATE
2 TAG _DATE https://gedcom.io/terms/v7/DATE-exact
2 TAG _INDI https://gedcom.io/terms/v7/record-INDI
''')

        expect:

            schema.warnings*.lineNumber == [6, 7]
            schema.warnings*.message == [
                    'Extension tag _DATE is defined more than once in SCHMA',
                    'Extension tag _INDI is defined as the standard record type g7:record-INDI, but standard records cannot be relocated',
            ]
            schema.getRelocatedStructure(new Tag('_INDI')) == null
    }

    void 'a header without a schema yields an empty schema'() {

        expect:

            schema('0 HEAD\n1 GEDC\n2 VERS 7.0\n').getUri(new Tag('_X')) == null
            ExtensionSchema.empty().getRelocatedStructure(new Tag('_X')) == null
    }
}
