package gedinline.main;

import gedinline.lexical.GedcomVersion;
import gedinline.lexical.InputLine;
import gedinline.lexical.InputRecord;
import gedinline.lexical.Tag;

import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import static gedinline.main.OutputReport.*;

public class StructureListener {

    private long millis;
    private OutputReport outputReport;
    private final Set<String> userDefinedTags = new TreeSet<>();

    // The submitter record the header points to, or null if the header names no submitter
    private String headerSubmitter;

    public StructureListener(PrintWriter printWriter) {
        millis = System.currentTimeMillis();
        outputReport = new OutputReport(printWriter);
        outputReport.reportValue(SUBMITTED_BY, "Unknown");
    }

    public void closeNormal() {
        long time = System.currentTimeMillis() - millis;
        long seconds = time / 1000;
        long teller = outputReport.getCounter(RECORD);
        int lines = outputReport.getCounter(LINE);
        int warnings = outputReport.getCounter(WARNING);
        String pluralEnding = seconds == 1 ? "" : "s";
        outputReport.reportValue(ANALYSIS_TIME, "" + seconds + " second" + pluralEnding + " to analyse the file (excluding upload time)");
        outputReport.reportValue(SPEED, (teller * 1000 / time) + " records per second");
        outputReport.reportValue(WARNINGS_PER_10000_LINES, warningsPer10kLines(warnings, lines) + "");
        outputReport.reportValue(LINES_PER_SECOND, linesPerSecond(lines, time) + "");
        outputReport.printReport();
    }

    static long linesPerSecond(int lines, long millis) {
        return (long) lines * 1000 / millis;
    }

    static long warningsPer10kLines(int warnings, int lines) {
        return (long) warnings * 10000 / lines;
    }

    public void closeError(String s) {
        outputReport.outputError(s);
    }

    public AnalysisStatistics getAnalysisStatistics() {
        return outputReport.getAnalysisStatistics();
    }

    public int getNumberOfWarnings() {
        return outputReport.getCounter(WARNING);
    }

    /**
     * GEDCOM 7: lists the extension tags used in the file which the schema in the header does not document. The
     * specification recommends against undocumented extension tags, so this is reported but is not a warning. Nothing
     * is reported for a file which uses no extension tags at all.
     */
    public void reportUndocumentedExtensionTags(ExtensionSchema extensionSchema) {
        if (userDefinedTags.isEmpty()) {
            return;
        }

        List<String> undocumented = new ArrayList<>();

        for (String tag : userDefinedTags) {
            if (extensionSchema.getUri(Tag.getInstance(tag, GedcomVersion.V_70)) == null) {
                undocumented.add(tag);
            }
        }

        outputReport.reportValue(UNDOCUMENTED_EXTENSION_TAGS, undocumented.isEmpty() ? "None" : String.join(", ", undocumented));
    }

    public void handleGedcomVersion(GedcomVersion gedcomVersion) {
        outputReport.reportValue(GEDCOM_VERSION_ASSUMED, gedcomVersion.toString());
    }

    public void handleInputLine(InputLine inputLine) {
        handleInputLine(null, inputLine, null);
    }

    public void handleInputLine(InputRecord parentRecord, InputLine inputLine, WarningSink warningSink) {
        Tag parentTag = parentRecord == null ? null : parentRecord.getInputLine().getTag();
        Tag tag = inputLine.getTag();
        String value = inputLine.getValue();
        int level = inputLine.getLevel().getLevel();

        outputReport.incrementCounter(LINE);

        if (level == 0) {
            outputReport.incrementCounter(RECORD);
        }

        if (tag.equals(Tag.INDI)) {
            outputReport.incrementCounter(INDIVIDUAL);
        } else if (tag.equals(Tag.FAM)) {
            outputReport.incrementCounter(FAMILY);
        } else if (tag.isUserDefined()) {
            outputReport.incrementCounter(USER_DEFINED);
            userDefinedTags.add(tag.toString());
        } else if (tag.equals(Tag.SEX)) {
            if (value.equals("M")) {
                outputReport.incrementCounter(MALE);
            } else if (value.equals("F")) {
                outputReport.incrementCounter(FEMALE);
            }
        } else if (tag.equals(Tag.MARR)) {
            outputReport.incrementCounter(MARRIAGE);
        } else if (tag.equals(Tag.PLAC)) {
            outputReport.incrementCounter(PLACE);
        } else if (tag.equals(Tag.SOUR) && level == 0) {
            outputReport.incrementCounter(SOURCE);
        } else if (tag.equals(Tag.SOUR) && parentTag != null && parentTag.equals(Tag.HEAD)) {
            outputReport.reportValue(GENERATED_BY, value);
        } else if (tag.equals(Tag.NAME) && parentTag != null && parentTag.equals(Tag.SOUR)) {
            if (outputReport.getValue(GENERATED_BY).equals("")) {
                outputReport.reportValue(GENERATED_BY, value);
            }
        } else if (tag.equals(Tag.VERS) && parentTag != null && parentTag.equals(Tag.SOUR)) {
            outputReport.reportValue(SOURCE_VERSION, value);
        } else if (tag.equals(Tag.DATE) && parentTag != null && parentTag.equals(Tag.HEAD)) {
            outputReport.reportValue(DATE, value);
        } else if (tag.equals(Tag.SUBM) && parentTag != null && parentTag.equals(Tag.HEAD)) {
            if (inputLine.getPointer() != null) {
                headerSubmitter = inputLine.getPointer().toString();
            }
        } else if (tag.equals(Tag.NAME) && parentTag != null && parentTag.equals(Tag.SUBM)) {
            if (isHeaderSubmitter(parentRecord.getInputLine())) {
                outputReport.reportValue(SUBMITTED_BY, value);
            }
        } else if (tag.equals(Tag.VERS) && parentTag != null && parentTag.equals(Tag.GEDC)) {
            if (!outputReport.hasKey(GEDCOM_VERSION_IN_FILE)) {
                outputReport.reportValue(GEDCOM_VERSION_IN_FILE, value);
            }
        } else if (tag.equals(Tag.CHAR)) {
            outputReport.reportValue(ENCODING, value);
        }
    }

    // Without a submitter pointer in the header, any submitter record will do
    private boolean isHeaderSubmitter(InputLine submitter) {
        if (headerSubmitter == null) {
            return true;
        }

        return submitter.hasLabel() && submitter.getLabel().toString().equals(headerSubmitter);
    }

    public void handleLogWarning(int lineNumber, String s) {
        outputReport.incrementCounter(WARNING);
        outputReport.outputWarning(lineNumber, s);
    }

    public void setFilename(String filename) {
        outputReport.reportValue(FILENAME, filename);
    }
}
