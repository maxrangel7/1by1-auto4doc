package br.com.onebyone.auto4doc.util;

import org.springframework.beans.factory.config.ConfigurableBeanFactory;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Scope(value = ConfigurableBeanFactory.SCOPE_SINGLETON)
@Component
public class NumeroRecibo {

    public String next(){
        return LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS"));
    }

}
