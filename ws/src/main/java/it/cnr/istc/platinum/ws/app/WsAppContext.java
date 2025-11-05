package it.cnr.istc.platinum.ws.app;

import org.springframework.context.ApplicationContext;
import org.springframework.beans.BeansException;
import org.springframework.context.ApplicationContextAware;
import org.springframework.stereotype.Component;

/**
 * 
 */
@Component
public class WsAppContext implements ApplicationContextAware {

    private static ApplicationContext context;

    /**
     * 
     */
    @Override
    public void setApplicationContext(ApplicationContext cx) throws BeansException {
        
        context = cx;
    }

    /**
     * 
     * @param <T>
     * @param beanClass
     * @return
     */
    public static <T> T getBean(Class<T> beanClass) {
        return context.getBean(beanClass);
    }
}
