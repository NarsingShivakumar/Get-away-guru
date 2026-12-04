package com.TravelWebsite.GetAwayGuru.controller;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.*;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import java.util.*;
@RestControllerAdvice
public class ApiErrors {
    @ExceptionHandler(ResponseStatusException.class) ResponseEntity<ProblemDetail> status(ResponseStatusException e){ProblemDetail p=ProblemDetail.forStatusAndDetail(e.getStatusCode(),Objects.toString(e.getReason(),"Request failed"));if(e instanceof ApiProblem a)p.setProperty("code",a.code);return ResponseEntity.status(e.getStatusCode()).body(p);}
    @ExceptionHandler(MethodArgumentNotValidException.class) ResponseEntity<ProblemDetail> invalid(MethodArgumentNotValidException e){ProblemDetail p=ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,"Validation failed");Map<String,String> fields=new LinkedHashMap<>();e.getBindingResult().getFieldErrors().forEach(f->fields.putIfAbsent(f.getField(),f.getDefaultMessage()));p.setProperty("fields",fields);return ResponseEntity.badRequest().body(p);}
    @ExceptionHandler({DataIntegrityViolationException.class,OptimisticLockingFailureException.class}) ResponseEntity<ProblemDetail> conflict(Exception e){return ResponseEntity.status(409).body(ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,"Conflicting update or duplicate record; refresh and retry"));}
    @ExceptionHandler(MaxUploadSizeExceededException.class) ResponseEntity<ProblemDetail> large(MaxUploadSizeExceededException e){return ResponseEntity.status(413).body(ProblemDetail.forStatusAndDetail(HttpStatus.PAYLOAD_TOO_LARGE,"Image must be at most 5 MB"));}
}
