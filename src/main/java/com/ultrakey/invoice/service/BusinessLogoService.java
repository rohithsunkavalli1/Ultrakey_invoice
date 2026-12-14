package com.ultrakey.invoice.service;
import org.springframework.stereotype.Service;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.multipart.MultipartFile;
import lombok.RequiredArgsConstructor;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.awt.RenderingHints;
import java.io.*;
@Service @RequiredArgsConstructor
public class BusinessLogoService {
 private final JdbcTemplate jdbc;
 public byte[] get() { return jdbc.query("select image_data from business_logo where id=1", (rs,n)->rs.getBytes(1)).stream().findFirst().orElse(null); }
 public void remove(){jdbc.update("delete from business_logo where id=1");}
 public void save(MultipartFile file) throws IOException {
  if(file.isEmpty() || file.getSize()>2*1024*1024) throw new IllegalArgumentException("Choose a PNG or JPEG under 2 MB.");
  try(var in=ImageIO.createImageInputStream(file.getInputStream())) {
   var readers=ImageIO.getImageReaders(in);
   if(!readers.hasNext()) throw new IllegalArgumentException("Invalid image.");
   var reader=readers.next();
   try {
    if(!java.util.Set.of("png","jpeg","jpg").contains(reader.getFormatName().toLowerCase(java.util.Locale.ROOT))) throw new IllegalArgumentException("PNG or JPEG only.");
    reader.setInput(in,true,true); int w=reader.getWidth(0),h=reader.getHeight(0);
    if(w<1 || h<1 || w>4096 || h>4096 || (long)w*h>12000000) throw new IllegalArgumentException("Image dimensions too large.");
    var original=reader.read(0); double scale=Math.min(1,Math.min(600.0/w,240.0/h));
    var resized=new BufferedImage(Math.max(1,(int)(w*scale)),Math.max(1,(int)(h*scale)),BufferedImage.TYPE_INT_ARGB);
    var g=resized.createGraphics(); try {g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);g.drawImage(original,0,0,resized.getWidth(),resized.getHeight(),null);} finally {g.dispose();}
    var out=new ByteArrayOutputStream(); ImageIO.write(resized,"png",out);
    jdbc.update("insert into business_logo(id,image_data) values(1,?) on conflict(id) do update set image_data=excluded.image_data",out.toByteArray());
   } finally {reader.dispose();}
  }
 }
}
