package ma.pharma;
import static ma.pharma.Domain.*;
import static ma.pharma.PharmaService.*;
import javafx.fxml.FXML;
import javafx.animation.*;
import javafx.css.PseudoClass;
import javafx.util.Duration;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.geometry.*;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;
import java.util.*;
import java.math.*;
import java.time.*;
import java.nio.file.*;
import java.sql.SQLException;
public class MainController {
 @FXML private VBox menu,body; @FXML private Label identity,pageLabel,dateLabel,avatarLabel,roleLabel;
 private final Map<String,Button> navButtons=new LinkedHashMap<>();private static final PseudoClass CURRENT=PseudoClass.getPseudoClass("current");private ParallelTransition transition;
 private App app;private PharmaService s;private User user;
 private record Choice(long id,String label){public String toString(){return label;}}
 @FunctionalInterface interface Action{void run()throws Exception;}
 private void safe(Action a){try{a.run();}catch(Exception e){error(e);}}
 private void error(Exception e){String m=e.getMessage();if(e instanceof SQLException x){m=(x.getSQLState()!=null&&x.getSQLState().startsWith("23"))?"Valeur en double ou contrainte de données.":"Erreur MySQL : "+m;}new Alert(Alert.AlertType.ERROR,Objects.toString(m,e.getClass().getSimpleName())).showAndWait();}
 private void info(String text){new Alert(Alert.AlertType.INFORMATION,text).showAndWait();}
 private boolean confirm(String text){return new Alert(Alert.AlertType.CONFIRMATION,text,ButtonType.OK,ButtonType.CANCEL).showAndWait().orElse(ButtonType.CANCEL)==ButtonType.OK;}
 private Button button(String text,Action a){Button b=new Button(text);b.setOnAction(e->safe(a));return b;}
 private Button primary(String text,Action a){Button b=button(text,a);b.getStyleClass().add("primary");return b;}
 private void section(String text){Label l=new Label(text);l.getStyleClass().add("nav-section");menu.getChildren().add(l);}
 private void active(String key){navButtons.forEach((name,btn)->btn.pseudoClassStateChanged(CURRENT,name.equals(key)));}
 private void nav(String text,Action a){Button b=button(text,()->{a.run();active(text);});b.setGraphic(Icons.nav(text));b.getStyleClass().add("nav-button");b.setMaxWidth(Double.MAX_VALUE);b.setMinHeight(43);navButtons.put(text,b);menu.getChildren().add(b);}
 private void title(String t,String sub){
  if(transition!=null)transition.stop();body.setOpacity(1);body.setTranslateY(0);body.getChildren().clear();
  pageLabel.setText(t);String key=t.equals("Réception des lots")?"Réception":t.equals("Comptes utilisateurs")?"Comptes":t.equals("Tableau de bord")||t.startsWith("Produits en rupture")||t.equals("Stock bas")||t.equals("Péremption proche")||t.equals("Lots expirés")?"Tableau de bord":t;active(key);
  Label head=new Label(t);head.getStyleClass().add("heading");Label subtitle=new Label(sub);subtitle.getStyleClass().add("muted");subtitle.setWrapText(true);
  VBox intro=new VBox(4,head,subtitle);intro.getStyleClass().add("page-intro");body.getChildren().add(intro);
  if(body.getScene()!=null&&body.getScene().getWindow()!=null&&body.getScene().getWindow().isShowing()){
   FadeTransition fade=new FadeTransition(Duration.millis(125),body);fade.setFromValue(.82);fade.setToValue(1);
   TranslateTransition slide=new TranslateTransition(Duration.millis(125),body);slide.setFromY(3);slide.setToY(0);transition=new ParallelTransition(fade,slide);transition.play();
  }
 }
 private FlowPane bar(Node... nodes){FlowPane b=new FlowPane(9,9);b.getChildren().addAll(nodes);b.setAlignment(Pos.CENTER_LEFT);b.getStyleClass().add("toolbar-panel");b.setPrefWrapLength(900);return b;}
 private TextField input(String prompt){TextField t=new TextField();t.setPromptText(prompt);t.setPrefWidth(160);return t;}
 private TextField field(String value){TextField t=new TextField(value);t.setPrefWidth(190);return t;}
 private void add(Node... nodes){body.getChildren().addAll(nodes);}
 private Map<String,Object> selected(TableView<Map<String,Object>> t){var r=t.getSelectionModel().getSelectedItem();check(r!=null,"Sélectionnez une ligne.");return r;}
 private TableView<Map<String,Object>> table(List<Map<String,Object>> list,String... columns){
  TableView<Map<String,Object>> t=new TableView<>(FXCollections.observableArrayList(list));t.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);t.setPlaceholder(new Label("Aucun résultat"));
  for(int i=0;i<columns.length;i+=2){
   String k=columns[i];TableColumn<Map<String,Object>,String> col=new TableColumn<>(columns[i+1]);col.setCellValueFactory(r->new ReadOnlyStringWrapper(str(r.getValue(),k)));
   if(Set.of("etat","actif","type").contains(k))col.setCellFactory(v->new TableCell<>(){
    @Override protected void updateItem(String value,boolean empty){super.updateItem(value,empty);setText(null);setGraphic(null);if(empty||value==null)return;String label=value;String style="badge-muted";
     if(k.equals("actif")){boolean yes=value.equalsIgnoreCase("true")||value.equals("1");label=yes?"Actif":"Inactif";style=yes?"badge-ok":"badge-muted";}
     else if(value.equals("Vendable")||value.equals("RECEPTION"))style="badge-ok";
     else if(value.equals("Expiré")||value.equals("RETRAIT"))style="badge-danger";
     else if(value.equals("Bientôt expiré")||value.equals("CORRECTION"))style="badge-warning";
     Label chip=new Label(label);chip.getStyleClass().addAll("badge",style);setGraphic(chip);
    }
   });
   else if(Set.of("prix_vente","prix_unitaire","price","total","montant","q","qty","quantite","variation","physique","vendable","seuil").contains(k))col.setCellFactory(v->new TableCell<>(){
    {getStyleClass().add("amount");} @Override protected void updateItem(String value,boolean empty){super.updateItem(value,empty);setText(empty?null:value);}
   });
   if(k.equals("nom")||k.equals("libelle")||k.equals("raison_sociale"))col.setPrefWidth(195);
   t.getColumns().add(col);
  }t.setMinHeight(220);t.setPrefHeight(340);VBox.setVgrow(t,Priority.ALWAYS);return t;
 }
 private void items(TableView<Map<String,Object>> t,List<Map<String,Object>> rows){t.getItems().setAll(rows);}
 private int integer(TextField t,String name){try{return Integer.parseInt(t.getText().trim());}catch(Exception e){throw new IllegalArgumentException(name+" : entier requis.");}}
 private BigDecimal decimal(TextField t){try{return new BigDecimal(t.getText().trim().replace(',','.'));}catch(Exception e){throw new IllegalArgumentException("Prix : nombre requis.");}}
 private GridPane form(String[] labels,Node... fields){GridPane g=new GridPane();g.setHgap(12);g.setVgap(12);g.setPadding(new Insets(10));for(int i=0;i<labels.length;i++){g.add(new Label(labels[i]),0,i);g.add(fields[i],1,i);GridPane.setHgrow(fields[i],Priority.ALWAYS);}return g;}
 private void edit(String title,GridPane form,Action a){Dialog<ButtonType> dlg=new Dialog<>();dlg.setTitle(title);dlg.setHeaderText(title);dlg.getDialogPane().getStylesheets().add(getClass().getResource("style.css").toExternalForm());dlg.getDialogPane().setContent(form);dlg.getDialogPane().getButtonTypes().addAll(ButtonType.OK,ButtonType.CANCEL);Node ok=dlg.getDialogPane().lookupButton(ButtonType.OK);ok.getStyleClass().add("primary");ok.addEventFilter(javafx.event.ActionEvent.ACTION,e->{try{a.run();}catch(Exception x){error(x);e.consume();}});dlg.showAndWait();}
 private Choice choose(ComboBox<Choice> combo,String name){check(combo.getValue()!=null,name+" : sélection obligatoire.");return combo.getValue();}
 private ComboBox<Choice> choices(List<Map<String,Object>> list,String key){ComboBox<Choice> c=new ComboBox<>();for(var r:list)c.getItems().add(new Choice(id(r,"id"),key.equals("nom")?str(r,"code")+" - "+str(r,key):str(r,key)));c.setPromptText("Sélectionner");c.setPrefWidth(230);return c;}
 private void export(String suggested,PathAction a)throws Exception{FileChooser f=new FileChooser();f.setTitle("Enregistrer le PDF");f.setInitialFileName(suggested);f.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF","*.pdf"));var file=f.showSaveDialog(body.getScene().getWindow());if(file!=null){a.run(file.toPath());info("PDF enregistré : "+file.getName());}}
 @FunctionalInterface interface PathAction{void run(Path p)throws Exception;}
 public void init(App app,PharmaService service,User u)throws Exception{
  this.app=app;s=service;user=u;identity.setText(u.login());avatarLabel.setText(u.login().substring(0,1).toUpperCase(Locale.ROOT));roleLabel.setText(switch(u.role()){case ADMIN->"Administrateur";case RESPONSABLE->"Responsable";case AGENT->"Agent de vente";});
  dateLabel.setText(LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("dd MMM yyyy",Locale.FRENCH)));
  if(u.role()==Role.ADMIN){section("ADMINISTRATION");nav("Comptes",this::accounts);nav("Sauvegardes",this::backup);accounts();}
  else{section("ESPACE PRINCIPAL");nav("Tableau de bord",this::dashboard);nav("Caisse",this::cash);nav("Tickets",this::tickets);
   section("GESTION DU STOCK");nav("Catalogue",()->catalog(""));nav("Lots",()->lots(""));
   if(u.role()==Role.RESPONSABLE){nav("Fournisseurs",this::suppliers);nav("Réception",this::reception);nav("Inventaire",this::inventory);section("ANALYSES");nav("Rapports",this::reports);}dashboard();}
 }
 @FXML private void logout(){if(confirm("Se déconnecter ? Le panier non validé sera effacé."))safe(app::showLogin);}
 private boolean manager(){return user.role()==Role.RESPONSABLE;}
 private void dashboard()throws Exception{
  title("Tableau de bord","Disponibilité des produits et surveillance des lots");
  var p=s.products(user,"",false);var l=s.lots(user,"");
  var rupture=p.stream().filter(r->num(r,"vendable")==0).toList();var low=p.stream().filter(r->num(r,"vendable")>0&&num(r,"vendable")<=num(r,"seuil")).toList();
  var near=l.stream().filter(r->num(r,"quantite")>0&&str(r,"etat").equals("Bientôt expiré")).toList();var expired=l.stream().filter(r->num(r,"quantite")>0&&str(r,"etat").equals("Expiré")).toList();
  int physical=p.stream().mapToInt(r->num(r,"physique")).sum(),sellable=p.stream().mapToInt(r->num(r,"vendable")).sum();
  Label kicker=new Label("VUE D’ENSEMBLE  /  PHARMA");kicker.getStyleClass().add("hero-kicker");Label greeting=new Label("Votre pharmacie, en un coup d’œil.");greeting.getStyleClass().add("hero-title");greeting.setWrapText(true);
  Label stock=new Label(sellable+" boîtes vendables  ·  "+physical+" en stock physique  ·  "+p.size()+" produits actifs");stock.getStyleClass().add("hero-muted");stock.setWrapText(true);
  FlowPane actions=new FlowPane(8,8);actions.getChildren().add(button("＋  Nouvelle vente",this::cash));if(manager())actions.getChildren().add(button("↓  Réception",this::reception));
  VBox hero=new VBox(9,kicker,greeting,stock,actions);hero.getStyleClass().add("hero");
  FlowPane cards=new FlowPane(12,12);cards.setPrefWrapLength(950);cards.getChildren().addAll(metric("Ruptures",""+rupture.size(),"metric-danger",()->alertProducts("Produits en rupture",rupture)),metric("Stock bas",""+low.size(),"metric-warning",()->alertProducts("Stock bas",low)),metric("Péremption ≤ 30 j",""+near.size(),"metric-warning",()->alertLots("Péremption proche",near)),metric("Lots expirés",""+expired.size(),"metric-danger",()->alertLots("Lots expirés",expired)));
  if(manager()){BigDecimal sum=s.sales(user,LocalDate.now(),LocalDate.now(),"").stream().map(r->money(r,"total")).reduce(BigDecimal.ZERO,BigDecimal::add);cards.getChildren().add(metric("CA du jour",sum.setScale(2)+" MAD","metric-ok",this::reports));}
  Label overview=new Label("Alertes & indicateurs");overview.getStyleClass().add("section-title");Label section=new Label("Produits à surveiller");section.getStyleClass().add("section-title");var watch=new ArrayList<Map<String,Object>>(rupture);watch.addAll(low);add(hero,overview,cards,section,productTable(watch));
 }
 private VBox metric(String label,String val,String tone,Action a){Label tag=new Label(label);tag.getStyleClass().add("metric-label");Label n=new Label(val);n.getStyleClass().addAll("metric",tone);if(val.length()>10)n.setStyle("-fx-font-size:21px;");Button detail=button("Voir détail  →",a);detail.setMaxWidth(Double.MAX_VALUE);VBox v=new VBox(9,tag,n,detail);v.getStyleClass().addAll("card","metric-card");v.setPrefWidth(177);v.setMinWidth(165);return v;}
 private TableView<Map<String,Object>> productTable(List<Map<String,Object>> rows){return table(rows,"code","Code","nom","Produit","prix_vente","Prix MAD","physique","Physique","vendable","Vendable","seuil","Seuil","actif","Actif");}
 private TableView<Map<String,Object>> lotTable(List<Map<String,Object>> rows){return table(rows,"code","Code","nom","Produit","numero","Lot","date_peremption","Péremption","quantite","Boîtes","etat","État");}
 private void alertProducts(String name,List<Map<String,Object>> list){title(name,"Résultats du tableau de bord");add(button("Retour",this::dashboard),productTable(list));}
 private void alertLots(String name,List<Map<String,Object>> list){title(name,"Lots non vides");add(button("Retour",this::dashboard),lotTable(list));}
 private void catalog(String query)throws Exception{title("Catalogue","Rechercher, consulter et gérer les produits");TextField search=field(query);search.setPromptText("Code ou nom du produit");var t=productTable(s.products(user,query,manager()));Action refresh=()->items(t,s.products(user,search.getText(),manager()));search.setOnAction(e->safe(refresh));FlowPane toolbar=bar(search,button("Rechercher",refresh));if(manager())toolbar.getChildren().addAll(primary("Nouveau",()->productEdit(null,refresh)),button("Modifier",()->productEdit(selected(t),refresh)),button("Archiver",()->{var r=selected(t);if(confirm("Archiver "+str(r,"nom")+" ?")){s.archive(user,id(r,"id"));refresh.run();}}));add(toolbar,t);}
 private void productEdit(Map<String,Object> r,Action refresh){boolean n=r==null;TextField code=field(n?"":str(r,"code")),name=field(n?"":str(r,"nom")),form=field(n?"":str(r,"forme")),dose=field(n?"":str(r,"dosage")),pack=field(n?"":str(r,"conditionnement")),price=field(n?"":str(r,"prix_vente")),min=field(n?"0":str(r,"seuil"));edit(n?"Nouveau produit":"Modifier produit",form(new String[]{"Code","Nom","Forme","Dosage","Conditionnement","Prix de vente (MAD)","Seuil"},code,name,form,dose,pack,price,min),()->{s.saveProduct(user,n?null:id(r,"id"),code.getText(),name.getText(),form.getText(),dose.getText(),pack.getText(),decimal(price),integer(min,"Seuil"));refresh.run();});}
 private void lots(String q)throws Exception{title("Lots","Stock physique et dates de péremption");TextField search=field(q);var t=lotTable(s.lots(user,q));Action reload=()->items(t,s.lots(user,search.getText()));search.setOnAction(e->safe(reload));search.setPromptText("Code, nom ou numéro de lot");add(bar(search,button("Rechercher",reload)),t);}
 private void suppliers()throws Exception{title("Fournisseurs","Gestion des fiches et conservation des réceptions");var t=table(s.suppliers(user,true),"raison_sociale","Raison sociale","telephone","Téléphone","email","Courriel","actif","Actif");Action refresh=()->items(t,s.suppliers(user,true));add(bar(primary("Nouveau",()->supplierEdit(null,refresh)),button("Modifier",()->supplierEdit(selected(t),refresh)),button("Désactiver",()->{if(confirm("Désactiver ce fournisseur ?")){s.disableSupplier(user,id(selected(t),"id"));refresh.run();}})),t);}
 private void supplierEdit(Map<String,Object> r,Action refresh){boolean n=r==null;TextField name=field(n?"":str(r,"raison_sociale")),phone=field(n?"":str(r,"telephone")),email=field(n?"":str(r,"email"));edit("Fournisseur",form(new String[]{"Raison sociale","Téléphone","Courriel"},name,phone,email),()->{s.saveSupplier(user,n?null:id(r,"id"),name.getText(),phone.getText(),email.getText());refresh.run();});}
 private void reception()throws Exception{
  title("Réception des lots","Enregistrer un bon fournisseur avec contrôle des dates et du stock");
  ComboBox<Choice> supplier=choices(s.suppliers(user,false),"raison_sociale"),product=choices(s.products(user,"",false),"nom");TextField reference=input("Référence du bon"),lot=input("N° lot"),qty=input("Quantité"),price=input("Prix d'achat MAD");DatePicker date=new DatePicker(LocalDate.now().plusMonths(3));lot.setPrefWidth(110);qty.setPrefWidth(90);price.setPrefWidth(130);date.setPrefWidth(146);
  List<ReceptionLine> lines=new ArrayList<>();List<Map<String,Object>> data=new ArrayList<>();var t=table(data,"produit","Produit","lot","Lot","date","Péremption","qty","Quantité","price","Prix MAD");String[] token={UUID.randomUUID().toString()};boolean[] uncertain={false};
  Button addLine=primary("Ajouter ligne",()->{check(!uncertain[0],"Vérifiez d'abord l'opération en attente.");var p=choose(product,"Produit");int n=integer(qty,"Quantité");check(n>0,"Quantité positive requise.");check(date.getValue()!=null&&date.getValue().isAfter(LocalDate.now()),"Péremption future requise.");var unit=amount(decimal(price));required(lot.getText(),"Lot");lines.add(new ReceptionLine(p.id(),lot.getText(),date.getValue(),n,unit));data.add(Map.of("produit",p.label(),"lot",lot.getText(),"date",date.getValue(),"qty",n,"price",unit));items(t,data);qty.clear();lot.clear();price.clear();});
  Button remove=button("Retirer ligne",()->{check(!uncertain[0],"Opération en attente.");int i=t.getSelectionModel().getSelectedIndex();check(i>=0,"Sélectionnez une ligne.");lines.remove(i);data.remove(i);items(t,data);});
  Button validate=primary("Valider le bon",()->{check(!uncertain[0],"Vérifiez d'abord l'opération en attente.");Choice f=choose(supplier,"Fournisseur");required(reference.getText(),"Référence");check(!lines.isEmpty(),"Ajoutez une ligne.");if(!confirm("Confirmer le bon "+reference.getText()+" avec "+lines.size()+" ligne(s) ?"))return;try{long r=s.receive(user,f.id(),reference.getText(),List.copyOf(lines),token[0]);info("Réception n° "+r+" enregistrée.");reception();}catch(SQLException e){uncertain[0]=true;info("Connexion/écriture interrompue. Vérifiez le statut avant de réessayer.");}});
  Button verify=button("Vérifier opération",()->{Long id=s.findReceipt(user,token[0]);if(id!=null){info("Bon déjà enregistré : "+id);reception();}else{uncertain[0]=false;info("Aucun bon enregistré pour cette opération. Vous pouvez réessayer.");}});
  add(bar(new Label("Fournisseur"),supplier,reference),bar(product,lot,date,qty,price,addLine),t,bar(remove,validate,verify));
 }
 private void cash()throws Exception{
  title("Caisse","Panier de vente • lots proposés selon FEFO");TextField search=input("Code ou nom");ComboBox<Choice> product=choices(s.products(user,"",false),"nom");TextField qty=field("1");qty.setPrefWidth(70);
  List<CartLine> cart=new ArrayList<>();List<Map<String,Object>> rows=new ArrayList<>();var t=table(rows,"name","Produit","q","Quantité");t.setPlaceholder(new Label("Votre panier est vide. Recherchez un produit pour commencer."));Label total=new Label("0.00 MAD");total.getStyleClass().addAll("metric","metric-ok");Label count=new Label("0 article · 0 boîte");count.getStyleClass().add("muted");String[] token={UUID.randomUUID().toString()};boolean[] uncertain={false};
  Action calculate=()->{count.setText(cart.size()+" article(s) · "+cart.stream().mapToInt(CartLine::quantity).sum()+" boîte(s)");if(cart.isEmpty()){total.setText("0.00 MAD");return;}var al=s.preview(user,cart);BigDecimal sum=al.stream().map(a->a.price().multiply(BigDecimal.valueOf(a.quantity()))).reduce(BigDecimal.ZERO,BigDecimal::add);total.setText(sum.setScale(2)+" MAD");};
  Button find=button("Rechercher",()->{ComboBox<Choice> c=choices(s.products(user,search.getText(),false),"nom");product.getItems().setAll(c.getItems());if(product.getItems().size()==1)product.getSelectionModel().selectFirst();});search.setOnAction(e->find.fire());
  Button plus=primary("Ajouter",()->{check(!uncertain[0],"Vérifiez d'abord l'opération.");Choice c=choose(product,"Produit");int n=integer(qty,"Quantité");check(n>0,"Quantité positive requise.");List<CartLine> candidate=new ArrayList<>(cart);int old=-1;for(int i=0;i<cart.size();i++)if(cart.get(i).product()==c.id()){old=i;break;}if(old>=0)candidate.set(old,new CartLine(c.id(),Math.addExact(cart.get(old).quantity(),n)));else candidate.add(new CartLine(c.id(),n));s.preview(user,candidate);cart.clear();cart.addAll(candidate);if(old>=0)rows.set(old,Map.of("name",c.label(),"q",candidate.get(old).quantity()));else rows.add(Map.of("name",c.label(),"q",n));items(t,rows);calculate.run();});
  Button modify=button("Modifier quantité",()->{check(!uncertain[0],"Opération en attente.");int i=t.getSelectionModel().getSelectedIndex();check(i>=0,"Sélectionnez une ligne.");TextField n=field(""+cart.get(i).quantity());edit("Quantité",form(new String[]{"Nombre de boîtes"},n),()->{int v=integer(n,"Quantité");check(v>0,"Quantité positive requise.");var candidate=new ArrayList<>(cart);candidate.set(i,new CartLine(cart.get(i).product(),v));s.preview(user,candidate);cart.set(i,candidate.get(i));rows.set(i,Map.of("name",rows.get(i).get("name"),"q",v));items(t,rows);calculate.run();});});
  Button remove=button("Supprimer ligne",()->{check(!uncertain[0],"Opération en attente.");int i=t.getSelectionModel().getSelectedIndex();check(i>=0,"Sélectionnez une ligne.");cart.remove(i);rows.remove(i);items(t,rows);calculate.run();});
  Button preview=button("Lots proposés",()->{var sb=new StringBuilder();for(var a:s.preview(user,cart))sb.append(a.name()).append(" | lot ").append(a.lotNumber()).append(" | ").append(a.quantity()).append(" boîte(s)\n");info(sb.toString());});
  Button validate=primary("Valider la vente",()->{check(!uncertain[0],"Vérifiez d'abord l'opération.");var al=s.preview(user,cart);StringBuilder b=new StringBuilder("Confirmer cette vente ?\n");for(var a:al)b.append(a.name()).append(" • lot ").append(a.lotNumber()).append(" × ").append(a.quantity()).append("\n");if(!confirm(b.toString()))return;try{Sale sale=s.sell(user,List.copyOf(cart),token[0]);completedSale(sale);cash();}catch(SQLException e){uncertain[0]=true;info("Écriture interrompue. Vérifiez le statut de la vente avant toute nouvelle tentative.");}});
  Button verify=button("Vérifier opération",()->{Sale sale=s.findSale(user,token[0]);if(sale!=null){completedSale(sale);cash();}else{uncertain[0]=false;info("Aucune vente enregistrée pour cette opération. Vous pouvez réessayer.");}});
  Label cartTitle=new Label("Panier en cours");cartTitle.getStyleClass().add("section-title");
  VBox cartBox=new VBox(10,cartTitle,t,bar(modify,remove,preview));HBox.setHgrow(cartBox,Priority.ALWAYS);cartBox.setMinWidth(340);
  Label summaryTitle=new Label("RÉCAPITULATIF");summaryTitle.getStyleClass().add("eyebrow");Label summaryLabel=new Label("Total de la vente");summaryLabel.getStyleClass().add("field-label");Label fefo=new Label("FEFO automatique : priorité au lot vendable qui expire le plus tôt.");fefo.setWrapText(true);fefo.getStyleClass().add("muted");
  validate.setMaxWidth(Double.MAX_VALUE);verify.setMaxWidth(Double.MAX_VALUE);
  VBox summary=new VBox(14,summaryTitle,count,new Separator(),summaryLabel,total,validate,verify,new Separator(),fefo);summary.getStyleClass().add("card");summary.setMinWidth(220);summary.setPrefWidth(255);summary.setMaxWidth(275);
  HBox split=new HBox(16,cartBox,summary);split.setAlignment(Pos.TOP_LEFT);VBox.setVgrow(split,Priority.ALWAYS);
  add(bar(search,find,product,qty,plus),split);
 }
 private void completedSale(Sale sale){try{Path dir=DemoSetup.home().resolve("tickets");Files.createDirectories(dir);Path p=dir.resolve(sale.ticket()+".pdf");Pdf.ticket(s,user,sale.id(),p);info("Vente enregistrée : "+sale.total()+" MAD\nTicket PDF : "+p.toAbsolutePath());}catch(Exception e){info("Vente enregistrée : "+sale.ticket()+". Échec du PDF. Réimprimez depuis Tickets.");}}
 private void tickets()throws Exception{title("Tickets","Consulter et réimprimer les ventes enregistrées");DatePicker from=new DatePicker(LocalDate.now().minusDays(7)),to=new DatePicker(LocalDate.now());TextField search=input("N° ticket");var t=table(s.sales(user,from.getValue(),to.getValue(),""),"numero_ticket","Ticket","date_heure","Date","identifiant","Utilisateur","total","Total MAD");add(bar(from,to,search,button("Filtrer",()->{dates(from,to);items(t,s.sales(user,from.getValue(),to.getValue(),search.getText()));})),t,primary("Réimprimer PDF",()->{var r=selected(t);export(str(r,"numero_ticket")+".pdf",p->Pdf.ticket(s,user,id(r,"id"),p));}));}
 private void inventory()throws Exception{title("Inventaire","Comparer le comptage par lot et enregistrer les écarts");TextField search=input("Code, nom ou lot");var t=lotTable(s.lots(user,""));Action refresh=()->items(t,s.lots(user,search.getText()));add(bar(search,button("Rechercher",refresh)),t,bar(primary("Corriger le comptage",()->adjust(selected(t),false,refresh)),button("Retrait périmé",()->adjust(selected(t),true,refresh))));}
 private void adjust(Map<String,Object> r,boolean expired,Action refresh){TextField counted=field(""+num(r,"quantite")),reason=input("Motif obligatoire");edit("Lot "+str(r,"numero"),form(new String[]{"Stock compté après opération","Motif"},counted,reason),()->{s.correct(user,id(r,"id"),integer(counted,"Comptage"),reason.getText(),expired);refresh.run();});}
 private void dates(DatePicker a,DatePicker b){check(a.getValue()!=null&&b.getValue()!=null&&!a.getValue().isAfter(b.getValue()),"Période invalide.");}
 private void reports()throws Exception{
  title("Rapports","Ventes et mouvements, filtrés par produit et période");DatePicker from=new DatePicker(LocalDate.now().minusDays(7)),to=new DatePicker(LocalDate.now());TextField q=input("Code ou nom");var sales=table(List.of(),"numero_ticket","Ticket","date_heure","Date","libelle","Produit","numero","Lot","quantite","Boîtes","prix_unitaire","PU MAD","montant","Total MAD");var moves=table(List.of(),"date_heure","Date","code","Code","nom","Produit","numero","Lot","type","Type","variation","Écart","motif","Motif","identifiant","Auteur");Label total=new Label();TabPane tabs=new TabPane(new Tab("Ventes",sales),new Tab("Mouvements",moves));tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);VBox.setVgrow(tabs,Priority.ALWAYS);Action refresh=()->{dates(from,to);items(sales,s.saleReport(user,from.getValue(),to.getValue(),q.getText()));items(moves,s.movements(user,from.getValue(),to.getValue(),q.getText()));BigDecimal sum=sales.getItems().stream().map(r->money(r,"montant")).reduce(BigDecimal.ZERO,BigDecimal::add);total.setText("Ventes : "+sum.setScale(2)+" MAD • "+sales.getItems().stream().mapToInt(r->num(r,"quantite")).sum()+" boîte(s)");};refresh.run();add(bar(from,to,q,button("Filtrer",refresh),primary("Exporter PDF",()->{refresh.run();export("rapport-pharma.pdf",p->{List<String> lines=new ArrayList<>();lines.add("Période : "+from.getValue()+" au "+to.getValue());lines.add(total.getText());lines.add("VENTES : Ticket | Date | Produit | Lot | Qté | PU | Montant");lines.addAll(Pdf.rows(sales.getItems()));lines.add("MOUVEMENTS : Date | Code | Produit | Lot | Type | Écart | Motif | Auteur");lines.addAll(Pdf.rows(moves.getItems()));Pdf.write(p,"Rapport",lines);});})),total,tabs);
 }
 private void accounts()throws Exception{title("Comptes utilisateurs","Administration des accès et réinitialisation des mots de passe");var t=table(s.accounts(user),"identifiant","Identifiant","role","Rôle","actif","Actif");Action refresh=()->items(t,s.accounts(user));add(bar(primary("Créer compte",()->accountEdit(null,refresh)),button("Modifier / désactiver / réinitialiser",()->accountEdit(selected(t),refresh))),t);}
 private void accountEdit(Map<String,Object> r,Action refresh){boolean n=r==null;TextField login=field(n?"":str(r,"identifiant"));PasswordField pwd=new PasswordField();pwd.setPromptText(n?"Mot de passe":"Laisser vide pour conserver");ComboBox<Role> role=new ComboBox<>(FXCollections.observableArrayList(Role.values()));role.setValue(n?Role.AGENT:Role.valueOf(str(r,"role")));CheckBox active=new CheckBox("Compte actif");active.setSelected(n||Boolean.parseBoolean(str(r,"actif")));edit("Compte",form(new String[]{"Identifiant","Rôle","Mot de passe","État"},login,role,pwd,active),()->{s.account(user,n?null:id(r,"id"),login.getText(),role.getValue(),pwd.getText(),active.isSelected());refresh.run();});}
 private void backup()throws Exception{title("Sauvegardes","Sauvegarde locale MySQL avec mysqldump");s.authorizeBackup(user);add(new Label("Le script backup.ps1 permet une sauvegarde quotidienne.\nLa restauration est documentée sur une base de test séparée."),primary("Sauvegarder maintenant",()->{s.authorizeBackup(user);Path path=DemoSetup.backup();info("Sauvegarde : "+path);}));
 }
}
