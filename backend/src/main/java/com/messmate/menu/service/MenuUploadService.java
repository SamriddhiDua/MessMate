package com.messmate.menu.service;

import com.messmate.auth.entity.User;
import com.messmate.menu.MenuDtos.*;
import com.messmate.menu.service.MenuExtractionService.Entry;
import java.io.IOException;
import java.nio.file.*;
import java.time.LocalTime;
import java.util.*;
import javax.imageio.ImageIO;
import org.apache.pdfbox.Loader;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class MenuUploadService {
    private final JdbcTemplate db;
    private final MenuExtractionService extraction;
    private final Path directory;
    private final long maxBytes;
    private final int maxPages, maxFiles;
    public MenuUploadService(JdbcTemplate db, MenuExtractionService extraction,
            @Value("${app.menu.storage-directory:./private-menu-uploads}") String directory,
            @Value("${app.menu.max-file-bytes:10485760}") long maxBytes,
            @Value("${app.menu.max-pages:10}") int maxPages, @Value("${app.menu.max-files:5}") int maxFiles) {
        this.db=db; this.extraction=extraction; this.directory=Path.of(directory).toAbsolutePath().normalize();
        this.maxBytes=maxBytes; this.maxPages=maxPages; this.maxFiles=maxFiles;
    }
    @Transactional public List<Upload> upload(User user, List<MultipartFile> files) {
        if(user.getCampus()==null) throw new IllegalArgumentException("Complete your campus profile first.");
        if(files==null || files.isEmpty() || files.size()>maxFiles) throw new IllegalArgumentException("Select between 1 and "+maxFiles+" files.");
        List<String> types=new ArrayList<>();
        for(MultipartFile file:files) types.add(validate(file));
        List<Upload> results=new ArrayList<>();
        for(int i=0;i<files.size();i++) {
            MultipartFile file=files.get(i); String type=types.get(i); UUID id=UUID.randomUUID(); String key=UUID.randomUUID().toString();
            Path path=directory.resolve(key);
            try { Files.createDirectories(directory); try(var in=file.getInputStream()) { Files.copy(in,path); } }
            catch(IOException ex) { throw new IllegalStateException("Could not store the uploaded file.",ex); }
            String filename=Optional.ofNullable(file.getOriginalFilename()).orElse("upload").replace('\\','/');
            filename=filename.substring(filename.lastIndexOf('/')+1).replaceAll("[\\p{Cntrl}]", "_");
            if(filename.length()>255) filename=filename.substring(0,255);
            db.update("INSERT INTO menu_uploads(id,uploader_id,campus_id,original_filename,storage_key,content_type,file_size_bytes,processing_status) VALUES (?,?,?,?,?,?,?,'PROCESSING')",id,user.getId(),user.getCampus().getId(),filename,key,type,file.getSize());
            process(id,path,type); results.add(get(user.getId(),id));
        }
        return results;
    }
    private String validate(MultipartFile file) {
        if(file.isEmpty() || file.getSize()>maxBytes) throw new IllegalArgumentException("File must be nonempty and no larger than "+maxBytes+" bytes.");
        try {
            byte[] bytes=file.getBytes();
            if(bytes.length>=5 && bytes[0]=='%' && bytes[1]=='P' && bytes[2]=='D' && bytes[3]=='F' && bytes[4]=='-') {
                try(var pdf=Loader.loadPDF(bytes)) { if(pdf.getNumberOfPages()>maxPages) throw new IllegalArgumentException("PDF exceeds the page limit."); }
                return "application/pdf";
            }
            boolean png=bytes.length>=8 && bytes[0]==(byte)0x89 && bytes[1]=='P' && bytes[2]=='N' && bytes[3]=='G' && bytes[4]==13 && bytes[5]==10 && bytes[6]==26 && bytes[7]==10;
            boolean jpeg=bytes.length>=3 && bytes[0]==(byte)0xff && bytes[1]==(byte)0xd8 && bytes[2]==(byte)0xff;
            if(png || jpeg) { try(var stream=new java.io.ByteArrayInputStream(bytes)) { if(ImageIO.read(stream)==null) throw new IllegalArgumentException("Unreadable image."); } return png?"image/png":"image/jpeg"; }
        } catch(IOException ex) { throw new IllegalArgumentException("The file could not be read as a supported document.",ex); }
        throw new IllegalArgumentException("Only PDF, JPEG and PNG documents are supported.");
    }
    private void process(UUID id,Path path,String type) {
        try {
            var document=extraction.extract(path,type);
            int updated=db.update("UPDATE menu_extraction_results SET extracted_text=?,extraction_provider=?,status='SUCCEEDED',error_details=NULL,updated_at=CURRENT_TIMESTAMP WHERE upload_id=?",document.originalText(),document.provider(),id);
            if(updated==0) db.update("INSERT INTO menu_extraction_results(upload_id,extracted_text,extraction_provider,status) VALUES (?,?,?,'SUCCEEDED')",id,document.originalText(),document.provider());
            db.update("DELETE FROM menu_extraction_entries WHERE upload_id=?",id);
            for(Entry entry:document.entries()) insertEntry(id,new PreviewEntry(entry.dayOfWeek(),entry.date(),entry.mealType()==null?null:MealType.valueOf(entry.mealType()),entry.startsAt(),entry.endsAt(),entry.itemName(),entry.uncertain(),List.of()),entry.sortOrder());
            db.update("UPDATE menu_uploads SET processing_status='READY',error_details=NULL,updated_at=CURRENT_TIMESTAMP WHERE id=?",id);
        } catch(IllegalStateException | IllegalArgumentException ex) {
            String message=ex.getMessage()==null?"Extraction failed. Enter the menu manually.":ex.getMessage();
            if(message.length()>500) message=message.substring(0,500);
            int updated=db.update("UPDATE menu_extraction_results SET status='FAILED',error_details=?,updated_at=CURRENT_TIMESTAMP WHERE upload_id=?",message,id);
            if(updated==0) db.update("INSERT INTO menu_extraction_results(upload_id,extracted_text,extraction_provider,status,error_details) VALUES (?,'','LOCAL','FAILED',?)",id,message);
            db.update("UPDATE menu_uploads SET processing_status='FAILED',error_details=?,updated_at=CURRENT_TIMESTAMP WHERE id=?",message,id);
        }
    }
    private void insertEntry(UUID id,PreviewEntry e,int order) {
        UUID entry=UUID.randomUUID();
        db.update("INSERT INTO menu_extraction_entries(id,upload_id,day_of_week,menu_date,meal_type,starts_at,ends_at,item_name,uncertain,sort_order) VALUES (?,?,?,?,?,?,?,?,?,?)",entry,id,e.dayOfWeek(),e.date(),e.mealType()==null?null:e.mealType().name(),e.startsAt(),e.endsAt(),e.itemName(),e.uncertain(),order);
        if(e.tags()!=null) for(String tag:new HashSet<>(e.tags())) db.update("INSERT INTO menu_extraction_entry_tags(entry_id,dietary_tag_code) VALUES (?,?)",entry,tag);
    }
    private String key(UUID owner,UUID id) {
        var keys=db.queryForList("SELECT storage_key FROM menu_uploads WHERE id=? AND uploader_id=? AND processing_status<>'CANCELLED'",String.class,id,owner);
        if(keys.isEmpty()) throw new NoSuchElementException("Upload not found"); return keys.getFirst();
    }
    public List<Upload> history(UUID owner) { return db.queryForList("SELECT id FROM menu_uploads WHERE uploader_id=? AND processing_status<>'CANCELLED' ORDER BY created_at DESC",UUID.class,owner).stream().map(id->get(owner,id)).toList(); }
    public Upload get(UUID owner,UUID id) {
        key(owner,id);
        var rows=db.query("SELECT u.*,e.status AS extraction_status,e.extracted_text,e.extraction_provider FROM menu_uploads u LEFT JOIN menu_extraction_results e ON e.upload_id=u.id WHERE u.id=?",(rs,n)->new Upload(id,rs.getString("original_filename"),rs.getString("content_type"),rs.getLong("file_size_bytes"),rs.getString("processing_status"),rs.getString("error_details"),rs.getTimestamp("created_at").toInstant().toString(),rs.getString("extraction_status"),rs.getString("extracted_text"),rs.getString("extraction_provider"),entries(id)),id);
        return rows.getFirst();
    }
    private List<PreviewEntry> entries(UUID id) {
        return db.query("SELECT * FROM menu_extraction_entries WHERE upload_id=? ORDER BY sort_order",(rs,n)->{
            UUID entry=rs.getObject("id",UUID.class); Integer day=(Integer)rs.getObject("day_of_week",Integer.class); String meal=rs.getString("meal_type");
            var start=rs.getTime("starts_at"); var end=rs.getTime("ends_at");
            var date=rs.getDate("menu_date");
            return new PreviewEntry(day,date==null?null:date.toLocalDate(),meal==null?null:MealType.valueOf(meal),start==null?null:start.toLocalTime(),end==null?null:end.toLocalTime(),rs.getString("item_name"),rs.getBoolean("uncertain"),db.queryForList("SELECT dietary_tag_code FROM menu_extraction_entry_tags WHERE entry_id=?",String.class,entry));
        },id);
    }
    @Transactional public Upload save(UUID owner,UUID id,Preview preview,boolean confirm) {
        key(owner,id); Upload old=get(owner,id);
        if(old.status().equals("CONFIRMED")) throw new IllegalStateException("Confirmed menus cannot be edited.");
        Set<String> tags=new HashSet<>(db.queryForList("SELECT code FROM dietary_tags",String.class));
        if(confirm && preview.entries().isEmpty()) throw new IllegalArgumentException("Add at least one food item before confirming.");
        for(var e:preview.entries()) {
            if(e.dayOfWeek()!=null && (e.dayOfWeek()<1 || e.dayOfWeek()>7)) throw new IllegalArgumentException("Choose a valid day.");
            if(e.date()!=null && e.dayOfWeek()!=null && e.date().getDayOfWeek().getValue()!=e.dayOfWeek()) throw new IllegalArgumentException("Date and weekday must agree.");
            if(confirm && (e.dayOfWeek()==null || e.mealType()==null || e.uncertain())) throw new IllegalArgumentException("Resolve all uncertain days and meals before confirming.");
            if(e.startsAt()!=null && e.endsAt()!=null && !e.endsAt().isAfter(e.startsAt())) throw new IllegalArgumentException("Meal end must follow its start.");
            if(e.tags()!=null && !tags.containsAll(e.tags())) throw new IllegalArgumentException("Unknown dietary tag.");
        }
        db.update("DELETE FROM menu_extraction_entries WHERE upload_id=?",id); int n=0; for(var e:preview.entries()) insertEntry(id,e,n++);
        db.update("UPDATE menu_uploads SET processing_status=?,updated_at=CURRENT_TIMESTAMP WHERE id=?",confirm?"CONFIRMED":"READY",id); return get(owner,id);
    }
    @Transactional public Upload retry(UUID owner,UUID id) {
        String key=key(owner,id); if(get(owner,id).status().equals("CONFIRMED")) throw new IllegalStateException("Confirmed menus cannot be retried.");
        String type=db.queryForObject("SELECT content_type FROM menu_uploads WHERE id=?",String.class,id);
        db.update("UPDATE menu_uploads SET processing_status='PROCESSING',updated_at=CURRENT_TIMESTAMP WHERE id=?",id);
        process(id,directory.resolve(key),type); return get(owner,id);
    }
    @Transactional public void cancel(UUID owner,UUID id) {
        key(owner,id); if(get(owner,id).status().equals("CONFIRMED")) throw new IllegalStateException("Confirmed menus cannot be cancelled.");
        db.update("UPDATE menu_uploads SET processing_status='CANCELLED',updated_at=CURRENT_TIMESTAMP WHERE id=?",id);
    }
}
