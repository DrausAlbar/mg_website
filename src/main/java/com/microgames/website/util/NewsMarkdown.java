package com.microgames.website.util;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Markdown sencillo del cuerpo de las noticias, convertido a HTML seguro: primero se escapa todo el HTML del texto y
 * después se da formato, así que lo que escriba el autor nunca llega como etiquetas.
 *
 * <ul>
 *   <li>Bloques (separados por una línea vacía): párrafo; {@code # } y {@code ## } título, {@code ### } subtítulo;
 *       líneas con {@code - } o {@code * } lista; con {@code 1. } lista numerada. Un salto de línea dentro de un
 *       párrafo se respeta.</li>
 *   <li>En línea: {@code **negrita**}, {@code *cursiva*}, {@code `código`} y {@code [texto](url)}; la url solo puede
 *       ser http, https o una ruta de la web que empiece por "/".</li>
 * </ul>
 */
public final class NewsMarkdown {

    private static final Pattern HEADING = Pattern.compile("^(#{1,3}) +(.*)$");
    private static final Pattern BULLET = Pattern.compile("^[-*] +(.*)$");
    private static final Pattern NUMBERED = Pattern.compile("^\\d+\\. +(.*)$");
    private static final Pattern LINK = Pattern.compile("\\[([^\\]\\n]+)]\\(([^)\\s]+)\\)");
    private static final Pattern BOLD = Pattern.compile("\\*\\*(\\S(?:.*?\\S)?)\\*\\*");
    private static final Pattern ITALIC = Pattern.compile("\\*(\\S(?:.*?\\S)?)\\*");
    private static final Pattern SAFE_URL = Pattern.compile("^(https?://|/(?!/)).+", Pattern.CASE_INSENSITIVE);
    /** Marca temporal de un enlace ya convertido (caracteres que no pueden venir del texto escapado). */
    private static final char TOKEN = '\u0000';

    private NewsMarkdown() {
    }

    /** HTML del texto; cadena vacía si no hay texto. */
    public static String toHtml(String markdown) {
        if (markdown == null || markdown.isBlank()) {
            return "";
        }
        StringBuilder html = new StringBuilder();
        for (String block : markdown.replace("\r\n", "\n").replace('\r', '\n').split("\n\\s*\n")) {
            renderBlock(block.strip(), html);
        }
        return html.toString();
    }

    // ---------- Bloques ----------

    private static void renderBlock(String block, StringBuilder html) {
        if (block.isEmpty()) {
            return;
        }
        String[] lines = block.split("\n");
        if (allMatch(lines, BULLET)) {
            renderList("ul", lines, BULLET, html);
        } else if (allMatch(lines, NUMBERED)) {
            renderList("ol", lines, NUMBERED, html);
        } else if (lines.length == 1 && HEADING.matcher(lines[0]).matches()) {
            renderHeading(lines[0], html);
        } else {
            renderParagraph(lines, html);
        }
    }

    private static boolean allMatch(String[] lines, Pattern pattern) {
        for (String line : lines) {
            if (!pattern.matcher(line.strip()).matches()) {
                return false;
            }
        }
        return true;
    }

    private static void renderList(String tag, String[] lines, Pattern item, StringBuilder html) {
        html.append('<').append(tag).append('>');
        for (String line : lines) {
            Matcher m = item.matcher(line.strip());
            m.matches();
            html.append("<li>").append(inline(m.group(1))).append("</li>");
        }
        html.append("</").append(tag).append('>');
    }

    /** "#" y "##" son h5 y "###" h6: dentro de una noticia el título de la propia noticia ya es más grande. */
    private static void renderHeading(String line, StringBuilder html) {
        Matcher m = HEADING.matcher(line);
        m.matches();
        String tag = m.group(1).length() < 3 ? "h5" : "h6";
        html.append('<').append(tag).append('>').append(inline(m.group(2).strip())).append("</").append(tag).append('>');
    }

    private static void renderParagraph(String[] lines, StringBuilder html) {
        html.append("<p>");
        for (int i = 0; i < lines.length; i++) {
            if (i > 0) {
                html.append("<br>");
            }
            html.append(inline(lines[i].strip()));
        }
        html.append("</p>");
    }

    // ---------- En línea ----------

    /** Escapa la línea y le da formato; el código entre comillas invertidas se deja tal cual. */
    static String inline(String text) {
        String[] parts = text.split("`", -1);
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < parts.length; i++) {
            boolean code = i % 2 == 1 && i < parts.length - 1;
            if (code) {
                out.append("<code>").append(escape(parts[i])).append("</code>");
            } else {
                if (i % 2 == 1) {
                    out.append('`'); // comilla sin cerrar: se muestra
                }
                out.append(format(escape(parts[i])));
            }
        }
        return out.toString();
    }

    /** Enlaces, negrita y cursiva sobre texto ya escapado. Los enlaces se apartan para que la url no se toque. */
    private static String format(String escaped) {
        List<String> links = new ArrayList<>();
        Matcher m = LINK.matcher(escaped);
        StringBuilder withTokens = new StringBuilder();
        while (m.find()) {
            String label = emphasis(m.group(1));
            String url = m.group(2);
            String replacement = SAFE_URL.matcher(url).matches() ? link(label, url) : m.group(0);
            links.add(replacement);
            m.appendReplacement(withTokens, Matcher.quoteReplacement(TOKEN + String.valueOf(links.size() - 1) + TOKEN));
        }
        m.appendTail(withTokens);
        String result = emphasis(withTokens.toString());
        for (int i = 0; i < links.size(); i++) {
            result = result.replace(TOKEN + String.valueOf(i) + TOKEN, links.get(i));
        }
        return result;
    }

    private static String emphasis(String text) {
        String bold = BOLD.matcher(text).replaceAll("<strong>$1</strong>");
        return ITALIC.matcher(bold).replaceAll("<em>$1</em>");
    }

    /** Las externas se abren en otra pestaña. La url ya viene escapada, así que no puede cerrar el atributo. */
    private static String link(String label, String url) {
        boolean external = !url.startsWith("/");
        return "<a href=\"" + url + "\"" + (external ? " target=\"_blank\" rel=\"noopener noreferrer\"" : "") + ">"
                + label + "</a>";
    }

    static String escape(String text) {
        StringBuilder out = new StringBuilder(text.length());
        for (char c : text.toCharArray()) {
            switch (c) {
                case '&' -> out.append("&amp;");
                case '<' -> out.append("&lt;");
                case '>' -> out.append("&gt;");
                case '"' -> out.append("&quot;");
                case '\'' -> out.append("&#39;");
                case TOKEN -> { } // no puede colarse una marca de enlace
                default -> out.append(c);
            }
        }
        return out.toString();
    }
}
