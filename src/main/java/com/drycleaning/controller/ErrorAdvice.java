package com.drycleaning.controller;
import com.drycleaning.service.BusinessException;
import org.springframework.web.bind.annotation.*;
import org.springframework.ui.Model;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.bind.MissingServletRequestParameterException;
@ControllerAdvice
public class ErrorAdvice {
    @ExceptionHandler(BusinessException.class) @ResponseStatus(HttpStatus.BAD_REQUEST)
    public String business(BusinessException e,Model m){m.addAttribute("message",e.getMessage());return "problem";}
    @ExceptionHandler(AccessDeniedException.class) @ResponseStatus(HttpStatus.FORBIDDEN)
    public String denied(){return "denied";}
    @ExceptionHandler({MethodArgumentTypeMismatchException.class,MissingServletRequestParameterException.class}) @ResponseStatus(HttpStatus.BAD_REQUEST)
    public String invalid(Model m){m.addAttribute("message","Проверьте введённые данные: обязательные поля и формат значений.");return "problem";}
    @ExceptionHandler(DataIntegrityViolationException.class) @ResponseStatus(HttpStatus.CONFLICT)
    public String conflict(Model m){m.addAttribute("message","Операция нарушает ограничение базы данных. Проверьте связанные записи и уникальность значений.");return "problem";}
}
