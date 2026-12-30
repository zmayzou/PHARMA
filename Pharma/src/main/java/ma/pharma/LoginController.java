package ma.pharma;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.concurrent.Task;
public class LoginController {
 @FXML private TextField login; @FXML private PasswordField password; @FXML private Label error; private App app; private PharmaService service;private boolean busy;
 public void init(App app,PharmaService service){this.app=app;this.service=service;}
 @FXML private void connect(){
  if(busy)return;String name=login.getText(),secret=password.getText();if(name.isBlank()||secret.isBlank()){error.setText("Renseignez votre identifiant et votre mot de passe.");return;}
  busy=true;login.setDisable(true);password.setDisable(true);error.setText("Connexion en cours…");
  Task<Domain.User> task=new Task<>(){protected Domain.User call()throws Exception{return service.login(name,secret);}};
  task.setOnSucceeded(e->{try{app.showMain(task.getValue());password.clear();}catch(Exception x){error.setText("Connexion refusée : "+x.getMessage());}finally{busy=false;login.setDisable(false);password.setDisable(false);}});
  task.setOnFailed(e->{busy=false;login.setDisable(false);password.setDisable(false);password.clear();error.setText("Connexion refusée : "+task.getException().getMessage());});
  Thread thread=new Thread(task,"pharma-auth");thread.setDaemon(true);thread.start();
 }
}
