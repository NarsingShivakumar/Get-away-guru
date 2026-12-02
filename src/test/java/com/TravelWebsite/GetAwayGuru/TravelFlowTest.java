package com.TravelWebsite.GetAwayGuru;
import com.fasterxml.jackson.databind.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import java.time.LocalDate;
import java.util.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:travel;MODE=PostgreSQL;DB_CLOSE_DELAY=-1","spring.datasource.driver-class-name=org.h2.Driver","spring.datasource.username=sa","spring.datasource.password=","spring.jpa.hibernate.ddl-auto=create-drop","app.jwt.secret=YWFhYWFhYWFhYWFhYWFhYWFhYWFhYWFhYWFhYWFhYWE=","app.admin.password=TestAdminPassword123!","app.admin.username=admin","app.seed.enabled=false","app.payment.mode=demo","app.payment.demo-secret=TestOnlyDemoSecretLong","app.mail.enabled=false"})
@AutoConfigureMockMvc
class TravelFlowTest {
 @Autowired MockMvc mvc; @Autowired ObjectMapper json;
 private static final String BASE="/GetAwayGuru";
 private String token(String user,String pass)throws Exception{String result=mvc.perform(post(BASE+"/login").contentType("application/json").content(json.writeValueAsString(Map.of("username",user,"password",pass)))).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();return "Bearer "+json.readTree(result).get("accessToken").asText();}
 private void register(String user)throws Exception{mvc.perform(post(BASE+"/signup").contentType("application/json").content(json.writeValueAsString(Map.of("username",user,"email",user+"@example.com","phoneNumber","9999999999","password","UserPassword123!")))).andExpect(status().isCreated());}
 @Test void catalogAuthorizationBookingHistoryAndDemoPayment() throws Exception {
  register("userone");register("usertwo");String admin=token("admin","TestAdminPassword123!"),user=token("userone","UserPassword123!"),other=token("usertwo","UserPassword123!");
  MockMultipartFile input=new MockMultipartFile("package","package.json","application/json","{\"name\":\"Test escape\",\"description\":\"Two days\",\"location\":\"Test destination\",\"region\":\"NATIONAL\",\"category\":\"affordable\",\"price\":1500.00}".getBytes());
  mvc.perform(multipart(BASE+"/admin/packages").file(input).header("Authorization",user)).andExpect(status().isForbidden());
  String packageResponse=mvc.perform(multipart(BASE+"/admin/packages").file(input).header("Authorization",admin)).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();long packageId=json.readTree(packageResponse).get("id").asLong();
  mvc.perform(get(BASE+"/packages").param("location","Test destination")).andExpect(status().isOk()).andExpect(jsonPath("$.content[0].name").value("Test escape"));
  mvc.perform(get(BASE+"/bookings")).andExpect(status().isUnauthorized());
  String body=json.writeValueAsString(Map.of("packageId",packageId,"travelDate",LocalDate.now().plusDays(10).toString(),"travellers",2,"requestId",UUID.randomUUID().toString()));
  String checkout=mvc.perform(post(BASE+"/bookings").header("Authorization",user).contentType("application/json").content(body)).andExpect(status().isOk()).andExpect(jsonPath("$.amountPaise").value(300000)).andReturn().getResponse().getContentAsString();long id=json.readTree(checkout).get("booking").get("id").asLong();
  mvc.perform(post(BASE+"/bookings").header("Authorization",user).contentType("application/json").content(body)).andExpect(status().isOk()).andExpect(jsonPath("$.booking.id").value((int)id));
  mvc.perform(post(BASE+"/bookings/"+id+"/demo-payment").header("Authorization",other).contentType("application/json").content("{\"success\":true}")).andExpect(status().isNotFound());
  mvc.perform(post(BASE+"/bookings/"+id+"/demo-payment").header("Authorization",user).contentType("application/json").content("{\"success\":true}")).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CONFIRMED"));
  mvc.perform(get(BASE+"/bookings").header("Authorization",user)).andExpect(status().isOk()).andExpect(jsonPath("$.content[0].status").value("CONFIRMED"));
  mvc.perform(get(BASE+"/bookings").header("Authorization",other)).andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(0));
  mvc.perform(delete(BASE+"/admin/packages/"+packageId).header("Authorization",admin)).andExpect(status().isNoContent());
  mvc.perform(get(BASE+"/packages/"+packageId)).andExpect(status().isNotFound());
  mvc.perform(get(BASE+"/bookings").header("Authorization",user)).andExpect(status().isOk()).andExpect(jsonPath("$.content[0].packageName").value("Test escape"));
 }
}
