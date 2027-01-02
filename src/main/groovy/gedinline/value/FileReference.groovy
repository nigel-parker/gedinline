package gedinline.value

import gedinline.lexical.*
import groovy.transform.*

import java.nio.charset.*

/**
 * A GEDCOM 7 file path: a URL with scheme ftp, http, https or file, or a relative reference to a local file.
 */
@CompileStatic
class FileReference extends Validator {

    private static final List<String> WEB_SCHEMES = ['ftp', 'http', 'https']

    FileReference() {
    }

    boolean isValid(String inputString, GedcomVersion gedcomVersion) {

        if (containsBanned(inputString)) {
            return false
        }

        URI uri

        try {
            uri = new URI(encodeNonAscii(inputString))
        } catch (URISyntaxException ignored) {
            return false
        }

        def scheme = uri.scheme?.toLowerCase()

        if (scheme == null) {
            isValidLocalFile(uri)
        } else if (scheme in WEB_SCHEMES) {
            isValidWebUrl(uri)
        } else {
            scheme == 'file'
        }
    }

    private static boolean isValidWebUrl(URI uri) {
        uri.rawAuthority
    }

    private static boolean isValidLocalFile(URI uri) {
        def rawPath = uri.rawPath

        rawPath &&
                uri.rawAuthority == null &&
                uri.rawQuery == null &&
                uri.rawFragment == null &&
                !rawPath.startsWith('/') &&
                !rawPath.split('/').any { String segment -> URLDecoder.decode(segment, 'UTF-8') == '..' } &&
                !uri.path.contains('\\') &&
                !containsBanned(uri.path)
    }

    private static boolean containsBanned(String s) {
        s.codePoints().anyMatch { int codePoint -> isBanned(codePoint) }
    }

    // Production 'banned' in the GEDCOM 7 specification

    private static boolean isBanned(int codePoint) {
        codePoint in 0x00..0x08 ||
                codePoint in 0x0B..0x0C ||
                codePoint in 0x0E..0x1F ||
                codePoint in 0x7F..0x9F ||
                codePoint in 0xD800..0xDFFF ||
                codePoint in 0xFFFE..0xFFFF
    }

    // java.net.URI is stricter about non-ASCII characters than the WHATWG URL specification, so they are escaped first

    private static String encodeNonAscii(String s) {
        def result = new StringBuilder()

        s.codePoints().forEach { int codePoint ->

            if (codePoint < 0x80) {
                result.appendCodePoint(codePoint)
            } else {
                new String(Character.toChars(codePoint)).getBytes(StandardCharsets.UTF_8).each { byte b ->
                    result.append(String.format('%%%02X', b & 0xFF))
                }
            }
        }

        result.toString()
    }
}
