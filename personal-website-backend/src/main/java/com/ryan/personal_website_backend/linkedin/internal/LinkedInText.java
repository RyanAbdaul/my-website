package com.ryan.personal_website_backend.linkedin.internal;

import com.ryan.personal_website_backend.article.ArticleSnapshot;
import org.commonmark.ext.gfm.strikethrough.Strikethrough;
import org.commonmark.ext.gfm.strikethrough.StrikethroughExtension;
import org.commonmark.ext.gfm.tables.TableBlock;
import org.commonmark.ext.gfm.tables.TableCell;
import org.commonmark.ext.gfm.tables.TableRow;
import org.commonmark.ext.gfm.tables.TablesExtension;
import org.commonmark.node.*;
import org.commonmark.parser.Parser;
import org.springframework.web.util.HtmlUtils;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * An article's Markdown as the text of a LinkedIn post. LinkedIn has no formatting of its own, so bold, italic
 * and code are written with Unicode's look-alike letters. Those only exist for A-Z and 0-9.
 */
final class LinkedInText {

    /** LinkedIn's limit for a post. How it counts escapes and styled letters is undocumented, so all of it counts here. */
    private static final int LIMIT = 3000;

    /** What LinkedIn reads as markup. Unescaped, any of these can break the post or cut it off. */
    private static final String RESERVED = "\\|{}@[]()<>#*_~";

    private static final Pattern URL = Pattern.compile("https?://\\S+");
    private static final Pattern HTML = Pattern.compile("<!--.*?-->|<[^>]+>", Pattern.DOTALL);
    private static final Pattern LINE_BREAK_TAG = Pattern.compile("(?i)<br\\s*/?>");

    private static final Parser PARSER = Parser.builder()
            .extensions(List.of(TablesExtension.create(), StrikethroughExtension.create()))
            .build();

    /** How much is styled. Styled letters take twice the space, so a long article gets less of it. */
    private enum Styling { ALL, NO_CODE, HEADINGS_ONLY }

    /** The first code point of A, a and 0 in each alphabet; 0 where there is none. */
    private enum Letters {
        PLAIN(0, 0, 0), BOLD(0x1D5D4, 0x1D5EE, 0x1D7EC), ITALIC(0x1D608, 0x1D622, 0),
        BOLD_ITALIC(0x1D63C, 0x1D656, 0x1D7EC), CODE(0x1D670, 0x1D68A, 0x1D7F6);

        final int upper, lower, digit;

        Letters(int upper, int lower, int digit) {
            this.upper = upper;
            this.lower = lower;
            this.digit = digit;
        }

        Letters bolder() { return this == ITALIC || this == BOLD_ITALIC ? BOLD_ITALIC : BOLD; }

        Letters slanted() { return this == BOLD || this == BOLD_ITALIC ? BOLD_ITALIC : ITALIC; }
    }

    /** A picture in the article: its address as written there, and what it shows (may be blank). */
    record Picture(String address, String description) {
    }

    private final Styling styling;
    private final List<String> attached;

    private LinkedInText(Styling styling, List<String> attached) {
        this.styling = styling;
        this.attached = attached;
    }

    /** The article's pictures in order, each once. */
    static List<Picture> pictures(String markdown) {
        Map<String, Picture> pictures = new LinkedHashMap<>();
        LinkedInText plain = new LinkedInText(Styling.HEADINGS_ONLY, List.of());
        PARSER.parse(markdown == null ? "" : markdown).accept(new AbstractVisitor() {
            @Override
            public void visit(Image image) {
                pictures.putIfAbsent(image.getDestination(), new Picture(image.getDestination(), plain.inline(image, Letters.PLAIN)));
            }
        });
        return List.copyOf(pictures.values());
    }

    /**
     * The whole article if it can fit at all: styling is given up first, and only then the end of the text.
     *
     * @param attached addresses of the pictures attached to the post, in order
     */
    static String compose(ArticleSnapshot article, String url, List<String> attached) {
        String tags = article.tags().stream()
                .map(tag -> tag.replaceAll("[^A-Za-z0-9]", ""))
                .filter(tag -> !tag.isEmpty())
                .map(tag -> "#" + tag)
                .collect(Collectors.joining(" "));
        String end = tags.isEmpty() ? "" : "\n\n" + tags;
        String invitation = "\n\n" + escape("Enjoyed this article? Visit my website for more insights and updates: " + url) + end;

        List<String> blocks = List.of();
        for (Styling styling : Styling.values()) {
            blocks = new LinkedInText(styling, attached).article(article);
            String post = escape(String.join("\n\n", blocks)) + invitation;
            if (post.length() <= LIMIT) return post;
        }
        String more = "\n\n" + escape("Continue reading: " + url) + end;
        return escape(cut(blocks, LIMIT - more.length())) + more;
    }

