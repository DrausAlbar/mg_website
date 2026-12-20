package com.microgames.website.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class NewsMarkdownTest {

    @Test
    void escapaElHtmlDelAutor() {
        String html = NewsMarkdown.toHtml("<script>alert('x')</script> & <b>hola</b>");
        assertFalse(html.contains("<script>"));
        assertFalse(html.contains("<b>"));
        assertEquals("<p>&lt;script&gt;alert(&#39;x&#39;)&lt;/script&gt; &amp; &lt;b&gt;hola&lt;/b&gt;</p>", html);
    }

    @Test
    void parrafosYSaltosDeLinea() {
        assertEquals("<p>uno<br>dos</p><p>tres</p>", NewsMarkdown.toHtml("uno\ndos\n\ntres"));
        assertEquals("<p>a</p><p>b</p>", NewsMarkdown.toHtml("a\r\n\r\nb"));
    }

    @Test
    void negritaCursivaYCodigo() {
        assertEquals("<p><strong>fuerte</strong> y <em>suave</em> y <code>**x**</code></p>",
                NewsMarkdown.toHtml("**fuerte** y *suave* y `**x**`"));
    }

    @Test
    void titulosYListas() {
        assertEquals("<h5>Cambios</h5><ul><li>uno</li><li><strong>dos</strong></li></ul><ol><li>a</li><li>b</li></ol>"
                        + "<h6>Sub</h6>",
                NewsMarkdown.toHtml("## Cambios\n\n- uno\n* **dos**\n\n1. a\n2. b\n\n### Sub"));
    }

    @Test
    void enlacesSeguros() {
        assertEquals("<p><a href=\"https://x.com/a?b=1&amp;c=2\" target=\"_blank\" rel=\"noopener noreferrer\">web</a>"
                        + " <a href=\"/social\">social</a></p>",
                NewsMarkdown.toHtml("[web](https://x.com/a?b=1&c=2) [social](/social)"));
    }

    @Test
    void enlacesPeligrososSeQuedanComoTexto() {
        String html = NewsMarkdown.toHtml("[x](javascript:alert(1)) [y](//malo.com) [z](data:text/html,hola)");
        assertFalse(html.contains("<a"));
    }

    @Test
    void laUrlNoPuedeCerrarElAtributo() {
        String html = NewsMarkdown.toHtml("[x](https://a.com/\"onmouseover=\"alert(1))");
        assertFalse(html.contains("\"onmouseover"));
        assertTrue(html.contains("&quot;"));
    }

    @Test
    void asteriscosEnLaUrlNoSeTocan() {
        assertEquals("<p><a href=\"/a*b*c\"><em>ver</em></a></p>", NewsMarkdown.toHtml("[*ver*](/a*b*c)"));
    }

    @Test
    void textoVacio() {
        assertEquals("", NewsMarkdown.toHtml(null));
        assertEquals("", NewsMarkdown.toHtml("  \n "));
    }
}
