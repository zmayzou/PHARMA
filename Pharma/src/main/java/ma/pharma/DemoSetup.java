package ma.pharma;
import java.nio.file.*;
import java.io.*;
import java.net.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
public final class DemoSetup {
 private static Path home;
 public static Path home(){if(home!=null)return home;Path cwd=Path.of("").toAbsolutePath();String exe=System.getProperty("jpackage.app-path");if(exe!=null){Path app=Path.of(exe).toAbsolutePath().getParent();if(app!=null&&app.getParent()!=null&&app.getParent().getFileName().toString().equals("dist"))cwd=app.getParent().getParent();}home=cwd;return home;}
 private static Path local(){return home().resolve(".local");}
 private static Path findMysql()throws Exception{
  String env=System.getenv("PHARMA_MYSQL_HOME");if(env!=null&&Files.isRegularFile(Path.of(env,"bin","mysqld.exe")))return Path.of(env);
  Path wamp=Path.of("C:/wamp64/bin/mysql");if(Files.isDirectory(wamp))try(var list=Files.list(wamp)){var found=list.filter(p->Files.isRegularFile(p.resolve("bin/mysqld.exe"))).sorted(Comparator.reverseOrder()).findFirst();if(found.isPresent())return found.get();}
  throw new IOException("MySQL 8 introuvable : installez MySQL 8 ou indiquez PHARMA_MYSQL_HOME.");
 }
 private static int exec(List<String> args,Path log)throws Exception{Process p=new ProcessBuilder(args).redirectErrorStream(true).redirectOutput(ProcessBuilder.Redirect.appendTo(log.toFile())).start();return p.waitFor();}
 private static boolean ready(Path mysql)throws Exception{Path cfg=local().resolve("client.cnf");if(!Files.exists(cfg))return false;Process p=new ProcessBuilder(mysql.resolve("bin/mysql.exe").toString(),"--defaults-extra-file="+cfg,"--connect-timeout=2","-e","SELECT DATABASE()").redirectErrorStream(true).redirectOutput(ProcessBuilder.Redirect.DISCARD).start();return p.waitFor()==0;}
 private static boolean portBusy(){try(Socket socket=new Socket()){socket.connect(new InetSocketAddress("127.0.0.1",33327),500);return true;}catch(IOException e){return false;}}
 public static boolean prepare()throws Exception{
  Path config=home().resolve("config.properties");System.setProperty("pharma.config",config.toString());Path dir=local(),cfg=dir.resolve("client.cnf"),data=dir.resolve("mysql-data");
  if(Files.exists(config)&&!Files.exists(cfg))return false; // external DB configuration
  Path mysql=findMysql();Files.createDirectories(dir);if(ready(mysql))return true;if(portBusy())throw new IOException("Port 33327 occupé par un autre serveur. Aucune modification effectuée.");
  Path server=mysql.resolve("bin/mysqld.exe"),log=dir.resolve("mysql.log"),init=dir.resolve("init.sql");
  if(!Files.isDirectory(data.resolve("mysql"))){
   if(Files.exists(config))throw new IOException("Configuration existante, initialisation interrompue. Vérifiez .local.");
   Files.createDirectories(data);
   int code=exec(List.of(server.toString(),"--no-defaults","--initialize-insecure","--basedir="+mysql,"--datadir="+data,"--log-error="+log),dir.resolve("setup.log"));if(code!=0)throw new IOException("Initialisation MySQL échouée. Consultez .local/mysql.log");
   String pwd=UUID.randomUUID().toString().replace("-","")+UUID.randomUUID().toString().replace("-",""),root=UUID.randomUUID().toString().replace("-","")+UUID.randomUUID().toString().replace("-","");
   Files.writeString(init,"ALTER USER 'root'@'localhost' IDENTIFIED BY '"+root+"';\nCREATE DATABASE IF NOT EXISTS pharma CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;\nCREATE USER IF NOT EXISTS 'pharma'@'127.0.0.1' IDENTIFIED BY '"+pwd+"';\nGRANT ALL PRIVILEGES ON pharma.* TO 'pharma'@'127.0.0.1';\n");
   Files.writeString(config,"db.url=jdbc:mysql://127.0.0.1:33327/pharma?serverTimezone=UTC&allowPublicKeyRetrieval=true&sslMode=DISABLED\ndb.user=pharma\ndb.password="+pwd+"\n");
   Files.writeString(cfg,"[client]\nhost=127.0.0.1\nport=33327\nuser=pharma\npassword="+pwd+"\nprotocol=TCP\n");Files.writeString(dir.resolve("root.cnf"),"[client]\nhost=127.0.0.1\nport=33327\nuser=root\npassword="+root+"\nprotocol=TCP\n");
  }
  var args=new ArrayList<>(List.of(server.toString(),"--no-defaults","--basedir="+mysql,"--datadir="+data,"--port=33327","--bind-address=127.0.0.1","--mysqlx=0","--log-error="+log));if(Files.exists(init))args.add("--init-file="+init);
  Process p=new ProcessBuilder(args).redirectErrorStream(true).redirectOutput(ProcessBuilder.Redirect.appendTo(dir.resolve("setup.log").toFile())).start();Files.writeString(dir.resolve("mysql.pid"),Long.toString(p.pid()));
  for(int i=0;i<50;i++){Thread.sleep(500);if(ready(mysql)){Files.deleteIfExists(init);return true;}if(!p.isAlive())break;}
  throw new IOException("MySQL PHARMA n'a pas démarré. Consultez .local/mysql.log.");
 }
 public static Path backup()throws Exception{
  Path mysql=findMysql(),dir=local().resolve("backups"),cfg=local().resolve("client.cnf");if(!Files.exists(cfg))throw new IOException("Configurez .local/client.cnf pour la sauvegarde.");Files.createDirectories(dir);Path target=dir.resolve("pharma_"+LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HHmmss"))+".sql");
  int status=exec(List.of(mysql.resolve("bin/mysqldump.exe").toString(),"--defaults-extra-file="+cfg,"--single-transaction","--no-tablespaces","--set-gtid-purged=OFF","--result-file="+target,"pharma"),local().resolve("backup.log"));if(status!=0)throw new IOException("Sauvegarde échouée, voir .local/backup.log.");return target;
 }
 public static void dailyBackup()throws Exception{Path dir=local().resolve("backups");if(Files.isDirectory(dir))try(var list=Files.list(dir)){if(list.anyMatch(p->p.getFileName().toString().startsWith("pharma_"+LocalDate.now())))return;}backup();}
}