    private List<String> article(ArticleSnapshot article) {
        Node document = PARSER.parse(article.content() == null ? "" : article.content());
        String title = heading(style(article.title(), Letters.BOLD));
        List<String> blocks = blocks(document);
        if (document.getFirstChild() instanceof Heading && !blocks.isEmpty() && blocks.getFirst().equals(title)) return blocks;
        blocks.addFirst(title);
        return blocks;
    }

    // ---------------------------------------------------------------- blocks

    private List<String> blocks(Node parent) {
        List<String> blocks = new ArrayList<>();
        for (Node node = parent.getFirstChild(); node != null; node = node.getNext()) {
            String block = block(node);
            if (!block.isBlank()) blocks.add(block);
        }
        return blocks;
    }

    private String block(Node node) {
        return switch (node) {
            case Heading heading -> heading(inline(heading, Letters.BOLD).strip());
            case FencedCodeBlock code -> code.getLiteral().stripTrailing();
            case IndentedCodeBlock code -> code.getLiteral().stripTrailing();
            case ThematicBreak ignored -> "———";
            case BlockQuote quote -> String.join("\n\n", blocks(quote)).lines()
                    .map(line -> ("┃ " + line).stripTrailing()).collect(Collectors.joining("\n"));
            case ListBlock list -> list(list);
            case TableBlock table -> table(table);
            case HtmlBlock html -> HtmlUtils.htmlUnescape(HTML.matcher(
                    LINE_BREAK_TAG.matcher(html.getLiteral()).replaceAll("\n")).replaceAll("")).strip();
            case LinkReferenceDefinition ignored -> "";
            default -> inline(node, Letters.PLAIN).strip();
        };
    }

    /** Letters that have no bold form, such as Arabic, need something else to stand out as a heading. */
    private static String heading(String text) {
        boolean bold = text.codePoints().anyMatch(c -> c >= 0x1D400 && c <= 0x1D7FF);
        return bold || text.isEmpty() ? text : "◆ " + text;
    }

    private String list(ListBlock list) {
        int number = list instanceof OrderedList ordered && ordered.getMarkerStartNumber() != null ? ordered.getMarkerStartNumber() : 1;
        boolean nested = list.getParent() instanceof ListItem;
        List<String> items = new ArrayList<>();
        for (Node item = list.getFirstChild(); item != null; item = item.getNext()) {
            String marker = list instanceof OrderedList ? number++ + ". " : nested ? "◦ " : "• ";
            items.add(marker + String.join("\n", blocks(item)).replace("\n", "\n   "));
        }
        return String.join("\n", items);
    }

    private String table(TableBlock table) {
        List<String> rows = new ArrayList<>();
        for (Node part = table.getFirstChild(); part != null; part = part.getNext()) {
            for (Node row = part.getFirstChild(); row instanceof TableRow; row = row.getNext()) {
                List<String> cells = new ArrayList<>();
                for (Node cell = row.getFirstChild(); cell instanceof TableCell tableCell; cell = cell.getNext()) {
                    cells.add(inline(tableCell, tableCell.isHeader() ? emphasis(Letters.BOLD, Letters.PLAIN) : Letters.PLAIN));
                }
                rows.add(String.join(" | ", cells));
            }
        }
        return String.join("\n", rows);
    }

    // ---------------------------------------------------------------- text

