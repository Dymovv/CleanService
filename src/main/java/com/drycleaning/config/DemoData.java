package com.drycleaning.config;
import com.drycleaning.entity.*;
import com.drycleaning.repository.*;
import com.drycleaning.service.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import java.math.BigDecimal;
import java.time.LocalDateTime;
@Configuration
public class DemoData {
    @Bean @ConditionalOnProperty(name="app.demo",havingValue="true")
    CommandLineRunner demo(UserRepository users,CleaningServiceRepository services,OrderRepository orders,AccountService accounts,CatalogService catalog){
        return args->{
            if(users.count()>0)return;
            accounts.create("admin","Admin123!","Администратор системы","+7 900 100-00-01",Role.ADMIN);
            accounts.create("manager","Manager123!","Мария Соколова","+7 900 100-00-02",Role.MANAGER);
            UserAccount client=accounts.create("client","Client123!","Анна Иванова","+7 900 100-00-03",Role.CLIENT);
            UserAccount other=accounts.create("client2","Client123!","Иван Смирнов","+7 900 100-00-04",Role.CLIENT);
            String[][] data={{"Чистка пальто","Деликатная чистка верхней одежды","1500"},{"Чистка костюма","Пиджак и брюки","1200"},{"Чистка куртки","Удаление загрязнений с верхней одежды","900"},{"Чистка платья","Бережная обработка ткани","800"},{"Чистка пуховика","Стирка и восстановление объёма","1800"},{"Чистка ковра","Глубокая очистка","1400"}};
            CleaningService[] items=new CleaningService[data.length];for(int i=0;i<data.length;i++)items[i]=catalog.save(null,data[i][0],data[i][1],new BigDecimal(data[i][2]));
            for(int i=0;i<8;i++){CleaningOrder o=new CleaningOrder();o.setClient(i%3==0?other:client);o.setService(items[i%items.length]);o.setItemName(items[i%items.length].getName().substring(7));o.setNote("");o.setTotalPrice(items[i%items.length].getPrice());o.setCreatedAt(LocalDateTime.now().minusDays(9-i));o.setStatus(OrderStatus.values()[i%4]);if(i%4>=2)o.setCompletedAt(o.getCreatedAt().plusHours(30+i));orders.save(o);}
        };
    }
}
