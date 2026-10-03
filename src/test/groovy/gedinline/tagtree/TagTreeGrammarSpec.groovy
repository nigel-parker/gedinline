package gedinline.tagtree

import gedinline.lexical.*
import spock.lang.*

import static gedinline.lexical.GedcomVersion.*

@Unroll
class TagTreeGrammarSpec extends Specification {

    void 'standard payloads of #tag in GEDCOM 7 are #expected'() {

        expect:

            new TagTreeGrammar(V_70).getStandardPayloads(new Tag(tag)) == (expected as Set)

        where:

            tag     | expected

            'DATE'  | ['g7:DATE', 'g7:DATE-exact', 'g7:HEAD-DATE', 'g7:NO-DATE', 'g7:DATA-EVEN-DATE']
            'SEX'   | ['g7:SEX']
            'FAMC'  | ['@<XREF:FAM>@']
            'BIRT'  | ['g7:BIRT']
            'HEAD'  | ['']
            'BOGUS' | null
    }

    void 'structures can be looked up by their GEDCOM 7 identifier'() {

        given:

            def grammar = new TagTreeGrammar(V_70)

        expect:

            grammar.getStructure('g7:DATE').subtrees*.syntaxTreeNode*.getTag()*.tag as Set == ['TIME', 'PHRASE'] as Set
            grammar.getStructure('g7:INDI-NAME').subTags*.tag.containsAll(['GIVN', 'SURN', 'NOTE', 'SNOTE'])
            grammar.getStructure('g7:NO-SUCH') == null
    }
}
