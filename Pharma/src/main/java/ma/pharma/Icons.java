package ma.pharma;
import javafx.scene.Node;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.SVGPath;
final class Icons {
 private Icons(){}
 static Node nav(String key) {
  String path=switch(key){
   case "Tableau de bord" -> "M3 3 H10 V10 H3 Z M14 3 H21 V10 H14 Z M3 14 H10 V21 H3 Z M14 14 H21 V21 H14 Z";
   case "Catalogue" -> "M4 4 H20 V20 H4 Z M4 10 H20 M10 10 V20";
   case "Lots" -> "M3 7 L12 2 L21 7 L12 12 Z M3 7 V17 L12 22 L21 17 V7 M12 12 V22";
   case "Caisse" -> "M4 4 H6 L8 15 H19 L22 7 H7 M9 20 A1 1 0 1 0 9 19.9 M18 20 A1 1 0 1 0 18 19.9";
   case "Tickets" -> "M5 3 H19 V21 L16 19 L12 21 L8 19 L5 21 Z M8 8 H16 M8 12 H16";
   case "Fournisseurs" -> "M3 7 H15 V17 H3 Z M15 10 H19 L22 14 V17 H15 M6 17 A2 2 0 1 0 6 21 A2 2 0 1 0 6 17 M18 17 A2 2 0 1 0 18 21 A2 2 0 1 0 18 17";
   case "Réception" -> "M4 12 V20 H20 V12 M12 2 V15 M7 10 L12 15 L17 10";
   case "Inventaire" -> "M7 4 H17 V7 H7 Z M6 6 H4 V21 H20 V6 H18 M8 12 L10 14 L16 9 M8 18 H16";
   case "Rapports" -> "M3 3 V21 H21 M7 17 V12 M12 17 V8 M17 17 V5";
   case "Comptes" -> "M12 3 A4 4 0 1 0 12 11 A4 4 0 1 0 12 3 M4 21 V18 Q4 14 9 14 H15 Q20 14 20 18 V21";
   default -> "M4 4 H20 V20 H4 Z M8 4 V11 H16 V4 M8 20 V15 H16 V20";
  };
  SVGPath svg=new SVGPath();svg.setContent(path);svg.getStyleClass().add("nav-icon");svg.setScaleX(.77);svg.setScaleY(.77);
  StackPane box=new StackPane(svg);box.setMinSize(20,20);box.setPrefSize(20,20);box.setMaxSize(20,20);return box;
 }
}
