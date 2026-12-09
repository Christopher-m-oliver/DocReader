package com.christopher.docreader;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class MarkdownToc {

    private static final Pattern HEADING =
            Pattern.compile("^(#{1,6})\\s+(.+?)\\s*#*\\s*$");

    private static final Pattern LINK =
            Pattern.compile("!?\\[([^\\]]*)\\]\\([^)]*\\)");

    private static final Pattern MARKUP = Pattern.compile("[*_`~]");

    private MarkdownToc() {
    }

    public static List<TocEntry> parse(String raw, String rendered) {
        List<TocEntry> entries = new ArrayList<>();
        boolean insideFence = false;
        int searchFrom = 0;

        for (String line : raw.split("\n")) {
            String trimmed = line.trim();

            if (trimmed.startsWith("```") || trimmed.startsWith("~~~")) {
                insideFence = !insideFence;
                continue;
            }

            if (insideFence) {
                continue;
            }

            Matcher matcher = HEADING.matcher(trimmed);

            if (!matcher.matches()) {
                continue;
            }

            String title = clean(matcher.group(2));

            if (title.isEmpty()) {
                continue;
            }

            int index = rendered.indexOf(title, searchFrom);

            if (index < 0) {
                continue;
            }

            entries.add(new TocEntry(title, matcher.group(1).length(), index));
            searchFrom = index + title.length();
        }

        return entries;
    }

    private static String clean(String text) {
        String withoutLinks = LINK.matcher(text).replaceAll("$1");
        return MARKUP.matcher(withoutLinks).replaceAll("").trim();
    }
}