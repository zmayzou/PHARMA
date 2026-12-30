package ma.pharma;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class PasswordTest{@Test void hash(){String h=Password.hash("Motdepasse2026!");assertTrue(Password.verify("Motdepasse2026!",h));assertFalse(Password.verify("incorrect",h));assertNotEquals(h,Password.hash("Motdepasse2026!"));}}
