package frc.robot;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/**
 * Every .java file must compile the same way on every computer. This file is saved as UTF-8, where
 * the em dash below is three bytes. If the compiler reads the file in another encoding, those three
 * bytes turn into three different characters.
 */
class SourceEncodingTest {
    @Test
    void anEmDashCompilesAsOneCharacter() {
        // Catches sources read as Windows-1252 (JDK 17 on Windows, when the build sets no encoding):
        // the dash then compiles into three characters, a-circumflex, euro sign and a quote mark.
        String dash = "—";
        assertEquals(1, dash.length(), "the em dash compiled into " + dash.length() + " characters");
        assertEquals(0x2014, (int) dash.charAt(0), "the character is not an em dash (U+2014)");
    }
}
