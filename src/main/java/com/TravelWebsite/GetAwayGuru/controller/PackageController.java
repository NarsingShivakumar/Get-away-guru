package com.TravelWebsite.GetAwayGuru.controller;
import com.TravelWebsite.GetAwayGuru.dto.ApiDtos.*;
import com.TravelWebsite.GetAwayGuru.model.HolidayPackage;
import com.TravelWebsite.GetAwayGuru.service.PackageService;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.util.List;
import java.io.IOException;
@RestController @RequestMapping("/GetAwayGuru")
public class PackageController {
 private final PackageService service; public PackageController(PackageService service){this.service=service;}
 @GetMapping("/packages") public PageView<PackageView> list(@RequestParam(required=false) String location,@RequestParam(required=false) HolidayPackage.Category category,@RequestParam(required=false) @jakarta.validation.constraints.Size(max=80) String q,@RequestParam(required=false) java.math.BigDecimal minPrice,@RequestParam(required=false) java.math.BigDecimal maxPrice,@RequestParam(defaultValue="recommended") @jakarta.validation.constraints.Pattern(regexp="recommended|price_asc|price_desc|name_asc") String sort,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="24") int size){return service.list(false,location,category,q,minPrice,maxPrice,sort,page,size);}
 @GetMapping("/packages/{id}") public PackageView get(@PathVariable Long id){return service.get(id);}
 @GetMapping("/packages/{id}/image") public ResponseEntity<byte[]> image(@PathVariable Long id){return service.image(id);}
 @GetMapping("/destinations") public List<Destination> destinations(){return service.destinations();}
 @GetMapping("/admin/packages") public PageView<PackageView> admin(@RequestParam(required=false) String location,@RequestParam(required=false) HolidayPackage.Category category,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size){return service.list(true,location,category,page,size);}
 @PostMapping(value="/admin/packages",consumes=MediaType.MULTIPART_FORM_DATA_VALUE) @ResponseStatus(HttpStatus.CREATED) public PackageView create(@Valid @RequestPart("package") PackageInput input,@RequestPart(value="image",required=false) MultipartFile image)throws IOException{return service.save(null,input,image);}
 @PutMapping(value="/admin/packages/{id}",consumes=MediaType.MULTIPART_FORM_DATA_VALUE) public PackageView update(@PathVariable Long id,@Valid @RequestPart("package") PackageInput input,@RequestPart(value="image",required=false) MultipartFile image)throws IOException{return service.save(id,input,image);}
 @DeleteMapping("/admin/packages/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void archive(@PathVariable Long id){service.archive(id);}
 @PostMapping("/admin/packages/{id}/restore") public PackageView restore(@PathVariable Long id){return service.restore(id);}
}
