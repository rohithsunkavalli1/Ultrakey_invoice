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
 private static final Color INK = new Color(37,43,45);
 private static final Color SAGE = new Color(222,235,207);
 private static final Color MUTED = new Color(88,99,96);
 private static Font font(float size, int style, Color color) { return new Font(Font.HELVETICA,size,style,color); }
 private static String text(String value) { return value == null ? "" : value; }
 private static String money(BigDecimal value) { return value.setScale(2,RoundingMode.HALF_UP).toPlainString(); }
 private static PdfPCell cell(String value, Font f, Color bg, int align) {
  PdfPCell c = new PdfPCell(new Phrase(text(value),f)); c.setPadding(8); c.setBorder(Rectangle.NO_BORDER); c.setHorizontalAlignment(align); if(bg!=null)c.setBackgroundColor(bg); return c;
 }
 private static void heading(Document pdf,String value) throws DocumentException { Paragraph p=new Paragraph(value,font(11,Font.BOLD,INK));p.setSpacingBefore(14);p.setSpacingAfter(6);pdf.add(p); }
 private static void paragraph(Document pdf,String value) throws DocumentException { if(value!=null&&!value.isBlank()){Paragraph p=new Paragraph(value,font(10,Font.NORMAL,INK));p.setSpacingAfter(6);pdf.add(p);} }
 private static void pair(PdfPTable table,String label,String value,Color bg){table.addCell(cell(label,font(10,Font.NORMAL,INK),bg,Element.ALIGN_LEFT));table.addCell(cell(value,font(10,Font.BOLD,INK),bg,Element.ALIGN_RIGHT));}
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
   heading(pdf,d.getTitle());paragraph(pdf,d.getDescription());
   PdfPTable parties=new PdfPTable(2);parties.setWidthPercentage(100);parties.setSplitLate(false);
   parties.addCell(cell("FROM",font(10,Font.BOLD,MUTED),null,Element.ALIGN_LEFT));parties.addCell(cell("BILL TO",font(10,Font.BOLD,MUTED),null,Element.ALIGN_LEFT));
   parties.addCell(cell(d.getBusinessSnapshot(),font(10,Font.NORMAL,INK),null,Element.ALIGN_LEFT));parties.addCell(cell(d.getClientSnapshot(),font(10,Font.NORMAL,INK),null,Element.ALIGN_LEFT));pdf.add(parties);
   paragraph(pdf,"Issue date: "+d.getIssueDate()+"     "+("INVOICE".equals(d.getKind())?"Due date: ":"Valid until: ")+d.getDueDate());
   heading(pdf,"Items  |  "+d.getCurrency());
   PdfPTable items=new PdfPTable(new float[]{3.5f,1,1.4f,1,0.8f,1.6f});items.setWidthPercentage(100);items.setHeaderRows(1);items.setSplitLate(false);
   for(String h:new String[]{"Item","Qty","Rate","Adj %","Tax","Amount"})items.addCell(cell(h,font(9,Font.BOLD,headerText),header,Element.ALIGN_LEFT));
   int index=0;for(BillingLine l:d.getLines()){
    Color bg=index++%2==0?new Color(246,247,244):Color.WHITE;
    BigDecimal amount=l.getQuantity().multiply(l.getRate()).multiply(BigDecimal.ONE.add(l.getAdjustmentPercent().movePointLeft(2))).setScale(2,RoundingMode.HALF_UP);
    String[] values={l.getTitle()+(text(l.getDescription()).isBlank()?"":"\n"+l.getDescription()),l.getQuantity().stripTrailingZeros().toPlainString(),money(l.getRate()),l.getAdjustmentPercent().stripTrailingZeros().toPlainString(),l.isTaxable()?"Yes":"No",money(amount)};
    for(int i=0;i<values.length;i++)items.addCell(cell(values[i],font(9,Font.NORMAL,INK),bg,i==0?Element.ALIGN_LEFT:Element.ALIGN_RIGHT));
   }pdf.add(items);
   PdfPTable totals=new PdfPTable(new float[]{1.5f,1});totals.setWidthPercentage(65);totals.setHorizontalAlignment(Element.ALIGN_RIGHT);totals.setSpacingBefore(12);
   pair(totals,"Subtotal",money(d.getSubtotal()),null);pair(totals,"Discount",money(d.getDiscount()),null);pair(totals,d.getTaxName()+" "+d.getTaxRate().stripTrailingZeros().toPlainString()+"%"+(d.isTaxInclusive()?" (included)":""),money(d.getTax()),null);pair(totals,"Total",d.getCurrency()+" "+money(d.getTotal()),accent);
   if("INVOICE".equals(d.getKind())){pair(totals,"Paid",money(d.getPaidAmount()),null);pair(totals,"Balance due",d.getCurrency()+" "+money(d.getBalance()),accent);}pdf.add(totals);
   if(!payments.isEmpty()){heading(pdf,"Payment history");PdfPTable history=new PdfPTable(new float[]{1,1,2,1});history.setWidthPercentage(100);history.setHeaderRows(1);for(String h:new String[]{"Date","Method","Reference","Amount"})history.addCell(cell(h,font(9,Font.BOLD,headerText),header,Element.ALIGN_LEFT));for(InvoicePayment p:payments){for(String v:new String[]{p.getPaymentDate().toString(),p.getMethod(),p.getReference(),money(p.getAmount())})history.addCell(cell(v,font(9,Font.NORMAL,INK),null,Element.ALIGN_LEFT));}pdf.add(history);}
   if(!text(d.getTerms()).isBlank()){heading(pdf,"Terms and conditions");paragraph(pdf,d.getTerms());}
   pdf.close();return out.toByteArray();
  }catch(DocumentException e){throw new IllegalStateException("Unable to generate billing PDF",e);}finally{if(pdf.isOpen())pdf.close();}
 }
}