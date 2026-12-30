package ma.pharma;
import java.math.BigDecimal;
import java.time.LocalDate;
public final class Domain {
 public enum Role{AGENT,RESPONSABLE,ADMIN}
 public record User(long id,String login,Role role){}
 public record ReceptionLine(long product,String lot,LocalDate expiry,int quantity,BigDecimal price){}
 public record CartLine(long product,int quantity){}
 public record Allocation(long lot,long product,String lotNumber,String name,int quantity,BigDecimal price){}
 public record Sale(long id,String ticket,BigDecimal total){}
}
