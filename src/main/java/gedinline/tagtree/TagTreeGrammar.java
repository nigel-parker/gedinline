package gedinline.tagtree;

import gedinline.lexical.GedcomVersion;
import gedinline.lexical.Tag;
import gedinline.main.ValidatorBugException;
import gedinline.util.IOUtils;
import gedinline.util.StringUtils;

import java.io.IOException;
import java.io.InputStream;
import java.util.*;

public class TagTreeGrammar {

    private Map<String, List<String>> subtrees = new HashMap<>();
    private GedcomVersion gedcomVersion;

    // Every payload definition each standard tag has anywhere in the grammar, "" meaning no payload
    private final Map<Tag, Set<String>> standardPayloads = new HashMap<>();

    // GEDCOM 7 only: every structure with a g7 identifier, expanded, keyed by that identifier
    private final Map<String, TagTree> structures = new HashMap<>();

    public TagTreeGrammar(GedcomVersion gedcomVersion) {
        this.gedcomVersion = gedcomVersion;
        handleFile(gedcomVersion.getTagTree());
        indexStandardPayloads();

        if (gedcomVersion.is70()) {
            indexStructures();
        }
    }

    private void indexStructures() {
        for (String name : new ArrayList<>(subtrees.keySet())) {
            for (TagTree tagTree : getSubtree(name)) {
                indexStructures(tagTree);
            }
        }
    }

    private void indexStructures(TagTree tagTree) {
        SyntaxTreeNode node = tagTree.getSyntaxTreeNode();

        if (node.isTag()) {
            String id = node.getSyntaxElementId();

            if (id.startsWith("g7:") && !id.startsWith("g7:record-") && !structures.containsKey(id)) {
                structures.put(id, expand(tagTree, node.getOccurrence()).get(0));
            }
        }

        for (TagTree subtree : tagTree.getSubtrees()) {
            indexStructures(subtree);
        }
    }

    /**
     * The expanded grammar of the GEDCOM 7 structure with the given identifier, such as "g7:DATE", or null if there
     * is no such structure. Records are not included, since they cannot be relocated.
     */
    public TagTree getStructure(String structureId) {
        return structures.get(structureId);
    }

    private void indexStandardPayloads() {
        for (List<String> lines : subtrees.values()) {
            for (String line : lines) {
                SyntaxTreeNode node = new SyntaxTreeNode(line);

                if (node.isTag()) {
                    standardPayloads.computeIfAbsent(node.getTag(), k -> new HashSet<>()).add(node.getSyntaxElementId());
                }
            }
        }
    }

    /**
     * The payload definitions a standard tag has anywhere in the grammar, or null if the tag is not a standard tag.
     * Used for extension-defined substructures, whose payload should match at least one standard use of the tag.
     */
    public Set<String> getStandardPayloads(Tag tag) {
        Set<String> result = standardPayloads.get(tag);
        return result == null ? null : Collections.unmodifiableSet(result);
    }

    private void handleFile(String filename) {

        InputStream inputStream = getClass().getClassLoader().getResourceAsStream(filename);
        List<String> list;

        try {
            list = IOUtils.readLines(inputStream);
        } catch (IOException e) {
            throw new ValidatorBugException("Cant find grammar file", e);
        }

        String subtreeName = "";

        for (String s : list) {

            if (s.endsWith(":")) {
                subtreeName = StringUtils.substringBefore(s, ":");
            } else {
                if (!StringUtils.isBlank(s)) {
                    subtrees.computeIfAbsent(subtreeName, k -> new ArrayList<>()).add(s.trim());
                }
            }
        }
    }

    public List<TagTree> getSubtree(String subtreeName) {
        List<TagTree> result = new ArrayList<>();
        Collection<String> stringCollection = getSubtreeNames(subtreeName);
        Stack<TagTree> stack = new Stack<TagTree>();
        int currentLevel = 0;

        for (String s : stringCollection) {
            SyntaxTreeNode syntaxTreeNode = new SyntaxTreeNode(s);
            TagTree tagTree = new TagTree(syntaxTreeNode, gedcomVersion);

            if (stack.isEmpty()) {
                stack.push(tagTree);
            } else {
                int pops = currentLevel - syntaxTreeNode.getLevel() + 1;

                for (int i = 0; i < pops; i++) {
                    if (stack.size() == 1) {
                        result.add(stack.pop());
                    } else {
                        stack.pop();
                    }
                }

                if (!stack.isEmpty()) {
                    stack.peek().addSubtree(tagTree);
                }

                stack.push(tagTree);
                currentLevel = syntaxTreeNode.getLevel();
            }
        }

        while (stack.size() >= 2) {
            stack.pop();
        }

        result.add(stack.pop());
        return result;
    }

    private Collection<String> getSubtreeNames(String subtreeName) {

        String expandedName = subtreeName + gedcomVersion.getSuffix();

        if (subtrees.containsKey(expandedName)) {
            return subtrees.get(expandedName);

        } else if (subtrees.containsKey(subtreeName)) {
            return subtrees.get(subtreeName);

        } else {
            throw new ValidatorBugException("Cant find subtree " + subtreeName);
        }
    }

    public Set<String> getSubtreeNames() {
        return new TreeSet<String>(subtrees.keySet());
    }

    public TagTree expand(String tagTreeId) {
        return expandAll(getSubtree(tagTreeId)).get(0);
    }

    public List<TagTree> expandAll(List<TagTree> tagTrees) {
        List<TagTree> result = new ArrayList<>();

        for (TagTree tagTree : tagTrees) {
            result.addAll(expand(tagTree, tagTree.getSyntaxTreeNode().getOccurrence()));
        }

        return result;
    }

    public List<TagTree> expand(List<TagTree> tagTrees, Occurrence occurrence) {
        List<TagTree> result = new ArrayList<>();

        for (TagTree tagTree : tagTrees) {
            result.addAll(expand(tagTree, occurrence));
        }

        return result;
    }

    int expandLevel = 0;

    public List<TagTree> expand(TagTree tagTree, Occurrence occurrence) {
        expandLevel++;

        SyntaxTreeNode syntaxTreeNode = tagTree.getSyntaxTreeNode().with(occurrence);

        if (syntaxTreeNode.isSubtreeReference()) {
            if (expandLevel >= 10) {
                expandLevel--;

                return List.of();
            } else {
                List<TagTree> tagTrees = getSubtree(syntaxTreeNode.getSubtreeReference().getId());

                expandLevel--;
                return expand(tagTrees, syntaxTreeNode.getOccurrence());
            }
        } else {
            TagTree result = new TagTree(syntaxTreeNode, gedcomVersion);

            for (TagTree tree : expandAll(tagTree.getSubtrees())) {
                result.addSubtree(tree);
            }

            expandLevel--;
            return List.of(result);
        }
    }

    public void setGedcomVersion(GedcomVersion gedcomVersion) {
        this.gedcomVersion = gedcomVersion;
    }
}
