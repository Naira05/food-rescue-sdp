package CoreModule;

/**
 * One part of the system that the ModuleManager can turn on and off.
 */
public interface CoreModule {

    String getName();

    void start();

    void stop();

    boolean isEnabled();
}
