package ma.pharma;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.stage.Stage;
public class App extends Application{
 private Stage stage;private PharmaService service;
 public void start(Stage stage){this.stage=stage;stage.setTitle("PHARMA | Gestion de pharmacie");stage.setMinWidth(950);stage.setMinHeight(630);try{boolean demo=DemoSetup.prepare();Db db=Db.config();db.schema();service=new PharmaService(db);if(demo||"1".equals(System.getenv("PHARMA_DEMO")))service.bootstrapDemo();showLogin();stage.show();if(demo){Thread t=new Thread(()->{try{DemoSetup.dailyBackup();}catch(Exception e){System.err.println("Sauvegarde quotidienne : "+e.getMessage());}},"backup-daily");t.setDaemon(true);t.start();}}catch(Exception e){new Alert(Alert.AlertType.ERROR,"Connexion à MySQL impossible. Vérifiez le serveur et config.properties.\n"+e.getMessage()).showAndWait();javafx.application.Platform.exit();}}
 public void showLogin()throws Exception{var f=new FXMLLoader(getClass().getResource("login.fxml"));Scene scene=new Scene(f.load(),1100,720);scene.getStylesheets().add(getClass().getResource("style.css").toExternalForm());f.<LoginController>getController().init(this,service);stage.setScene(scene);}
 public void showMain(Domain.User user)throws Exception{var f=new FXMLLoader(getClass().getResource("main.fxml"));Scene scene=new Scene(f.load(),1280,800);scene.getStylesheets().add(getClass().getResource("style.css").toExternalForm());f.<MainController>getController().init(this,service,user);stage.setScene(scene);}
 public static void main(String[] args){launch(args);}
}
