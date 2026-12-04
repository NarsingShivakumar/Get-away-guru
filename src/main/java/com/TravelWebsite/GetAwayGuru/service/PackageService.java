package com.TravelWebsite.GetAwayGuru.service;
import com.TravelWebsite.GetAwayGuru.dto.ApiDtos.*;
import com.TravelWebsite.GetAwayGuru.model.HolidayPackage;
import com.TravelWebsite.GetAwayGuru.repository.HolidayPackageRepository;
import org.springframework.data.domain.*;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import java.io.IOException;
import java.time.Instant;
import java.util.*;
import com.TravelWebsite.GetAwayGuru.model.Discount;
@Service
public class PackageService {
 private final HolidayPackageRepository repo; private final PricingService pricing;
 public PackageService(HolidayPackageRepository repo,PricingService pricing){this.repo=repo;this.pricing=pricing;}
 /** Admin views always show the list price so edits never persist a sale price. */
 public static PackageView view(HolidayPackage p){return new PackageView(p.id,p.name,p.description,p.location,p.category,p.region,p.price,"/GetAwayGuru/packages/"+p.id+"/image",p.active,null,null);}
 private static PackageView view(HolidayPackage p,List<Discount> autos,PricingService pricing){var sale=pricing.sale(p,autos);return new PackageView(p.id,p.name,p.description,p.location,p.category,p.region,p.price,"/GetAwayGuru/packages/"+p.id+"/image",p.active,sale.map(PricingService.Sale::salePrice).orElse(null),sale.map(PricingService.Sale::label).orElse(null));}
 public HolidayPackage active(Long id){return repo.findByIdAndActiveTrue(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Package not found"));}
 private HolidayPackage any(Long id){return repo.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Package not found"));}
 @Transactional(readOnly=true) public PageView<PackageView> list(boolean admin,String location,HolidayPackage.Category category,int page,int size){return list(admin,location,category,null,null,null,null,page,size);}
 @Transactional(readOnly=true) public PageView<PackageView> list(boolean admin,String location,HolidayPackage.Category category,String q,java.math.BigDecimal minPrice,java.math.BigDecimal maxPrice,String sort,int page,int size){List<Discount> autos=admin?List.of():pricing.liveAutomatic(Instant.now());return PageView.of(repo.search(admin,location==null||location.isBlank()?null:location.trim(),category,q==null||q.isBlank()?null:q.trim(),minPrice,maxPrice,sort,PageRequest.of(Math.max(0,page),Math.max(1,Math.min(size,100)))).map(p->admin?view(p):view(p,autos,pricing)));}
 @Transactional(readOnly=true) public PackageView get(Long id){return view(active(id),pricing.liveAutomatic(Instant.now()),pricing);}
 @Transactional(readOnly=true) public List<Destination> destinations(){return repo.destinations().stream().map(d->new Destination(d.getLocation(),d.getRegion(),"/GetAwayGuru/packages/"+d.getId()+"/image")).toList();}
 @Transactional public PackageView save(Long id,PackageInput in,MultipartFile image)throws IOException{
   HolidayPackage p=id==null?new HolidayPackage():any(id);p.name=in.name().trim();p.description=in.description().trim();p.location=in.location().trim();p.category=in.category();p.region=in.region();p.price=in.price();
   if(image!=null&&!image.isEmpty()){byte[] bytes=image.getBytes();String mime=imageType(bytes);if(mime==null)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Only JPEG, PNG, WebP, GIF or AVIF images are supported");p.photo=bytes;p.imageContentType=mime;p.seedImagePath=null;}
   return view(repo.saveAndFlush(p));
 }
 @Transactional public void archive(Long id){any(id).active=false;}
 @Transactional public PackageView restore(Long id){HolidayPackage p=any(id);p.active=true;return view(p);}
 @Transactional(readOnly=true) public ResponseEntity<byte[]> image(Long id){HolidayPackage p=active(id);if(p.photo==null||p.photo.length==0)return ResponseEntity.notFound().build();return ResponseEntity.ok().contentType(MediaType.parseMediaType(p.imageContentType)).header("X-Content-Type-Options","nosniff").body(p.photo);}
 public static String imageType(byte[] b){if(b.length<12)return null;if((b[0]&255)==255&&(b[1]&255)==216&&(b[2]&255)==255)return "image/jpeg";if((b[0]&255)==137&&b[1]==80&&b[2]==78&&b[3]==71)return "image/png";String h=new String(b,0,12,java.nio.charset.StandardCharsets.US_ASCII);if(h.startsWith("GIF87a")||h.startsWith("GIF89a"))return "image/gif";if(h.startsWith("RIFF")&&h.endsWith("WEBP"))return "image/webp";if(h.substring(4).equals("ftypavif")||h.substring(4).equals("ftypavis"))return "image/avif";return null;}
}
