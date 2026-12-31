package gedinline.main

import gedinline.lexical.RecordCollector
import spock.lang.*

class StructureListenerSpec extends Specification {

    void 'submitted by follows the header reference #reference'() {

        given:

            def lines = ['0 HEAD', '1 GEDC', '2 VERS 5.5.1']
            if (reference) {
                lines << "1 SUBM $reference"
            }
            lines += ['1 CHAR UTF-8', '0 @I1@ INDI', '1 SUBM @S2@',
                      '0 @S1@ SUBM', '1 NAME First', '0 @S2@ SUBM', '1 NAME Second', '0 TRLR']
            def input = new ByteArrayInputStream(lines.join('\n').getBytes('UTF-8'))
            def listener = new StructureListener(new PrintWriter(new StringWriter()))

        when:

            new RecordCollector(input, new NullLogger(), listener).getInputRecords()

        then:

            listener.outputReport.getValue(OutputReport.SUBMITTED_BY) == expected

        where:

            reference || expected
            '@S1@'    || 'First'
            '@S2@'    || 'Second'
            '@S3@'    || 'Unknown'
            null      || 'Second'
    }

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
}
