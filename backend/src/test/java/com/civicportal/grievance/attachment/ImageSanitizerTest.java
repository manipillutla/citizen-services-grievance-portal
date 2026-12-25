package com.civicportal.grievance.attachment;
import java.io.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class ImageSanitizerTest {
    @Test void stripsJpegCommentAndRetainsImage() throws Exception{
        var jpeg=new ByteArrayOutputStream();ImageIO.write(new BufferedImage(32,32,BufferedImage.TYPE_INT_RGB),"jpeg",jpeg);
        byte[] original=jpeg.toByteArray(), marker="private-demo-metadata".getBytes(java.nio.charset.StandardCharsets.US_ASCII);
        var withComment=new ByteArrayOutputStream();withComment.write(original,0,2);withComment.write(0xff);withComment.write(0xfe);withComment.write(0);withComment.write(marker.length+2);withComment.write(marker);withComment.write(original,2,original.length-2);
        byte[] clean=ImageSanitizer.sanitize(withComment.toByteArray(),"image/jpeg");
        assertNotNull(ImageIO.read(new ByteArrayInputStream(clean)));
        assertFalse(new String(clean,java.nio.charset.StandardCharsets.ISO_8859_1).contains("private-demo-metadata"));
    }
    @Test void invalidImageRejected(){assertThrows(com.civicportal.grievance.common.web.ApiException.class,()->ImageSanitizer.sanitize(new byte[]{(byte)0xff,(byte)0xd8,(byte)0xff},"image/jpeg"));}
}
