package ma.pharma;
import java.sql.*;
import java.nio.file.*;
import java.io.*;
import java.util.*;
public final class Db {
 private final String url,user,password;
 public Db(String url,String user,String password){this.url=url;this.user=user;this.password=password;}
 public static Db config() throws IOException {
  Properties p=new Properties(); Path file=Path.of(System.getProperty("pharma.config","config.properties"));
  if(Files.exists(file))try(var in=Files.newInputStream(file)){p.load(in);}
  String url=env("PHARMA_DB_URL",p.getProperty("db.url","jdbc:mysql://127.0.0.1:3306/pharma?serverTimezone=UTC"));
  String user=env("PHARMA_DB_USER",p.getProperty("db.user","pharma"));
  String pwd=env("PHARMA_DB_PASSWORD",p.getProperty("db.password",""));
  return new Db(url,user,pwd);
 }
 private static String env(String key,String fallback){return System.getenv().getOrDefault(key,fallback);}
 public Connection open() throws SQLException {return DriverManager.getConnection(url,user,password);}
 public void schema() throws Exception {try(Connection c=open();Statement s=c.createStatement();var in=Db.class.getResourceAsStream("/schema.sql")){
  for(String sql:new String(in.readAllBytes(),java.nio.charset.StandardCharsets.UTF_8).split(";")) if(!sql.isBlank())s.execute(sql);
 }}
 @FunctionalInterface public interface Work<T>{T run(Connection c)throws Exception;}
 public <T>T tx(Work<T> work)throws Exception {try(Connection c=open()){c.setAutoCommit(false);try{T t=work.run(c);c.commit();return t;}catch(Exception e){try{c.rollback();}catch(SQLException x){e.addSuppressed(x);}throw e;}}}
}
