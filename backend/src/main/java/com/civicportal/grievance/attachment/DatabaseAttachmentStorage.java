package com.civicportal.grievance.attachment;

import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class DatabaseAttachmentStorage implements AttachmentStorage {
    private final JdbcClient jdbc;
    public DatabaseAttachmentStorage(JdbcClient jdbc){this.jdbc=jdbc;}
    public void put(UUID id,byte[] bytes){
        jdbc.sql("insert into attachment_payloads(attachment_id,contents) values(:id,:bytes)").param("id",id).param("bytes",bytes).update();
    }
    public byte[] read(UUID id){
        return jdbc.sql("select contents from attachment_payloads where attachment_id=:id").param("id",id)
                .query((rs,n)->rs.getBytes("contents")).single();
    }
}
