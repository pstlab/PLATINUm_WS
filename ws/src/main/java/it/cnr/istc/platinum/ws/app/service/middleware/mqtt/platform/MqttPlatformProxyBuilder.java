package it.cnr.istc.platinum.ws.app.service.middleware.mqtt.platform;


import it.cnr.istc.pst.platinum.control.lang.ex.PlatformException;
import it.cnr.istc.pst.platinum.control.platform.PlatformProxy;
import java.lang.reflect.Constructor;

/**
 * 
 */
public class MqttPlatformProxyBuilder {

    /**
     * 
     * @param <T>
     * @param pClass
     * @param path
     * @return
     * @throws PlatformException
     */
    public static <T extends PlatformProxy> T build(Class<T> pClass, String path) throws PlatformException {
        T proxy = null;
        try
        {
            Constructor<T> c = pClass.getDeclaredConstructor();
            c.setAccessible(true);
            proxy = (T) c.newInstance();
            proxy.initialize(path);
            return proxy;
        } catch (Exception var4) {
            throw new PlatformException("Error while creating platform proxy instance:\n\t- message= " + var4.getMessage() + "\n");
        }
    }

}
