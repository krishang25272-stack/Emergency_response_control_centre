import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.io.UnsupportedEncodingException;

public class ConsoleCapture {
    private PrintStream original;
    private ByteArrayOutputStream buffer;

    public void begin() {
        if (original != null) return;
        original = System.out;
        buffer = new ByteArrayOutputStream();
        try {
            System.setOut(new PrintStream(buffer, true, "UTF-8"));
        } catch (UnsupportedEncodingException e) {
            System.setOut(new PrintStream(buffer, true));
        }
    }

    // Always restore the original stream, including after a model exception.
    public String end() {
        if (original == null) return "";
        System.out.flush();
        System.setOut(original);
        original = null;
        try {
            return buffer.toString("UTF-8");
        } catch (UnsupportedEncodingException e) {
            return buffer.toString();
        }
    }
}
