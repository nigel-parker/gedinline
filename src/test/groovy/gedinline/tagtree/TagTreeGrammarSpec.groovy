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
}
