package mx.uv.sgps.utils;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.List;

/**
 *
 * @author brian
 */
public final class SchedulePdfWriter {

    private static final Charset PDF_CHARSET = Charset.forName("windows-1252");
    private static final int PAGE_WIDTH = 595;
    private static final int PAGE_HEIGHT = 842;
    private static final int MARGIN = 50;
    private static final int TITLE_SIZE = 16;
    private static final int TEXT_SIZE = 10;
    private static final int LINE_HEIGHT = 16;
    private static final int TITLE_SPACE = 40;
    private static final int MAXIMUM_CHARACTERS = 95;
    private static final int FIRST_PAGE_OBJECT = 5;
    private static final int OBJECTS_PER_PAGE = 2;

    private SchedulePdfWriter() {
    }

    public static void write(File destination, String title, List<String> lines)
            throws IOException {
        List<String> wrappedLines = wrapLines(lines);
        List<List<String>> pages = paginate(wrappedLines);
        List<byte[]> objects = buildObjects(title, pages);

        try (OutputStream output = new FileOutputStream(destination)) {
            writeDocument(output, objects);
        }
    }

    private static List<String> wrapLines(List<String> lines) {
        List<String> wrapped = new ArrayList<>();

        for (String line : lines) {
            String remaining = line;

            while (remaining.length() > MAXIMUM_CHARACTERS) {
                int cut = remaining.lastIndexOf(' ', MAXIMUM_CHARACTERS);

                if (cut <= 0) {
                    cut = MAXIMUM_CHARACTERS;
                }

                wrapped.add(remaining.substring(0, cut));
                remaining = "    " + remaining.substring(cut).trim();
            }

            wrapped.add(remaining);
        }

        return wrapped;
    }

    private static List<List<String>> paginate(List<String> lines) {
        int linesPerPage = (PAGE_HEIGHT - 2 * MARGIN - TITLE_SPACE) / LINE_HEIGHT;
        List<List<String>> pages = new ArrayList<>();

        for (int start = 0; start < lines.size(); start += linesPerPage) {
            int end = Math.min(start + linesPerPage, lines.size());

            pages.add(new ArrayList<>(lines.subList(start, end)));
        }

        if (pages.isEmpty()) {
            pages.add(new ArrayList<String>());
        }

        return pages;
    }

    private static List<byte[]> buildObjects(String title, List<List<String>> pages) {
        List<byte[]> objects = new ArrayList<>();
        StringBuilder kids = new StringBuilder();

        for (int index = 0; index < pages.size(); index++) {
            kids.append(FIRST_PAGE_OBJECT + index * OBJECTS_PER_PAGE).append(" 0 R ");
        }

        objects.add(toBytes("<< /Type /Catalog /Pages 2 0 R >>"));
        objects.add(toBytes("<< /Type /Pages /Kids [" + kids + "] /Count " + pages.size()
                + " >>"));
        objects.add(toBytes("<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica "
                + "/Encoding /WinAnsiEncoding >>"));
        objects.add(toBytes("<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold "
                + "/Encoding /WinAnsiEncoding >>"));

        for (int index = 0; index < pages.size(); index++) {
            int contentObject = FIRST_PAGE_OBJECT + index * OBJECTS_PER_PAGE + 1;

            objects.add(toBytes("<< /Type /Page /Parent 2 0 R /MediaBox [0 0 " + PAGE_WIDTH
                    + " " + PAGE_HEIGHT + "] /Resources << /Font << /F1 3 0 R /F2 4 0 R "
                    + ">> >> /Contents " + contentObject + " 0 R >>"));
            objects.add(buildContent(title, pages.get(index)));
        }

        return objects;
    }

    private static byte[] buildContent(String title, List<String> lines) {
        StringBuilder content = new StringBuilder();
        int y = PAGE_HEIGHT - MARGIN;

        content.append("BT /F2 ").append(TITLE_SIZE).append(" Tf ").append(MARGIN)
                .append(' ').append(y).append(" Td (").append(escape(title))
                .append(") Tj ET\n");
        y -= TITLE_SPACE;

        for (String line : lines) {
            content.append("BT /F1 ").append(TEXT_SIZE).append(" Tf ").append(MARGIN)
                    .append(' ').append(y).append(" Td (").append(escape(line))
                    .append(") Tj ET\n");
            y -= LINE_HEIGHT;
        }

        byte[] stream = content.toString().getBytes(PDF_CHARSET);
        ByteArrayOutputStream result = new ByteArrayOutputStream();

        result.write(toBytes("<< /Length " + stream.length + " >>\nstream\n"), 0,
                toBytes("<< /Length " + stream.length + " >>\nstream\n").length);
        result.write(stream, 0, stream.length);
        result.write(toBytes("endstream"), 0, "endstream".length());

        return result.toByteArray();
    }

    private static void writeDocument(OutputStream output, List<byte[]> objects)
            throws IOException {
        ByteArrayOutputStream document = new ByteArrayOutputStream();
        List<Integer> offsets = new ArrayList<>();

        document.write(toBytes("%PDF-1.4\n"));

        for (int index = 0; index < objects.size(); index++) {
            offsets.add(document.size());
            document.write(toBytes((index + 1) + " 0 obj\n"));
            document.write(objects.get(index));
            document.write(toBytes("\nendobj\n"));
        }

        int xrefOffset = document.size();

        document.write(toBytes("xref\n0 " + (objects.size() + 1) + "\n"));
        document.write(toBytes("0000000000 65535 f \n"));

        for (Integer offset : offsets) {
            document.write(toBytes(String.format("%010d 00000 n \n", offset)));
        }

        document.write(toBytes("trailer\n<< /Size " + (objects.size() + 1)
                + " /Root 1 0 R >>\nstartxref\n" + xrefOffset + "\n%%EOF\n"));
        output.write(document.toByteArray());
    }

    private static String escape(String text) {
        return text.replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)");
    }

    private static byte[] toBytes(String text) {
        return text.getBytes(PDF_CHARSET);
    }
}
