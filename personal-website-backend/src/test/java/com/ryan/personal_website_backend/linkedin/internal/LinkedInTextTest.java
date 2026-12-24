package com.ryan.personal_website_backend.linkedin.internal;

import com.ryan.personal_website_backend.article.ArticleSnapshot;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class LinkedInTextTest {

    private static final String URL = "https://academy.test/articles/1";

    private static String post(String title, String markdown, String... tags) {
        return LinkedInText.compose(new ArticleSnapshot(UUID.randomUUID(), title, markdown, List.of(tags)), URL, List.of());
    }

    /** What a reader sees: the post without LinkedIn's escapes. */
    private static String read(String post) {
        return post.replaceAll("\\\\(.)", "$1");
    }

    private static String body(String markdown) {
        String post = read(post("T", markdown));
        return post.substring("𝗧\n\n".length(), post.indexOf("\n\nEnjoyed this article?"));
    }

    @Test
    void headingsAndEmphasisBecomeStyledLetters() {
        assertThat(body("## Why 2?\n\nSome **bold**, *slanted*, ***both*** and `code1`."))
                .isEqualTo("𝗪𝗵𝘆 𝟮?\n\nSome 𝗯𝗼𝗹𝗱, 𝘴𝘭𝘢𝘯𝘵𝘦𝘥, 𝙗𝙤𝙩𝙝 and 𝚌𝚘𝚍𝚎𝟷.");
        assertThat(body("**café**")).isEqualTo("𝗰𝗮𝗳𝗲\u0301");
    }

    @Test
    void arabicHasNoBoldLettersSoHeadingsGetAMarker() {
        assertThat(body("# مقدمة\n\nنص **مهم**")).isEqualTo("◆ مقدمة\n\nنص مهم");
    }

    @Test
    void listsQuotesTablesAndRulesKeepTheirShape() {
        assertThat(body("- one\n- two\n  - inner\n\n3. three\n4. four")).isEqualTo("• one\n• two\n   ◦ inner\n\n3. three\n4. four");
        assertThat(body("> a\n>\n> b")).isEqualTo("┃ a\n┃\n┃ b");
        assertThat(body("| A | B |\n|---|---|\n| 1 | 2 |")).isEqualTo("𝗔 | 𝗕\n1 | 2");
        assertThat(body("a\n\n---\n\nb")).isEqualTo("a\n\n———\n\nb");
    }

    @Test
    void codeBlocksStayPlainSoTheyCanBeCopied() {
        assertThat(body("```sql\nSELECT (\n    1\n);\n```")).isEqualTo("SELECT (\n    1\n);");
    }

    @Test
    void linksShowTheirAddressAndStayClickable() {
        assertThat(body("[docs](https://a.test/x_y), <https://b.test> and [up](#top)"))
                .isEqualTo("docs (https://a.test/x_y), https://b.test and up");
        assertThat(body("**see https://a.test/x now**")).isEqualTo("𝘀𝗲𝗲 https://a.test/x 𝗻𝗼𝘄");
        assertThat(body("a ![Users table](https://a.test/i.png) b<br>c <b>d</b>")).isEqualTo("a [Image: Users table] b\nc d");
    }

    @Test
    void attachedPicturesAreNumberedInTheText() {
        String markdown = "![First](/a.png)\n\n**![](b.png)** ![First again](/a.png) ![Lost](c.png) ![](d.png)";
        assertThat(LinkedInText.pictures(markdown)).extracting(LinkedInText.Picture::address).containsExactly("/a.png", "b.png", "c.png", "d.png");
        assertThat(LinkedInText.pictures(markdown).getFirst().description()).isEqualTo("First");
        assertThat(LinkedInText.pictures(null)).isEmpty();

        ArticleSnapshot article = new ArticleSnapshot(UUID.randomUUID(), "T", markdown, List.of());
        assertThat(read(LinkedInText.compose(article, URL, List.of("/a.png", "b.png"))))
                .contains("[Image 1: First]\n\n[Image 2] [Image 1: First again] [Image: Lost]\n\nEnjoyed");
        // With a single picture there is nothing to tell apart.
        assertThat(read(LinkedInText.compose(article, URL, List.of("/a.png")))).contains("[Image: First]\n\n");
    }

    @Test
    void reservedCharactersAreEscapedButHashtagsAreNot() {
        String post = post("A (b)", "x_y @me #no {1} [2] <3 ~ a\\\\b 2 * 3 | c", "sql", "inner_details", "!");
        assertThat(post).startsWith("𝗔 \\(𝗯\\)\n\nx\\_y \\@me \\#no \\{1\\} \\[2\\] \\<3 \\~ a\\\\b 2 \\* 3 \\| c\n\n");
        assertThat(post).endsWith("\n\n#sql #innerdetails");
    }

    @Test
    void aTitleRepeatedAsTheFirstHeadingIsShownOnce() {
        assertThat(read(post("Hello", "# Hello\n\nText"))).startsWith("𝗛𝗲𝗹𝗹𝗼\n\nText\n\nEnjoyed");
        assertThat(post("Title only", null)).startsWith("𝗧𝗶𝘁𝗹𝗲 𝗼𝗻𝗹𝘆\n\nEnjoyed");
    }

    @Test
    void aRealArticleIsPostedInFull() throws IOException {
        String markdown = new String(getClass().getResourceAsStream("/linkedin/not-in.md").readAllBytes(), StandardCharsets.UTF_8);
        String post = post("DON'T USE NOT IN", markdown, "sql", "database", "Programming", "beginners", "inner_details");
        assertThat(post.length()).isLessThanOrEqualTo(3000);
        assertThat(read(post)).contains("𝗧𝗵𝗲 𝗳𝗶𝘅", "Thanks for reading. Happy querying!", "    WHERE e.student_id = s.id\n);")
                .doesNotContain("**", "```", "Continue reading");
    }

    @Test
    void stylingGoesBeforeWordsWhenSpaceIsShort() {
        String words = "word ".repeat(300).trim();
        String post = read(post("T", "## Head\n\n`" + words + "`\n\n" + "fill ".repeat(200) + "**" + "end**"));
        assertThat(post).contains("𝗛𝗲𝗮𝗱", words, "𝗲𝗻𝗱").doesNotContain("Continue reading");
        String full = "**" + "word ".repeat(560).trim() + "**";
        assertThat(read(post("T", full))).contains("word word").doesNotContain("Continue reading");
    }

    @Test
    void onlyAnArticleOverLinkedInsLimitIsCutBetweenParagraphs() {
        String paragraph = "Some (words) here. ".repeat(20).trim();
        String post = post("T", (paragraph + "\n\n").repeat(30), "sql");
        assertThat(post.length()).isBetween(2400, 3000);
        assertThat(read(post)).endsWith("here.\n\nContinue reading: " + URL + "\n\n#sql");

        // A heading is never left hanging, and one endless paragraph is cut between words.
        assertThat(read(post("T", "a ".repeat(1300) + "\n\n## Next\n\n" + "b ".repeat(1300)))).doesNotContain("𝗡𝗲𝘅𝘁");
        assertThat(read(post("T", "emoji😀 ".repeat(900)))).contains("emoji😀…\n\nContinue reading");
        assertThat(post("T", "(".repeat(5000)).length()).isLessThanOrEqualTo(3000);
    }
}
