package ma.pharma;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import org.apache.pdfbox.pdmodel.*;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.*;
public final class Pdf {
 public static void write(Path path,String title,List<String> lines)throws IOException{
  try(PDDocument doc=new PDDocument()){
   var font=new PDType1Font(Standard14Fonts.FontName.HELVETICA);var bold=new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
   List<String> wrapped=new ArrayList<>();for(String line:lines){String safe=line.replaceAll("[^\\x20-\\x7E\\xA0-\\xFF]","?");while(safe.length()>90){int n=safe.lastIndexOf(' ',90);if(n<=0)n=90;wrapped.add(safe.substring(0,n));safe=safe.substring(n).stripLeading();}wrapped.add(safe);}
   for(int offset=0;offset<Math.max(1,wrapped.size());offset+=43){var page=new PDPage(PDRectangle.A4);doc.addPage(page);try(var out=new PDPageContentStream(doc,page)){out.beginText();out.setFont(bold,20);out.newLineAtOffset(42,790);out.showText("PHARMA | "+title);out.setFont(font,10);out.setLeading(16);out.newLine();out.newLine();out.showText("Démonstration académique - données fictives");out.newLine();out.newLine();for(int i=offset;i<Math.min(offset+43,wrapped.size());i++){out.showText(wrapped.get(i));out.newLine();}out.endText();}}
   doc.save(path.toFile());
  }
 }
 public static List<String> rows(List<Map<String,Object>> rows){return rows.stream().map(r->String.join(" | ",r.values().stream().map(x->Objects.toString(x,"")).toList())).toList();}
 public static void ticket(PharmaService s,Domain.User u,long sale,Path path)throws Exception{var head=s.ticket(u,sale);List<String> a=new ArrayList<>();a.add("Ticket : "+head.get("numero_ticket"));a.add("Date : "+head.get("date_heure")+" | Agent : "+head.get("identifiant"));a.add("");a.add("Produit | Lot | Quantité | Prix unitaire | Montant (MAD)");a.addAll(rows(s.ticketLines(u,sale)));a.add("");a.add("TOTAL : "+head.get("total")+" MAD");write(path,"Ticket de vente",a);}
}
