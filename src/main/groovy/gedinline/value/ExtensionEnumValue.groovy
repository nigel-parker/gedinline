package gedinline.value

import gedinline.lexical.*
import groovy.transform.*

/**
 * An extension enumeration value, i.e. an extension tag used as the payload of a structure with an enumeration
 * payload. GEDCOM 7 permits such values in every enumeration set, whether or not the tag is documented in SCHMA.
 */
@CompileStatic
class ExtensionEnumValue extends Validator {

    private static final String EXTENSION_TAG = /_[A-Z0-9_]+/

    ExtensionEnumValue() {
    }

    boolean isValid(String s, GedcomVersion gedcomVersion) {
        gedcomVersion.is70() && s.matches(EXTENSION_TAG)
    }
}
