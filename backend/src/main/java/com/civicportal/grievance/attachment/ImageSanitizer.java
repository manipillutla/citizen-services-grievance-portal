package com.civicportal.grievance.attachment;

import java.io.*;
import java.awt.image.BufferedImage;
import javax.imageio.*;
import javax.imageio.stream.*;
import java.util.concurrent.Semaphore;
import com.civicportal.grievance.common.web.ApiException;

/** Decode and re-encode pixels only. No EXIF/GPS, comments or other input metadata is copied. */
final class ImageSanitizer {
    private static final long MAX_PIXELS=12_000_000;
    private static final Semaphore DECODE=new Semaphore(1);
    static byte[] sanitize(byte[] bytes,String mediaType){
        if(!mediaType.startsWith("image/"))return bytes;
        if(!DECODE.tryAcquire())throw ApiException.tooManyRequests("IMAGE_PROCESSING_BUSY","Image processing is busy. Retry in a moment.");
        try(var input=new MemoryCacheImageInputStream(new ByteArrayInputStream(bytes))){
            var readers=ImageIO.getImageReaders(input);
            if(!readers.hasNext())throw invalid();
            var reader=readers.next();
            try{
                reader.setInput(input,true,true);
                int width=reader.getWidth(0),height=reader.getHeight(0);
                if(width<=0||height<=0||(long)width*height>MAX_PIXELS)throw invalid();
                BufferedImage image=reader.read(0);
                if(image==null)throw invalid();
                var output=new ByteArrayOutputStream();
                String format=mediaType.equals("image/jpeg")?"jpeg":"png";
                if(!ImageIO.write(image,format,output))throw invalid();
                byte[] clean=output.toByteArray();
                if(clean.length>AttachmentValidation.MAX_SIZE)throw invalid();
                return clean;
            }finally{reader.dispose();}
        }catch(IOException|IllegalArgumentException e){throw invalid();}
        finally{DECODE.release();}
    }
    private static ApiException invalid(){return new ApiException(400,"INVALID_IMAGE","Invalid image","Choose a readable JPEG or PNG up to 12 megapixels and 5 MB after processing.",null);}
}
