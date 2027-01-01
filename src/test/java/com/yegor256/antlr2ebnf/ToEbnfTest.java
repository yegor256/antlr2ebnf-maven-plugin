/*
 * SPDX-FileCopyrightText: Copyright (c) 2023-2026 Yegor Bugayenko
 * SPDX-License-Identifier: MIT
 */
package com.yegor256.antlr2ebnf;

import java.io.StringReader;
import java.io.StringWriter;
import java.util.stream.Collectors;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.stream.StreamResult;
import javax.xml.transform.stream.StreamSource;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;

/**
 * Tests the EBNF stylesheet.
 *
 * @since 0.0.1
 */
final class ToEbnfTest {

    @Test
    void repeatedSpecialsRenderSameProductions() throws Exception {
        final String grammar = String.join(
            "",
            "<grammar xmlns='http://www.w3.org/2001/03/XPath/grammar'>",
            "<production name='start'><ref name='eol'/></production>",
            "<production name='eol'><charCode value='A'/></production>",
            "</grammar>"
        );
        MatcherAssert.assertThat(
            "A repeated special must produce the same grammar as a single special",
            ToEbnfTest.render(grammar, "eol,eol"),
            Matchers.equalTo(ToEbnfTest.render(grammar, "eol"))
        );
    }

    @Test
    void repeatedSpecialReferencesRenderSameTerm() throws Exception {
        final String grammar = String.join(
            "",
            "<grammar xmlns='http://www.w3.org/2001/03/XPath/grammar'>",
            "<production name='start'><ref name='eol'/></production></grammar>"
        );
        MatcherAssert.assertThat(
            "Special reference must not be repeated or fail if listed twice",
            ToEbnfTest.render(grammar, "eol,eol"),
            Matchers.allOf(
                Matchers.equalTo(ToEbnfTest.render(grammar, "eol")),
                Matchers.containsString("'EOL'")
            )
        );
    }

    @Test
    void ordinaryReferencesRemainUnchanged() throws Exception {
        MatcherAssert.assertThat(
            "An unlisted term is still rendered as a production",
            ToEbnfTest.render(
                String.join(
                    "",
                    "<grammar xmlns='http://www.w3.org/2001/03/XPath/grammar'>",
                    "<production name='start'><ref name='eol'/></production>",
                    "<production name='eol'><charCode value='A'/></production>",
                    "</grammar>"
                ),
                "tab"
            ),
            Matchers.allOf(
                Matchers.containsString("<eol> :="),
                Matchers.not(Matchers.containsString("'EOL'"))
            )
        );
    }

    private static String render(final String grammar, final String specials) throws Exception {
        final Transformer transformer = TransformerFactory.newInstance().newTransformer(
            new StreamSource(
                ToEbnfTest.class.getResource("/com/yegor256/antlr2ebnf/to-ebnf.xsl")
                    .toExternalForm()
            )
        );
        transformer.setParameter("specials", specials);
        transformer.setParameter("margin", 100);
        try (
            StringReader reader = new StringReader(grammar);
            StringWriter result = new StringWriter()
        ) {
            transformer.transform(new StreamSource(reader), new StreamResult(result));
            return result.toString().lines()
                .filter(line -> !line.startsWith("%"))
                .collect(Collectors.joining(System.lineSeparator()));
        }
    }
}
