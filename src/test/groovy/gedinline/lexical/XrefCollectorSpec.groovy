package gedinline.lexical

import gedinline.main.*
import gedinline.value.*
import spock.lang.*

class XrefCollectorSpec extends Specification {

    void 'test for Voswinkel bug'() {

        given:

            def indiTag = new Tag('INDI')
            def witnessedTag = new Tag('_WITNESSED')
            def xrefCollector = new XrefCollector()
            def gedcomVersion = GedcomVersion.V_70

            def p1461 = new Pointer('@I1461@', gedcomVersion)
            def p1462 = new Pointer('@I1462@', gedcomVersion)
            def p592 = new Pointer('@I592@', gedcomVersion)

            xrefCollector.addLabel(p1461, indiTag)
            xrefCollector.addLabel(p1462, indiTag)
            xrefCollector.addPointer(p592, witnessedTag)
            xrefCollector.addLabel(p592, indiTag)
            xrefCollector.addPointer(p1461, indiTag)

        expect:

            xrefCollector.getUnsatisfiedPointers() == [] as Set

    }

    void test() {

        given:

            def indiTag = new Tag('INDI')
            def xrefCollector = new XrefCollector()
            def gedcomVersion = GedcomVersion.V_70

            def p11 = new Pointer('@1@', gedcomVersion)
            def p12 = new Pointer('@1@', gedcomVersion)
            def p2 = new Pointer('@2@', gedcomVersion)
            def p3 = new Pointer('@3@', gedcomVersion)
            def pVoid = new Pointer('@VOID@', gedcomVersion)
            def pInvalid = new Pointer('@#@', gedcomVersion)

        expect:

            pVoid.isVoid()
            !pInvalid.isValid()

        when:

            xrefCollector.addLabel(p11, indiTag)
            xrefCollector.addLabel(p12, indiTag)

        then:

            def e1 = thrown(GedcomException)
            e1.message == "Duplicate occurrence of label @1@"

        when:

            xrefCollector.addLabel(p2, indiTag)
            xrefCollector.addLabel(pVoid, indiTag)

        then:

            def e2 = thrown(GedcomException)
            e2.message == "Invalid label @VOID@"

        when:

            xrefCollector.addPointer(p11, indiTag)
            xrefCollector.addPointer(p12, indiTag)
            xrefCollector.addPointer(p2, indiTag)
            xrefCollector.addPointer(p3, indiTag)
            xrefCollector.addPointer(pVoid, indiTag)

        then:

            xrefCollector.getUnsatisfiedPointers() == [p3] as Set

        when:

            xrefCollector.addPointer(pInvalid, indiTag)

        then:

            xrefCollector.getUnsatisfiedPointers() == [p3] as Set
    }

    void 'GEDCOM 7 pointers under extension tags must resolve to a record of any type'() {

        given:

            def indiTag = new Tag('INDI')
            def locTag = new Tag('_LOC')
            def fooTag = new Tag('_FOO')
            def xrefCollector = new XrefCollector()
            def gedcomVersion = GedcomVersion.V_70

            def i1 = new Pointer('@I1@', gedcomVersion)
            def l1 = new Pointer('@L1@', gedcomVersion)
            def nope = new Pointer('@NOPE@', gedcomVersion)
            def pVoid = new Pointer('@VOID@', gedcomVersion)

        when:

            xrefCollector.addPointer(i1, fooTag)
            xrefCollector.addPointer(l1, fooTag)
            xrefCollector.addPointer(nope, fooTag)
            xrefCollector.addPointer(pVoid, fooTag)
            xrefCollector.addLabel(i1, indiTag)
            xrefCollector.addLabel(l1, locTag)

        then:

            xrefCollector.getUnsatisfiedPointers() == [nope] as Set
    }

    void 'pointers under user-defined tags are not checked before GEDCOM 7'() {

        given:

            def fooTag = new Tag('_FOO')
            def xrefCollector = new XrefCollector()

        when:

            xrefCollector.addPointer(new Pointer('@NOPE@', GedcomVersion.V_551), fooTag)

        then:

            xrefCollector.getUnsatisfiedPointers() == [] as Set
    }

    void 'cross-reference identifiers must be unique across record types'() {

        given:

            def xrefCollector = new XrefCollector()
            def gedcomVersion = GedcomVersion.V_70

        when:

            xrefCollector.addLabel(new Pointer('@X1@', gedcomVersion), new Tag('INDI'))
            xrefCollector.addLabel(new Pointer('@X1@', gedcomVersion), new Tag(secondTag))

        then:

            def e = thrown(GedcomException)
            e.message == 'Duplicate occurrence of label @X1@'

        where:

            secondTag << ['FAM', '_LOC']
    }
}
