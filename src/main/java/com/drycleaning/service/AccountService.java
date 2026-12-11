package com.drycleaning.service;
import com.drycleaning.entity.*;
import com.drycleaning.repository.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;
@Service
public class AccountService {
    private final UserRepository users;
    private final OrderRepository orders;
    private final PasswordEncoder encoder;
    public AccountService(UserRepository users,OrderRepository orders,PasswordEncoder encoder){this.users=users;this.orders=orders;this.encoder=encoder;}
    public UserAccount byName(String name){return users.findByUsernameIgnoreCase(name).orElseThrow(()->new BusinessException("Учётная запись не найдена"));}
    public UserAccount byId(Long id){return users.findById(id).orElseThrow(()->new BusinessException("Пользователь не найден"));}
    @Transactional public UserAccount create(String username,String password,String fullName,String phone,Role role){
        username=clean(username,50,"Логин");
        if(!username.matches("[a-zA-Z0-9_.-]{3,50}"))throw new BusinessException("Логин: от 3 символов, латинские буквы, цифры, точка, дефис или подчёркивание");
        if(users.existsByUsernameIgnoreCase(username))throw new BusinessException("Этот логин уже занят");
        if(password==null||password.length()<6||password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length>72)throw new BusinessException("Пароль: минимум 6 символов и не более 72 байт");
        UserAccount u=new UserAccount();u.setUsername(username.toLowerCase(Locale.ROOT));u.setPasswordHash(encoder.encode(password));u.setRole(role);
        u.setFullName(clean(fullName,120,"ФИО"));u.setPhone(phone(phone));return users.save(u);
    }
    @Transactional public void updateProfile(Long id,String fullName,String phone){UserAccount u=byId(id);u.setFullName(clean(fullName,120,"ФИО"));u.setPhone(phone(phone));}
    @Transactional public void changeRole(Long id,Role role,Long actor){
        if(id.equals(actor))throw new BusinessException("Нельзя изменить собственную роль");
        UserAccount u=byId(id);
        u.setRole(role);
    }
    @Transactional public void remove(Long id,Long actor){
        if(id.equals(actor))throw new BusinessException("Нельзя удалить собственную учётную запись");
        if(orders.existsByClientId(id))throw new BusinessException("У пользователя есть связанные заказы; сначала удалите их");
        users.delete(byId(id));
    }
    public List<UserAccount> list(String q){String needle=needle(q);return users.findAll().stream().filter(u->(u.getUsername()+" "+u.getFullName()+" "+u.getPhone()).toLowerCase(Locale.ROOT).contains(needle)).sorted(Comparator.comparing(UserAccount::getFullName,String.CASE_INSENSITIVE_ORDER)).toList();}
    public List<UserAccount> clients(){return users.findByRoleOrderByFullNameAsc(Role.CLIENT);}
    public static String clean(String value,int max,String field){
        if(value==null||value.isBlank())throw new BusinessException("Заполните поле «"+field+"»");
        value=value.strip();if(value.length()>max)throw new BusinessException("Поле «"+field+"» слишком длинное (до "+max+" символов)");return value;
    }
    public static String optional(String value,int max,String field){if(value==null||value.isBlank())return "";return clean(value,max,field);}
    public static String needle(String q){return q==null?"":q.strip().toLowerCase(Locale.ROOT);}
    private String phone(String phone){phone=clean(phone,30,"Телефон");if(!phone.matches("[+0-9() \\-]{5,30}")||phone.replaceAll("\\D","").length()<5)throw new BusinessException("Укажите корректный телефон");return phone;}
}
