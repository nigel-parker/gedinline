package gedinline.lexical

import gedinline.main.*
import gedinline.tagtree.*
import gedinline.value.*
import groovy.transform.*

@CompileStatic
class XrefCollector {

    Map<String, XrefStore> map = [:]

    // GEDCOM 7 pointers under extension tags: these may point to a record of any type
    private Set<Pointer> extensionPointers = [] as Set

    // Cross-reference identifiers share one namespace across all record types
    private Set<Pointer> allLabels = [] as Set

    XrefCollector() {
        XrefType.values().each { XrefType xrefType ->
            map.put(xrefType.toString(), new XrefStore())
        }
    }

    void addLabel(Pointer label, Tag tag) {
        if (label in allLabels) {
            throw new GedcomException('Duplicate occurrence of label ' + label)
        }

        getXrefStore(tag).addLabel(label)
        allLabels << label
    }

    void addPointer(Pointer pointer, Tag tag) {
        if (!pointer.isValid()) {
            return
        }

        if (tag.isUserDefined()) {
            if (pointer.gedcomVersion.is70() && !pointer.isVoid()) {
                extensionPointers << pointer
            }
        } else {
            getXrefStore(tag).addPointer(pointer)
        }
    }

    Set<Pointer> getUnsatisfiedPointers() {
        def set = [] as Set

        map.keySet().each { String key ->
            set.addAll(map[key].getUnsatisfiedPointers())
        }

        set.addAll(extensionPointers.findAll { !allLabels.contains(it) })

        set
    }

    private XrefStore getXrefStore(Tag tag) {
        def key

        if (tag.isUserDefined()) {
            def tagAsString = tag.toString()

            if (!map.containsKey(tagAsString)) {
                map.put(tagAsString, new XrefStore())
            }

            key = tagAsString
        } else {
            key = tag.xrefType.toString()
        }

        map[key]
    }
}
