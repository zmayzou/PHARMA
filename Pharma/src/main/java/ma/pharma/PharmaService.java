package ma.pharma;
import static ma.pharma.Dao.*;
import static ma.pharma.Domain.*;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.*;
import java.math.*;
import java.util.*;
public final class PharmaService {
 public final Db db;
 public PharmaService(Db db){this.db=db;}
 public static long id(Map<String,Object> r,String k){return ((Number)r.get(k)).longValue();}
 public static int num(Map<String,Object> r,String k){return ((Number)r.get(k)).intValue();}
 public static String str(Map<String,Object> r,String k){return Objects.toString(r.get(k),"");}
 public static BigDecimal money(Map<String,Object> r,String k){return new BigDecimal(str(r,k)).setScale(2);}
 static void check(boolean ok,String msg){if(!ok)throw new IllegalArgumentException(msg);}
 static String required(String s,String field){check(s!=null&&!s.isBlank(),field+" : obligatoire.");return s.trim();}
 static BigDecimal amount(BigDecimal p){check(p!=null&&p.signum()>=0,"Prix : montant positif ou nul requis.");check(p.scale()<=2&&p.compareTo(new BigDecimal("9999999999.99"))<=0,"Prix : maximum 2 décimales.");return p.setScale(2);}
 static boolean active(Map<String,Object> r){return r!=null&&(Boolean.TRUE.equals(r.get("actif"))||"1".equals(str(r,"actif")));}
 static User require(Connection c,User u,Role... allowed)throws Exception{
  check(u!=null,"Connexion requise.");var row=one(c,"SELECT role,actif,identifiant FROM utilisateur WHERE id=?",u.id());
  check(active(row),"Compte désactivé.");Role role=Role.valueOf(str(row,"role"));
  check(Arrays.asList(allowed).contains(role),"Accès refusé pour ce rôle.");return new User(u.id(),str(row,"identifiant"),role);
 }
 public User login(String login,String password)throws Exception{
  try(var c=db.open()){var r=one(c,"SELECT * FROM utilisateur WHERE identifiant=?",required(login,"Identifiant"));
   check(active(r)&&Password.verify(password,str(r,"mot_de_passe_hache")),"Identifiant ou mot de passe incorrect, ou compte inactif.");
   return new User(id(r,"id"),str(r,"identifiant"),Role.valueOf(str(r,"role")));}}
 public void bootstrapDemo()throws Exception{
  db.tx(c->{if(one(c,"SELECT id FROM utilisateur LIMIT 1")!=null)return null;
   long admin=insert(c,"INSERT INTO utilisateur(identifiant,mot_de_passe_hache,role) VALUES(?,?,?)","admin",Password.hash("Admin2026!"),"ADMIN");
   long resp=insert(c,"INSERT INTO utilisateur(identifiant,mot_de_passe_hache,role) VALUES(?,?,?)","responsable",Password.hash("Resp2026!"),"RESPONSABLE");
   insert(c,"INSERT INTO utilisateur(identifiant,mot_de_passe_hache,role) VALUES(?,?,?)","agent",Password.hash("Agent2026!"),"AGENT");
   long f=insert(c,"INSERT INTO fournisseur(raison_sociale,telephone,email) VALUES(?,?,?)","Fournisseur Démo","0600000000","demo@example.invalid");
   long a=insert(c,"INSERT INTO produit(code,nom,forme,dosage,conditionnement,prix_vente,seuil) VALUES(?,?,?,?,?,?,?)","DEMO001","Produit Alpha (fictif)","Comprimé","Démo","Boîte",new BigDecimal("25.00"),6);
   long b=insert(c,"INSERT INTO produit(code,nom,forme,dosage,conditionnement,prix_vente,seuil) VALUES(?,?,?,?,?,?,?)","DEMO002","Produit Beta (fictif)","Gélule","Démo","Boîte",new BigDecimal("12.50"),2);
   long d=insert(c,"INSERT INTO produit(code,nom,forme,dosage,conditionnement,prix_vente,seuil) VALUES(?,?,?,?,?,?,?)","DEMO003","Produit Gamma (fictif)","Sirop","Démo","Boîte",new BigDecimal("30.00"),3);
   long rec=insert(c,"INSERT INTO reception(fournisseur_id,reference_bon,utilisateur_id,operation_id) VALUES(?,?,?,?)",f,"DEMO-INITIAL",resp,UUID.randomUUID().toString());
   for(var l:List.of(new ReceptionLine(a,"A",LocalDate.now().plusDays(10),3,new BigDecimal("15.00")),new ReceptionLine(a,"B",LocalDate.now().plusDays(90),8,new BigDecimal("15.00")),new ReceptionLine(a,"EXP",LocalDate.now().minusDays(1),2,new BigDecimal("15.00")),new ReceptionLine(b,"B01",LocalDate.now().plusDays(31),12,new BigDecimal("6.00")))){
    long lot=insert(c,"INSERT INTO lot(produit_id,numero,date_peremption,quantite) VALUES(?,?,?,?)",l.product(),l.lot(),l.expiry(),l.quantity());
    long line=insert(c,"INSERT INTO ligne_reception(reception_id,lot_id,quantite,prix_achat) VALUES(?,?,?,?)",rec,lot,l.quantity(),l.price());
    move(c,lot,resp,"RECEPTION",l.quantity(),"Données initiales fictives",null,line);
   }return null;});
 }
 public List<Map<String,Object>> products(User u,String search,boolean all)throws Exception{
  try(var c=db.open()){require(c,u,Role.AGENT,Role.RESPONSABLE);
   String q="%"+search.trim()+"%";return rows(c,"SELECT p.id,p.code,p.nom,p.forme,p.dosage,p.conditionnement,p.prix_vente,p.seuil,p.actif,COALESCE(SUM(l.quantite),0) AS physique,COALESCE(SUM(CASE WHEN l.date_peremption>? THEN l.quantite ELSE 0 END),0) AS vendable FROM produit p LEFT JOIN lot l ON l.produit_id=p.id WHERE (p.code LIKE ? OR p.nom LIKE ?) "+(all?"":"AND p.actif=TRUE ")+"GROUP BY p.id ORDER BY p.nom",LocalDate.now(),q,q);
  }}
 public List<Map<String,Object>> lots(User u,String filter)throws Exception{
  try(var c=db.open()){require(c,u,Role.AGENT,Role.RESPONSABLE);
   String q="%"+filter.trim()+"%";return rows(c,"SELECT l.id,p.code,p.nom,l.numero,l.date_peremption,l.quantite,CASE WHEN l.date_peremption<=? THEN 'Expiré' WHEN l.date_peremption<=? THEN 'Bientôt expiré' ELSE 'Vendable' END AS etat FROM lot l JOIN produit p ON p.id=l.produit_id WHERE p.code LIKE ? OR p.nom LIKE ? OR l.numero LIKE ? ORDER BY l.date_peremption,l.id",LocalDate.now(),LocalDate.now().plusDays(30),q,q,q);
  }}
 public void saveProduct(User u,Long id,String code,String name,String form,String dose,String pack,BigDecimal price,int min)throws Exception{
  check(min>=0,"Seuil : entier positif ou nul.");amount(price);db.tx(c->{require(c,u,Role.RESPONSABLE);Object[] a={required(code,"Code"),required(name,"Nom"),required(form,"Forme"),required(dose,"Dosage"),required(pack,"Conditionnement"),price,min};
   if(id==null)insert(c,"INSERT INTO produit(code,nom,forme,dosage,conditionnement,prix_vente,seuil) VALUES(?,?,?,?,?,?,?)",a);
   else update(c,"UPDATE produit SET code=?,nom=?,forme=?,dosage=?,conditionnement=?,prix_vente=?,seuil=? WHERE id=?",a[0],a[1],a[2],a[3],a[4],a[5],a[6],id);return null;});
 }
 public void archive(User u,long pid)throws Exception{db.tx(c->{require(c,u,Role.RESPONSABLE);check(one(c,"SELECT id FROM produit WHERE id=? FOR UPDATE",pid)!=null,"Produit introuvable.");var q=one(c,"SELECT COALESCE(SUM(quantite),0) AS q FROM lot WHERE produit_id=?",pid);check(num(q,"q")==0,"Stock physique non nul.");update(c,"UPDATE produit SET actif=FALSE WHERE id=?",pid);return null;});}
 public List<Map<String,Object>> suppliers(User u,boolean all)throws Exception{try(var c=db.open()){require(c,u,Role.RESPONSABLE);return rows(c,"SELECT id,raison_sociale,telephone,email,actif FROM fournisseur "+(all?"":"WHERE actif=TRUE ")+"ORDER BY raison_sociale");}}
 public void saveSupplier(User u,Long id,String name,String phone,String email)throws Exception{db.tx(c->{require(c,u,Role.RESPONSABLE);required(name,"Raison sociale");if(!email.isBlank())check(email.contains("@"),"Adresse courriel invalide.");if(id==null)insert(c,"INSERT INTO fournisseur(raison_sociale,telephone,email) VALUES(?,?,?)",name.trim(),phone,email);else update(c,"UPDATE fournisseur SET raison_sociale=?,telephone=?,email=? WHERE id=?",name.trim(),phone,email,id);return null;});}
 public void disableSupplier(User u,long id)throws Exception{db.tx(c->{require(c,u,Role.RESPONSABLE);update(c,"UPDATE fournisseur SET actif=FALSE WHERE id=?",id);return null;});}
 static void move(Connection c,long lot,long user,String type,int variation,String motif,Long sale,Long rec)throws SQLException{update(c,"INSERT INTO mouvement(lot_id,utilisateur_id,type,variation,motif,ligne_vente_id,ligne_reception_id) VALUES(?,?,?,?,?,?,?)",lot,user,type,variation,motif,sale,rec);}
 public long receive(User u,long supplier,String ref,List<ReceptionLine> lines,String token)throws Exception{
  check(!lines.isEmpty(),"Ajoutez au moins une ligne.");required(ref,"Référence du bon");for(var l:lines){check(l.quantity()>0,"Quantité : strictement positive.");check(l.expiry()!=null&&l.expiry().isAfter(LocalDate.now()),"Péremption : date future obligatoire.");required(l.lot(),"Numéro de lot");amount(l.price());}
  return db.tx(c->{require(c,u,Role.RESPONSABLE);var old=one(c,"SELECT id,utilisateur_id FROM reception WHERE operation_id=?",token);if(old!=null){check(id(old,"utilisateur_id")==u.id(),"Opération étrangère.");return id(old,"id");}
   check(active(one(c,"SELECT actif FROM fournisseur WHERE id=? FOR UPDATE",supplier)),"Fournisseur inactif.");
   check(one(c,"SELECT id FROM reception WHERE fournisseur_id=? AND reference_bon=?",supplier,ref.trim())==null,"Bon déjà réceptionné.");
   long rid=insert(c,"INSERT INTO reception(fournisseur_id,reference_bon,utilisateur_id,operation_id) VALUES(?,?,?,?)",supplier,ref.trim(),u.id(),token);
   for(long pid:lines.stream().map(ReceptionLine::product).distinct().sorted().toList())check(active(one(c,"SELECT actif FROM produit WHERE id=? FOR UPDATE",pid)),"Produit inactif.");
   for(var l:lines){var lot=one(c,"SELECT id,date_peremption FROM lot WHERE produit_id=? AND numero=? FOR UPDATE",l.product(),l.lot().trim());long lid;
    if(lot==null)lid=insert(c,"INSERT INTO lot(produit_id,numero,date_peremption,quantite) VALUES(?,?,?,?)",l.product(),l.lot().trim(),l.expiry(),l.quantity());
    else{check(LocalDate.parse(str(lot,"date_peremption")).equals(l.expiry()),"Date différente pour le lot "+l.lot());lid=id(lot,"id");update(c,"UPDATE lot SET quantite=quantite+? WHERE id=?",l.quantity(),lid);}
    long line=insert(c,"INSERT INTO ligne_reception(reception_id,lot_id,quantite,prix_achat) VALUES(?,?,?,?)",rid,lid,l.quantity(),l.price());move(c,lid,u.id(),"RECEPTION",l.quantity(),"Bon "+ref,null,line);
   }return rid;});
 }
 private List<Allocation> allocate(Connection c,List<CartLine> cart,boolean lock)throws Exception{
  check(!cart.isEmpty(),"Panier vide.");Map<Long,Integer> totals=new TreeMap<>();for(var l:cart){check(l.quantity()>0,"Quantité positive obligatoire.");totals.merge(l.product(),l.quantity(),Math::addExact);}
  List<Allocation> result=new ArrayList<>();
  for(var e:totals.entrySet()){var p=one(c,"SELECT id,code,nom,prix_vente,actif FROM produit WHERE id=?"+(lock?" FOR UPDATE":""),e.getKey());check(active(p),"Produit inactif.");
   int left=e.getValue();for(var l:rows(c,"SELECT id,numero,quantite FROM lot WHERE produit_id=? AND date_peremption>? AND quantite>0 ORDER BY date_peremption,id"+(lock?" FOR UPDATE":""),e.getKey(),LocalDate.now())){int n=Math.min(left,num(l,"quantite"));if(n>0){result.add(new Allocation(id(l,"id"),e.getKey(),str(l,"numero"),str(p,"code")+" - "+str(p,"nom"),n,money(p,"prix_vente")));left-=n;}if(left==0)break;}check(left==0,"Stock vendable insuffisant : "+str(p,"nom"));
  }return result;
 }
 public List<Allocation> preview(User u,List<CartLine> cart)throws Exception{try(var c=db.open()){require(c,u,Role.AGENT,Role.RESPONSABLE);return allocate(c,cart,false);}}
 public Sale sell(User u,List<CartLine> cart,String token)throws Exception{
  return db.tx(c->{require(c,u,Role.AGENT,Role.RESPONSABLE);var old=one(c,"SELECT id,numero_ticket,total,utilisateur_id FROM vente WHERE operation_id=?",token);if(old!=null){check(id(old,"utilisateur_id")==u.id(),"Opération étrangère.");return new Sale(id(old,"id"),str(old,"numero_ticket"),money(old,"total"));}
   var allocations=allocate(c,cart,true);BigDecimal total=allocations.stream().map(a->a.price().multiply(BigDecimal.valueOf(a.quantity()))).reduce(BigDecimal.ZERO,BigDecimal::add).setScale(2);
   String ticket="PH-"+UUID.randomUUID().toString();long sale=insert(c,"INSERT INTO vente(numero_ticket,utilisateur_id,total,operation_id) VALUES(?,?,?,?)",ticket,u.id(),total,token);
   for(var a:allocations){check(update(c,"UPDATE lot SET quantite=quantite-? WHERE id=? AND quantite>=?",a.quantity(),a.lot(),a.quantity())==1,"Stock a changé.");long line=insert(c,"INSERT INTO ligne_vente(vente_id,lot_id,quantite,prix_unitaire,libelle) VALUES(?,?,?,?,?)",sale,a.lot(),a.quantity(),a.price(),a.name());move(c,a.lot(),u.id(),"VENTE",-a.quantity(),ticket,line,null);}return new Sale(sale,ticket,total);
  });
 }
 public Sale findSale(User u,String token)throws Exception{try(var c=db.open()){require(c,u,Role.AGENT,Role.RESPONSABLE);var r=one(c,"SELECT id,numero_ticket,total FROM vente WHERE operation_id=? AND utilisateur_id=?",token,u.id());return r==null?null:new Sale(id(r,"id"),str(r,"numero_ticket"),money(r,"total"));}}
 public Long findReceipt(User u,String token)throws Exception{try(var c=db.open()){require(c,u,Role.RESPONSABLE);var r=one(c,"SELECT id FROM reception WHERE operation_id=? AND utilisateur_id=?",token,u.id());return r==null?null:id(r,"id");}}
 public void correct(User u,long lot,int counted,String reason,boolean removeExpired)throws Exception{
  check(counted>=0,"Comptage positif ou nul.");required(reason,"Motif");db.tx(c->{require(c,u,Role.RESPONSABLE);var r=one(c,"SELECT quantite,date_peremption FROM lot WHERE id=? FOR UPDATE",lot);check(r!=null,"Lot introuvable.");int diff=counted-num(r,"quantite");check(diff!=0,"Aucun écart à enregistrer.");if(removeExpired)check(diff<0&&!LocalDate.parse(str(r,"date_peremption")).isAfter(LocalDate.now()),"Retrait réservé aux lots expirés et à une baisse.");
   update(c,"UPDATE lot SET quantite=? WHERE id=?",counted,lot);move(c,lot,u.id(),removeExpired?"RETRAIT":"CORRECTION",diff,reason.trim(),null,null);return null;});
 }
 public List<Map<String,Object>> sales(User u,LocalDate from,LocalDate to,String search)throws Exception{try(var c=db.open()){require(c,u,Role.AGENT,Role.RESPONSABLE);return rows(c,"SELECT v.id,v.numero_ticket,v.date_heure,u.identifiant,v.total FROM vente v JOIN utilisateur u ON u.id=v.utilisateur_id WHERE v.date_heure>=? AND v.date_heure<? AND v.numero_ticket LIKE ? ORDER BY v.id DESC",from.atStartOfDay(),to.plusDays(1).atStartOfDay(),"%"+search+"%");}}
 public Map<String,Object> ticket(User u,long sale)throws Exception{try(var c=db.open()){require(c,u,Role.AGENT,Role.RESPONSABLE);var r=one(c,"SELECT v.*,u.identifiant FROM vente v JOIN utilisateur u ON v.utilisateur_id=u.id WHERE v.id=?",sale);check(r!=null,"Ticket introuvable.");return r;}}
 public List<Map<String,Object>> ticketLines(User u,long sale)throws Exception{try(var c=db.open()){require(c,u,Role.AGENT,Role.RESPONSABLE);return rows(c,"SELECT lv.libelle,l.numero,lv.quantite,lv.prix_unitaire,lv.quantite*lv.prix_unitaire AS montant FROM ligne_vente lv JOIN lot l ON l.id=lv.lot_id WHERE lv.vente_id=? ORDER BY lv.id",sale);}}
 public List<Map<String,Object>> saleReport(User u,LocalDate from,LocalDate to,String search)throws Exception{try(var c=db.open()){require(c,u,Role.RESPONSABLE);String q="%"+search+"%";return rows(c,"SELECT v.numero_ticket,v.date_heure,lv.libelle,l.numero,lv.quantite,lv.prix_unitaire,lv.quantite*lv.prix_unitaire AS montant FROM ligne_vente lv JOIN vente v ON lv.vente_id=v.id JOIN lot l ON lv.lot_id=l.id JOIN produit p ON l.produit_id=p.id WHERE v.date_heure>=? AND v.date_heure<? AND (p.code LIKE ? OR p.nom LIKE ?) ORDER BY v.id,lv.id",from.atStartOfDay(),to.plusDays(1).atStartOfDay(),q,q);}}
 public List<Map<String,Object>> movements(User u,LocalDate from,LocalDate to,String search)throws Exception{try(var c=db.open()){require(c,u,Role.RESPONSABLE);String q="%"+search+"%";return rows(c,"SELECT m.date_heure,p.code,p.nom,l.numero,m.type,m.variation,m.motif,u.identifiant FROM mouvement m JOIN lot l ON m.lot_id=l.id JOIN produit p ON l.produit_id=p.id JOIN utilisateur u ON m.utilisateur_id=u.id WHERE m.date_heure>=? AND m.date_heure<? AND (p.code LIKE ? OR p.nom LIKE ?) ORDER BY m.id DESC",from.atStartOfDay(),to.plusDays(1).atStartOfDay(),q,q);}}
 public List<Map<String,Object>> accounts(User u)throws Exception{try(var c=db.open()){require(c,u,Role.ADMIN);return rows(c,"SELECT id,identifiant,role,actif FROM utilisateur ORDER BY identifiant");}}
 public void account(User u,Long uid,String login,Role role,String pwd,boolean active)throws Exception{db.tx(c->{require(c,u,Role.ADMIN);required(login,"Identifiant");check(role!=null,"Rôle requis.");if(uid==null)insert(c,"INSERT INTO utilisateur(identifiant,mot_de_passe_hache,role,actif) VALUES(?,?,?,?)",login.trim(),Password.hash(pwd),role.name(),active);
 else{check(uid!=u.id()||active&&role==Role.ADMIN,"Impossible de retirer votre propre accès administrateur.");if(pwd.isBlank())update(c,"UPDATE utilisateur SET identifiant=?,role=?,actif=? WHERE id=?",login.trim(),role.name(),active,uid);else update(c,"UPDATE utilisateur SET identifiant=?,role=?,actif=?,mot_de_passe_hache=? WHERE id=?",login.trim(),role.name(),active,Password.hash(pwd),uid);}return null;});}
 public void authorizeBackup(User u)throws Exception{try(var c=db.open()){require(c,u,Role.ADMIN);}}
}
