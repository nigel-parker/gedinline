package gedinline.value

import spock.lang.*

import static gedinline.lexical.GedcomVersion.*

@Unroll
class FileReferenceSpec extends Specification {

    void 'test URL validation for \'#input\''() {

        expect:

            new FileReference().isValid(input, V_70) == expectedResult

        where:

            input                                                              | expectedResult

            'http://sottovoce.no'                                              | true
            'https://sottovoce.no'                                             | true
            'https://sottovoce.no?all=true'                                    | true
            'https://sottovoce.no#top'                                         | true
            'http://www.rosekamp.dk/Musik_web/D.htm#Dysthe,%20Carl%20SchøYEN,' | true
            'ftp://sottovoce.no'                                               | true
            'file://sottovoce.no'                                              | true
            'file://sottovoce.no/a'                                            | true
            'file://sottovoce.no/%2fa'                                         | true
            'file://sottovoce.no/%5c'                                          | true

            'file:data/sottovoce.pdf'                                          | true
            'sottovoce.pdf'                                                    | true
            'sotto%20voce.pdf'                                                 | true
            'sottovoce.pdf/%2fa'                                               | true
            'media/Døsthe.jpg'                                                 | true

            'http://x.dk/M/Døsthe.htm'                                         | true
            'http://x.dk/M/Døsthe.htm#top'                                     | true
            'http://x.dk/M/Døsthe.htm?q=1'                                     | true
            'http://døsthe.dk/a'                                               | true
            'http://localhost/a.jpg#top'                                       | true
            'http://nas.lan/a.jpg?x=1'                                         | true
            'HTTP://sottovoce.no/a'                                            | true
            'sottovoce..pdf'                                                   | true
            'a..b/c.jpg'                                                       | true
            'media/a\u00a0b.jpg'                                               | true

            'mailto:a@b.no'                                                    | false
            'data:text/plain,hi'                                               | false
            'a:b'                                                              | false
            'C:/a.jpg'                                                         | false
            'http:foo'                                                         | false
            'http:/foo'                                                        | false
            ''                                                                 | false
            '../a.jpg'                                                         | false
            'a/../b.jpg'                                                       | false
            'a/%2e%2e/b.jpg'                                                   | false
            'a%00b.jpg'                                                        | false
            'a%7Fb.jpg'                                                        | false
            'a\u0085b.jpg'                                                     | false
            '//host/a.jpg'                                                     | false

            'sotto voce.pdf'                                                   | false
            '/sottovoce.pdf'                                                   | false
            '\\sottovoce.pdf'                                                  | false
            'sottovoce.pdf/%5c'                                                | false
            'sottovoce.pdf#top'                                                | false
            'sottovoce.pdf?binary=true'                                        | false

    }
}
