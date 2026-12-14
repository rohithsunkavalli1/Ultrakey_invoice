package com.ultrakey.invoice.service;

import com.lowagie.text.*;
import com.lowagie.text.pdf.*;
import com.ultrakey.invoice.entity.*;
import org.springframework.stereotype.Service;
import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
@lombok.RequiredArgsConstructor
public class BillingPdfService {
 private final BusinessLogoService logos;
 private final BusinessSettingsService settings;
 private static final Color INK = new Color(37,43,45);
 private static final Color SAGE = new Color(222,235,207);
 private static final Color MUTED = new Color(88,99,96);
 private static Font font(float size, int style, Color color) { return new Font(Font.HELVETICA,size,style,color); }
 private static String text(String value) { return value == null ? "" : value; }
 private static String money(BigDecimal value) { return String.format(java.util.Locale.US,"%,.2f",value.setScale(2,RoundingMode.HALF_UP)); }
 private static PdfPCell cell(String value, Font f, Color bg, int align) {
  PdfPCell c = new PdfPCell(new Phrase(text(value),f)); c.setPadding(5); c.setVerticalAlignment(Element.ALIGN_TOP); c.setBorder(Rectangle.NO_BORDER); c.setHorizontalAlignment(align); if(bg!=null)c.setBackgroundColor(bg); return c;
 }
 private static void heading(Document pdf,String value) throws DocumentException { Paragraph p=new Paragraph(value,font(11,Font.BOLD,INK));p.setSpacingBefore(8);p.setSpacingAfter(4);pdf.add(p); }
 private static void paragraph(Document pdf,String value) throws DocumentException { if(value!=null&&!value.isBlank()){Paragraph p=new Paragraph(value,font(10,Font.NORMAL,INK));p.setSpacingAfter(6);pdf.add(p);} }
 private static void pair(PdfPTable table,String label,String value,Color bg){table.addCell(cell(label,font(bg==null?10:12,bg==null?Font.NORMAL:Font.BOLD,INK),bg,Element.ALIGN_LEFT));table.addCell(cell(value,font(bg==null?10:13,Font.BOLD,INK),bg,Element.ALIGN_RIGHT));}
 private static PdfPCell party(String value) {
  String[] parts=text(value).split("\\R",2);
  PdfPCell c=new PdfPCell(); c.setPadding(5); c.setBorder(Rectangle.NO_BORDER);
  Paragraph name=new Paragraph(parts[0],font(13,Font.BOLD,INK));name.setSpacingAfter(5);c.addElement(name);
  if(parts.length>1){Paragraph body=new Paragraph(parts[1],font(10,Font.NORMAL,INK));body.setLeading(12);c.addElement(body);}
  return c;
 }
 private static String normalize(String value){return text(value).replace("\r\n","\n").replace('\r','\n').strip();}
 private static String stripSuffix(String snapshot,String suffix){
  suffix=normalize(suffix);
  if(suffix.isBlank())return snapshot;
  if(snapshot.endsWith("\n"+suffix))return snapshot.substring(0,snapshot.length()-suffix.length()-1).stripTrailing();
  return snapshot;
 }
 private static boolean bankStart(String line){return line.strip().replaceFirst("^[•*\\-]\\s*", "").matches("(?i)^(bank\\b.*|upi\\s*(id|:).*|account\\s*(details|number|no\\.?).*|a/c\\s*:.*|ifsc\\s*:.*)");}
 private static boolean instructionStart(String line){return line.strip().replaceFirst("^[•*\\-]\\s*", "").matches("(?i)^(please\\s+(remit|pay|make|transfer).*|payment instructions\\s*:?.*|include the (invoice|quotation).*|share the payment.*|payment (must|is due|should).*|pay (the|by|via).*)");}
 private static void section(Document pdf,String label,String value)throws DocumentException{
  if(!text(value).isBlank()){
   Paragraph p=new Paragraph(label,font(11,Font.BOLD,INK));p.setSpacingBefore(8);p.setSpacingAfter(4);p.setKeepTogether(true);
   String[] lines=normalize(value).split("\n",2);
   p.add(new Chunk("\n"+lines[0],font(10,Font.NORMAL,INK)));pdf.add(p);
   if(lines.length>1)paragraph(pdf,lines[1]);
  }
 }
 private static String date(java.time.LocalDate value){return value==null?"":value.format(java.time.format.DateTimeFormatter.ofPattern("dd MMM uuuu",java.util.Locale.ENGLISH));}
 public byte[] render(BillingDocument d,List<InvoicePayment> payments,boolean classic) {
  ByteArrayOutputStream out=new ByteArrayOutputStream(); Document pdf=new Document(PageSize.A4,36,36,36,42);
  try {
   PdfWriter writer=PdfWriter.getInstance(pdf,out);
   writer.setPageEvent(new PdfPageEventHelper(){@Override public void onEndPage(PdfWriter w,Document doc){ColumnText.showTextAligned(w.getDirectContent(),Element.ALIGN_RIGHT,new Phrase("Page "+w.getPageNumber(),font(9,Font.NORMAL,MUTED)),doc.right(),24,0);}});
   pdf.addTitle(d.getKind()+" "+d.getNumber());pdf.open();
   byte[] logo=logos.get();
   if(logo!=null){try{Image img=Image.getInstance(logo);img.scaleToFit(150,55);img.setAlignment(Element.ALIGN_LEFT);img.setSpacingAfter(10);pdf.add(img);}catch(java.io.IOException e){throw new IllegalStateException("Invalid stored logo",e);}}

   Color header=classic?Color.WHITE:INK;Color headerText=classic?INK:Color.WHITE;Color accent=classic?new Color(235,235,235):SAGE;
   PdfPTable banner=new PdfPTable(new float[]{1,1});banner.setWidthPercentage(100);
   banner.addCell(cell(d.getKind(),font(23,Font.BOLD,headerText),header,Element.ALIGN_LEFT));
   banner.addCell(cell(d.getNumber()+"\n"+d.getDisplayStatus(),font(12,Font.BOLD,headerText),header,Element.ALIGN_RIGHT));pdf.add(banner);
   Paragraph title=new Paragraph(text(d.getTitle()),font(17,Font.BOLD,INK));title.setSpacingBefore(10);title.setSpacingAfter(6);pdf.add(title);
    if(!text(d.getTitle()).equalsIgnoreCase(text(d.getDescription())))paragraph(pdf,d.getDescription());
    BusinessSettings current=settings.get();
         String sender=normalize(d.getBusinessSnapshot());
     String footer=normalize(current.getFooterText()), bank="", instructions="", additional="";
     sender=stripSuffix(sender,footer);
     String candidate=stripSuffix(sender,current.getPaymentInstructions());
     if(!candidate.equals(sender)){instructions=normalize(current.getPaymentInstructions());sender=candidate;}
     candidate=stripSuffix(sender,current.getBankDetails());
     if(!candidate.equals(sender)){bank=normalize(current.getBankDetails());sender=candidate;}
     // Legacy snapshots omit empty fields and have no delimiters. Recognize explicit payment markers only.
     StringBuilder partyText=new StringBuilder(), bankText=new StringBuilder(), instructionText=new StringBuilder(), extraText=new StringBuilder();
     int mode=0;
     for(String line:sender.split("\n",-1)){
      if(mode!=0 && line.strip().matches("(?i)^(thank you\\b.*|footer\\s*:.*)"))mode=3;
      else if(mode!=3 && instructionStart(line))mode=2;
      else if(mode==0 && bankStart(line))mode=1;
      StringBuilder target=mode==0?partyText:mode==1?bankText:mode==2?instructionText:extraText;
      if(target.length()>0)target.append('\n');target.append(line);
     }
     sender=partyText.toString().strip();
     if(bank.isBlank())bank=bankText.toString().strip();else if(bankText.length()>0)additional=bankText.toString();
     if(instructions.isBlank())instructions=instructionText.toString().strip();else if(instructionText.length()>0)additional=(additional+"\n"+instructionText).strip();
     if(extraText.length()>0 && !extraText.toString().strip().equals(footer))additional=(additional+"\n"+extraText).strip();
PdfPTable dates=new PdfPTable(2);dates.setWidthPercentage(100);dates.setSpacingBefore(8);dates.setSpacingAfter(5);
    dates.addCell(cell("ISSUE DATE",font(9,Font.BOLD,MUTED),accent,Element.ALIGN_LEFT));
    dates.addCell(cell("INVOICE".equals(d.getKind())?"DUE DATE":"VALID UNTIL",font(9,Font.BOLD,MUTED),accent,Element.ALIGN_LEFT));
    dates.addCell(cell(date(d.getIssueDate()),font(12,Font.BOLD,INK),accent,Element.ALIGN_LEFT));
    dates.addCell(cell(date(d.getDueDate()),font(12,Font.BOLD,INK),accent,Element.ALIGN_LEFT));pdf.add(dates);
   PdfPTable parties=new PdfPTable(2);parties.setWidthPercentage(100);parties.setSplitLate(false);
   parties.addCell(cell("FROM",font(10,Font.BOLD,MUTED),null,Element.ALIGN_LEFT));parties.addCell(cell("INVOICE".equals(d.getKind())?"BILL TO":"PREPARED FOR",font(10,Font.BOLD,MUTED),null,Element.ALIGN_LEFT));
   parties.addCell(party(sender));parties.addCell(party(text(d.getClientSnapshot())));pdf.add(parties);
   heading(pdf,"Items  |  "+d.getCurrency());
   PdfPTable items=new PdfPTable(new float[]{3.5f,1,1.4f,1,0.8f,1.6f});items.setWidthPercentage(100);items.setHeaderRows(1);items.setSplitLate(false);
   for(String h:new String[]{"Item","Qty","Rate","Adj %","Tax","Amount"})items.addCell(cell(h,font(9,Font.BOLD,headerText),header,Element.ALIGN_LEFT));
   int index=0;for(BillingLine l:d.getLines()){
    Color bg=index++%2==0?new Color(246,247,244):Color.WHITE;
    BigDecimal amount=l.getQuantity().multiply(l.getRate()).multiply(BigDecimal.ONE.add(l.getAdjustmentPercent().movePointLeft(2))).setScale(2,RoundingMode.HALF_UP);
    String[] values={l.getTitle()+(text(l.getDescription()).isBlank()?"":"\n"+l.getDescription()),l.getQuantity().stripTrailingZeros().toPlainString(),money(l.getRate()),l.getAdjustmentPercent().stripTrailingZeros().toPlainString(),l.isTaxable()?"Yes":"No",money(amount)};
    PdfPCell item=new PdfPCell(); item.setPadding(5); item.setBorder(Rectangle.NO_BORDER); item.setBackgroundColor(bg); item.setVerticalAlignment(Element.ALIGN_TOP);
     Paragraph itemName=new Paragraph(text(l.getTitle()),font(10,Font.BOLD,INK));itemName.setSpacingAfter(3);item.addElement(itemName);
     if(!text(l.getDescription()).isBlank()){Paragraph detail=new Paragraph(l.getDescription(),font(9,Font.NORMAL,MUTED));detail.setLeading(12);item.addElement(detail);}items.addCell(item);
     for(int i=1;i<values.length;i++)items.addCell(cell(values[i],font(9,i==5?Font.BOLD:Font.NORMAL,INK),bg,Element.ALIGN_RIGHT));
   }pdf.add(items);
   PdfPTable totals=new PdfPTable(new float[]{1.5f,1});totals.setWidthPercentage(65);totals.setHorizontalAlignment(Element.ALIGN_RIGHT);totals.setSpacingBefore(8);
   pair(totals,"Subtotal",money(d.getSubtotal()),null);pair(totals,"Discount",money(d.getDiscount()),null);pair(totals,d.getTaxName()+" "+d.getTaxRate().stripTrailingZeros().toPlainString()+"%"+(d.isTaxInclusive()?" (included)":""),money(d.getTax()),null);pair(totals,"Total",d.getCurrency()+" "+money(d.getTotal()),accent);
   if("INVOICE".equals(d.getKind())){pair(totals,"Paid",money(d.getPaidAmount()),null);pair(totals,"Balance due",d.getCurrency()+" "+money(d.getBalance()),accent);}pdf.add(totals);
   if(!payments.isEmpty()){heading(pdf,"Payment history");PdfPTable history=new PdfPTable(new float[]{1,1,2,1});history.setWidthPercentage(100);history.setHeaderRows(1);for(String h:new String[]{"Date","Method","Reference","Amount"})history.addCell(cell(h,font(9,Font.BOLD,headerText),header,Element.ALIGN_LEFT));for(InvoicePayment p:payments){for(String v:new String[]{p.getPaymentDate().toString(),p.getMethod(),p.getReference(),money(p.getAmount())})history.addCell(cell(v,font(9,Font.NORMAL,INK),null,Element.ALIGN_LEFT));}pdf.add(history);}
   if("INVOICE".equals(d.getKind())){section(pdf,"Bank details",bank);section(pdf,"Payment instructions",instructions);}
   section(pdf,"Terms and conditions",d.getTerms());
    section(pdf,"Additional historical information",additional);
   if(!footer.isBlank()){
    PdfPTable closing=new PdfPTable(1);closing.setWidthPercentage(100);closing.setSpacingBefore(12);closing.setKeepTogether(true);
    PdfPCell foot=cell(footer,font(9,Font.NORMAL,MUTED),null,Element.ALIGN_CENTER);
    foot.setBorder(Rectangle.TOP);foot.setBorderColor(new Color(190,198,190));foot.setPaddingTop(8);closing.addCell(foot);pdf.add(closing);
   }
   pdf.close();return out.toByteArray();
  }catch(DocumentException e){throw new IllegalStateException("Unable to generate billing PDF",e);}finally{if(pdf.isOpen())pdf.close();}
 }
}
