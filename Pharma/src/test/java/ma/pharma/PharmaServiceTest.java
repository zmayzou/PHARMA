package ma.pharma;
import static ma.pharma.Domain.*;
import static ma.pharma.PharmaService.*;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.*;
import java.math.*;
import java.time.*;
import java.util.*;
import java.nio.file.*;
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class PharmaServiceTest {
 static PharmaService s;static User agent,resp,admin;static long alpha,beta,gamma,supplier;static Db db;
 @BeforeAll static void init()throws Exception{
  String url=System.getenv("PHARMA_TEST_URL");Assumptions.assumeTrue(url!=null&&url.contains("/pharma_recette_"),"Base de recette MySQL dédiée obligatoire.");
  db=new Db(url,System.getenv("PHARMA_TEST_USER"),System.getenv("PHARMA_TEST_PASSWORD"));db.schema();s=new PharmaService(db);s.bootstrapDemo();
  agent=s.login("agent","Agent2026!");resp=s.login("responsable","Resp2026!");admin=s.login("admin","Admin2026!");
  alpha=id(s.products(resp,"DEMO001",false).getFirst(),"id");beta=id(s.products(resp,"DEMO002",false).getFirst(),"id");gamma=id(s.products(resp,"DEMO003",false).getFirst(),"id");supplier=id(s.suppliers(resp,false).getFirst(),"id");
 }
 static int stock(long p,String key)throws Exception{return num(s.products(resp,"",false).stream().filter(r->id(r,"id")==p).findFirst().orElseThrow(),key);}
 static String token(){return UUID.randomUUID().toString();}
 @Test @Order(1) void t01_access()throws Exception{
  long lot=id(s.lots(resp,"EXP").getFirst(),"id");assertThrows(IllegalArgumentException.class,()->s.correct(agent,lot,0,"test",true));assertEquals(13,stock(alpha,"physique"));
  assertThrows(IllegalArgumentException.class,()->s.sell(admin,List.of(new CartLine(alpha,1)),token()));
  s.account(admin,null,"inactive",Role.AGENT,"Test2026!",false);assertThrows(IllegalArgumentException.class,()->s.login("inactive","Test2026!"));
 }
 @Test @Order(2) void t02_reception()throws Exception{
  var lines=List.of(new ReceptionLine(beta,"RECU",LocalDate.now().plusDays(60),10,new BigDecimal("4.50")));int before=stock(beta,"physique");String key=token();long rid=s.receive(resp,supplier,"BON10",lines,key);assertEquals(rid,s.receive(resp,supplier,"BON10",lines,key));assertThrows(IllegalArgumentException.class,()->s.receive(resp,supplier,"BON10",lines,token()));assertEquals(before+10,stock(beta,"physique"));
  assertThrows(IllegalArgumentException.class,()->s.receive(resp,supplier,"CONFLIT",List.of(new ReceptionLine(beta,"RECU",LocalDate.now().plusDays(61),2,BigDecimal.ONE)),token()));assertEquals(before+10,stock(beta,"physique"));
 }
 @Test @Order(3) void t03_expiry()throws Exception{
  assertThrows(IllegalArgumentException.class,()->s.receive(resp,supplier,"AUJ",List.of(new ReceptionLine(gamma,"AUJ",LocalDate.now(),1,BigDecimal.ONE)),token()));
  db.tx(c->{Dao.insert(c,"INSERT INTO lot(produit_id,numero,date_peremption,quantite) VALUES(?,?,?,?)",gamma,"AUJ",LocalDate.now(),1);return null;});
  s.receive(resp,supplier,"FUTUR",List.of(new ReceptionLine(gamma,"J30",LocalDate.now().plusDays(30),1,BigDecimal.ONE),new ReceptionLine(gamma,"J31",LocalDate.now().plusDays(31),1,BigDecimal.ONE)),token());
  var lots=s.lots(resp,"DEMO003");assertEquals("Expiré",str(lots.get(0),"etat"));assertEquals("Bientôt expiré",str(lots.get(1),"etat"));assertEquals("Vendable",str(lots.get(2),"etat"));assertEquals(2,stock(gamma,"vendable"));
 }
 @Test @Order(4) void t04_fefo_ticket()throws Exception{
  var cart=List.of(new CartLine(alpha,5));var preview=s.preview(agent,cart);assertEquals(2,preview.size());assertEquals("A",preview.get(0).lotNumber());assertEquals(3,preview.get(0).quantity());assertEquals("B",preview.get(1).lotNumber());assertEquals(2,preview.get(1).quantity());
  String key=token();Sale sale=s.sell(agent,cart,key);assertEquals(new BigDecimal("125.00"),sale.total());assertEquals(sale.id(),s.sell(agent,cart,key).id());assertEquals(8,stock(alpha,"physique"));assertEquals(6,stock(alpha,"vendable"));assertEquals(6,num(s.products(resp,"DEMO001",false).getFirst(),"seuil"));assertEquals(2,s.ticketLines(agent,sale.id()).size());Path ticket=Path.of("target","test-ticket.pdf");Pdf.ticket(s,agent,sale.id(),ticket);assertTrue(Files.size(ticket)>100);
 }
 @Test @Order(5) void t05_atomic_failure()throws Exception{int a=stock(alpha,"physique"),b=stock(beta,"physique");int count=s.sales(resp,LocalDate.now(),LocalDate.now(),"").size();assertThrows(IllegalArgumentException.class,()->s.sell(agent,List.of(new CartLine(beta,1),new CartLine(alpha,7)),token()));assertEquals(a,stock(alpha,"physique"));assertEquals(b,stock(beta,"physique"));assertEquals(count,s.sales(resp,LocalDate.now(),LocalDate.now(),"").size());}
 @Test @Order(6) void t06_trace()throws Exception{long lot=id(s.lots(resp,"EXP").getFirst(),"id");int before=stock(alpha,"physique"),available=stock(alpha,"vendable");s.correct(resp,lot,0,"Retrait test expiré",true);assertEquals(before-2,stock(alpha,"physique"));assertEquals(available,stock(alpha,"vendable"));assertTrue(s.movements(resp,LocalDate.now(),LocalDate.now(),"DEMO001").stream().anyMatch(r->str(r,"motif").equals("Retrait test expiré")&&str(r,"identifiant").equals("responsable")&&num(r,"variation")==-2));}
 @Test @Order(8) void t08_performance()throws Exception{
  db.tx(c->{try(var p=c.prepareStatement("INSERT INTO produit(code,nom,forme,dosage,conditionnement,prix_vente,seuil) VALUES(?,?,?,?,?,?,?)")){for(int i=0;i<5000;i++){p.setString(1,"PERF-"+i);p.setString(2,"Fictif "+i);p.setString(3,"Démo");p.setString(4,"Démo");p.setString(5,"Boîte");p.setBigDecimal(6,BigDecimal.ONE);p.setInt(7,0);p.addBatch();}p.executeBatch();}return null;});
  long max=0;for(int i=0;i<10;i++){long start=System.nanoTime();var result=s.products(resp,"PERF-"+(4999-i),false);long elapsed=(System.nanoTime()-start)/1000000;max=Math.max(max,elapsed);assertEquals(1,result.size());assertTrue(elapsed<2000,"Recherche : "+elapsed+"ms");}System.out.println("T08 max "+max+" ms");
 }
}
