package gedinline.value

import spock.lang.*

import static gedinline.lexical.GedcomVersion.*

@Unroll
class ExtensionEnumValueSpec extends Specification {

    void 'extension enumeration value \'#input\' valid: #expectedResult'() {

        expect:

            new ExtensionEnumValue().isValid(input, V_70) == expectedResult

        where:

            input      | expectedResult

            '_OTHER'   | true
            '_X'       | true
            '_A1_B2'   | true

            'OTHER'    | false
            '_'        | false
            '_other'   | false
            '_A B'     | false
            ''         | false
    }

    void 'extension enumeration values are only permitted in GEDCOM 7'() {

        expect:

            !new ExtensionEnumValue().isValid('_OTHER', V_551)
    }
}
