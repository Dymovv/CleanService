package com.drycleaning;
import com.drycleaning.entity.*;
import com.drycleaning.repository.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.*;
import java.util.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:clean;MODE=PostgreSQL;DB_CLOSE_DELAY=-1","spring.datasource.username=sa","spring.datasource.password=","spring.jpa.hibernate.ddl-auto=create-drop","app.demo=true"})
@AutoConfigureMockMvc
class ApplicationTest {
    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired OrderRepository orders;
    @Autowired CleaningServiceRepository services;
    MockHttpSession login(String name,String password) throws Exception{
        return (MockHttpSession)mvc.perform(post("/login").with(csrf()).param("username",name).param("password",password)).andExpect(status().is3xxRedirection()).andReturn().getRequest().getSession(false);
    }
    @Test void authenticationAndViews() throws Exception {
        mvc.perform(get("/orders")).andExpect(status().is3xxRedirection());
        mvc.perform(get("/login")).andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString("Добро пожаловать")));
        mvc.perform(get("/register")).andExpect(status().isOk());
        var admin=login("admin","Admin123!");
        var order=orders.findAll().getFirst();
        var service=services.findAll().getFirst();
        var user=users.findAll().getFirst();
        for(String path:List.of("/","/services","/orders","/orders/new","/orders/"+order.getId(),"/staff/orders/"+order.getId()+"/edit","/staff/clients","/staff/clients/new","/admin/services/new","/admin/services/"+service.getId()+"/edit","/admin/users","/admin/users/"+user.getId()+"/edit","/admin/statistics","/profile","/about")){
            mvc.perform(get(path).session(admin)).andExpect(status().isOk());
        }
    }
    @Test void clientCannotSeeOthersOrModifyRoles() throws Exception {
        var session=login("client","Client123!");
        var otherOrder=orders.findAll().stream().filter(o->o.getClient().getUsername().equals("client2")).findFirst().orElseThrow();
        mvc.perform(get("/orders/"+otherOrder.getId()).session(session)).andExpect(status().isForbidden());
        mvc.perform(get("/admin/users").session(session)).andExpect(status().isForbidden());
        mvc.perform(post("/staff/orders/"+otherOrder.getId()+"/delete").session(session).with(csrf())).andExpect(status().isForbidden());
        var result=mvc.perform(get("/orders").session(session)).andExpect(status().isOk()).andReturn();
        assertThat(result.getModelAndView().getModel().get("items")).isInstanceOf(List.class);
        @SuppressWarnings("unchecked") List<CleaningOrder> items=(List<CleaningOrder>)result.getModelAndView().getModel().get("items");
        assertThat(items).allMatch(o->o.getClient().getUsername().equals("client"));
        mvc.perform(post("/orders/new").session(session).param("serviceId","1").param("itemName","Без CSRF")).andExpect(status().isForbidden());
    }
    @Test void orderLifecycleAndValidation() throws Exception {
        var client=login("client","Client123!");
        var manager=login("manager","Manager123!");
        Long service=services.findAll().getFirst().getId();
        mvc.perform(post("/orders/new").session(client).with(csrf()).param("serviceId",service.toString()).param("itemName","Тестовое изделие").param("note","<script>alert(1)</script>")).andExpect(redirectedUrl("/orders"));
        var order=orders.findAll().stream().filter(o->o.getItemName().equals("Тестовое изделие")).findFirst().orElseThrow();
        Long id=order.getId();
        mvc.perform(get("/orders/"+id).session(client)).andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString("&lt;script&gt;")));
        mvc.perform(post("/staff/orders/"+id+"/status").session(manager).with(csrf()).param("status","ISSUED")).andExpect(flash().attributeExists("problem"));
        assertThat(orders.findById(id).orElseThrow().getStatus()).isEqualTo(OrderStatus.ACCEPTED);
        for(String s:List.of("CLEANING","READY","ISSUED"))mvc.perform(post("/staff/orders/"+id+"/status").session(manager).with(csrf()).param("status",s)).andExpect(flash().attributeExists("success"));
        assertThat(orders.findById(id).orElseThrow().getCompletedAt()).isNotNull();
        mvc.perform(post("/staff/orders/"+id+"/delete").session(manager).with(csrf())).andExpect(redirectedUrl("/orders"));
        assertThat(orders.existsById(id)).isFalse();
    }
    @Test void registerAndCatalogCrud() throws Exception {
        mvc.perform(post("/register").with(csrf()).param("username","testuser").param("password","test1234").param("fullName","Тестовый Клиент").param("phone","+7 900 234-56-78")).andExpect(redirectedUrl("/login"));
        var u=users.findByUsernameIgnoreCase("testuser").orElseThrow();
        assertThat(u.getPasswordHash()).isNotEqualTo("test1234");assertThat(u.getRole()).isEqualTo(Role.CLIENT);
        var admin=login("admin","Admin123!");
        mvc.perform(post("/admin/services/save").session(admin).with(csrf()).param("name","Тестовая услуга").param("description","Тест").param("price","123.45")).andExpect(redirectedUrl("/services"));
        var item=services.findByNameIgnoreCase("Тестовая услуга").orElseThrow();
        mvc.perform(post("/admin/services/save").session(admin).with(csrf()).param("id",item.getId().toString()).param("name","Тестовая услуга").param("price","-10")).andExpect(flash().attributeExists("problem"));
        mvc.perform(post("/admin/services/save").session(admin).with(csrf()).param("id",item.getId().toString()).param("name","Тестовая услуга").param("price","456.78")).andExpect(flash().attributeExists("success"));
        assertThat(services.findById(item.getId()).orElseThrow().getPrice()).isEqualByComparingTo("456.78");
        mvc.perform(post("/admin/services/"+item.getId()+"/delete").session(admin).with(csrf())).andExpect(flash().attributeExists("success"));
        assertThat(services.existsById(item.getId())).isFalse();
        mvc.perform(post("/admin/users/"+u.getId()+"/role").session(admin).with(csrf()).param("role","MANAGER")).andExpect(flash().attributeExists("success"));
        assertThat(users.findById(u.getId()).orElseThrow().getRole()).isEqualTo(Role.MANAGER);
        mvc.perform(post("/admin/users/"+u.getId()+"/delete").session(admin).with(csrf())).andExpect(flash().attributeExists("success"));
    }
}
