package com.messmate.menu;

import com.messmate.auth.repository.UserRepository;
import com.messmate.menu.MenuDtos.*;
import com.messmate.menu.service.MenuUploadService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController @RequestMapping("/api/v1/menu-uploads")
public class MenuUploadController {
    private final MenuUploadService uploads;
    private final UserRepository users;
    public MenuUploadController(MenuUploadService uploads,UserRepository users) { this.uploads=uploads; this.users=users; }
    private UUID owner(Authentication auth) { return users.findByEmail(auth.getName()).orElseThrow().getId(); }
    @PostMapping @ResponseStatus(HttpStatus.CREATED) public List<Upload> upload(Authentication auth,@RequestParam("files") List<MultipartFile> files) {
        return uploads.upload(users.findByEmail(auth.getName()).orElseThrow(),files);
    }
    @GetMapping public List<Upload> history(Authentication auth) { return uploads.history(owner(auth)); }
    @GetMapping("/{id}") public Upload get(Authentication auth,@PathVariable UUID id) { return uploads.get(owner(auth),id); }
    @PutMapping("/{id}/preview") public Upload save(Authentication auth,@PathVariable UUID id,@Valid @RequestBody Preview preview) { return uploads.save(owner(auth),id,preview,false); }
    @PostMapping("/{id}/confirm") public Upload confirm(Authentication auth,@PathVariable UUID id,@Valid @RequestBody Preview preview) { return uploads.save(owner(auth),id,preview,true); }
    @PostMapping("/{id}/retry") public Upload retry(Authentication auth,@PathVariable UUID id) { return uploads.retry(owner(auth),id); }
    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void cancel(Authentication auth,@PathVariable UUID id) { uploads.cancel(owner(auth),id); }
}
