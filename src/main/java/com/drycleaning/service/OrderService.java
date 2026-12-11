package com.drycleaning.service;
import com.drycleaning.entity.*;
import com.drycleaning.repository.*;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.*;
import java.math.*;
import java.util.*;
@Service
public class OrderService {
    private final OrderRepository orders;
    private final AccountService accounts;
    private final CatalogService catalog;
    public OrderService(OrderRepository orders,AccountService accounts,CatalogService catalog){this.orders=orders;this.accounts=accounts;this.catalog=catalog;}
    public boolean staff(UserAccount user){return user.getRole()!=Role.CLIENT;}
    public CleaningOrder get(Long id,UserAccount actor){CleaningOrder o=orders.findById(id).orElseThrow(()->new BusinessException("Заказ не найден"));if(!staff(actor)&&!o.getClient().getId().equals(actor.getId()))throw new org.springframework.security.access.AccessDeniedException("Чужой заказ");return o;}
    public List<CleaningOrder> list(UserAccount actor,String q,OrderStatus status,String sort){
        List<CleaningOrder> source=staff(actor)?orders.findAll():orders.findByClientId(actor.getId(),Sort.by("id").descending());
        Comparator<CleaningOrder> cmp=switch(sort==null?"":sort){case "oldest"->Comparator.comparing(CleaningOrder::getCreatedAt);case "price"->Comparator.comparing(CleaningOrder::getTotalPrice);case "priceDesc"->Comparator.comparing(CleaningOrder::getTotalPrice).reversed();case "client"->Comparator.comparing(o->o.getClient().getFullName(),String.CASE_INSENSITIVE_ORDER);default->Comparator.comparing(CleaningOrder::getCreatedAt).reversed();};
        String needle=AccountService.needle(q);
        return source.stream().filter(o->status==null||o.getStatus()==status).filter(o->(o.getId()+" "+o.getItemName()+" "+o.getService().getName()+" "+o.getClient().getFullName()+" "+o.getClient().getPhone()).toLowerCase(Locale.ROOT).contains(needle)).sorted(cmp).toList();
    }
    @Transactional public CleaningOrder create(UserAccount actor,Long clientId,Long serviceId,String itemName,String note){
        UserAccount client=staff(actor)&&clientId!=null?accounts.byId(clientId):actor;
        if(!client.getId().equals(actor.getId())&&client.getRole()!=Role.CLIENT)throw new BusinessException("Выберите клиента");
        CleaningService service=catalog.get(serviceId);CleaningOrder o=new CleaningOrder();
        o.setClient(client);o.setService(service);o.setItemName(AccountService.clean(itemName,150,"Изделие"));o.setNote(AccountService.optional(note,500,"Примечание"));o.setTotalPrice(service.getPrice());o.setStatus(OrderStatus.ACCEPTED);o.setCreatedAt(LocalDateTime.now());return orders.save(o);
    }
    @Transactional public void edit(Long id,UserAccount actor,Long serviceId,String itemName,String note){
        requireStaff(actor);CleaningOrder o=get(id,actor);if(o.getStatus()==OrderStatus.ISSUED)throw new BusinessException("Выданный заказ нельзя редактировать");
        CleaningService s=catalog.get(serviceId);if(!s.getId().equals(o.getService().getId())){o.setService(s);o.setTotalPrice(s.getPrice());}
        o.setItemName(AccountService.clean(itemName,150,"Изделие"));o.setNote(AccountService.optional(note,500,"Примечание"));
    }
    @Transactional public void status(Long id,UserAccount actor,OrderStatus next){
        requireStaff(actor);CleaningOrder o=get(id,actor);if(!o.getStatus().canChangeTo(next))throw new BusinessException("Следующий статус должен соответствовать этапу обработки");
        if(next!=o.getStatus()&&next==OrderStatus.READY)o.setCompletedAt(LocalDateTime.now());o.setStatus(next);
    }
    @Transactional public void delete(Long id,UserAccount actor){requireStaff(actor);orders.delete(get(id,actor));}
    public void requireStaff(UserAccount u){if(!staff(u))throw new org.springframework.security.access.AccessDeniedException("Недостаточно прав");}
    public record Statistics(long total,long users,long clients,long accepted,long cleaning,long ready,long issued,BigDecimal revenue,String averageHours){}
    public Statistics statistics(long users,long clients){
        List<CleaningOrder> all=orders.findAll();
        long[] counts=new long[4];BigDecimal revenue=BigDecimal.ZERO;long minutes=0,completed=0;
        for(CleaningOrder o:all){counts[o.getStatus().ordinal()]++;if(o.getStatus()==OrderStatus.ISSUED)revenue=revenue.add(o.getTotalPrice());if(o.getCompletedAt()!=null){minutes+=Duration.between(o.getCreatedAt(),o.getCompletedAt()).toMinutes();completed++;}}
        String avg=completed==0?"Нет данных":String.format(Locale.forLanguageTag("ru"),"%.1f ч",minutes/(60.0*completed));
        return new Statistics(all.size(),users,clients,counts[0],counts[1],counts[2],counts[3],revenue,avg);
    }
}
