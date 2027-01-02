package gedinline.main

import spock.lang.*

class StructureListenerSpec extends Specification {

    void 'lines per second does not overflow for very large files'() {

        expect:

            StructureListener.linesPerSecond(lines, millis) == expected

        where:

            lines     | millis  || expected
            16_547    | 1_858   || 8_905
            4_281_483 | 88_000  || 48_653
            3_968_971 | 90_000  || 44_099
    }

    void 'warnings per 10000 lines does not overflow for very many warnings'() {

        expect:

            StructureListener.warningsPer10kLines(warnings, lines) == expected

        where:

            warnings | lines     || expected
            5        | 16_754    || 2
            942_367  | 3_157_249 || 2_984
    }

    @Unroll
    void 'submitted by is #expected for GEDCOM #version when #scenario'() {

        expect:

            submittedBy(version, headerPointer, individualPointer) == expected

        where:

            version | headerPointer | individualPointer || expected              | scenario
            '5.5.1' | '@SUB1@'      | null              || 'Christian Bettinger' | 'the header points to the first submitter'
            '7.0'   | '@SUB1@'      | null              || 'Christian Bettinger' | 'the header points to the first submitter'
            '5.5.1' | '@SUB2@'      | null              || 'Miriam Bettinger'    | 'the header points to the second submitter'
            '7.0'   | '@SUB2@'      | null              || 'Miriam Bettinger'    | 'the header points to the second submitter'
            '5.5.1' | '@SUB9@'      | null              || 'Unknown'             | 'the header points to a missing submitter'
            '7.0'   | '@SUB9@'      | null              || 'Unknown'             | 'the header points to a missing submitter'
            '5.5.1' | '@SUB1@'      | '@SUB2@'          || 'Christian Bettinger' | 'an individual points to another submitter'
            '7.0'   | '@SUB1@'      | '@SUB2@'          || 'Christian Bettinger' | 'an individual points to another submitter'
            '7.0'   | null          | null              || 'Miriam Bettinger'    | 'the header has no submitter pointer'
    }

    private static String submittedBy(String version, String headerPointer, String individualPointer) {
        def lines = ['0 HEAD']

        if (headerPointer) {
            lines << '1 SUBM ' + headerPointer
        }

        lines += ['1 GEDC', '2 VERS ' + version,
                  '0 @SUB1@ SUBM', '1 NAME Christian Bettinger',
                  '0 @I1@ INDI']

        if (individualPointer) {
            lines << '1 SUBM ' + individualPointer
        }

        lines += ['0 @SUB2@ SUBM', '1 NAME Miriam Bettinger', '0 TRLR']

        def stringWriter = new StringWriter()
        def inputStream = new ByteArrayInputStream((lines.join('\n') + '\n').getBytes('UTF-8'))
        new GedInlineValidator(inputStream, 'submitter.ged', new PrintWriter(stringWriter)).validate()

        def matcher = stringWriter.toString() =~ /(?m)^Submitted by\s+(.*?)\s*$/
        matcher.find() ? matcher.group(1) : null
    }
}
