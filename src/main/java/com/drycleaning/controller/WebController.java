package com.drycleaning.controller;
import com.drycleaning.entity.*;
import com.drycleaning.repository.UserRepository;
import com.drycleaning.service.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.math.BigDecimal;
import java.security.Principal;
import java.util.*;
@Controller
public class WebController {
    private final AccountService accounts; private final CatalogService catalog; private final OrderService orders; private final UserRepository users;
    public WebController(AccountService accounts,CatalogService catalog,OrderService orders,UserRepository users){this.accounts=accounts;this.catalog=catalog;this.orders=orders;this.users=users;}
    @Value("${app.author.name:${AUTHOR_NAME:Укажите ФИО}}") private String authorName;
    @Value("${app.author.group:${AUTHOR_GROUP:Укажите учебную группу}}") private String authorGroup;
    @Value("${app.author.email:${AUTHOR_EMAIL:Укажите контакт}}") private String authorEmail;
    @Value("${app.author.start:${PROJECT_START:Укажите дату начала}}") private String authorStart;
    @Value("${app.author.end:${PROJECT_END:Укажите дату завершения}}") private String authorEnd;
    @ModelAttribute("current") public UserAccount current(Principal p){return p==null?null:accounts.byName(p.getName());}
    private UserAccount actor(Principal p){return accounts.byName(p.getName());}
    private String success(RedirectAttributes ra,String message,String path){ra.addFlashAttribute("success",message);return "redirect:"+path;}
    private String failure(RedirectAttributes ra,BusinessException e,String path){ra.addFlashAttribute("problem",e.getMessage());return "redirect:"+path;}
    @GetMapping("/login") public String login(Principal p){return p==null?"login":"redirect:/";}
    @GetMapping("/register") public String register(Principal p){return p==null?"register":"redirect:/";}
    @PostMapping("/register") public String register(@RequestParam(name="username") String username,@RequestParam(name="password") String password,@RequestParam(name="fullName") String fullName,@RequestParam(name="phone") String phone,RedirectAttributes ra){
        try{accounts.create(username,password,fullName,phone,Role.CLIENT);return success(ra,"Регистрация завершена. Войдите в систему.","/login");}
        catch(BusinessException e){return failure(ra,e,"/register");}
    }
    @GetMapping("/") public String home(Principal p,Model m){
        UserAccount u=actor(p);var list=orders.list(u,"",null,"newest");
        m.addAttribute("recent",list.stream().limit(5).toList());m.addAttribute("orderCount",list.size());
        m.addAttribute("processing",list.stream().filter(o->o.getStatus()==OrderStatus.ACCEPTED||o.getStatus()==OrderStatus.CLEANING).count());
        m.addAttribute("ready",list.stream().filter(o->o.getStatus()==OrderStatus.READY).count());
        m.addAttribute("serviceCount",catalog.list("","name").size());
        return "home";
    }
    @GetMapping("/services") public String services(@RequestParam(name="q", defaultValue="") String q,@RequestParam(name="sort", defaultValue="name") String sort,Model m){
        m.addAttribute("items",catalog.list(q,sort));m.addAttribute("q",q);m.addAttribute("sort",sort);return "services";
    }
    @GetMapping("/admin/services/new") public String newService(Model m){m.addAttribute("item",new CleaningService());return "service-form";}
    @GetMapping("/admin/services/{id}/edit") public String editService(@PathVariable(name="id") Long id,Model m){m.addAttribute("item",catalog.get(id));return "service-form";}
    @PostMapping("/admin/services/save") public String saveService(@RequestParam(name="id", required=false) Long id,@RequestParam(name="name") String name,@RequestParam(name="description", defaultValue="") String description,@RequestParam(name="price") BigDecimal price,RedirectAttributes ra){
        String back=id==null?"/admin/services/new":"/admin/services/"+id+"/edit";
        try{catalog.save(id,name,description,price);return success(ra,"Услуга сохранена.","/services");}catch(BusinessException e){return failure(ra,e,back);}
    }
    @PostMapping("/admin/services/{id}/delete") public String deleteService(@PathVariable(name="id") Long id,RedirectAttributes ra){
        try{catalog.delete(id);return success(ra,"Услуга удалена.","/services");}catch(BusinessException e){return failure(ra,e,"/services");}
    }
    @GetMapping("/orders") public String listOrders(Principal p,@RequestParam(name="q", defaultValue="") String q,@RequestParam(name="status", required=false) OrderStatus status,@RequestParam(name="sort", defaultValue="newest") String sort,Model m){
        m.addAttribute("items",orders.list(actor(p),q,status,sort));m.addAttribute("q",q);m.addAttribute("status",status);m.addAttribute("sort",sort);m.addAttribute("statuses",OrderStatus.values());return "orders";
    }
    @GetMapping("/orders/new") public String newOrder(@RequestParam(name="serviceId", required=false) Long serviceId,Principal p,Model m){
        m.addAttribute("order",new CleaningOrder());m.addAttribute("selectedService",serviceId);m.addAttribute("services",catalog.list("","name"));m.addAttribute("clients",accounts.clients());return "order-form";
    }
    @PostMapping("/orders/new") public String createOrder(Principal p,@RequestParam(name="clientId", required=false) Long clientId,@RequestParam(name="serviceId") Long serviceId,@RequestParam(name="itemName") String itemName,@RequestParam(name="note", defaultValue="") String note,RedirectAttributes ra){
        try{var o=orders.create(actor(p),clientId,serviceId,itemName,note);return success(ra,"Заказ №"+o.getId()+" оформлен.","/orders");}
        catch(BusinessException e){return failure(ra,e,"/orders/new");}
    }
    @GetMapping("/orders/{id}") public String orderDetails(@PathVariable(name="id") Long id,Principal p,Model m){
        var o=orders.get(id,actor(p));m.addAttribute("order",o);m.addAttribute("next",Arrays.stream(OrderStatus.values()).filter(s->s!=o.getStatus()&&o.getStatus().canChangeTo(s)).findFirst().orElse(null));return "order-detail";
    }
    @GetMapping("/staff/orders/{id}/edit") public String editOrder(@PathVariable(name="id") Long id,Principal p,Model m){
        var o=orders.get(id,actor(p));m.addAttribute("order",o);m.addAttribute("selectedService",o.getService().getId());m.addAttribute("services",catalog.list("","name"));return "order-form";
    }
    @PostMapping("/staff/orders/{id}/edit") public String updateOrder(@PathVariable(name="id") Long id,Principal p,@RequestParam(name="serviceId") Long serviceId,@RequestParam(name="itemName") String itemName,@RequestParam(name="note", defaultValue="") String note,RedirectAttributes ra){
        try{orders.edit(id,actor(p),serviceId,itemName,note);return success(ra,"Заказ обновлён.","/orders/"+id);}catch(BusinessException e){return failure(ra,e,"/staff/orders/"+id+"/edit");}
    }
    @PostMapping("/staff/orders/{id}/status") public String status(@PathVariable(name="id") Long id,Principal p,@RequestParam(name="status") OrderStatus status,RedirectAttributes ra){
        try{orders.status(id,actor(p),status);return success(ra,"Статус обновлён.","/orders/"+id);}catch(BusinessException e){return failure(ra,e,"/orders/"+id);}
    }
    @PostMapping("/staff/orders/{id}/delete") public String deleteOrder(@PathVariable(name="id") Long id,Principal p,RedirectAttributes ra){
        try{orders.delete(id,actor(p));return success(ra,"Заказ удалён.","/orders");}catch(BusinessException e){return failure(ra,e,"/orders");}
    }
    @GetMapping("/profile") public String profile(){return "profile";}
    @PostMapping("/profile") public String updateProfile(Principal p,@RequestParam(name="fullName") String fullName,@RequestParam(name="phone") String phone,RedirectAttributes ra){
        try{accounts.updateProfile(actor(p).getId(),fullName,phone);return success(ra,"Данные обновлены.","/profile");}catch(BusinessException e){return failure(ra,e,"/profile");}
    }
    @GetMapping("/staff/clients") public String clients(@RequestParam(name="q", defaultValue="") String q,Model m){
        m.addAttribute("items",accounts.list(q).stream().filter(u->u.getRole()==Role.CLIENT).toList());m.addAttribute("q",q);return "clients";
    }
    @GetMapping("/staff/clients/new") public String newClient(){return "client-form";}
    @PostMapping("/staff/clients/new") public String createClient(@RequestParam(name="username") String username,@RequestParam(name="password") String password,@RequestParam(name="fullName") String fullName,@RequestParam(name="phone") String phone,RedirectAttributes ra){
        try{accounts.create(username,password,fullName,phone,Role.CLIENT);return success(ra,"Клиент зарегистрирован.","/staff/clients");}catch(BusinessException e){return failure(ra,e,"/staff/clients/new");}
    }
    @GetMapping("/admin/users") public String listUsers(@RequestParam(name="q", defaultValue="") String q,Model m){m.addAttribute("items",accounts.list(q));m.addAttribute("q",q);m.addAttribute("roles",Role.values());return "users";}
    @PostMapping("/admin/users/{id}/role") public String role(@PathVariable(name="id") Long id,@RequestParam(name="role") Role role,Principal p,RedirectAttributes ra){
        try{accounts.changeRole(id,role,actor(p).getId());return success(ra,"Роль изменена.","/admin/users");}catch(BusinessException e){return failure(ra,e,"/admin/users");}
    }
    @PostMapping("/admin/users/{id}/delete") public String deleteUser(@PathVariable(name="id") Long id,Principal p,RedirectAttributes ra){
        try{accounts.remove(id,actor(p).getId());return success(ra,"Пользователь удалён.","/admin/users");}catch(BusinessException e){return failure(ra,e,"/admin/users");}
    }
    @GetMapping("/admin/users/{id}/edit") public String editUser(@PathVariable(name="id") Long id,Model m){m.addAttribute("item",accounts.byId(id));return "user-form";}
    @PostMapping("/admin/users/{id}/edit") public String saveUser(@PathVariable(name="id") Long id,@RequestParam(name="fullName") String fullName,@RequestParam(name="phone") String phone,RedirectAttributes ra){
        try{accounts.updateProfile(id,fullName,phone);return success(ra,"Пользователь обновлён.","/admin/users");}catch(BusinessException e){return failure(ra,e,"/admin/users/"+id+"/edit");}
    }
    @GetMapping("/admin/statistics") public String statistics(Model m){m.addAttribute("stats",orders.statistics(users.count(),users.countByRole(Role.CLIENT)));return "statistics";}
    @GetMapping("/about") public String about(Model m){m.addAttribute("authorName",authorName);m.addAttribute("authorGroup",authorGroup);m.addAttribute("authorEmail",authorEmail);m.addAttribute("authorStart",authorStart);m.addAttribute("authorEnd",authorEnd);return "about";}
    @GetMapping("/denied") public String denied(jakarta.servlet.http.HttpServletResponse response){response.setStatus(403);return "denied";}
}
