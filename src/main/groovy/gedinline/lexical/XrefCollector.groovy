package gedinline.lexical

import gedinline.tagtree.*
import gedinline.value.*
import groovy.transform.*

@CompileStatic
class XrefCollector {

    Map<String, XrefStore> map = [:]

    // GEDCOM 7 pointers under extension tags: these may point to a record of any type
    private Set<Pointer> extensionPointers = [] as Set

    XrefCollector() {
        XrefType.values().each { XrefType xrefType ->
            map.put(xrefType.toString(), new XrefStore())
        }
    }

    void addLabel(Pointer label, Tag tag) {
        getXrefStore(tag).addLabel(label)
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
        def allLabels = [] as Set

        map.keySet().each { String key ->
            set.addAll(map[key].getUnsatisfiedPointers())
            allLabels.addAll(map[key].labels)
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
