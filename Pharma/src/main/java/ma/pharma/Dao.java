package ma.pharma;
import java.sql.*;
import java.util.*;
public final class Dao {
 private Dao(){}
 static PreparedStatement prepare(Connection c,String sql,Object... params)throws SQLException{
  PreparedStatement s=c.prepareStatement(sql);for(int i=0;i<params.length;i++)s.setObject(i+1,params[i]);return s;
 }
 public static List<Map<String,Object>> rows(Connection c,String sql,Object... args)throws SQLException{
  try(var s=prepare(c,sql,args);var r=s.executeQuery()){List<Map<String,Object>> result=new ArrayList<>();var m=r.getMetaData();while(r.next()){Map<String,Object> row=new LinkedHashMap<>();for(int i=1;i<=m.getColumnCount();i++)row.put(m.getColumnLabel(i),r.getObject(i));result.add(row);}return result;}
 }
 public static Map<String,Object> one(Connection c,String sql,Object... args)throws SQLException{var a=rows(c,sql,args);return a.isEmpty()?null:a.getFirst();}
 public static int update(Connection c,String sql,Object... args)throws SQLException{try(var s=prepare(c,sql,args)){return s.executeUpdate();}}
 public static long insert(Connection c,String sql,Object... args)throws SQLException{
  try(var s=c.prepareStatement(sql,Statement.RETURN_GENERATED_KEYS)){for(int i=0;i<args.length;i++)s.setObject(i+1,args[i]);s.executeUpdate();try(var r=s.getGeneratedKeys()){if(!r.next())throw new SQLException("Identifiant non créé");return r.getLong(1);}}
 }
}
