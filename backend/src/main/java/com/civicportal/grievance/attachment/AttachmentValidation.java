package com.civicportal.grievance.attachment;

import java.util.Locale;
import com.civicportal.grievance.common.web.ApiException;

final class AttachmentValidation {
    static final int MAX_SIZE=5*1024*1024;
    private AttachmentValidation(){}
    record FileType(String filename,String mediaType){}
    static FileType validate(String original,String declared,byte[] bytes){
        if(bytes==null||bytes.length==0||bytes.length>MAX_SIZE)
            throw bad("Choose a non-empty file of at most 5 MB.");
        String name=original==null?"":original.replace('\\','/');
        name=name.substring(name.lastIndexOf('/')+1).replaceAll("[\\p{Cntrl}]","").trim();
        if(name.isBlank()||name.length()>160||name.equals(".")||name.equals(".."))
            throw bad("Choose a valid file name up to 160 characters.");
        String lower=name.toLowerCase(Locale.ROOT);
        String mime=declared==null?"":declared.toLowerCase(Locale.ROOT);
        boolean allowed=(lower.endsWith(".jpg")||lower.endsWith(".jpeg"))&&mime.equals("image/jpeg")&&starts(bytes,0xff,0xd8,0xff)
                ||lower.endsWith(".png")&&mime.equals("image/png")&&starts(bytes,0x89,0x50,0x4e,0x47,0x0d,0x0a,0x1a,0x0a)
                ||lower.endsWith(".pdf")&&mime.equals("application/pdf")&&starts(bytes,0x25,0x50,0x44,0x46,0x2d);
        if(!allowed)throw bad("Only JPEG, PNG and PDF files with a matching extension, MIME type and signature are accepted.");
        return new FileType(name,mime);
    }
    private static boolean starts(byte[] bytes,int... magic){
        if(bytes.length<magic.length)return false;
        for(int i=0;i<magic.length;i++)if((bytes[i]&255)!=magic[i])return false;
        return true;
    }
    private static ApiException bad(String text){return new ApiException(400,"INVALID_ATTACHMENT","Invalid attachment",text,null);}
}
