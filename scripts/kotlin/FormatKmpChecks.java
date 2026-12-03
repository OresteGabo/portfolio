import java.nio.file.Files;
import java.util.Comparator;
import org.jetbrains.kotlinx.ktfmt.format.FileType;

/** Synthetic checks for the formatting guard, independent of application fixtures or credentials. */
public final class FormatKmpChecks {
    public static void main(String[] args) throws Exception {
        String source = "import beta.B\nimport alpha.A\nfun sample(x:Int)=listOf(x,2)\n";
        String layout = "// layout only\nimport alpha.A\nimport beta.B\nfun sample(x: Int,) = listOf(x, 2,)\n";
        FormatKmp.requireSameCode(source, layout, FileType.REGULAR);
        reject("fun f() = 1 + 2", "fun f() = 1 - 2");
        reject("fun f(amount: Int) = amount", "fun f(quantity: Int) = quantity");
        reject("val value = 1", "var value = 1");
        reject("import a.B as C\nval value = 1", "import a.B as D\nval value = 1");
        reject("val value = \"source data\"", "val value = \"changed data\"");
        reject("fun f() { consume(); { 42 } }", "fun f() { consume { 42 } }");
        String raw = "\"\"\"\n     {\"date\":\"2026-12-03\"}\n  \"\"\"";
        String literalSource = "fun fixture() { val json=" + raw + ".trimIndent(); consume(json) }";
        String formatted = FormatKmp.canonical(literalSource, FileType.REGULAR);
        if (!formatted.contains(raw)) throw new AssertionError("Raw literal text changed");
        if (!formatted.equals(FormatKmp.canonical(formatted, FileType.REGULAR))) {
            throw new AssertionError("Formatting is not idempotent");
        }
        verifyNoPartialWrite();
        System.out.println("KMP formatter self-checks passed: syntax, imports, literals, idempotence and staged writes.");
    }

    private static void reject(String before, String after) {
        try {
            FormatKmp.requireSameCode(before, after, FileType.REGULAR);
        } catch (IllegalStateException expected) {
            return;
        }
        throw new AssertionError("A behavior/signature/ownership change escaped the formatting guard");
    }

    private static void verifyNoPartialWrite() throws Exception {
        var directory = Files.createTempDirectory("inzira-format-check-");
        try {
            var first = directory.resolve("First.kt");
            var second = directory.resolve("Second.kt");
            String original = "fun sample()=1\n";
            Files.writeString(first, original);
            Files.writeString(second, "fun broken(\n");
            var inputs = directory.resolve("inputs.txt");
            Files.writeString(inputs, first + "\n" + second + "\n");
            boolean rejected = false;
            try {
                FormatKmp.main(new String[] {"--write", inputs.toString()});
            } catch (Exception expected) {
                rejected = true;
            }
            if (!rejected || !Files.readString(first).equals(original)) {
                throw new AssertionError("A failed batch partially modified source files");
            }
        } finally {
            try (var files = Files.walk(directory)) {
                for (var file : files.sorted(Comparator.reverseOrder()).toList()) Files.delete(file);
            }
        }
    }
}
