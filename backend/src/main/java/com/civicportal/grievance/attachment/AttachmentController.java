package com.civicportal.grievance.attachment;

import java.io.IOException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.nio.charset.StandardCharsets;
import java.util.*;
import com.civicportal.grievance.audit.AuditService;
import com.civicportal.grievance.common.web.ApiException;
import com.civicportal.grievance.complaint.workflow.WorkflowRepository;
import static com.civicportal.grievance.complaint.workflow.WorkflowModels.*;
import org.springframework.http.*;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/complaints/{complaint}/attachments")
public class AttachmentController {
    public record Metadata(UUID id,String filename,String mediaType,int size,String uploaderRole,int cycle,Instant uploadedAt,String visibility,String context,String scanState){}
    private final JdbcClient jdbc;
    private final WorkflowRepository workflow;
    private final AttachmentStorage storage;
    private final AuditService audit;
    @org.springframework.beans.factory.annotation.Value("${app.attachments.max-total-bytes:104857600}") private long maxTotalBytes;
    public AttachmentController(JdbcClient jdbc,WorkflowRepository workflow,AttachmentStorage storage,AuditService audit){
        this.jdbc=jdbc;this.workflow=workflow;this.storage=storage;this.audit=audit;
    }
    private static ApiException missing(){return new ApiException(404,"ATTACHMENT_NOT_FOUND","Not found","The complaint or attachment is not available to you.",null);}
    private static ApiException denied(){return ApiException.forbidden("ACCESS_DENIED","You do not have permission for this attachment action.");}
    private Scope scope(Jwt jwt,Role view){
        List<String> claims=jwt.getClaimAsStringList("roles");
        if(claims==null)throw denied();
        Role role=view;
        if(role==null)role=List.of(Role.SUPER_ADMIN,Role.MANAGER,Role.OFFICER,Role.CITIZEN).stream().filter(r->claims.contains(r.name())).findFirst().orElseThrow(AttachmentController::denied);
        if(!claims.contains(role.name()))throw denied();
        Actor actor=new Actor(UUID.fromString(jwt.getSubject()),role);
        if(!workflow.hasActiveRole(actor))throw denied();
        UUID dept=(role==Role.MANAGER||role==Role.OFFICER)?workflow.activeDepartment(actor).orElseThrow(AttachmentController::denied):null;
        return new Scope(actor,dept);
    }
    private Locked check(Scope scope,UUID complaint){return workflow.lock(scope,complaint).orElseThrow(AttachmentController::missing);}
    private static Metadata metadata(java.sql.ResultSet rs) throws java.sql.SQLException {
        return new Metadata(rs.getObject("id",UUID.class),rs.getString("filename"),rs.getString("media_type"),rs.getInt("file_size"),
            rs.getString("uploader_role"),rs.getInt("cycle_no"),rs.getObject("created_at",OffsetDateTime.class).toInstant(),rs.getString("visibility"),rs.getString("context"),rs.getString("scan_state"));
    }
    private void log(Scope scope,UUID complaint,String event,Map<String,Object> data){
        audit.record(event,scope.actor().id(),scope.actor().role().name(),"COMPLAINT",complaint.toString(),AuditService.SUCCESS,null,data);
    }
    @GetMapping
    @Transactional
    public List<Metadata> list(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID complaint,@RequestParam(required=false) Role view){
        Scope scope=scope(jwt,view);check(scope,complaint);
        if(scope.actor().role()==Role.SUPER_ADMIN)log(scope,complaint,"COMPLAINT_ATTACHMENTS_VIEWED",Map.of());
        return jdbc.sql("select * from complaint_attachments where complaint_id=:id"+(scope.actor().role()==Role.CITIZEN?" and visibility='CITIZEN_VISIBLE'":"")+" order by created_at,id")
            .param("id",complaint).query((rs,n)->metadata(rs)).list();
    }
    @PostMapping(consumes=MediaType.MULTIPART_FORM_DATA_VALUE)
    @Transactional
    public ResponseEntity<Metadata> upload(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID complaint,@RequestParam(required=false) Role view,
                                           @RequestHeader("Idempotency-Key") UUID key,@RequestParam("file") MultipartFile file,
                                           @RequestParam(defaultValue="CITIZEN_VISIBLE") String visibility,@RequestParam(required=false) String context) throws IOException {
        Scope scope=scope(jwt,view);Locked c=check(scope,complaint);Actor actor=scope.actor();
        if(actor.role()!=Role.CITIZEN&&actor.role()!=Role.OFFICER)throw denied();
        if(!Set.of("CITIZEN_VISIBLE","INTERNAL").contains(visibility)||(actor.role()==Role.CITIZEN&&!visibility.equals("CITIZEN_VISIBLE")))throw denied();
        String purpose=context==null?(actor.role()==Role.CITIZEN?"SUBMISSION":"RESOLUTION"):context;
        if(!Set.of("SUBMISSION","MESSAGE","RESOLUTION").contains(purpose)||(actor.role()==Role.CITIZEN&&purpose.equals("RESOLUTION"))||(actor.role()==Role.OFFICER&&purpose.equals("SUBMISSION")))throw denied();
        if(file.getSize()>AttachmentValidation.MAX_SIZE||file.isEmpty())throw new ApiException(400,"INVALID_ATTACHMENT","Invalid attachment","Choose a file of at most 5 MB.",null);
        byte[] bytes=file.getBytes();
        AttachmentValidation.FileType type=AttachmentValidation.validate(file.getOriginalFilename(),file.getContentType(),bytes);
        Optional<Metadata> existing=jdbc.sql("select * from complaint_attachments where complaint_id=:c and uploader_id=:u and upload_key=:key")
            .param("c",complaint).param("u",actor.id()).param("key",key).query((rs,n)->metadata(rs)).optional();
        if(existing.isPresent())return ResponseEntity.ok(existing.get());
        if(Set.of(Status.RESOLVED,Status.CLOSED,Status.REJECTED).contains(c.status()))
            throw ApiException.conflict("COMPLAINT_TERMINAL","Evidence cannot be added to a completed complaint.");
        jdbc.sql("select id from users where id=:id for update").param("id",actor.id()).query(UUID.class).single();
        long count=jdbc.sql("select count(*) from complaint_attachments where uploader_id=:id and created_at>now()-interval '1 hour'")
            .param("id",actor.id()).query(Long.class).single();
        if(count>=20)throw ApiException.tooManyRequests("UPLOAD_RATE_LIMIT","Upload limit reached. Try again later.");
        if(jdbc.sql("select count(*) from complaint_attachments where complaint_id=:id").param("id",complaint).query(Long.class).single()>=10)
            throw ApiException.conflict("ATTACHMENT_LIMIT","Each complaint may contain at most 10 attachments.");
        bytes=ImageSanitizer.sanitize(bytes,type.mediaType());
        // Bound total database payload use; shared transaction lock serializes the quota check.
        jdbc.sql("select pg_advisory_xact_lock(6246201013)").query((r,n)->true).single();
        long used=jdbc.sql("select coalesce(sum(file_size),0) from complaint_attachments").query(Long.class).single();
        if(used+bytes.length>maxTotalBytes)throw ApiException.conflict("STORAGE_LIMIT","Demo evidence storage is at capacity.");
        String hash;
        try{hash=java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(bytes));}
        catch(java.security.NoSuchAlgorithmException ex){throw new IllegalStateException(ex);}
        Metadata saved=jdbc.sql("""
            insert into complaint_attachments(complaint_id,uploader_id,uploader_role,cycle_no,filename,media_type,file_size,upload_key,visibility,context,sha256)
            select id,:u,:role,sla_cycle_no,:filename,:mime,:size,:key,:visibility,:context,:sha from complaints where id=:c returning *
            """).param("u",actor.id()).param("role",actor.role().name()).param("filename",type.filename()).param("mime",type.mediaType())
            .param("size",bytes.length).param("key",key).param("visibility",visibility).param("context",purpose).param("sha",hash).param("c",complaint).query((rs,n)->metadata(rs)).single();
        storage.put(saved.id(),bytes);
        log(scope,complaint,"COMPLAINT_ATTACHMENT_ADDED",Map.of("attachmentId",saved.id(),"size",bytes.length,"type",type.mediaType()));
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }
    @GetMapping("/{attachment}/download")
    @Transactional
    public ResponseEntity<byte[]> download(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID complaint,@PathVariable UUID attachment,
                                           @RequestParam(required=false) Role view){
        Scope scope=scope(jwt,view);check(scope,complaint);
        Metadata item=jdbc.sql("select * from complaint_attachments where complaint_id=:c and id=:id"+(scope.actor().role()==Role.CITIZEN?" and visibility='CITIZEN_VISIBLE'":"")).param("c",complaint).param("id",attachment)
            .query((rs,n)->metadata(rs)).optional().orElseThrow(AttachmentController::missing);
        byte[] contents=storage.read(item.id());
        log(scope,complaint,"COMPLAINT_ATTACHMENT_DOWNLOADED",Map.of("attachmentId",item.id()));
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_OCTET_STREAM).contentLength(contents.length)
            .header(HttpHeaders.CONTENT_DISPOSITION,ContentDisposition.attachment().filename(item.filename(),StandardCharsets.UTF_8).build().toString())
            .header(HttpHeaders.CACHE_CONTROL,"no-store").header("X-Content-Type-Options","nosniff").body(contents);
    }
}
