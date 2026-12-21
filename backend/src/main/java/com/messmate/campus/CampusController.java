package com.messmate.campus;
import com.messmate.campus.entity.*; import com.messmate.campus.repository.*; import java.util.*; import org.springframework.web.bind.annotation.*; import jakarta.validation.Valid; import jakarta.validation.constraints.*; import org.springframework.security.access.prepost.PreAuthorize; import org.springframework.transaction.annotation.Transactional;
@RestController @RequestMapping("/api/v1/campuses") public class CampusController {
 private final CampusRepository campuses; private final HostelRepository hostels;
 public CampusController(CampusRepository campuses,HostelRepository hostels){this.campuses=campuses;this.hostels=hostels;}
 @GetMapping public List<CampusDto> campuses(){return campuses.findAll().stream().map(c->new CampusDto(c.getId(),c.getName(),c.getAddress(),c.getProvenance(),c.getSourceDescription())).toList();}
 @GetMapping("/{campusId}/hostels") public List<HostelDto> hostels(@PathVariable UUID campusId){return hostels.findByCampusIdAndActiveTrueOrderByName(campusId).stream().map(h->new HostelDto(h.getId(),h.getCampus().getId(),h.getName(),h.getCategory().name(),h.getProvenance())).toList();}
 @PostMapping("/{campusId}/hostels") @PreAuthorize("hasRole('ADMIN')") @Transactional public HostelDto addHostel(@PathVariable UUID campusId,@Valid @RequestBody CreateHostel body){Campus campus=campuses.findById(campusId).orElseThrow(()->new NoSuchElementException("Campus not found"));Hostel h=hostels.save(new Hostel(campus,body.name().trim(),Hostel.Category.valueOf(body.category()),body.provenance(),body.sourceDescription()));return new HostelDto(h.getId(),campusId,h.getName(),h.getCategory().name(),h.getProvenance());}
 public record CreateHostel(@NotBlank @Size(max=160) String name,@NotBlank @Pattern(regexp="BOYS|GIRLS|COED|OTHER|UNKNOWN") String category,@NotBlank @Pattern(regexp="VERIFIED_PUBLIC_INFORMATION|USER_PROVIDED_INFORMATION|SIMULATED_DEMO_DATA") String provenance,@NotBlank @Size(max=500) String sourceDescription){}
 public record CampusDto(UUID id,String name,String address,String provenance,String sourceDescription){} public record HostelDto(UUID id,UUID campusId,String name,String category,String provenance){}
}
