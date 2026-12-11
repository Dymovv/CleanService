package com.drycleaning.service;
import com.drycleaning.entity.CleaningService;
import com.drycleaning.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.*;
import java.util.*;
@Service
public class CatalogService {
    private final CleaningServiceRepository services; private final OrderRepository orders;
    public CatalogService(CleaningServiceRepository services,OrderRepository orders){this.services=services;this.orders=orders;}
    public CleaningService get(Long id){return services.findById(id).orElseThrow(()->new BusinessException("Услуга не найдена"));}
    public List<CleaningService> list(String q,String sort){
        Comparator<CleaningService> cmp=switch(sort==null?"":sort){case "price"->Comparator.comparing(CleaningService::getPrice);case "priceDesc"->Comparator.comparing(CleaningService::getPrice).reversed();default->Comparator.comparing(CleaningService::getName,String.CASE_INSENSITIVE_ORDER);};
        String needle=AccountService.needle(q);
        return services.findAll().stream().filter(s->(s.getName()+" "+s.getDescription()).toLowerCase(Locale.ROOT).contains(needle)).sorted(cmp).toList();
    }
    @Transactional public CleaningService save(Long id,String name,String description,BigDecimal price){
        String normalized=AccountService.clean(name,120,"Название");
        services.findByNameIgnoreCase(normalized).ifPresent(s->{if(!Objects.equals(s.getId(),id))throw new BusinessException("Такая услуга уже существует");});
        if(price==null||price.signum()<=0||price.compareTo(new BigDecimal("1000000000"))>=0||price.scale()>2)throw new BusinessException("Цена должна быть положительной, не более двух знаков после запятой");
        CleaningService s=id==null?new CleaningService():get(id);s.setName(normalized);s.setDescription(AccountService.optional(description,500,"Описание"));s.setPrice(price.setScale(2,RoundingMode.UNNECESSARY));return services.save(s);
    }
    @Transactional public void delete(Long id){if(orders.existsByServiceId(id))throw new BusinessException("Услуга используется в заказах и не может быть удалена");services.delete(get(id));}
}
