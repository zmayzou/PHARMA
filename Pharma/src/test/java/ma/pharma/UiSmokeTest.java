package ma.pharma;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.nio.file.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assumptions;
import static org.junit.jupiter.api.Assertions.*;
class UiSmokeTest {
 static void snapshot(Scene scene,String name)throws Exception{scene.getRoot().applyCss();scene.getRoot().layout();var image=scene.snapshot(null);int w=(int)image.getWidth(),h=(int)image.getHeight();var out=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB);var reader=image.getPixelReader();int[] data=new int[w*h];reader.getPixels(0,0,w,h,javafx.scene.image.PixelFormat.getIntArgbInstance(),data,0,w);out.setRGB(0,0,w,h,data,0,w);ImageIO.write(out,"png",Path.of("target",name+".png").toFile());}
 static Scene scene(Parent p,double w,double h){Scene scene=new Scene(p,w,h);scene.getStylesheets().add(App.class.getResource("style.css").toExternalForm());return scene;}
 @Test void allScreensLoad() throws Exception{
  Assumptions.assumeTrue("1".equals(System.getenv("PHARMA_UI_SMOKE")),"Test graphique local explicite.");
  FutureTask<Void> work=new FutureTask<>(()->{
   var service=new PharmaService(Db.config());
   Parent login=new FXMLLoader(App.class.getResource("login.fxml")).load();assertNotNull(login);snapshot(scene(login,1100,720),"preview-login");
   for(String[] profile:new String[][]{{"agent","Agent2026!"},{"responsable","Resp2026!"},{"admin","Admin2026!"}}){
    var user=service.login(profile[0],profile[1]);var loader=new FXMLLoader(App.class.getResource("main.fxml"));Parent main=loader.load();assertNotNull(main);Scene view=scene(main,1280,800);MainController c=loader.getController();c.init(new App(),service,user);
    String[] views=switch(user.role()){
     case AGENT->new String[]{"dashboard","catalog","lots","cash","tickets"};
     case RESPONSABLE->new String[]{"dashboard","catalog","lots","cash","tickets","suppliers","reception","inventory","reports"};
     case ADMIN->new String[]{"accounts","backup"};
    };
    for(String name:views){boolean query=name.equals("catalog")||name.equals("lots");var method=query?MainController.class.getDeclaredMethod(name,String.class):MainController.class.getDeclaredMethod(name);method.setAccessible(true);if(query)method.invoke(c,"");else method.invoke(c);view.getRoot().applyCss();view.getRoot().layout();if(profile[0].equals("responsable")&&(name.equals("dashboard")||name.equals("cash")||name.equals("catalog")))snapshot(view,"preview-"+name);System.out.println("UI "+profile[0]+" / "+name+" OK");}
   }return null;
  });
  Platform.startup(work);
  try{work.get(60,TimeUnit.SECONDS);}finally{Platform.exit();}
 }
}