    private String inline(Node parent, Letters letters) {
        StringBuilder text = new StringBuilder();
        for (Node node = parent.getFirstChild(); node != null; node = node.getNext()) {
            text.append(switch (node) {
                case Text plain -> style(plain.getLiteral(), letters);
                case Code code -> style(code.getLiteral(), letters == Letters.PLAIN && styling == Styling.ALL ? Letters.CODE : letters);
                case StrongEmphasis strong -> inline(strong, emphasis(letters.bolder(), letters));
                case Emphasis slanted -> inline(slanted, emphasis(letters.slanted(), letters));
                case Strikethrough struck -> inline(struck, letters).codePoints()
                        .mapToObj(c -> Character.toString(c) + '\u0336').collect(Collectors.joining());
                case Link link -> link(link, inline(link, letters));
                case Image image -> picture(image.getDestination(), inline(image, Letters.PLAIN));
                case SoftLineBreak ignored -> " ";
                case HardLineBreak ignored -> "\n";
                case HtmlInline html -> LINE_BREAK_TAG.matcher(html.getLiteral()).matches() ? "\n" : "";
                default -> inline(node, letters);
            });
        }
        return text.toString();
    }

    /** A post shows its pictures below the text, so the text says which one belongs here. */
    private String picture(String address, String description) {
        int number = attached.indexOf(address) + 1;
        if (number == 0 && description.isBlank()) return "";
        return "[Image" + (number > 0 && attached.size() > 1 ? " " + number : "") + (description.isBlank() ? "" : ": " + description) + "]";
    }

    private Letters emphasis(Letters wanted, Letters current) {
        return styling == Styling.HEADINGS_ONLY ? current : wanted;
    }

    /** LinkedIn can't hide an address behind words, so it follows them. Links within the page lead nowhere there. */
    private static String link(Link link, String text) {
        String address = link.getDestination();
        return !URL.matcher(address).matches() || address.equals(text) ? text : text + " (" + address + ")";
    }

    /** Addresses keep their own letters, or they would stop working. */
    private static String style(String text, Letters letters) {
        if (letters == Letters.PLAIN) return text;
        StringBuilder styled = new StringBuilder();
        Matcher url = URL.matcher(text);
        int from = 0;
        while (url.find()) {
            appendStyled(styled, text.substring(from, url.start()), letters);
            styled.append(url.group());
            from = url.end();
        }
        appendStyled(styled, text.substring(from), letters);
        return styled.toString();
    }

    private static void appendStyled(StringBuilder styled, String text, Letters letters) {
        text.codePoints().forEach(c -> {
            if (c < 128) {
                styled.appendCodePoint(styled(c, letters));
                return;
            }
            // é is a styled e with the accent put back on top.
            String parts = Normalizer.normalize(Character.toString(c), Normalizer.Form.NFD);
            int base = styled(parts.charAt(0), letters);
            if (base == parts.charAt(0)) styled.appendCodePoint(c);
            else styled.appendCodePoint(base).append(parts, 1, parts.length());
        });
    }

    private static int styled(int c, Letters letters) {
        if (c >= 'A' && c <= 'Z') return letters.upper + c - 'A';
        if (c >= 'a' && c <= 'z') return letters.lower + c - 'a';
        if (c >= '0' && c <= '9' && letters.digit != 0) return letters.digit + c - '0';
        return c;
    }

    // ---------------------------------------------------------------- length

    private static String escape(String text) {
        StringBuilder escaped = new StringBuilder(text.length() + 64);
        text.chars().forEach(c -> {
            if (RESERVED.indexOf(c) >= 0) escaped.append('\\');
            escaped.append((char) c);
        });
        return escaped.toString();
    }

    /** As much as fits in {@code room} once escaped, ending between paragraphs if that doesn't lose too much. */
    private static String cut(List<String> blocks, int room) {
        String text = String.join("\n\n", blocks);
        int end = 0;
        for (int used = 1; end < text.length(); ) { // 1 for the "…"
            int c = text.codePointAt(end);
            used += Character.charCount(c) + (RESERVED.indexOf(c) >= 0 ? 1 : 0);
            if (used > room) break;
            end += Character.charCount(c);
        }
        String fits = text.substring(0, end);
        int paragraph = fits.lastIndexOf("\n\n");
        if (paragraph > end / 2) return withoutLastHeading(fits.substring(0, paragraph));
        int word = fits.lastIndexOf(' ');
        return (word > 0 ? fits.substring(0, word) : fits).stripTrailing() + "…";
    }

    private static String withoutLastHeading(String text) {
        int last = text.lastIndexOf("\n\n");
        String block = text.substring(last + 2);
        boolean heading = block.startsWith("◆ ") || block.codePointAt(0) >= 0x1D5D4 && block.codePointAt(0) <= 0x1D7FF;
        return last > 0 && heading ? text.substring(0, last) : text;
    }
}
