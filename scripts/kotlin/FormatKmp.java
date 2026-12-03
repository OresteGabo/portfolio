import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import org.jetbrains.kotlin.com.intellij.lang.ASTNode;
import org.jetbrains.kotlin.com.intellij.psi.PsiComment;
import org.jetbrains.kotlin.psi.KtFile;
import org.jetbrains.kotlin.psi.KtStringTemplateExpression;
import org.jetbrains.kotlinx.ktfmt.format.FileType;
import org.jetbrains.kotlinx.ktfmt.format.Formatter;
import org.jetbrains.kotlinx.ktfmt.format.FormattingOptions;
import org.jetbrains.kotlinx.ktfmt.format.KotlinCode;
import org.jetbrains.kotlinx.ktfmt.format.Parser;

/** Local development runner: format layout only, retaining literal text and parsed code structure. */
public final class FormatKmp {
    private record Literal(int start, int end, String text) {}
    private record Change(Path file, String source) {}

    private static final FormattingOptions OPTIONS = Formatter.KOTLINLANG_FORMAT.toBuilder()
            .maxWidth(120)
            .blockIndent(4)
            .continuationIndent(4)
            .removeUnusedImports(false)
            .preserveLambdaBreaks(true)
            .build();

    public static void main(String[] args) throws Exception {
        boolean write = args[0].equals("--write");
        var changes = new ArrayList<Change>();
        int checked = 0;
        for (String line : Files.readAllLines(Path.of(args[1]), StandardCharsets.UTF_8)) {
            if (line.isBlank()) continue;
            Path file = Path.of(line);
            String original = Files.readString(file);
            FileType type = line.endsWith(".kts") ? FileType.SCRIPT : FileType.REGULAR;
            String formatted;
            try {
                formatted = canonical(original, type);
            } catch (Exception failure) {
                throw new IllegalStateException(file + ": " + failure.getMessage(), failure);
            }
            // Validate every file before writing any file; a parse/structure failure is never skipped.
            if (!original.equals(formatted)) changes.add(new Change(file, formatted));
            checked++;
        }
        for (Change change : changes) {
            if (write) Files.writeString(change.file(), change.source(), StandardCharsets.UTF_8);
            else System.out.println(change.file());
        }
        System.out.printf("KMP format: %d checked, %d %s; literal and syntax-tree guards passed.%n",
                checked, changes.size(), write ? "formatted" : "need formatting");
        if (!write && !changes.isEmpty()) System.exit(1);
    }

    static String canonical(String original, FileType type) throws Exception {
        String formatted = Formatter.format(OPTIONS, KotlinCode.Companion.from(original, type));
        formatted = retainLiteralText(original, formatted, type);
        requireSameCode(original, formatted, type);
        return formatted;
    }

    static void requireSameCode(String original, String formatted, FileType type) {
        KtFile before = Parser.INSTANCE.parse(KotlinCode.Companion.from(original, type));
        KtFile after = Parser.INSTANCE.parse(KotlinCode.Companion.from(formatted, type));
        if (!imports(before).equals(imports(after)) || !shape(before.getNode()).equals(shape(after.getNode()))) {
            throw new IllegalStateException("Formatter changed parsed code structure; refusing to write.");
        }
    }

    private static List<Literal> literals(String source, FileType type) {
        var result = new ArrayList<Literal>();
        collectLiterals(Parser.INSTANCE.parse(KotlinCode.Companion.from(source, type)).getNode(), result);
        return result;
    }

    private static void collectLiterals(ASTNode node, List<Literal> result) {
        if (node.getPsi() instanceof KtStringTemplateExpression) {
            result.add(new Literal(node.getStartOffset(), node.getStartOffset() + node.getTextLength(), node.getText()));
            return; // Keep nested template expressions together with their literal container.
        }
        for (ASTNode child = node.getFirstChildNode(); child != null; child = child.getTreeNext()) {
            collectLiterals(child, result);
        }
    }

    /** ktfmt may reindent raw strings; source text, SQL, regexes and fixtures must remain byte-exact. */
    private static String retainLiteralText(String original, String formatted, FileType type) {
        List<Literal> before = literals(original, type);
        List<Literal> after = literals(formatted, type);
        if (before.size() != after.size()) {
            throw new IllegalStateException("Formatter changed string token count; refusing to write.");
        }
        var result = new StringBuilder(formatted);
        for (int i = after.size() - 1; i >= 0; i--) {
            Literal token = after.get(i);
            result.replace(token.start(), token.end(), before.get(i).text());
        }
        return result.toString();
    }

    private static Set<String> imports(KtFile file) {
        var imports = new TreeSet<String>();
        file.getImportDirectives().forEach(item -> imports.add(shape(item.getNode())));
        return imports;
    }

    /** Ignore layout/comments and optional separators, while retaining expression/statement ownership. */
    private static String shape(ASTNode node) {
        String kind = node.getElementType().toString();
        if (node.getPsi() instanceof PsiComment || kind.equals("WHITE_SPACE") || kind.contains("COMMENT") || kind.equals("KDOC")
                || kind.equals("IMPORT_LIST") || kind.equals("SEMICOLON") || kind.equals("COMMA")) return "";
        var result = new StringBuilder();
        result.append('(').append(kind);
        if (node.getFirstChildNode() == null) {
            String text = node.getText();
            result.append(':').append(text.length()).append(':').append(text);
        } else {
            for (ASTNode child = node.getFirstChildNode(); child != null; child = child.getTreeNext()) {
                result.append(shape(child));
            }
        }
        return result.append(')').toString();
    }
}
