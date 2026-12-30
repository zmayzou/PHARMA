package ma.pharma;
import java.security.*;
import java.util.*;
import java.nio.charset.StandardCharsets;
import org.bouncycastle.crypto.generators.Argon2BytesGenerator;
import org.bouncycastle.crypto.params.Argon2Parameters;
public final class Password {
 private static byte[] digest(String pwd,byte[] salt){
  var g=new Argon2BytesGenerator();g.init(new Argon2Parameters.Builder(Argon2Parameters.ARGON2_id).withVersion(Argon2Parameters.ARGON2_VERSION_13).withMemoryAsKB(65536).withIterations(3).withParallelism(1).withSalt(salt).build());
  byte[] out=new byte[32];g.generateBytes(pwd.getBytes(StandardCharsets.UTF_8),out);return out;
 }
 public static String hash(String pwd){if(pwd==null||pwd.length()<8)throw new IllegalArgumentException("Mot de passe : 8 caractères minimum.");byte[] salt=new byte[16];new SecureRandom().nextBytes(salt);return "argon2id$"+Base64.getEncoder().encodeToString(salt)+"$"+Base64.getEncoder().encodeToString(digest(pwd,salt));}
 public static boolean verify(String pwd,String encoded){try{String[] parts=encoded.split("\\$");return parts.length==3&&parts[0].equals("argon2id")&&MessageDigest.isEqual(Base64.getDecoder().decode(parts[2]),digest(pwd,Base64.getDecoder().decode(parts[1])));}catch(Exception e){return false;}}
}
